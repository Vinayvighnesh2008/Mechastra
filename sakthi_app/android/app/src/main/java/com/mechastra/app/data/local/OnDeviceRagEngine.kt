package com.mechastra.app.data.local

import com.mechastra.app.data.model.AiAskRequest
import com.mechastra.app.data.model.AiAskResponse
import com.mechastra.app.data.model.AiCitation

/**
 * On-Device Vector Cosine-Similarity RAG Engine backed directly by Android SQLite (LocalPlantDb).
 * Retrieves machine specs, current approved manual chunks, spare parts, troubleshooting guides,
 * and maintenance logs purely from SQLite without hardcoded answers or embedded API keys.
 */
object OnDeviceRagEngine {

    private val UNRELATED_BLOCKLIST = setOf(
        "weather", "cricket", "football", "soccer", "movie", "song", "music", "recipe",
        "cookie", "cookies", "pizza", "bake", "cooking", "joke", "president", "stock",
        "crypto", "homework", "poem", "horoscope"
    )

    fun answerQuestion(db: LocalPlantDb, request: AiAskRequest): AiAskResponse {
        val machine = db.getMachineById(request.machineId)
            ?: return AiAskResponse(
                machineId = request.machineId,
                machineName = "Unknown Machine",
                question = request.question,
                language = request.language,
                answer = "Machine '${request.machineId}' not found. Please scan a registered QR code.",
                isGrounded = false,
                llmProviderUsed = "local_sqlite_validation"
            )

        val sid = db.ensureChatSession(request.sessionId, machine.id, request.question, request.language)
        db.saveChatMessage(sid, "user", request.question, hasImage = !request.imageBase64.isNullOrBlank())

        val qLower = request.question.lowercase()
        val qTerms = Regex("[a-z0-9_-]{3,}").findAll(qLower).map { it.value }.toSet()

        if (qTerms.any { it in UNRELATED_BLOCKLIST } && request.imageBase64.isNullOrBlank()) {
            return buildUngrounded(db, sid, machine.id, machine.name, request)
        }

        // 1. Vector + Lexical Retrieval over SQLite document_chunks for THIS machine ONLY
        val chunks = db.getCurrentChunks(machine.id)
        val qVec = db.computeEmbedding(request.question)
        val scored = mutableListOf<Pair<Float, LocalPlantDb.StoredChunk>>()

        for (chk in chunks) {
            val vecSim = db.cosineSimilarity(qVec, chk.embedding)
            val cLower = chk.content.lowercase()
            val cTerms = Regex("[a-z0-9_-]{3,}").findAll(cLower).map { it.value }.toSet()
            val overlap = qTerms.intersect(cTerms).size.toFloat() / maxOf(qTerms.size, 1).toFloat()

            if (vecSim < 0.08f && overlap < 0.10f) continue
            val totalScore = (0.50f * vecSim) + (0.50f * overlap)
            if (totalScore >= 0.12f) {
                scored.add(totalScore to chk)
            }
        }
        scored.sortByDescending { it.first }
        var topChunks = scored.take(4).map { it.second }

        // 2. Match Troubleshooting Guides, Spares, History
        val guides = db.getTroubleshootingGuides(machine.id)
        val matchedGuides = guides.filter { g ->
            val gText = "${g.faultCode} ${g.title} ${g.symptom} ${g.rootCauses.joinToString(" ")}".lowercase()
            qTerms.any { gText.contains(it) }
        }
        val spares = db.getSpareParts(machine.id)
        val history = db.getMaintenanceRecords(machine.id)

        val isMachineMetaQuery = listOf(
            "spec", "detail", "limit", "component", "spare", "part", "history",
            "maint", "manual", "drawing", "wiring", "help", "inspect", "fault",
            "machine", "status", "safety", "hello", "hi", "rpm", "volt", "power"
        ).any { qLower.contains(it) }

        if (topChunks.isEmpty() && (matchedGuides.isNotEmpty() || isMachineMetaQuery || !request.imageBase64.isNullOrBlank())) {
            topChunks = chunks.take(2)
        }

        if (topChunks.isEmpty() && matchedGuides.isEmpty()) {
            return buildUngrounded(db, sid, machine.id, machine.name, request)
        }

        // 3. Dynamically construct 7 structured sections exclusively from SQLite records
        val citations = topChunks.distinctBy { it.docId to it.pageNo }.map { chk ->
            AiCitation(
                documentId = chk.docId,
                documentTitle = chk.docTitle,
                pageNumber = chk.pageNo,
                sectionHeader = chk.section,
                excerpt = chk.content.take(200)
            )
        }

        val activeGuide = matchedGuides.firstOrNull() ?: guides.firstOrNull()
        val topChunk = topChunks.firstOrNull()

        val imageNote = if (!request.imageBase64.isNullOrBlank()) {
            " Fault photo attached locally; connect to the live backend with an OpenAI/Gemini API key for pixel-level AI vision analysis."
        } else ""

        val understanding = "Offline local SQLite document retrieval (no cloud/on-device LLM) for ${machine.name} (${machine.id}, ${machine.modelNumber}) " +
            "matched ${topChunk?.docTitle ?: "local plant records"} (Page ${topChunk?.pageNo ?: 1}).$imageNote"

        val causes = when {
            activeGuide != null && activeGuide.rootCauses.isNotEmpty() -> activeGuide.rootCauses
            topChunks.isNotEmpty() -> topChunks.take(2).map { it.content.take(150) }
            else -> listOf("Review machine operating limits and manual inspection logs.")
        }

        val initialChecks = buildList {
            add("Verify active machine ID (${machine.id}) operating limits: " +
                machine.operatingLimits.entries.joinToString(", ") { "${it.key}: ${it.value}" })
            if (history.isNotEmpty()) {
                val h = history.first()
                add("Last service (${h.datePerformed}): ${h.faultTitle} — ${h.actionTaken}")
            }
        }

        val procedure = when {
            activeGuide != null && activeGuide.inspectionSteps.isNotEmpty() -> activeGuide.inspectionSteps
            else -> topChunks.map { "Review [${it.section}, Page ${it.pageNo}]: ${it.content.take(180)}" }
        }

        val requiredParts = (activeGuide?.requiredSpares ?: emptyList()).ifEmpty {
            spares.map { "${it.name} (${it.partNumber}) • Stock: ${it.inStockQty}" }
        }

        val safety = (activeGuide?.safetyPrecautions ?: emptyList()).ifEmpty {
            listOf(
                "Apply Lockout/Tagout (LOTO) and electrically/hydraulically isolate ${machine.id} before maintenance.",
                "Wear safety eyewear, insulated gloves, and safety footwear; escalate internal high-voltage repairs to qualified personnel."
            )
        }

        val summaryAnswer = if (qLower.contains("spec") || qLower.contains("limit")) {
            "Specifications for ${machine.name} (${machine.modelNumber}): " +
                machine.specifications.entries.joinToString("; ") { "${it.key}: ${it.value}" }
        } else {
            topChunk?.content?.take(260) ?: activeGuide?.symptom ?: "Refer to retrieved troubleshooting guidance below."
        }

        val isTamil = request.language.lowercase() == "ta"
        val localizedAnswer = if (isTamil) localizeTamil(summaryAnswer) else summaryAnswer
        val localizedUnderstanding = if (isTamil) localizeTamil(understanding) else understanding
        val localizedSafety = if (isTamil) safety.map { localizeTamil(it) } else safety

        val resp = AiAskResponse(
            machineId = machine.id,
            machineName = machine.name,
            sessionId = sid,
            question = request.question,
            language = request.language,
            answer = localizedAnswer,
            problemUnderstanding = localizedUnderstanding,
            possibleCauses = if (isTamil) causes.map { localizeTamil(it) } else causes,
            initialInspection = if (isTamil) initialChecks.map { localizeTamil(it) } else initialChecks,
            stepByStepGuidance = if (isTamil) procedure.map { localizeTamil(it) } else procedure,
            safetyWarnings = localizedSafety,
            citations = citations,
            suggestedParts = requiredParts,
            isGrounded = true,
            llmProviderUsed = "offline_sqlite_local_retrieval"
        )

        db.saveChatMessage(sid, "assistant", resp.answer, resp)
        return resp
    }

    private fun buildUngrounded(
        db: LocalPlantDb,
        sid: String,
        machineId: String,
        machineName: String,
        req: AiAskRequest
    ): AiAskResponse {
        val msg = if (req.language.lowercase() == "ta") {
            "$machineName ($machineId) இயந்திரத்தின் உள்ளூர் ஆவணங்களில் இந்தக் கேள்விக்கான போதிய தகவல் இல்லை. பாதுகாப்பிற்காக MECHASTRA தவறான பதிலை உருவாக்காது."
        } else {
            "Insufficient offline local documentation found for $machineName ($machineId) to answer '${req.question}'. MECHASTRA will not invent repair steps."
        }
        val clarifying = if (req.language.lowercase() == "ta") {
            listOf(
                "விளக்கக் கேள்வி 1: $machineId திரையில் என்ன பிழை குறியீடு (Fault Code) தெரிகிறது?",
                "விளக்கக் கேள்வி 2: எந்த பாகத்தில் (மோட்டார், சில்லர், சீல், வயரிங்) பிரச்சனை உள்ளது?"
            )
        } else {
            listOf(
                "Clarifying Question 1: Which exact fault code or alarm is shown on $machineId?",
                "Clarifying Question 2: Which sub-component or symptom (overheating, vibration, pressure drop, leak) are you inspecting?",
                "Clarifying Question 3: Connect to the live backend server for updated OEM manuals & cloud LLM analysis."
            )
        }
        val safetyMsg = listOf(
            if (req.language.lowercase() == "ta") "பாதுகாப்பு: ஆய்வு செய்வதற்கு முன் லாக்-அவுட் / டேக்-அவுட் (LOTO) முறையைப் பின்பற்றவும்."
            else "Always apply Lockout/Tagout (LOTO) and contact qualified technicians before inspecting equipment."
        )
        val resp = AiAskResponse(
            machineId = machineId,
            machineName = machineName,
            sessionId = sid,
            question = req.question,
            language = req.language,
            answer = msg,
            problemUnderstanding = msg,
            initialInspection = clarifying,
            safetyWarnings = safetyMsg,
            citations = emptyList(),
            isGrounded = false,
            llmProviderUsed = "offline_hallucination_guard"
        )
        db.saveChatMessage(sid, "assistant", msg, resp)
        return resp
    }

    private fun localizeTamil(text: String): String {
        var out = text
        val pairs = listOf(
            "On-device SQLite RAG analysis for" to "SQLite RAG தொழில்நுட்ப ஆய்வு:",
            "Lockout/Tagout (LOTO)" to "லாக்-அவுட் / டேக்-அவுட் (LOTO)",
            "Chiller coolant flow" to "சில்லர் குளிரூட்டி ஓட்டம்",
            "Motor overheating" to "மோட்டார் அதிக வெப்பமடைதல்",
            "motor overheating" to "மோட்டார் அதிக வெப்பமடைதல்",
            "Verify" to "சரிபார்க்கவும்:",
            "Apply LOTO" to "LOTO பாதுகாப்பைப் பின்பற்றவும்:",
            "Replace" to "மாற்றவும்:"
        )
        for ((src, dst) in pairs) {
            out = out.replace(src, dst)
        }
        return out
    }
}

