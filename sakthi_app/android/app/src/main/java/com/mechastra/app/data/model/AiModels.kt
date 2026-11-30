package com.mechastra.app.data.model

import android.graphics.Bitmap
import com.google.gson.annotations.SerializedName

data class AiAskRequest(
    @SerializedName("machine_id") val machineId: String,
    val question: String,
    val language: String = "en",
    @SerializedName("session_id") val sessionId: String? = null,
    @SerializedName("conversation_history") val conversationHistory: List<Map<String, String>> = emptyList(),
    @SerializedName("image_base64") val imageBase64: String? = null
)

data class AiCitation(
    @SerializedName("document_id") val documentId: String,
    @SerializedName("document_title") val documentTitle: String,
    @SerializedName("page_number") val pageNumber: Int,
    @SerializedName("section_header") val sectionHeader: String?,
    val excerpt: String
)

data class AiAskResponse(
    @SerializedName("machine_id") val machineId: String,
    @SerializedName("machine_name") val machineName: String = "",
    @SerializedName("session_id") val sessionId: String? = null,
    val question: String,
    val language: String,
    val answer: String,
    @SerializedName("problem_understanding") val problemUnderstanding: String = "",
    @SerializedName("possible_causes") val possibleCauses: List<String> = emptyList(),
    @SerializedName("initial_inspection") val initialInspection: List<String> = emptyList(),
    @SerializedName("step_by_step_guidance") val stepByStepGuidance: List<String> = emptyList(),
    @SerializedName("safety_warnings") val safetyWarnings: List<String> = emptyList(),
    val citations: List<AiCitation> = emptyList(),
    @SerializedName("is_grounded") val isGrounded: Boolean = true,
    @SerializedName("suggested_parts") val suggestedParts: List<String> = emptyList(),
    @SerializedName("llm_provider_used") val llmProviderUsed: String = ""
)

data class SupportedLanguage(
    val code: String,
    val name: String,
    @SerializedName("native_name") val nativeName: String,
    @SerializedName("tts_voice_available") val ttsVoiceAvailable: Boolean = true
)

data class ChatSessionDto(
    val id: String,
    @SerializedName("machine_id") val machineId: String,
    val title: String,
    val language: String,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("updated_at") val updatedAt: String
)

data class ChatMessageDto(
    val id: String,
    @SerializedName("session_id") val sessionId: String,
    val role: String,
    val text: String,
    @SerializedName("structured_json") val structuredJson: AiAskResponse? = null,
    @SerializedName("has_image") val hasImage: Boolean = false,
    @SerializedName("created_at") val createdAt: String
)

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val responseData: AiAskResponse? = null,
    val attachedBitmap: Bitmap? = null,
    val attachedImageLabel: String? = null,
    val failedQuery: String? = null
)
