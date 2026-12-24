package com.example.domain.model

enum class UserRole(val label: String) {
    USER("User"),
    ADMIN("Admin"),
    CREATOR("Creator Super Admin"),
}

enum class AppLanguage(val displayName: String, val nativeName: String, val localeTag: String) {
    ENGLISH("English", "English", "en-IN"),
    TAMIL("Tamil", "தமிழ்", "ta-IN"),
    TANGLISH("Tanglish", "Tanglish", "en-IN"),
    MALAYALAM("Malayalam", "മലയാളം", "ml-IN"),
    HINDI("Hindi", "हिन्दी", "hi-IN"),
}

enum class AiPersonality(val displayName: String, val description: String) {
    FRIENDLY("Friendly", "Warm, helpful, and encouraging"),
    FUNNY("Funny", "Playful, light-hearted, and witty"),
    PROFESSIONAL("Professional", "Clear, structured, and executive"),
    CASUAL("Casual", "Relaxed, everyday conversational tone"),
    MOTIVATIONAL("Motivational", "Energetic, focused, and inspiring"),
    CALM("Calm", "Gentle, mindful, and soothing"),
    SIMPLE("Simple", "Short, direct, and easy to follow"),
}

enum class VoiceGender(val displayName: String) {
    FEMALE("Female"),
    MALE("Male"),
}

enum class VoiceStyle(
    val id: String,
    val gender: VoiceGender,
    val title: String,
    val subtitle: String,
    val defaultPitch: Float,
    val defaultRate: Float,
) {
    // Female Styles (6)
    FEMALE_NATURAL_INDIAN("f_natural_indian", VoiceGender.FEMALE, "Natural Indian", "Clear, balanced everyday voice", 1.05f, 0.98f),
    FEMALE_SOFT_SWEET("f_soft_sweet", VoiceGender.FEMALE, "Soft & Sweet", "Gentle, warm, friendly cadence", 1.16f, 0.94f),
    FEMALE_FRIENDLY("f_friendly", VoiceGender.FEMALE, "Friendly", "Bright, approachable companion", 1.10f, 1.02f),
    FEMALE_PROFESSIONAL("f_professional", VoiceGender.FEMALE, "Professional", "Crisp, articulate presenter", 1.00f, 1.00f),
    FEMALE_CALM_GENTLE("f_calm_gentle", VoiceGender.FEMALE, "Calm & Gentle", "Relaxed, serene pacing", 0.96f, 0.88f),
    FEMALE_ENERGETIC("f_energetic", VoiceGender.FEMALE, "Energetic", "Upbeat, lively expression", 1.20f, 1.12f),

    // Male Styles (6)
    MALE_DEEP_NATURAL("m_deep_natural", VoiceGender.MALE, "Deep Natural", "Rich, grounded resonance", 0.78f, 0.95f),
    MALE_FRIENDLY("m_friendly", VoiceGender.MALE, "Friendly", "Easygoing, relatable tone", 0.90f, 1.02f),
    MALE_PROFESSIONAL("m_professional", VoiceGender.MALE, "Professional", "Steady, executive clarity", 0.86f, 0.98f),
    MALE_SOFT_CALM("m_soft_calm", VoiceGender.MALE, "Soft & Calm", "Soothing, composed delivery", 0.84f, 0.87f),
    MALE_ENERGETIC("m_energetic", VoiceGender.MALE, "Energetic", "Dynamic, motivating rhythm", 0.96f, 1.10f),
    MALE_CINEMATIC("m_cinematic", VoiceGender.MALE, "Cinematic AI", "Futuristic, poised narrator", 0.72f, 0.90f);

    companion object {
        fun fromId(id: String): VoiceStyle = entries.firstOrNull { it.id == id } ?: FEMALE_NATURAL_INDIAN
        fun forGender(gender: VoiceGender): List<VoiceStyle> = entries.filter { it.gender == gender }
    }
}

enum class ThemePreference(val displayName: String) {
    SYSTEM("System"),
    DARK("Liquid Dark"),
    LIGHT("Frosted Light"),
}

enum class VoiceOrbState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    ERROR,
}

enum class LogCategory(val label: String) {
    SYSTEM("SYSTEM"),
    ERROR("ERROR"),
    SECURITY("SECURITY"),
}

data class DeviceInfoSnapshot(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val sdkInt: Int,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val availableMemoryMb: Long,
    val totalMemoryMb: Long,
    val installedAppCount: Int,
)

data class InstalledAppItem(
    val appName: String,
    val packageName: String,
)

data class UserProfile(
    val id: String,
    val displayName: String,
    val email: String,
    val role: UserRole,
    val isActive: Boolean,
    val photoUri: String?,
    val preferredLanguage: AppLanguage,
    val personality: AiPersonality,
    val voiceStyle: VoiceStyle,
    val speechSpeed: Float,
    val speechPitch: Float,
    val wakePhraseEnabled: Boolean,
    val mfaEnabled: Boolean,
    val themePreference: ThemePreference,
    val createdAt: Long,
    val lastLoginAt: Long,
)

data class AiReply(
    val text: String,
    val isPlaceholder: Boolean = true,
    val suggestedAction: String? = null,
)
