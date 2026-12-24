package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)],
)
data class UserEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val email: String,
    val passwordHash: String,
    val passwordSalt: String,
    val recoveryCodeHash: String,
    val recoveryCodeSalt: String,
    val role: String,
    val isActive: Boolean = true,
    val photoUri: String? = null,
    val preferredLanguage: String = "ENGLISH",
    val personality: String = "FRIENDLY",
    val voiceStyleId: String = "f_natural_indian",
    val speechSpeed: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val wakePhraseEnabled: Boolean = false,
    val mfaEnabled: Boolean = false,
    val mfaSecretEncrypted: String? = null,
    val themePreference: String = "DARK",
    val createdAt: Long = System.currentTimeMillis(),
    val lastLoginAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "chat_sessions",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("userId")],
)
data class ChatSessionEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val language: String,
    val personality: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ChatSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId"), Index("userId")],
)
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val userId: String,
    val role: String, // "USER" or "ASSISTANT"
    val content: String,
    val language: String,
    val isPlaceholder: Boolean = true,
    val actionTag: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("userId")],
)
data class ReminderEntity(
    @PrimaryKey val id: String,
    val userId: String,
    val title: String,
    val notes: String = "",
    val timeLabel: String = "08:00 AM",
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val category: String, // SYSTEM, ERROR, SECURITY
    val action: String,
    val detail: String,
    val actorEmail: String,
    val severity: String = "INFO", // INFO, WARN, CRITICAL
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "app_config")
data class AppConfigEntity(
    @PrimaryKey val id: Int = 1,
    val defaultTheme: String = "DARK",
    val enabledLanguagesCsv: String = "ENGLISH,TAMIL,TANGLISH,MALAYALAM,HINDI",
    val voiceMaleEnabled: Boolean = true,
    val voiceFemaleEnabled: Boolean = true,
    val wakeWordFeatureEnabled: Boolean = true,
    val deviceActionsEnabled: Boolean = true,
    val aiModelLabel: String = "Firebase AI Logic (Disconnected)",
    val voiceProviderLabel: String = "Android Neural / Local TTS",
    val latestVersionName: String = "1.0.0",
    val releaseNotes: String = "Initial Liquid Glass release with voice engine, device actions, and Creator RBAC.",
    val maintenanceMode: Boolean = false,
    val backendEndpointNote: String = "Local Room Encrypted Store (Cloud sync pending Firebase)",
    val updatedBy: String = "System",
    val updatedAt: Long = System.currentTimeMillis(),
)
