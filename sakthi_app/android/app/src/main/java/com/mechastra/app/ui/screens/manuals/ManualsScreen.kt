package com.mechastra.app.ui.screens.manuals

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mechastra.app.data.model.DocumentCategory
import com.mechastra.app.data.model.TechnicalDocument
import com.mechastra.app.theme.*
import com.mechastra.app.ui.components.IndustrialCard
import com.mechastra.app.ui.components.MechastraTopBar
import com.mechastra.app.util.AssetResources

@Composable
fun ManualsScreen(
    machineId: String,
    onNavigateBack: () -> Unit,
    viewModel: ManualsViewModel = viewModel()
) {
    LaunchedEffect(machineId) {
        viewModel.loadDocuments(machineId)
    }

    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            MechastraTopBar(
                title = "Manuals & Drawings",
                subtitle = "Machine Asset: $machineId",
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        containerColor = IndustrialBg
    ) { paddingValues ->
        when (val state = uiState) {
            is ManualsUiState.Loading -> {
                Box(Modifier.fillMaxSize().padding(paddingValues), Alignment.Center) {
                    CircularProgressIndicator(color = SafetyOrange)
                }
            }
            is ManualsUiState.Error -> {
                Box(Modifier.fillMaxSize().padding(paddingValues).padding(24.dp), Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Warning, null, tint = StatusRed, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Documents Unavailable", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = IndustrialTextPrimary)
                        Text(state.message, color = IndustrialTextSecondary)
                        Spacer(Modifier.height(14.dp))
                        Button(onClick = { viewModel.loadDocuments(machineId) }, colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)) {
                            Text("Retry", color = Color.White)
                        }
                    }
                }
            }
            is ManualsUiState.Success -> {
                Column(Modifier.fillMaxSize().padding(paddingValues).padding(horizontal = 16.dp, vertical = 12.dp)) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search manuals, schematics, version...") },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = IndustrialNavy) },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                    Icon(Icons.Default.Clear, "Clear")
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SafetyOrange,
                            unfocusedBorderColor = IndustrialBorder,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        singleLine = true
                    )

                    Spacer(Modifier.height(10.dp))

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        items(DocumentCategory.values()) { category ->
                            val isSelected = category == state.selectedCategory
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.selectCategory(category) },
                                label = { Text(category.label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IndustrialNavy,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color.White,
                                    labelColor = IndustrialTextPrimary
                                )
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (state.filteredDocuments.isEmpty()) {
                        Box(Modifier.fillMaxWidth().weight(1f), Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.FolderOpen, null, tint = IndustrialTextSecondary, modifier = Modifier.size(54.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("No documents available in this category", color = IndustrialTextSecondary)
                            }
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                            items(state.filteredDocuments) { doc ->
                                val isDownloaded = state.downloadedDocIds.contains(doc.id)
                                DocumentCard(
                                    document = doc,
                                    isDownloaded = isDownloaded,
                                    onView = { viewModel.openDocument(doc, page = 1) },
                                    onDownload = { viewModel.downloadOnly(doc) }
                                )
                            }
                        }
                    }
                }

                if (state.viewerDoc != null) {
                    RealPdfAndImageViewerDialog(
                        document = state.viewerDoc,
                        bitmap = state.viewerBitmap,
                        currentPage = state.viewerPage,
                        totalPages = state.viewerTotalPages,
                        isLoading = state.isViewerLoading,
                        error = state.viewerError,
                        onPageChange = { newPage -> viewModel.openDocument(state.viewerDoc, newPage) },
                        onDismiss = { viewModel.closeViewer() }
                    )
                }
            }
        }
    }
}

@Composable
private fun DocumentCard(
    document: TechnicalDocument,
    isDownloaded: Boolean,
    onView: () -> Unit,
    onDownload: () -> Unit
) {
    IndustrialCard(elevation = 2.dp, onClick = onView) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val iconRes = AssetResources.getFallbackDocumentImageRes(document.machineId, document.category)
            Image(
                painter = painterResource(id = iconRes),
                contentDescription = document.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp)).border(1.dp, IndustrialBorder, RoundedCornerShape(8.dp))
            )

            Spacer(Modifier.width(12.dp))

            Column(Modifier.weight(1f)) {
                Text(document.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = IndustrialTextPrimary)
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${document.version} • ${document.pageCount} pgs",
                        color = IndustrialTextSecondary,
                        fontSize = 12.sp
                    )
                    document.lastUpdated?.let {
                        Text(" • ${it.take(10)}", color = IndustrialTextSecondary, fontSize = 11.sp)
                    }
                }
                if (isDownloaded) {
                    Text("• Cached for Offline Reading", color = StatusGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            IconButton(onClick = { if (!isDownloaded) onDownload() else onView() }) {
                Icon(
                    imageVector = if (isDownloaded) Icons.Default.CheckCircle else Icons.Default.Download,
                    contentDescription = "Download/Open",
                    tint = if (isDownloaded) StatusGreen else SafetyOrange
                )
            }
        }
    }
}

@Composable
private fun RealPdfAndImageViewerDialog(
    document: TechnicalDocument,
    bitmap: Bitmap?,
    currentPage: Int,
    totalPages: Int,
    isLoading: Boolean,
    error: String?,
    onPageChange: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                MechastraTopBar(
                    title = document.title,
                    subtitle = "${document.version} • Page $currentPage/$totalPages • ${(scale * 100).toInt()}%",
                    showBackButton = true,
                    onBackClick = onDismiss,
                    actions = {
                        IconButton(onClick = { scale = 1f; offset = Offset.Zero }) {
                            Icon(Icons.Default.FitScreen, "Reset Zoom", tint = Color.White)
                        }
                    }
                )
            },
            containerColor = Color(0xFF1E222B)
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(0.8f, 5.0f)
                            offset += pan
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                when {
                    isLoading -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = SafetyOrange)
                        Spacer(Modifier.height(10.dp))
                        Text("Loading verified server file...", color = Color.White, fontSize = 13.sp)
                    }
                    error != null -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Icon(Icons.Default.ErrorOutline, null, tint = StatusRed, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(error, color = Color.White, fontSize = 13.sp)
                    }
                    bitmap != null -> Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = document.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp)
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    )
                }

                // Bottom Page & Zoom Navigation Pill
                Surface(
                    color = IndustrialNavy.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        if (totalPages > 1) {
                            IconButton(
                                onClick = { if (currentPage > 1) { scale = 1f; offset = Offset.Zero; onPageChange(currentPage - 1) } },
                                enabled = currentPage > 1,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = if (currentPage > 1) Color.White else Color.Gray)
                            }
                            Text("Pg $currentPage/$totalPages", color = SafetyOrangeLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            IconButton(
                                onClick = { if (currentPage < totalPages) { scale = 1f; offset = Offset.Zero; onPageChange(currentPage + 1) } },
                                enabled = currentPage < totalPages,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = if (currentPage < totalPages) Color.White else Color.Gray)
                            }
                        }
                        IconButton(onClick = { scale = (scale - 0.5f).coerceAtLeast(0.8f) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.ZoomOut, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { scale = (scale + 0.5f).coerceAtMost(5.0f) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Default.ZoomIn, null, tint = SafetyOrange, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
