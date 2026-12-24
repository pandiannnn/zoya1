package com.example.di

import android.content.Context
import com.example.data.device.DeviceActionExecutor
import com.example.data.local.ZoyaDatabase
import com.example.data.repository.AiRepository
import com.example.data.repository.PlaceholderAiRepository
import com.example.data.repository.ZoyaRepository
import com.example.data.security.SecurityManager
import com.example.data.voice.VoiceEngine

class AppContainer private constructor(context: Context) {
    private val appContext = context.applicationContext
    val database: ZoyaDatabase = ZoyaDatabase.getInstance(appContext)
    val securityManager: SecurityManager = SecurityManager()
    val zoyaRepository: ZoyaRepository = ZoyaRepository(appContext, database, securityManager)
    val aiRepository: AiRepository = PlaceholderAiRepository()
    val deviceActionExecutor: DeviceActionExecutor = DeviceActionExecutor(appContext)

    fun createVoiceEngine(): VoiceEngine = VoiceEngine(appContext)

    companion object {
        @Volatile
        private var instance: AppContainer? = null

        fun getInstance(context: Context): AppContainer {
            return instance ?: synchronized(this) {
                instance ?: AppContainer(context.applicationContext).also { instance = it }
            }
        }
    }
}
