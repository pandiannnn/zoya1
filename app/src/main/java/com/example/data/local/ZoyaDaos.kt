package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<UserEntity?>

    @Query("SELECT * FROM users ORDER BY createdAt ASC")
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Query("SELECT COUNT(*) FROM users WHERE role = 'CREATOR'")
    suspend fun countCreators(): Int

    @Query("SELECT COUNT(*) FROM users")
    suspend fun countUsers(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity)

    @Update
    suspend fun update(user: UserEntity)

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE users SET lastLoginAt = :time WHERE id = :id")
    suspend fun updateLastLogin(id: String, time: Long)

    @Query("UPDATE users SET isActive = :active WHERE id = :id")
    suspend fun updateActiveStatus(id: String, active: Boolean)

    @Query("UPDATE users SET role = :role WHERE id = :id")
    suspend fun updateRole(id: String, role: String)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_sessions WHERE userId = :userId ORDER BY updatedAt DESC")
    fun observeSessions(userId: String): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_sessions WHERE userId = :userId ORDER BY updatedAt DESC")
    suspend fun getSessionsOnce(userId: String): List<ChatSessionEntity>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId AND userId = :userId ORDER BY createdAt ASC")
    fun observeMessages(userId: String, sessionId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId AND userId = :userId ORDER BY createdAt ASC")
    suspend fun getMessagesOnce(userId: String, sessionId: String): List<ChatMessageEntity>

    @Query("SELECT * FROM chat_messages WHERE userId = :userId ORDER BY createdAt DESC LIMIT 5")
    fun observeRecentMessages(userId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE userId = :userId ORDER BY createdAt ASC")
    suspend fun getAllUserMessagesOnce(userId: String): List<ChatMessageEntity>

    @Query("SELECT COUNT(*) FROM chat_messages")
    fun observeTotalMessageCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ChatSessionEntity)

    @Query("UPDATE chat_sessions SET updatedAt = :time, title = :title WHERE id = :sessionId AND userId = :userId")
    suspend fun touchSession(userId: String, sessionId: String, title: String, time: Long)

    @Query("UPDATE chat_sessions SET updatedAt = :time WHERE id = :sessionId AND userId = :userId")
    suspend fun touchSessionTimestamp(userId: String, sessionId: String, time: Long)

    @Query("SELECT * FROM chat_sessions WHERE id = :sessionId AND userId = :userId LIMIT 1")
    suspend fun getSessionById(userId: String, sessionId: String): ChatSessionEntity?

    @Query("DELETE FROM chat_sessions WHERE id = :sessionId AND userId = :userId")
    suspend fun deleteSession(userId: String, sessionId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE userId = :userId ORDER BY isCompleted ASC, createdAt DESC")
    fun observeReminders(userId: String): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE userId = :userId ORDER BY createdAt DESC")
    suspend fun getRemindersOnce(userId: String): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: ReminderEntity)

    @Query("UPDATE reminders SET isCompleted = :completed WHERE id = :id AND userId = :userId")
    suspend fun setCompleted(userId: String, id: String, completed: Boolean)

    @Query("DELETE FROM reminders WHERE id = :id AND userId = :userId")
    suspend fun delete(userId: String, id: String)
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY createdAt DESC LIMIT 200")
    fun observeLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs WHERE category = :category ORDER BY createdAt DESC LIMIT 100")
    fun observeByCategory(category: String): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: AuditLogEntity)

    @Query("DELETE FROM audit_logs WHERE category = :category")
    suspend fun clearCategory(category: String)
}

@Dao
interface AppConfigDao {
    @Query("SELECT * FROM app_config WHERE id = 1 LIMIT 1")
    fun observeConfig(): Flow<AppConfigEntity?>

    @Query("SELECT * FROM app_config WHERE id = 1 LIMIT 1")
    suspend fun getConfigOnce(): AppConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: AppConfigEntity)
}
