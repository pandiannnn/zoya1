package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        ChatSessionEntity::class,
        ChatMessageEntity::class,
        ReminderEntity::class,
        AuditLogEntity::class,
        AppConfigEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class ZoyaDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun chatDao(): ChatDao
    abstract fun reminderDao(): ReminderDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun appConfigDao(): AppConfigDao

    companion object {
        @Volatile
        private var instance: ZoyaDatabase? = null

        fun getInstance(context: Context): ZoyaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ZoyaDatabase::class.java,
                    "zoya_secure_local.db",
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
