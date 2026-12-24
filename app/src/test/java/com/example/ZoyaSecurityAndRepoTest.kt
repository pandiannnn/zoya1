package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ZoyaDatabase
import com.example.data.repository.MfaRequiredException
import com.example.data.repository.PlaceholderAiRepository
import com.example.data.repository.ZoyaRepository
import com.example.data.security.SecurityManager
import com.example.domain.model.AiPersonality
import com.example.domain.model.AppLanguage
import com.example.domain.model.UserRole
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ZoyaSecurityAndRepoTest {

    private lateinit var context: Context
    private lateinit var db: ZoyaDatabase
    private lateinit var security: SecurityManager
    private lateinit var repo: ZoyaRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, ZoyaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        security = SecurityManager()
        repo = ZoyaRepository(context, db, security)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun appName_isZoya() {
        assertEquals("ZOYA", context.getString(R.string.app_name))
    }

    @Test
    fun passwordHashing_andVerification_workProperly() {
        val salt = security.generateSaltBase64()
        val hash = security.hashSecret("ZoyaSecure99", salt)
        assertTrue(security.verifySecret("ZoyaSecure99", salt, hash))
        assertFalse(security.verifySecret("WrongPass12", salt, hash))
    }

    @Test
    fun totpMfa_generatesAndVerifiesSixDigitCode() {
        val secret = security.generateMfaSecretBase32()
        val now = 1_700_000_000_000L
        val code = security.generateTotpCode(secret, now)
        assertEquals(6, code.length)
        assertTrue(security.verifyTotpCode(secret, code, now))
        assertFalse(security.verifyTotpCode(secret, "000000".takeIf { it != code } ?: "111111", now))
    }

    @Test
    fun rateLimiter_locksAfterFiveFailures() {
        val key = "locked@zoya.app"
        repeat(4) { security.recordFailedAttempt(key) }
        assertEquals(0L, security.checkRateLimit(key))
        security.recordFailedAttempt(key)
        assertTrue(security.checkRateLimit(key) > 0L)
        security.clearRateLimit(key)
        assertEquals(0L, security.checkRateLimit(key))
    }

    @Test
    fun placeholderAi_supportsAllFiveLanguagesAndFlagsPlaceholder() = runTest {
        val ai = PlaceholderAiRepository()
        for (lang in AppLanguage.entries) {
            val reply = ai.generateReply("Open YouTube please", lang, AiPersonality.FRIENDLY, emptyList())
            assertTrue(reply.isPlaceholder)
            assertEquals("OPEN_YOUTUBE", reply.suggestedAction)
            assertTrue(reply.text.contains("Firebase"))
        }
        assertEquals("CHECK_BATTERY", ai.detectDeviceAction("What is my battery percentage?"))
        assertEquals("SET_ALARM", ai.detectDeviceAction("Set an alarm for 6 am"))
        assertNull(ai.detectDeviceAction("Tell me a story"))
    }

    @Test
    fun creatorEnrollment_enforcesMfaAndRbacAndDataIsolation() = runTest {
        repo.ensureDefaultsSeeded()

        val creatorReg = repo.registerUser(
            displayName = "PAL PANDIAN.I",
            email = "creator@zoya.app",
            password = "CreatorPass123",
            claimCreator = true,
        ).getOrThrow()
        assertEquals(UserRole.CREATOR, creatorReg.profile.role)
        assertTrue(creatorReg.profile.mfaEnabled)
        assertNotNull(creatorReg.mfaEnrollmentSecret)

        // Second creator claim MUST fail
        val secondCreator = repo.registerUser("Spoof", "spoof@zoya.app", "SpoofPass123", claimCreator = true)
        assertTrue(secondCreator.isFailure)

        // Register normal user
        val normalReg = repo.registerUser("Alice", "alice@zoya.app", "AlicePass123", claimCreator = false).getOrThrow()
        assertEquals(UserRole.USER, normalReg.profile.role)

        // Normal user cannot promote themselves or read admin controls
        val escalate = repo.setUserRole(normalReg.profile, normalReg.profile.id, UserRole.ADMIN)
        assertTrue(escalate.isFailure)

        // Creator login requires MFA
        val noMfaLogin = repo.login("creator@zoya.app", "CreatorPass123", null)
        assertTrue(noMfaLogin.exceptionOrNull() is MfaRequiredException)

        val validCode = security.generateTotpCode(creatorReg.mfaEnrollmentSecret!!)
        val withMfaLogin = repo.login("creator@zoya.app", "CreatorPass123", validCode)
        assertTrue(withMfaLogin.isSuccess)

        // Data isolation between Creator and Alice
        val aliceSession = repo.createChatSession(normalReg.profile.id, "Alice Chat", AppLanguage.ENGLISH, AiPersonality.FRIENDLY)
        repo.saveMessage(normalReg.profile.id, aliceSession.id, "USER", "Alice private secret", AppLanguage.ENGLISH)
        val creatorSessions = repo.observeChatSessions(creatorReg.profile.id).first()
        assertTrue(creatorSessions.isEmpty())

        // Account recovery rotates recovery code
        val recoverRes = repo.recoverPassword("alice@zoya.app", normalReg.oneTimeRecoveryCode, "AliceNewPass99")
        assertTrue(recoverRes.isSuccess)
        val loginNewPwd = repo.login("alice@zoya.app", "AliceNewPass99")
        assertTrue(loginNewPwd.isSuccess)

        // Creator can deactivate Alice and Alice can no longer log in
        val deact = repo.setUserActiveStatus(creatorReg.profile, normalReg.profile.id, false)
        assertTrue(deact.isSuccess)
        assertTrue(repo.login("alice@zoya.app", "AliceNewPass99").isFailure)
    }

    @Test
    fun sessionTitle_preservedAfterFirstUserMessage() = runTest {
        val reg = repo.registerUser("Sam", "sam@zoya.app", "SamPass123", claimCreator = false).getOrThrow()
        val session = repo.createChatSession(reg.profile.id, "New Conversation", AppLanguage.ENGLISH, AiPersonality.FRIENDLY)
        repo.saveMessage(reg.profile.id, session.id, "USER", "First topic question", AppLanguage.ENGLISH)
        repo.saveMessage(reg.profile.id, session.id, "USER", "Second follow-up question", AppLanguage.ENGLISH)

        val sessions = repo.observeChatSessions(reg.profile.id).first()
        assertEquals("First topic question", sessions.first().title)
    }

    @Test
    fun recoverPassword_rateLimitsAfterRepeatedFailures() = runTest {
        repo.registerUser("Bob", "bob@zoya.app", "BobPass123", claimCreator = false).getOrThrow()
        repeat(5) {
            assertTrue(repo.recoverPassword("bob@zoya.app", "ZOYA-0000-0000-0000", "NewPass123").isFailure)
        }
        val locked = repo.recoverPassword("bob@zoya.app", "ZOYA-0000-0000-0000", "NewPass123")
        assertTrue(locked.isFailure)
        assertTrue(locked.exceptionOrNull()?.message.orEmpty().contains("Too many recovery attempts"))
    }

    @Test
    fun securityManager_handlesMalformedInputsGracefully() {
        assertFalse(security.verifySecret("secret", security.generateSaltBase64(), "!!!not-base64!!!"))
        assertNull(security.decryptWithKeystore("ks1:AA=="))
        assertNull(security.decryptWithKeystore("ks1:"))
        assertNull(security.decryptWithKeystore("unknown_prefix"))
    }
}
