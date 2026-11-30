package com.mechastra.app.data.repository

import com.mechastra.app.MechastraApplication
import com.mechastra.app.data.local.LocalPlantDb
import com.mechastra.app.data.local.OnDeviceRagEngine
import com.mechastra.app.data.model.*
import com.mechastra.app.data.remote.ApiClient
import com.mechastra.app.util.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AiRepository {

    private fun localDb(): LocalPlantDb = LocalPlantDb.getInstance(MechastraApplication.appContext)

    suspend fun askAssistant(request: AiAskRequest): Result<AiAskResponse> = withContext(Dispatchers.IO) {
        if (TokenManager.isOfflineMode) {
            return@withContext Result.success(OnDeviceRagEngine.answerQuestion(localDb(), request))
        }
        try {
            val response = ApiClient.service.askAiAssistant(request)
            if (response.isSuccessful && response.body() != null) {
                TokenManager.markOnlineSuccess()
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception(parseApiError(response.errorBody()?.string(), "AI Assistant error (${response.code()})")))
            }
        } catch (e: IOException) {
            TokenManager.markOfflineFallback()
            Result.success(OnDeviceRagEngine.answerQuestion(localDb(), request))
        } catch (e: Exception) {
            Result.failure(Exception("Failed to connect to MECHASTRA AI backend: ${e.message}"))
        }
    }

    suspend fun getSupportedLanguages(): Result<List<SupportedLanguage>> = withContext(Dispatchers.IO) {
        if (TokenManager.isOfflineMode) {
            return@withContext Result.success(defaultOfflineLanguages())
        }
        try {
            val response = ApiClient.service.getSupportedLanguages()
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.success(defaultOfflineLanguages())
            }
        } catch (_: Exception) {
            Result.success(defaultOfflineLanguages())
        }
    }

    private fun defaultOfflineLanguages(): List<SupportedLanguage> = listOf(
        SupportedLanguage("en", "English", "English", true),
        SupportedLanguage("ta", "Tamil", "தமிழ்", true),
        SupportedLanguage("hi", "Hindi", "हिन्दी", true),
        SupportedLanguage("de", "German", "Deutsch", true),
        SupportedLanguage("es", "Spanish", "Español", true)
    )

    suspend fun getChatSessions(machineId: String): Result<List<ChatSessionDto>> = withContext(Dispatchers.IO) {
        if (TokenManager.isOfflineMode) {
            return@withContext Result.success(localDb().getChatSessions(machineId))
        }
        try {
            val res = ApiClient.service.getChatSessions(machineId)
            if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
            else Result.failure(Exception("Failed to fetch chat history."))
        } catch (e: IOException) {
            Result.success(localDb().getChatSessions(machineId))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createChatSession(machineId: String, language: String): Result<ChatSessionDto> =
        withContext(Dispatchers.IO) {
            if (TokenManager.isOfflineMode) {
                return@withContext Result.success(createLocalSessionDto(machineId, language))
            }
            try {
                val res = ApiClient.service.createChatSession(machineId, "New Consultation", language)
                if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
                else Result.failure(Exception("Failed to create conversation."))
            } catch (e: IOException) {
                Result.success(createLocalSessionDto(machineId, language))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun createLocalSessionDto(machineId: String, language: String): ChatSessionDto {
        val sid = localDb().ensureChatSession(null, machineId, "New Consultation", language)
        val now = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).format(Date())
        return ChatSessionDto(sid, machineId, "New Consultation", language, now, now)
    }

    suspend fun getSessionMessages(sessionId: String): Result<List<ChatMessageDto>> =
        withContext(Dispatchers.IO) {
            if (TokenManager.isOfflineMode) {
                return@withContext Result.success(localDb().getSessionMessages(sessionId))
            }
            try {
                val res = ApiClient.service.getSessionMessages(sessionId)
                if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
                else Result.failure(Exception("Failed to load conversation messages."))
            } catch (e: IOException) {
                Result.success(localDb().getSessionMessages(sessionId))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun clearChatSession(sessionId: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (TokenManager.isOfflineMode) {
            localDb().clearChatSession(sessionId)
            return@withContext Result.success(Unit)
        }
        try {
            val res = ApiClient.service.clearChatSession(sessionId)
            if (res.isSuccessful) Result.success(Unit)
            else Result.failure(Exception("Failed to clear conversation."))
        } catch (e: IOException) {
            localDb().clearChatSession(sessionId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
