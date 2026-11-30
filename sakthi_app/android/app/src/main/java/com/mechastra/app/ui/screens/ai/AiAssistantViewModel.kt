package com.mechastra.app.ui.screens.ai

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mechastra.app.data.model.*
import com.mechastra.app.data.repository.AiRepository
import com.mechastra.app.data.repository.MachineRepository
import com.mechastra.app.util.AssetResources
import com.mechastra.app.util.SpeechManager
import com.mechastra.app.util.TtsManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AiAssistantUiState(
    val machineId: String = "",
    val machineName: String = "Loading Machine...",
    val sessionId: String? = null,
    val sessions: List<ChatSessionDto> = emptyList(),
    val messages: List<ChatMessage> = emptyList(),
    val isSending: Boolean = false,
    val selectedLanguage: String = "en",
    val supportedLanguages: List<SupportedLanguage> = emptyList(),
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val error: String? = null,
    val pendingBitmap: Bitmap? = null,
    val pendingImageBase64: String? = null,
    val pendingImageLabel: String? = null
)

class AiAssistantViewModel @JvmOverloads constructor(
    application: Application,
    private val aiRepository: AiRepository = AiRepository(),
    private val machineRepository: MachineRepository = MachineRepository()
) : AndroidViewModel(application) {

    val speechManager = SpeechManager(application)
    val ttsManager = TtsManager(application)

    private val _uiState = MutableStateFlow(AiAssistantUiState())
    val uiState: StateFlow<AiAssistantUiState> = _uiState.asStateFlow()

    private var currentMachineId: String = ""

    init {
        loadSupportedLanguages()

        viewModelScope.launch {
            speechManager.spokenText.collect { text ->
                if (text.isNotBlank()) {
                    speechManager.consumeSpokenText()
                    sendMessage(text)
                }
            }
        }
        viewModelScope.launch {
            speechManager.isListening.collect { listening ->
                _uiState.value = _uiState.value.copy(isListening = listening)
            }
        }
        viewModelScope.launch {
            ttsManager.isSpeaking.collect { speaking ->
                _uiState.value = _uiState.value.copy(isSpeaking = speaking)
            }
        }
        viewModelScope.launch {
            speechManager.speechError.collect { error ->
                if (error != null) {
                    _uiState.value = _uiState.value.copy(error = error)
                }
            }
        }
    }

    fun initForMachine(machineId: String) {
        if (currentMachineId == machineId && _uiState.value.messages.isNotEmpty()) return
        currentMachineId = machineId
        _uiState.value = _uiState.value.copy(machineId = machineId, machineName = machineId)

        viewModelScope.launch {
            val machineRes = machineRepository.getMachineById(machineId)
            val machineName = machineRes.getOrNull()?.let { "${it.name} (${it.id})" } ?: machineId
            _uiState.value = _uiState.value.copy(machineName = machineName)

            refreshChatHistory()
            startNewConversation(welcomeBannerFor = machineName)
        }
    }

    private fun startNewConversation(welcomeBannerFor: String = _uiState.value.machineName) {
        val welcomeText = "Connected to MECHASTRA AI for $welcomeBannerFor.\n" +
            "Ask any fault, specification, maintenance or safety question by text, voice, or by attaching a fault photo."
        _uiState.value = _uiState.value.copy(
            sessionId = null,
            messages = listOf(ChatMessage(text = welcomeText, isUser = false)),
            error = null
        )
    }

    fun newConversation() {
        ttsManager.stop()
        clearAttachment()
        startNewConversation()
    }

    fun clearCurrentConversation() {
        val sid = _uiState.value.sessionId
        if (sid != null) {
            viewModelScope.launch {
                aiRepository.clearChatSession(sid)
                refreshChatHistory()
            }
        }
        newConversation()
    }

    fun refreshChatHistory() {
        if (currentMachineId.isBlank()) return
        viewModelScope.launch {
            val res = aiRepository.getChatSessions(currentMachineId)
            if (res.isSuccess) {
                _uiState.value = _uiState.value.copy(sessions = res.getOrThrow())
            }
        }
    }

    fun loadSession(session: ChatSessionDto) {
        viewModelScope.launch {
            val res = aiRepository.getSessionMessages(session.id)
            if (res.isSuccess) {
                val loaded = res.getOrThrow().map { dto ->
                    ChatMessage(
                        id = dto.id,
                        text = dto.text,
                        isUser = dto.role == "user",
                        responseData = dto.structuredJson
                    )
                }
                _uiState.value = _uiState.value.copy(
                    sessionId = session.id,
                    selectedLanguage = session.language,
                    messages = loaded.ifEmpty { listOf(ChatMessage(text = "Empty session loaded.", isUser = false)) },
                    error = null
                )
            } else {
                _uiState.value = _uiState.value.copy(error = res.exceptionOrNull()?.message)
            }
        }
    }

    private fun loadSupportedLanguages() {
        viewModelScope.launch {
            val result = aiRepository.getSupportedLanguages()
            if (result.isSuccess) {
                _uiState.value = _uiState.value.copy(supportedLanguages = result.getOrThrow())
            }
        }
    }

    fun selectLanguage(langCode: String) {
        _uiState.value = _uiState.value.copy(selectedLanguage = langCode)
    }

    fun attachCameraBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            val b64 = withContext(Dispatchers.IO) { AssetResources.encodeBitmapToBase64(bitmap) }
            _uiState.value = _uiState.value.copy(
                pendingBitmap = bitmap,
                pendingImageBase64 = b64,
                pendingImageLabel = "Camera Fault Photo"
            )
        }
    }

    fun attachGalleryUri(uri: Uri) {
        viewModelScope.launch {
            val (bmp, b64) = withContext(Dispatchers.IO) {
                AssetResources.decodeAndEncodeUriToBase64(getApplication(), uri)
            }
            if (bmp != null && b64 != null) {
                _uiState.value = _uiState.value.copy(
                    pendingBitmap = bmp,
                    pendingImageBase64 = b64,
                    pendingImageLabel = "Attached Fault Photo"
                )
            } else {
                _uiState.value = _uiState.value.copy(error = "Could not load selected image.")
            }
        }
    }

    fun clearAttachment() {
        _uiState.value = _uiState.value.copy(
            pendingBitmap = null,
            pendingImageBase64 = null,
            pendingImageLabel = null
        )
    }

    fun toggleVoiceInput() {
        if (_uiState.value.isListening) speechManager.stopListening()
        else {
            ttsManager.stop()
            speechManager.startListening(_uiState.value.selectedLanguage)
        }
    }

    fun speakText(text: String) {
        ttsManager.speak(text, _uiState.value.selectedLanguage)
    }

    fun stopSpeaking() {
        ttsManager.stop()
    }

    fun sendMessage(query: String) {
        val trimmedQuery = query.trim()
        val hasImage = _uiState.value.pendingImageBase64 != null
        if ((trimmedQuery.isBlank() && !hasImage) || _uiState.value.isSending) return

        val effectiveQuery = if (trimmedQuery.isBlank() && hasImage) {
            "Inspect this machine fault image using verified maintenance documentation."
        } else {
            trimmedQuery
        }

        val attachedBmp = _uiState.value.pendingBitmap
        val attachedB64 = _uiState.value.pendingImageBase64
        val attachedLbl = _uiState.value.pendingImageLabel

        val userMessage = ChatMessage(
            text = effectiveQuery,
            isUser = true,
            attachedBitmap = attachedBmp,
            attachedImageLabel = attachedLbl
        )

        val historyPayload = _uiState.value.messages.takeLast(6).map { m ->
            mapOf("role" to (if (m.isUser) "user" else "assistant"), "content" to m.text)
        }

        _uiState.value = _uiState.value.copy(
            messages = _uiState.value.messages + userMessage,
            isSending = true,
            error = null,
            pendingBitmap = null,
            pendingImageBase64 = null,
            pendingImageLabel = null
        )

        viewModelScope.launch {
            val req = AiAskRequest(
                machineId = currentMachineId,
                question = effectiveQuery,
                language = _uiState.value.selectedLanguage,
                sessionId = _uiState.value.sessionId,
                conversationHistory = historyPayload,
                imageBase64 = attachedB64
            )
            val result = aiRepository.askAssistant(req)
            if (result.isSuccess) {
                val resp = result.getOrThrow()
                val assistantMsg = ChatMessage(
                    text = resp.answer,
                    isUser = false,
                    responseData = resp
                )
                _uiState.value = _uiState.value.copy(
                    sessionId = resp.sessionId ?: _uiState.value.sessionId,
                    messages = _uiState.value.messages + assistantMsg,
                    isSending = false
                )
                refreshChatHistory()
            } else {
                val err = result.exceptionOrNull()?.message ?: "AI backend request failed."
                _uiState.value = _uiState.value.copy(
                    messages = _uiState.value.messages + ChatMessage(
                        text = "Request failed: $err",
                        isUser = false,
                        failedQuery = effectiveQuery
                    ),
                    isSending = false,
                    error = err
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
        speechManager.clearError()
    }

    override fun onCleared() {
        super.onCleared()
        speechManager.stopListening()
        ttsManager.shutdown()
    }
}
