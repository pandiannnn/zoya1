package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.device.DeviceActionExecutor
import com.example.data.local.AppConfigEntity
import com.example.data.local.AuditLogEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.ReminderEntity
import com.example.data.repository.AiRepository
import com.example.data.repository.MfaRequiredException
import com.example.data.repository.RegistrationOutcome
import com.example.data.repository.ZoyaRepository
import com.example.data.voice.VoiceEngine
import com.example.domain.model.AiPersonality
import com.example.domain.model.AppLanguage
import com.example.domain.model.DeviceInfoSnapshot
import com.example.domain.model.InstalledAppItem
import com.example.domain.model.LogCategory
import com.example.domain.model.ThemePreference
import com.example.domain.model.UserProfile
import com.example.domain.model.UserRole
import com.example.domain.model.VoiceOrbState
import com.example.domain.model.VoiceStyle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AuthUiState {
    data object Checking : AuthUiState
    data object SignedOut : AuthUiState
    data class MfaChallenge(val email: String, val helperCode: String?) : AuthUiState
    data class SignedIn(val user: UserProfile) : AuthUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class ZoyaViewModel(
    private val repository: ZoyaRepository,
    private val aiRepository: AiRepository,
    private val deviceExecutor: DeviceActionExecutor,
    val voiceEngine: VoiceEngine,
) : ViewModel() {

    private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Checking)
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _activeUserId = MutableStateFlow<String?>(null)

    private val _hasCreatorAccount = MutableStateFlow(false)
    val hasCreatorAccount: StateFlow<Boolean> = _hasCreatorAccount.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _registrationOutcome = MutableStateFlow<RegistrationOutcome?>(null)
    val registrationOutcome: StateFlow<RegistrationOutcome?> = _registrationOutcome.asStateFlow()

    private val _activeSessionId = MutableStateFlow<String?>(null)
    val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    private val _deviceInfo = MutableStateFlow(deviceExecutor.readDeviceInfo(cachedAppCount = 0))
    val deviceInfo: StateFlow<DeviceInfoSnapshot> = _deviceInfo.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppItem>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppItem>> = _installedApps.asStateFlow()

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    private val _isGeneratingReply = MutableStateFlow(false)
    val isGeneratingReply: StateFlow<Boolean> = _isGeneratingReply.asStateFlow()

    private val _speakingMessageId = MutableStateFlow<String?>(null)
    val speakingMessageId: StateFlow<String?> = _speakingMessageId.asStateFlow()

    private val _openReminderDialogRequested = MutableStateFlow(false)
    val openReminderDialogRequested: StateFlow<Boolean> = _openReminderDialogRequested.asStateFlow()

    val themeOverride: StateFlow<ThemePreference> = repository.themeOverrideFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemePreference.DARK)

    val appConfig: StateFlow<AppConfigEntity> = repository.appConfigFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppConfigEntity())

    val totalMessageCount: StateFlow<Int> = repository.totalMessageCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val currentUser: StateFlow<UserProfile?> = _activeUserId.flatMapLatest { uid ->
        if (uid == null) flowOf(null) else repository.observeUser(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val chatSessions: StateFlow<List<ChatSessionEntity>> = _activeUserId.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else repository.observeChatSessions(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeMessages: StateFlow<List<ChatMessageEntity>> = _activeUserId.flatMapLatest { uid ->
        if (uid == null) {
            flowOf(emptyList())
        } else {
            _activeSessionId.flatMapLatest { sid ->
                if (sid == null) flowOf(emptyList()) else repository.observeMessages(uid, sid)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentMessages: StateFlow<List<ChatMessageEntity>> = _activeUserId.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else repository.observeRecentMessages(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = _activeUserId.flatMapLatest { uid ->
        if (uid == null) flowOf(emptyList()) else repository.observeReminders(uid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminUsers: StateFlow<List<UserProfile>> = currentUser
        .distinctUntilChangedBy { it?.id to it?.role }
        .flatMapLatest { user ->
            if (user != null && (user.role == UserRole.CREATOR || user.role == UserRole.ADMIN)) {
                repository.observeAllUsers(user)
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminLogs: StateFlow<List<AuditLogEntity>> = currentUser
        .distinctUntilChangedBy { it?.id to it?.role }
        .flatMapLatest { user ->
            if (user != null && (user.role == UserRole.CREATOR || user.role == UserRole.ADMIN)) {
                repository.observeLogs(user)
            } else {
                flowOf(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orbState: StateFlow<VoiceOrbState> = voiceEngine.orbState
    val rmsLevel: StateFlow<Float> = voiceEngine.rmsLevel
    val partialTranscript: StateFlow<String> = voiceEngine.partialTranscript
    val voiceStatusMessage: StateFlow<String> = voiceEngine.voiceStatusMessage
    val ttsAvailable: StateFlow<Boolean> = voiceEngine.ttsAvailable
    val availableVoiceCount: StateFlow<Int> = voiceEngine.availableVoiceCount
    val speechRecognitionAvailable: StateFlow<Boolean> = voiceEngine.speechRecognitionAvailable

    init {
        viewModelScope.launch {
            repository.ensureDefaultsSeeded()
            _hasCreatorAccount.value = repository.hasCreatorAccount()
            val restored = repository.getRestoredSessionUser()
            if (restored != null) {
                _activeUserId.value = restored.id
                _authState.value = AuthUiState.SignedIn(restored)
                repository.setThemePreference(restored.themePreference)
            } else {
                _authState.value = AuthUiState.SignedOut
            }
            refreshDeviceInfo()
        }
        viewModelScope.launch {
            orbState.collect { state ->
                if (state != VoiceOrbState.SPEAKING) {
                    _speakingMessageId.value = null
                }
            }
        }
    }

    fun clearNotices() {
        _errorMessage.value = null
        _feedbackMessage.value = null
    }

    fun dismissRegistrationOutcome() {
        _registrationOutcome.value = null
    }

    fun dismissExportedJson() {
        _exportedJson.value = null
    }

    fun register(displayName: String, email: String, password: String, claimCreator: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            repository.registerUser(displayName, email, password, claimCreator)
                .onSuccess { outcome ->
                    _hasCreatorAccount.value = repository.hasCreatorAccount()
                    _activeUserId.value = outcome.profile.id
                    _authState.value = AuthUiState.SignedIn(outcome.profile)
                    _registrationOutcome.value = outcome
                    _activeSessionId.value = null
                    repository.setThemePreference(outcome.profile.themePreference)
                    _feedbackMessage.value = "Welcome to ZOYA, ${outcome.profile.displayName}!"
                }
                .onFailure { _errorMessage.value = it.message ?: "Registration failed." }
            _isBusy.value = false
        }
    }

    fun login(email: String, password: String, mfaCode: String? = null) {
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            repository.login(email, password, mfaCode)
                .onSuccess { user ->
                    _activeUserId.value = user.id
                    _authState.value = AuthUiState.SignedIn(user)
                    _activeSessionId.value = null
                    repository.setThemePreference(user.themePreference)
                    _feedbackMessage.value = "Signed in as ${user.displayName}"
                }
                .onFailure { err ->
                    if (err is MfaRequiredException) {
                        val preview = repository.getMfaPreviewCode(email)
                        _authState.value = AuthUiState.MfaChallenge(email.trim(), preview)
                        _feedbackMessage.value = err.message
                    } else {
                        _errorMessage.value = err.message ?: "Sign in failed."
                    }
                }
            _isBusy.value = false
        }
    }

    fun cancelMfaChallenge() {
        _authState.value = AuthUiState.SignedOut
        _errorMessage.value = null
    }

    fun recoverPassword(email: String, recoveryCode: String, newPassword: String, onRecovered: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            _errorMessage.value = null
            repository.recoverPassword(email, recoveryCode, newPassword)
                .onSuccess { nextCode ->
                    _feedbackMessage.value = "Password updated. Save your new recovery code."
                    onRecovered(nextCode)
                }
                .onFailure { _errorMessage.value = it.message ?: "Recovery failed." }
            _isBusy.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            voiceEngine.stopListening()
            voiceEngine.stopSpeaking()
            val email = currentUser.value?.email ?: "unknown"
            repository.logout(email)
            _activeUserId.value = null
            _activeSessionId.value = null
            _exportedJson.value = null
            _registrationOutcome.value = null
            _errorMessage.value = null
            _openReminderDialogRequested.value = false
            _authState.value = AuthUiState.SignedOut
            _feedbackMessage.value = "Signed out safely."
        }
    }

    fun deleteCurrentAccount() {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            voiceEngine.stopListening()
            voiceEngine.stopSpeaking()
            repository.deleteAccount(user.id, user.email)
                .onSuccess {
                    _activeUserId.value = null
                    _activeSessionId.value = null
                    _exportedJson.value = null
                    _registrationOutcome.value = null
                    _errorMessage.value = null
                    _openReminderDialogRequested.value = false
                    _authState.value = AuthUiState.SignedOut
                    _feedbackMessage.value = "Account and isolated data deleted."
                }
                .onFailure { _errorMessage.value = it.message ?: "Cannot delete account." }
        }
    }

    fun startNewSession() {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            val session = repository.createChatSession(user.id, "New Conversation", user.preferredLanguage, user.personality)
            _activeSessionId.value = session.id
        }
    }

    fun selectSession(sessionId: String) {
        _activeSessionId.value = sessionId
    }

    fun deleteSession(sessionId: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.deleteChatSession(user.id, sessionId)
            if (_activeSessionId.value == sessionId) {
                _activeSessionId.value = null
            }
        }
    }

    fun sendMessage(prompt: String, speakReply: Boolean = false) {
        val user = currentUser.value ?: return
        val clean = prompt.trim()
        if (clean.isEmpty() || _isGeneratingReply.value) return

        viewModelScope.launch {
            _isGeneratingReply.value = true
            _errorMessage.value = null
            voiceEngine.setThinking()
            try {
                val sid = _activeSessionId.value ?: repository.createChatSession(
                    user.id,
                    clean.take(40),
                    user.preferredLanguage,
                    user.personality,
                ).id.also { _activeSessionId.value = it }

                repository.saveMessage(user.id, sid, "USER", clean, user.preferredLanguage, isPlaceholder = false)
                val context = repository.getContextMessages(user.id, sid)
                val reply = aiRepository.generateReply(clean, user.preferredLanguage, user.personality, context)
                val savedReply = repository.saveMessage(
                    userId = user.id,
                    sessionId = sid,
                    role = "ASSISTANT",
                    content = reply.text,
                    language = user.preferredLanguage,
                    isPlaceholder = reply.isPlaceholder,
                    actionTag = reply.suggestedAction,
                )
                voiceEngine.setIdle("Ready")
                if (speakReply) {
                    val latestUser = currentUser.value ?: user
                    _speakingMessageId.value = savedReply.id
                    voiceEngine.speak(
                        reply.text,
                        latestUser.preferredLanguage,
                        latestUser.voiceStyle,
                        latestUser.speechSpeed,
                        latestUser.speechPitch,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                repository.logEvent(LogCategory.ERROR, "AI_REPLY_ERROR", e.message ?: "Failed reply", user.email, "WARN")
                voiceEngine.setIdle("Could not process request")
                _errorMessage.value = e.message ?: "Unable to generate response."
            } finally {
                _isGeneratingReply.value = false
            }
        }
    }

    fun toggleVoiceListening(onTranscriptReady: ((String) -> Unit)? = null) {
        val user = currentUser.value ?: return
        when (orbState.value) {
            VoiceOrbState.LISTENING -> voiceEngine.stopListening()
            VoiceOrbState.SPEAKING -> voiceEngine.stopSpeaking()
            else -> {
                voiceEngine.startListening(
                    language = user.preferredLanguage,
                    wakePhraseMode = user.wakePhraseEnabled,
                ) { transcript ->
                    onTranscriptReady?.invoke(transcript)
                    sendMessage(transcript, speakReply = true)
                }
            }
        }
    }

    fun speakMessage(messageId: String, text: String) {
        val user = currentUser.value ?: return
        _speakingMessageId.value = messageId
        voiceEngine.speak(text, user.preferredLanguage, user.voiceStyle, user.speechSpeed, user.speechPitch)
    }

    fun consumeReminderDialogRequest() {
        _openReminderDialogRequested.value = false
    }

    fun previewVoice(style: VoiceStyle, speed: Float, pitch: Float, language: AppLanguage) {
        val sample = when (language) {
            AppLanguage.TAMIL -> "வணக்கம்! நான் ZOYA, உங்கள் தனிப்பட்ட AI உதவியாளர்."
            AppLanguage.TANGLISH -> "Vanakkam! Naan ZOYA, ungal personal AI assistant."
            AppLanguage.MALAYALAM -> "നമസ്കാരം! ഞാൻ ZOYA, നിങ്ങളുടെ AI അസിസ്റ്റന്റ്."
            AppLanguage.HINDI -> "नमस्ते! मैं ZOYA हूँ, आपकी AI सहायक।"
            AppLanguage.ENGLISH -> "Hello! I am ZOYA, your personal futuristic AI assistant."
        }
        voiceEngine.speak(sample, language, style, speed, pitch)
    }

    fun updatePreferences(
        displayName: String? = null,
        photoUri: String? = null,
        language: AppLanguage? = null,
        personality: AiPersonality? = null,
        voiceStyle: VoiceStyle? = null,
        speechSpeed: Float? = null,
        speechPitch: Float? = null,
        wakePhraseEnabled: Boolean? = null,
        themePreference: ThemePreference? = null,
    ) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.updateProfilePreferences(
                userId = user.id,
                displayName = displayName,
                photoUri = photoUri,
                language = language,
                personality = personality,
                voiceStyle = voiceStyle,
                speechSpeed = speechSpeed,
                speechPitch = speechPitch,
                wakePhraseEnabled = wakePhraseEnabled,
                themePreference = themePreference,
            ).onFailure { _errorMessage.value = it.message ?: "Failed to save preference." }
        }
    }

    fun toggleMfa(enabled: Boolean, onNewSecret: (String?) -> Unit) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.toggleMfa(user.id, enabled)
                .onSuccess { secret ->
                    _feedbackMessage.value = if (enabled) "MFA enabled." else "MFA disabled."
                    onNewSecret(secret)
                }
                .onFailure { _errorMessage.value = it.message ?: "Cannot update MFA." }
        }
    }

    fun exportUserData() {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.exportUserDataJson(user.id)
                .onSuccess { _exportedJson.value = it }
                .onFailure { _errorMessage.value = it.message ?: "Export failed." }
        }
    }

    fun refreshDeviceInfo() {
        viewModelScope.launch {
            val (apps, info) = withContext(Dispatchers.IO) {
                val launchable = deviceExecutor.listLaunchableApps()
                val snapshot = deviceExecutor.readDeviceInfo(cachedAppCount = launchable.size)
                launchable to snapshot
            }
            _installedApps.value = apps
            _deviceInfo.value = info
        }
    }

    fun runDeviceAction(tag: String) {
        if (tag == "CREATE_REMINDER") {
            _openReminderDialogRequested.value = true
            return
        }
        val user = currentUser.value
        deviceExecutor.executeActionTag(tag)
            .onSuccess { msg -> _feedbackMessage.value = msg }
            .onFailure { err ->
                _errorMessage.value = err.message ?: "Action unavailable."
                if (user != null) {
                    viewModelScope.launch {
                        repository.logEvent(LogCategory.ERROR, "DEVICE_ACTION_FAILED", "$tag: ${err.message}", user.email, "WARN")
                    }
                }
            }
    }

    fun setAlarm(hour: Int, minute: Int, label: String) {
        deviceExecutor.setAlarm(hour, minute, label)
            .onSuccess { _feedbackMessage.value = it }
            .onFailure { _errorMessage.value = it.message ?: "Unable to open Clock app." }
    }

    fun launchApp(packageName: String) {
        deviceExecutor.launchInstalledApp(packageName)
            .onFailure { _errorMessage.value = it.message ?: "Unable to launch app." }
    }

    fun addReminder(title: String, notes: String, timeLabel: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch {
            repository.addReminder(user.id, title, notes, timeLabel)
                .onSuccess { _feedbackMessage.value = "Reminder saved." }
                .onFailure { _errorMessage.value = it.message ?: "Could not save reminder." }
        }
    }

    fun toggleReminder(reminderId: String, completed: Boolean) {
        val user = currentUser.value ?: return
        viewModelScope.launch { repository.toggleReminder(user.id, reminderId, completed) }
    }

    fun deleteReminder(reminderId: String) {
        val user = currentUser.value ?: return
        viewModelScope.launch { repository.deleteReminder(user.id, reminderId) }
    }

    // --- Creator Super Admin Controls (RBAC-enforced in repository) ---

    fun setUserActive(targetUserId: String, active: Boolean) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.setUserActiveStatus(actor, targetUserId, active)
                .onSuccess { _feedbackMessage.value = if (active) "Account activated." else "Account deactivated." }
                .onFailure { _errorMessage.value = it.message ?: "Permission denied." }
        }
    }

    fun updateUserRole(targetUserId: String, role: UserRole) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.setUserRole(actor, targetUserId, role)
                .onSuccess { _feedbackMessage.value = "Role updated to ${role.label}." }
                .onFailure { _errorMessage.value = it.message ?: "Permission denied." }
        }
    }

    fun updateAppConfig(config: AppConfigEntity) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.updateAppConfig(actor, config)
                .onSuccess { _feedbackMessage.value = "System configuration saved." }
                .onFailure { _errorMessage.value = it.message ?: "Permission denied." }
        }
    }

    fun clearLogs(category: LogCategory) {
        val actor = currentUser.value ?: return
        viewModelScope.launch {
            repository.clearLogs(actor, category)
                .onSuccess { _feedbackMessage.value = "${category.label} logs cleared." }
                .onFailure { _errorMessage.value = it.message ?: "Permission denied." }
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
    }
}
