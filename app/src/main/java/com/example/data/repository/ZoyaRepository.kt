package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.AppConfigEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.UserEntity
import com.example.data.local.ZoyaDatabase
import com.example.data.security.SecurityManager
import com.example.domain.model.AiPersonality
import com.example.domain.model.AppLanguage
import com.example.domain.model.LogCategory
import com.example.domain.model.ThemePreference
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.domain.model.VoiceStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.zoyaPrefs by preferencesDataStore(name = "zoya_secure_session")

data class RegistrationOutcome(
    val profile: UserProfile,
    val oneTimeRecoveryCode: String,
    val mfaEnrollmentSecret: String?,
)

class ZoyaRepository(
    private val context: Context,
    private val db: ZoyaDatabase,
    private val security: SecurityManager,
) {
    private val userDao = db.userDao()
    private val chatDao = db.chatDao()
    private val reminderDao = db.reminderDao()
    private val auditDao = db.auditLogDao()
    private val configDao = db.appConfigDao()

    private val keyEncryptedUserId = stringPreferencesKey("enc_active_uid")
    private val keyThemeOverride = stringPreferencesKey("theme_override")

    val themeOverrideFlow: Flow<ThemePreference> = context.zoyaPrefs.data.map { prefs ->
        val raw = prefs[keyThemeOverride] ?: ThemePreference.DARK.name
        ThemePreference.entries.firstOrNull { it.name == raw } ?: ThemePreference.DARK
    }

    val appConfigFlow: Flow<AppConfigEntity> = configDao.observeConfig().map { it ?: AppConfigEntity() }

    val totalMessageCountFlow: Flow<Int> = chatDao.observeTotalMessageCount()

    suspend fun ensureDefaultsSeeded() {
        if (configDao.getConfigOnce() == null) {
            configDao.upsert(AppConfigEntity())
            logEvent(LogCategory.SYSTEM, "INIT", "Initialized ZOYA encrypted local store & default configuration", "System")
        }
    }

    suspend fun hasCreatorAccount(): Boolean = userDao.countCreators() > 0

    suspend fun getRestoredSessionUser(): UserProfile? {
        val encUid = context.zoyaPrefs.data.first()[keyEncryptedUserId] ?: return null
        val uid = security.decryptWithKeystore(encUid) ?: return null
        val entity = userDao.getById(uid) ?: return null
        if (!entity.isActive) {
            clearSession()
            return null
        }
        return entity.toDomain()
    }

    fun observeUser(userId: String): Flow<UserProfile?> =
        userDao.observeById(userId).map { it?.toDomain() }

    fun observeChatSessions(userId: String): Flow<List<ChatSessionEntity>> =
        chatDao.observeSessions(userId)

    fun observeMessages(userId: String, sessionId: String): Flow<List<ChatMessageEntity>> =
        chatDao.observeMessages(userId, sessionId)

    fun observeRecentMessages(userId: String): Flow<List<ChatMessageEntity>> =
        chatDao.observeRecentMessages(userId)

    fun observeReminders(userId: String): Flow<List<ReminderEntity>> =
        reminderDao.observeReminders(userId)

    fun observeAllUsers(actor: UserProfile): Flow<List<UserProfile>> {
        requireAdmin(actor)
        return userDao.observeAllUsers().map { list -> list.map { it.toDomain() } }
    }

    fun observeLogs(actor: UserProfile): Flow<List<AuditLogEntity>> {
        requireAdmin(actor)
        return auditDao.observeLogs()
    }

    suspend fun registerUser(
        displayName: String,
        email: String,
        password: String,
        claimCreator: Boolean,
    ): Result<RegistrationOutcome> {
        return try {
            val cleanName = security.sanitizeText(displayName, 60)
            val cleanEmail = email.trim().lowercase()
            require(cleanName.length >= 2) { "Display name must be at least 2 characters." }
            require(security.isValidEmail(cleanEmail)) { "Enter a valid email address." }
            security.validatePassword(password)?.let { throw IllegalArgumentException(it) }
            if (userDao.getByEmail(cleanEmail) != null) {
                throw IllegalStateException("An account with this email already exists.")
            }

            val role = if (claimCreator) {
                if (userDao.countCreators() > 0) {
                    throw IllegalStateException("Creator Super Admin account is already claimed.")
                }
                UserRole.CREATOR
            } else {
                UserRole.USER
            }

            val pwdSalt = security.generateSaltBase64()
            val recoveryCode = security.generateRecoveryCode()
            val recSalt = security.generateSaltBase64()
            val (pwdHash, recHash) = withContext(Dispatchers.Default) {
                security.hashSecret(password, pwdSalt) to security.hashSecret(recoveryCode, recSalt)
            }
            val mfaSecret = if (role == UserRole.CREATOR) security.generateMfaSecretBase32() else null
            val mfaEncrypted = mfaSecret?.let { security.encryptWithKeystore(it) }

            val now = System.currentTimeMillis()
            val user = UserEntity(
                id = UUID.randomUUID().toString(),
                displayName = cleanName,
                email = cleanEmail,
                passwordHash = pwdHash,
                passwordSalt = pwdSalt,
                recoveryCodeHash = recHash,
                recoveryCodeSalt = recSalt,
                role = role.name,
                isActive = true,
                mfaEnabled = role == UserRole.CREATOR,
                mfaSecretEncrypted = mfaEncrypted,
                createdAt = now,
                lastLoginAt = now,
            )
            userDao.insert(user)
            saveSession(user.id)
            logEvent(
                LogCategory.SECURITY,
                if (role == UserRole.CREATOR) "CREATOR_CLAIMED" else "USER_REGISTERED",
                "Registered ${role.label} account",
                cleanEmail,
            )
            Result.success(RegistrationOutcome(user.toDomain(), recoveryCode, mfaSecret))
        } catch (e: Exception) {
            logEvent(LogCategory.ERROR, "REGISTER_FAILED", e.message ?: "Registration error", email.trim())
            Result.failure(e)
        }
    }

    /** Returns null if password valid but MFA challenge is required next. */
    suspend fun login(email: String, password: String, mfaCode: String? = null): Result<UserProfile> {
        return try {
            val cleanEmail = email.trim().lowercase()
            val lockoutSec = security.checkRateLimit(cleanEmail)
            if (lockoutSec > 0L) {
                throw IllegalStateException("Too many attempts. Try again in ${lockoutSec}s.")
            }
            val user = userDao.getByEmail(cleanEmail)
                ?: run {
                    security.recordFailedAttempt(cleanEmail)
                    throw IllegalArgumentException("Invalid email or password.")
                }
            if (!user.isActive) {
                logEvent(LogCategory.SECURITY, "LOGIN_BLOCKED", "Deactivated account login blocked", cleanEmail, "WARN")
                throw IllegalStateException("This account has been deactivated by an administrator.")
            }
            val passwordMatches = withContext(Dispatchers.Default) {
                security.verifySecret(password, user.passwordSalt, user.passwordHash)
            }
            if (!passwordMatches) {
                val count = security.recordFailedAttempt(cleanEmail)
                logEvent(LogCategory.SECURITY, "LOGIN_FAILED", "Invalid password attempt #$count", cleanEmail, "WARN")
                throw IllegalArgumentException("Invalid email or password.")
            }
            if (user.mfaEnabled && user.mfaSecretEncrypted != null) {
                if (mfaCode.isNullOrBlank()) {
                    return Result.failure(MfaRequiredException("Enter your 6-digit MFA authenticator code."))
                }
                val secret = security.decryptWithKeystore(user.mfaSecretEncrypted)
                    ?: throw IllegalStateException("MFA secret unavailable.")
                if (!security.verifyTotpCode(secret, mfaCode)) {
                    security.recordFailedAttempt(cleanEmail)
                    logEvent(LogCategory.SECURITY, "MFA_FAILED", "Invalid MFA code submitted", cleanEmail, "WARN")
                    throw IllegalArgumentException("Invalid 6-digit MFA code.")
                }
            }
            security.clearRateLimit(cleanEmail)
            val now = System.currentTimeMillis()
            userDao.updateLastLogin(user.id, now)
            saveSession(user.id)
            logEvent(LogCategory.SECURITY, "LOGIN_SUCCESS", "Authenticated (${user.role})", cleanEmail)
            Result.success(user.copy(lastLoginAt = now).toDomain())
        } catch (e: MfaRequiredException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getMfaPreviewCode(email: String): String? {
        val user = userDao.getByEmail(email.trim().lowercase()) ?: return null
        val enc = user.mfaSecretEncrypted ?: return null
        val secret = security.decryptWithKeystore(enc) ?: return null
        return security.generateTotpCode(secret)
    }

    suspend fun getCurrentUserTotpSecret(userId: String): String? {
        val user = userDao.getById(userId) ?: return null
        val enc = user.mfaSecretEncrypted ?: return null
        return security.decryptWithKeystore(enc)
    }

    suspend fun recoverPassword(email: String, recoveryCode: String, newPassword: String): Result<String> {
        return try {
            val cleanEmail = email.trim().lowercase()
            val recoverKey = "recover:$cleanEmail"
            val lockoutSec = security.checkRateLimit(recoverKey)
            if (lockoutSec > 0L) {
                throw IllegalStateException("Too many recovery attempts. Try again in ${lockoutSec}s.")
            }
            val user = userDao.getByEmail(cleanEmail)
                ?: run {
                    security.recordFailedAttempt(recoverKey)
                    throw IllegalArgumentException("Account not found for that email.")
                }
            security.validatePassword(newPassword)?.let { throw IllegalArgumentException(it) }
            val normalizedCode = recoveryCode.trim().uppercase()
            val codeMatches = withContext(Dispatchers.Default) {
                security.verifySecret(normalizedCode, user.recoveryCodeSalt, user.recoveryCodeHash)
            }
            if (!codeMatches) {
                security.recordFailedAttempt(recoverKey)
                logEvent(LogCategory.SECURITY, "RECOVERY_FAILED", "Invalid recovery code", cleanEmail, "WARN")
                throw IllegalArgumentException("Recovery code does not match.")
            }
            val newSalt = security.generateSaltBase64()
            val nextRecovery = security.generateRecoveryCode()
            val nextRecSalt = security.generateSaltBase64()
            val (newHash, nextRecHash) = withContext(Dispatchers.Default) {
                security.hashSecret(newPassword, newSalt) to security.hashSecret(nextRecovery, nextRecSalt)
            }
            userDao.update(
                user.copy(
                    passwordHash = newHash,
                    passwordSalt = newSalt,
                    recoveryCodeHash = nextRecHash,
                    recoveryCodeSalt = nextRecSalt,
                )
            )
            security.clearRateLimit(recoverKey)
            security.clearRateLimit(cleanEmail)
            logEvent(LogCategory.SECURITY, "PASSWORD_RECOVERED", "Password reset via recovery code", cleanEmail)
            Result.success(nextRecovery)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logout(actorEmail: String) {
        clearSession()
        logEvent(LogCategory.SECURITY, "LOGOUT", "User signed out securely", actorEmail)
    }

    suspend fun deleteAccount(userId: String, actorEmail: String): Result<Unit> = runCatching {
        val user = userDao.getById(userId) ?: throw IllegalStateException("Account not found.")
        if (user.role == UserRole.CREATOR.name) {
            throw IllegalStateException("Creator Super Admin cannot be deleted while active.")
        }
        userDao.deleteById(userId)
        clearSession()
        logEvent(LogCategory.SECURITY, "ACCOUNT_DELETED", "User deleted account and isolated data", actorEmail, "WARN")
    }

    suspend fun updateProfilePreferences(
        userId: String,
        displayName: String? = null,
        photoUri: String? = null,
        language: AppLanguage? = null,
        personality: AiPersonality? = null,
        voiceStyle: VoiceStyle? = null,
        speechSpeed: Float? = null,
        speechPitch: Float? = null,
        wakePhraseEnabled: Boolean? = null,
        themePreference: ThemePreference? = null,
    ): Result<UserProfile> = runCatching {
        val existing = userDao.getById(userId) ?: throw IllegalStateException("User not found.")
        val updated = existing.copy(
            displayName = displayName?.let { security.sanitizeText(it, 60) }?.ifBlank { existing.displayName } ?: existing.displayName,
            photoUri = photoUri ?: existing.photoUri,
            preferredLanguage = language?.name ?: existing.preferredLanguage,
            personality = personality?.name ?: existing.personality,
            voiceStyleId = voiceStyle?.id ?: existing.voiceStyleId,
            speechSpeed = speechSpeed?.coerceIn(0.6f, 1.6f) ?: existing.speechSpeed,
            speechPitch = speechPitch?.coerceIn(0.6f, 1.5f) ?: existing.speechPitch,
            wakePhraseEnabled = wakePhraseEnabled ?: existing.wakePhraseEnabled,
            themePreference = themePreference?.name ?: existing.themePreference,
        )
        userDao.update(updated)
        if (themePreference != null) {
            context.zoyaPrefs.edit { it[keyThemeOverride] = themePreference.name }
        }
        updated.toDomain()
    }

    suspend fun toggleMfa(userId: String, enabled: Boolean): Result<String?> = runCatching {
        val existing = userDao.getById(userId) ?: throw IllegalStateException("User not found.")
        val secret = if (enabled) {
            security.generateMfaSecretBase32()
        } else {
            if (existing.role == UserRole.CREATOR.name) {
                throw IllegalStateException("Creator Super Admin must keep MFA enabled.")
            }
            null
        }
        userDao.update(
            existing.copy(
                mfaEnabled = enabled,
                mfaSecretEncrypted = secret?.let { security.encryptWithKeystore(it) },
            )
        )
        logEvent(
            LogCategory.SECURITY,
            if (enabled) "MFA_ENABLED" else "MFA_DISABLED",
            "User toggled MFA protection",
            existing.email,
        )
        secret
    }

    suspend fun setThemePreference(pref: ThemePreference) {
        context.zoyaPrefs.edit { it[keyThemeOverride] = pref.name }
    }

    suspend fun createChatSession(userId: String, title: String, language: AppLanguage, personality: AiPersonality): ChatSessionEntity {
        val now = System.currentTimeMillis()
        val session = ChatSessionEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            title = security.sanitizeText(title, 60).ifBlank { "New Conversation" },
            language = language.name,
            personality = personality.name,
            createdAt = now,
            updatedAt = now,
        )
        chatDao.insertSession(session)
        return session
    }

    suspend fun deleteChatSession(userId: String, sessionId: String) {
        chatDao.deleteSession(userId, sessionId)
    }

    suspend fun saveMessage(
        userId: String,
        sessionId: String,
        role: String,
        content: String,
        language: AppLanguage,
        isPlaceholder: Boolean = false,
        actionTag: String? = null,
    ): ChatMessageEntity {
        val msg = ChatMessageEntity(
            id = UUID.randomUUID().toString(),
            sessionId = sessionId,
            userId = userId,
            role = role,
            content = security.sanitizeText(content, 4000),
            language = language.name,
            isPlaceholder = isPlaceholder,
            actionTag = actionTag,
            createdAt = System.currentTimeMillis(),
        )
        chatDao.insertMessage(msg)
        if (role == "USER") {
            val now = System.currentTimeMillis()
            val existingSession = chatDao.getSessionById(userId, sessionId)
            if (existingSession == null || existingSession.title.isBlank() || existingSession.title == "New Conversation") {
                chatDao.touchSession(userId, sessionId, security.sanitizeText(content, 42), now)
            } else {
                chatDao.touchSessionTimestamp(userId, sessionId, now)
            }
        }
        return msg
    }

    suspend fun getContextMessages(userId: String, sessionId: String): List<Pair<String, String>> =
        chatDao.getMessagesOnce(userId, sessionId).takeLast(6).map { it.role to it.content }

    suspend fun addReminder(userId: String, title: String, notes: String, timeLabel: String): Result<Unit> = runCatching {
        val cleanTitle = security.sanitizeText(title, 100)
        require(cleanTitle.isNotBlank()) { "Reminder title cannot be empty." }
        reminderDao.insert(
            ReminderEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                title = cleanTitle,
                notes = security.sanitizeText(notes, 300),
                timeLabel = security.sanitizeText(timeLabel, 30).ifBlank { "08:00 AM" },
            )
        )
    }

    suspend fun toggleReminder(userId: String, reminderId: String, completed: Boolean) {
        reminderDao.setCompleted(userId, reminderId, completed)
    }

    suspend fun deleteReminder(userId: String, reminderId: String) {
        reminderDao.delete(userId, reminderId)
    }

    suspend fun exportUserDataJson(userId: String): Result<String> = runCatching {
        val user = userDao.getById(userId) ?: throw IllegalStateException("User not found.")
        val sessions = chatDao.getSessionsOnce(userId)
        val messages = chatDao.getAllUserMessagesOnce(userId)
        val reminders = reminderDao.getRemindersOnce(userId)

        val root = JSONObject().apply {
            put("exportedAt", System.currentTimeMillis())
            put("app", "ZOYA")
            put("profile", JSONObject().apply {
                put("displayName", user.displayName)
                put("email", user.email)
                put("role", user.role)
                put("language", user.preferredLanguage)
                put("personality", user.personality)
                put("voiceStyleId", user.voiceStyleId)
                put("speechSpeed", user.speechSpeed.toDouble())
                put("speechPitch", user.speechPitch.toDouble())
            })
            put("chatSessions", JSONArray(sessions.map {
                JSONObject().put("id", it.id).put("title", it.title).put("language", it.language)
            }))
            put("messages", JSONArray(messages.map {
                JSONObject().put("sessionId", it.sessionId).put("role", it.role).put("content", it.content).put("createdAt", it.createdAt)
            }))
            put("reminders", JSONArray(reminders.map {
                JSONObject().put("title", it.title).put("notes", it.notes).put("timeLabel", it.timeLabel).put("completed", it.isCompleted)
            }))
        }
        logEvent(LogCategory.SECURITY, "DATA_EXPORT", "Exported personal data archive", user.email)
        root.toString(2)
    }

    // --- Creator Super Admin / RBAC Controls ---

    suspend fun setUserActiveStatus(actor: UserProfile, targetUserId: String, active: Boolean): Result<Unit> = runCatching {
        requireAdmin(actor)
        val target = userDao.getById(targetUserId) ?: throw IllegalStateException("Target user not found.")
        if (target.role == UserRole.CREATOR.name) {
            throw IllegalStateException("Creator Super Admin cannot be deactivated.")
        }
        userDao.updateActiveStatus(targetUserId, active)
        logEvent(
            LogCategory.SECURITY,
            if (active) "USER_ACTIVATED" else "USER_DEACTIVATED",
            "Updated active=$active for ${target.email}",
            actor.email,
            "WARN",
        )
    }

    suspend fun setUserRole(actor: UserProfile, targetUserId: String, newRole: UserRole): Result<Unit> = runCatching {
        requireCreator(actor)
        val target = userDao.getById(targetUserId) ?: throw IllegalStateException("Target user not found.")
        if (target.role == UserRole.CREATOR.name || newRole == UserRole.CREATOR) {
            throw IllegalStateException("Creator role cannot be reassigned.")
        }
        userDao.updateRole(targetUserId, newRole.name)
        logEvent(
            LogCategory.SECURITY,
            "ROLE_UPDATED",
            "Changed ${target.email} role to ${newRole.label}",
            actor.email,
            "CRITICAL",
        )
    }

    suspend fun updateAppConfig(actor: UserProfile, config: AppConfigEntity): Result<Unit> = runCatching {
        requireCreator(actor)
        configDao.upsert(config.copy(id = 1, updatedBy = actor.email, updatedAt = System.currentTimeMillis()))
        logEvent(LogCategory.SYSTEM, "CONFIG_UPDATED", "Updated app configuration & feature flags", actor.email)
    }

    suspend fun clearLogs(actor: UserProfile, category: LogCategory): Result<Unit> = runCatching {
        requireCreator(actor)
        auditDao.clearCategory(category.name)
        logEvent(LogCategory.SECURITY, "LOGS_CLEARED", "Cleared ${category.label} log entries", actor.email, "WARN")
    }

    suspend fun logEvent(
        category: LogCategory,
        action: String,
        detail: String,
        actorEmail: String,
        severity: String = "INFO",
    ) {
        auditDao.insert(
            AuditLogEntity(
                id = UUID.randomUUID().toString(),
                category = category.name,
                action = action,
                detail = security.sanitizeText(detail, 280),
                actorEmail = security.sanitizeText(actorEmail, 120),
                severity = severity,
            )
        )
    }

    private suspend fun saveSession(uid: String) {
        val enc = security.encryptWithKeystore(uid)
        context.zoyaPrefs.edit { it[keyEncryptedUserId] = enc }
    }

    private suspend fun clearSession() {
        context.zoyaPrefs.edit { it.remove(keyEncryptedUserId) }
    }

    private fun requireCreator(actor: UserProfile) {
        if (actor.role != UserRole.CREATOR) {
            throw SecurityException("Access denied: Creator Super Admin privileges required.")
        }
    }

    private fun requireAdmin(actor: UserProfile) {
        if (actor.role != UserRole.CREATOR && actor.role != UserRole.ADMIN) {
            throw SecurityException("Access denied: Administrator privileges required.")
        }
    }

    private fun UserEntity.toDomain(): UserProfile = UserProfile(
        id = id,
        displayName = displayName,
        email = email,
        role = UserRole.entries.firstOrNull { it.name == role } ?: UserRole.USER,
        isActive = isActive,
        photoUri = photoUri,
        preferredLanguage = AppLanguage.entries.firstOrNull { it.name == preferredLanguage } ?: AppLanguage.ENGLISH,
        personality = AiPersonality.entries.firstOrNull { it.name == personality } ?: AiPersonality.FRIENDLY,
        voiceStyle = VoiceStyle.fromId(voiceStyleId),
        speechSpeed = speechSpeed,
        speechPitch = speechPitch,
        wakePhraseEnabled = wakePhraseEnabled,
        mfaEnabled = mfaEnabled,
        themePreference = ThemePreference.entries.firstOrNull { it.name == themePreference } ?: ThemePreference.DARK,
        createdAt = createdAt,
        lastLoginAt = lastLoginAt,
    )
}

class MfaRequiredException(message: String) : Exception(message)
