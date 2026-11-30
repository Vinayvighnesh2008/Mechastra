package com.mechastra.app.ui.screens.ai

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mechastra.app.data.model.AiAskResponse
import com.mechastra.app.data.model.ChatMessage
import com.mechastra.app.data.model.ChatSessionDto
import com.mechastra.app.theme.*
import com.mechastra.app.ui.components.MechastraTopBar
import com.mechastra.app.ui.components.SafetyBanner
import com.mechastra.app.ui.components.VoiceMicButton
import com.mechastra.app.util.Constants
import com.mechastra.app.util.TokenManager

@Composable
fun AiAssistantScreen(
    machineId: String,
    onNavigateBack: () -> Unit,
    onNavigateToManuals: (String) -> Unit,
    viewModel: AiAssistantViewModel = viewModel()
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val uiState by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()

    var textInput by remember { mutableStateOf("") }
    var showLanguageDropdown by remember { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    LaunchedEffect(machineId) {
        viewModel.initForMachine(machineId)
    }

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) viewModel.toggleVoiceInput()
    }

    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) viewModel.attachCameraBitmap(bitmap)
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) viewModel.attachGalleryUri(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) cameraCaptureLauncher.launch(null)
    }

    Scaffold(
        topBar = {
            MechastraTopBar(
                title = "Ask AI Assistant",
                subtitle = uiState.machineName,
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    // New Conversation
                    IconButton(onClick = { viewModel.newConversation() }) {
                        Icon(Icons.Default.AddComment, contentDescription = "New Chat", tint = Color.White)
                    }
                    // Chat History
                    IconButton(onClick = {
                        viewModel.refreshChatHistory()
                        showHistoryDialog = true
                    }) {
                        Icon(Icons.Default.History, contentDescription = "Chat History", tint = Color.White)
                    }
                    // Clear Conversation
                    IconButton(onClick = { viewModel.clearCurrentConversation() }) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear Chat", tint = Color.White)
                    }

                    // Language Switcher
                    Box {
                        TextButton(
                            onClick = { showLanguageDropdown = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Icon(Icons.Default.Translate, null, tint = SafetyOrange, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(3.dp))
                            val langName = uiState.supportedLanguages.firstOrNull { it.code == uiState.selectedLanguage }?.code?.uppercase() ?: "EN"
                            Text(langName, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        DropdownMenu(expanded = showLanguageDropdown, onDismissRequest = { showLanguageDropdown = false }) {
                            uiState.supportedLanguages.forEach { lang ->
                                DropdownMenuItem(
                                    text = { Text("${lang.nativeName} (${lang.name})") },
                                    onClick = {
                                        viewModel.selectLanguage(lang.code)
                                        showLanguageDropdown = false
                                    },
                                    leadingIcon = {
                                        if (lang.code == uiState.selectedLanguage) Icon(Icons.Default.Check, null, tint = SafetyOrange)
                                    }
                                )
                            }
                        }
                    }

                    if (uiState.isSpeaking) {
                        IconButton(onClick = { viewModel.stopSpeaking() }) {
                            Icon(Icons.AutoMirrored.Filled.VolumeOff, "Stop TTS", tint = StatusRed)
                        }
                    }
                }
            )
        },
        containerColor = IndustrialBg
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
        ) {
            val isOffline = TokenManager.isEffectivelyOffline()
            Surface(
                color = if (isOffline) Color(0xFFFFF8E1) else Color(0xFFE8F5E9),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isOffline) Icons.Default.OfflineBolt else Icons.Default.CloudDone,
                        contentDescription = null,
                        tint = if (isOffline) SafetyOrangeDark else StatusGreen,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isOffline) {
                            "OFFLINE LOCAL MODE • SQLite document retrieval (No Cloud LLM)"
                        } else {
                            "ONLINE BACKEND CONNECTED • ${Constants.getDisplayHost()}"
                        },
                        color = if (isOffline) SafetyOrangeDark else Color(0xFF1B5E20),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.messages) { msg ->
                    StructuredChatBubble(
                        message = msg,
                        onSpeak = { viewModel.speakText(formatMessageForSpeechAndCopy(msg)) },
                        onCopy = {
                            clipboard.setText(AnnotatedString(formatMessageForSpeechAndCopy(msg)))
                            Toast.makeText(context, "AI guidance copied to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        onRetry = { failedQuery -> viewModel.sendMessage(failedQuery) },
                        onCitationClick = { _ -> onNavigateToManuals(machineId) }
                    )
                }

                if (uiState.isSending) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = SafetyOrange, strokeWidth = 2.5.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "Searching manuals, specifications, spare parts & diagnosing...",
                                color = IndustrialTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            if (uiState.error != null) {
                Surface(color = Color(0xFFFFEBEE), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(uiState.error!!, color = StatusRed, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.clearError() }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, null, tint = StatusRed, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (uiState.isListening) {
                Surface(color = SafetyOrange.copy(alpha = 0.16f), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.GraphicEq, null, tint = SafetyOrange, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Listening... Speak your maintenance question now", color = SafetyOrangeDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            // Helpful Prompt Suggestions
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val prompts = listOf(
                    "Why is my machine motor overheating?",
                    "What are the safety precautions & specs?",
                    "Which spare parts are needed for maintenance?"
                )
                items(prompts) { p ->
                    SuggestionChip(
                        onClick = { viewModel.sendMessage(p) },
                        label = { Text(p, fontSize = 11.sp, color = IndustrialNavy) },
                        colors = SuggestionChipDefaults.suggestionChipColors(containerColor = Color.White)
                    )
                }
            }

            // Attached Fault Photo Preview
            if (uiState.pendingBitmap != null) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SafetyOrange.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            bitmap = uiState.pendingBitmap!!.asImageBitmap(),
                            contentDescription = "Fault Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(6.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("FAULT PHOTO ATTACHED", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = SafetyOrangeDark)
                            Text(uiState.pendingImageLabel ?: "Image", fontSize = 12.sp, color = IndustrialTextPrimary)
                        }
                        IconButton(onClick = { viewModel.clearAttachment() }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, null, tint = StatusRed)
                        }
                    }
                }
            }

            // Bottom Input Bar
            Surface(color = Color.White, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Image Attachment Menu (Camera or Gallery)
                    Box {
                        IconButton(onClick = { showAttachMenu = true }, modifier = Modifier.size(40.dp)) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Attach Fault Photo", tint = IndustrialNavy)
                        }
                        DropdownMenu(expanded = showAttachMenu, onDismissRequest = { showAttachMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Take Fault Photo (Camera)") },
                                leadingIcon = { Icon(Icons.Default.CameraAlt, null, tint = SafetyOrange) },
                                onClick = {
                                    showAttachMenu = false
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                    if (granted) cameraCaptureLauncher.launch(null)
                                    else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Choose Photo from Gallery") },
                                leadingIcon = { Icon(Icons.Default.PhotoLibrary, null, tint = IndustrialNavy) },
                                onClick = {
                                    showAttachMenu = false
                                    galleryPickerLauncher.launch("image/*")
                                }
                            )
                        }
                    }

                    // Mic Voice Input
                    VoiceMicButton(
                        isListening = uiState.isListening,
                        onClick = {
                            val hasAudio = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                            if (hasAudio) viewModel.toggleVoiceInput()
                            else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    )

                    Spacer(Modifier.width(6.dp))

                    val canSend = (textInput.isNotBlank() || uiState.pendingBitmap != null) && !uiState.isSending
                    val triggerSend: () -> Unit = {
                        if (canSend) {
                            val q = textInput
                            textInput = ""
                            viewModel.sendMessage(q)
                        }
                    }

                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Ask troubleshooting question...", fontSize = 13.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { triggerSend() }),
                        shape = RoundedCornerShape(20.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SafetyOrange,
                            unfocusedBorderColor = IndustrialBorder,
                            focusedTextColor = IndustrialTextPrimary,
                            unfocusedTextColor = IndustrialTextPrimary
                        )
                    )

                    Spacer(Modifier.width(6.dp))

                    IconButton(
                        onClick = triggerSend,
                        enabled = canSend,
                        modifier = Modifier
                            .size(44.dp)
                            .background(if (canSend) SafetyOrange else Color(0xFFE2E8F0), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send",
                            tint = if (canSend) Color.White else Color.Gray
                        )
                    }
                }
            }
        }
    }

    if (showHistoryDialog) {
        ChatHistoryDialog(
            sessions = uiState.sessions,
            onDismiss = { showHistoryDialog = false },
            onSelectSession = { s ->
                showHistoryDialog = false
                viewModel.loadSession(s)
            }
        )
    }
}

@Composable
private fun StructuredChatBubble(
    message: ChatMessage,
    onSpeak: () -> Unit,
    onCopy: () -> Unit,
    onRetry: (String) -> Unit,
    onCitationClick: (String) -> Unit
) {
    val isUser = message.isUser
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier.size(34.dp).clip(CircleShape).background(IndustrialNavy),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.SmartToy, "AI", tint = SafetyOrange, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
        }

        Column(
            modifier = Modifier
                .widthIn(max = 330.dp)
                .background(
                    color = if (isUser) IndustrialNavy else Color.White,
                    shape = RoundedCornerShape(
                        topStart = 14.dp, topEnd = 14.dp,
                        bottomStart = if (isUser) 14.dp else 2.dp,
                        bottomEnd = if (isUser) 2.dp else 14.dp
                    )
                )
                .border(
                    1.dp,
                    if (isUser) IndustrialNavy else IndustrialBorder,
                    RoundedCornerShape(
                        topStart = 14.dp, topEnd = 14.dp,
                        bottomStart = if (isUser) 14.dp else 2.dp,
                        bottomEnd = if (isUser) 2.dp else 14.dp
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (message.attachedBitmap != null) {
                Image(
                    bitmap = message.attachedBitmap.asImageBitmap(),
                    contentDescription = "Attached Fault Image",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(8.dp))
                )
            }

            Text(
                text = message.text,
                color = if (isUser) Color.White else IndustrialTextPrimary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            val resp = message.responseData
            if (resp != null) {
                val (badgeLabel, badgeBg, badgeFg) = when {
                    resp.llmProviderUsed.startsWith("openai") || resp.llmProviderUsed.startsWith("gemini") ->
                        Triple("ONLINE LLM: ${resp.llmProviderUsed.uppercase()}", Color(0xFFE8F5E9), Color(0xFF1B5E20))
                    resp.llmProviderUsed == "db_rag_synthesizer" ->
                        Triple("ONLINE BACKEND RAG (Local Server Synthesis)", Color(0xFFE3F2FD), IndustrialNavy)
                    resp.llmProviderUsed.contains("offline") || resp.llmProviderUsed.contains("sqlite") ->
                        Triple("OFFLINE LOCAL RETRIEVAL (SQLite Knowledge Base — No LLM)", Color(0xFFFFF8E1), SafetyOrangeDark)
                    else ->
                        Triple("VERIFICATION GUARD (${resp.llmProviderUsed})", Color(0xFFFFEBEE), StatusRed)
                }
                Surface(color = badgeBg, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = badgeLabel,
                        color = badgeFg,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (resp.problemUnderstanding.isNotBlank() && resp.problemUnderstanding != resp.answer) {
                    SectionBlock("PROBLEM UNDERSTANDING", listOf(resp.problemUnderstanding), IndustrialNavy)
                }
                if (resp.possibleCauses.isNotEmpty()) {
                    SectionBlock("POSSIBLE CAUSES", resp.possibleCauses.map { "• $it" }, SafetyOrangeDark)
                }
                if (resp.initialInspection.isNotEmpty()) {
                    val inspectionHeader = if (resp.isGrounded) "INITIAL SAFE INSPECTION" else "CLARIFYING QUESTIONS & NEXT CHECKS"
                    SectionBlock(inspectionHeader, resp.initialInspection.map { "• $it" }, StatusBlue)
                }
                if (resp.stepByStepGuidance.isNotEmpty()) {
                    SectionBlock(
                        "TROUBLESHOOTING PROCEDURE",
                        resp.stepByStepGuidance.mapIndexed { i, s -> "${i + 1}. $s" },
                        IndustrialNavy
                    )
                }
                if (resp.suggestedParts.isNotEmpty()) {
                    SectionBlock("REQUIRED SPARE PARTS", resp.suggestedParts.map { "• $it" }, Color(0xFF00695C))
                }
                if (resp.safetyWarnings.isNotEmpty()) {
                    SafetyBanner(title = "SAFETY PRECAUTIONS (LOTO & PPE)", warnings = resp.safetyWarnings)
                }
                if (resp.citations.isNotEmpty()) {
                    Text("REFERENCE DOCUMENTS:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = IndustrialTextSecondary)
                    resp.citations.forEach { cit ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFF1F5F9),
                            modifier = Modifier.fillMaxWidth().clickable { onCitationClick(cit.documentId) }
                        ) {
                            Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = SafetyOrange, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "${cit.documentTitle} (Page ${cit.pageNumber}${cit.sectionHeader?.let { " • $it" } ?: ""})",
                                    color = IndustrialNavy,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            if (message.failedQuery != null) {
                OutlinedButton(
                    onClick = { onRetry(message.failedQuery) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRed)
                ) {
                    Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Retry Query", fontSize = 12.sp)
                }
            }

            if (!isUser) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = onCopy, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy response", tint = IndustrialTextSecondary, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    IconButton(onClick = onSpeak, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Read aloud", tint = SafetyOrange, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionBlock(title: String, lines: List<String>, titleColor: Color) {
    Surface(
        color = Color(0xFFF8FAFC),
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, IndustrialBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = titleColor, letterSpacing = 0.6.sp)
            lines.forEach { l ->
                Text(l, fontSize = 12.sp, color = IndustrialTextPrimary, lineHeight = 17.sp)
            }
        }
    }
}

@Composable
private fun ChatHistoryDialog(
    sessions: List<ChatSessionDto>,
    onDismiss: () -> Unit,
    onSelectSession: (ChatSessionDto) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Saved Chat History", fontWeight = FontWeight.Bold, color = IndustrialNavy) },
        text = {
            if (sessions.isEmpty()) {
                Text("No saved conversations yet for this machine.", color = IndustrialTextSecondary)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 320.dp)) {
                    items(sessions) { s ->
                        Surface(
                            onClick = { onSelectSession(s) },
                            shape = RoundedCornerShape(8.dp),
                            color = IndustrialBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(s.title, fontWeight = FontWeight.Bold, color = IndustrialTextPrimary, fontSize = 13.sp, maxLines = 1)
                                Text("${s.language.uppercase()} • ${s.updatedAt.take(16)}", color = IndustrialTextSecondary, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

private fun formatMessageForSpeechAndCopy(msg: ChatMessage): String {
    val r: AiAskResponse = msg.responseData ?: return msg.text
    return buildString {
        appendLine(r.answer)
        if (r.problemUnderstanding.isNotBlank()) appendLine("\nProblem Understanding: ${r.problemUnderstanding}")
        if (r.possibleCauses.isNotEmpty()) appendLine("\nPossible Causes:\n" + r.possibleCauses.joinToString("\n") { "- $it" })
        if (r.stepByStepGuidance.isNotEmpty()) appendLine("\nTroubleshooting Steps:\n" + r.stepByStepGuidance.mapIndexed { i, s -> "${i + 1}. $s" }.joinToString("\n"))
        if (r.suggestedParts.isNotEmpty()) appendLine("\nSpare Parts: ${r.suggestedParts.joinToString(", ")}")
        if (r.safetyWarnings.isNotEmpty()) appendLine("\nSafety Precautions:\n" + r.safetyWarnings.joinToString("\n") { "! $it" })
    }
}
