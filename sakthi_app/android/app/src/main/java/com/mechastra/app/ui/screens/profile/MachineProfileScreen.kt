package com.mechastra.app.ui.screens.profile

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mechastra.app.data.model.Machine
import com.mechastra.app.data.model.MaintenanceRecord
import com.mechastra.app.data.model.TechnicalDocument
import com.mechastra.app.data.remote.ApiClient
import com.mechastra.app.theme.*
import com.mechastra.app.ui.components.IndustrialCard
import com.mechastra.app.ui.components.MechastraTopBar
import com.mechastra.app.ui.components.StatusBadge
import com.mechastra.app.util.AssetResources
import com.mechastra.app.util.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

@Composable
fun MachineProfileScreen(
    machineId: String,
    onNavigateBack: () -> Unit,
    onNavigateToManuals: (String) -> Unit,
    onNavigateToAiAssistant: (String) -> Unit,
    onNavigateToTroubleshooting: (String) -> Unit,
    onNavigateToMaintenanceHistory: (String) -> Unit,
    viewModel: MachineProfileViewModel = viewModel()
) {
    LaunchedEffect(machineId) {
        viewModel.loadMachineProfile(machineId)
    }

    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            MechastraTopBar(
                title = "Machine Details",
                subtitle = "Verified Asset ID: $machineId",
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        containerColor = IndustrialBg
    ) { paddingValues ->
        when (val state = uiState) {
            is MachineProfileUiState.Loading -> {
                Box(Modifier.fillMaxSize().padding(paddingValues), Alignment.Center) {
                    CircularProgressIndicator(color = SafetyOrange)
                }
            }
            is MachineProfileUiState.Error -> {
                Box(Modifier.fillMaxSize().padding(paddingValues).padding(24.dp), Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Warning, null, tint = StatusRed, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(14.dp))
                        Text("Profile Unavailable", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = IndustrialTextPrimary)
                        Text(state.message, color = IndustrialTextSecondary, fontSize = 13.sp)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { viewModel.loadMachineProfile(machineId) }, colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)) {
                            Text("Retry", color = Color.White)
                        }
                    }
                }
            }
            is MachineProfileUiState.Success -> {
                SegmentedMachineProfileContent(
                    machine = state.machine,
                    documents = state.documents,
                    maintenanceRecords = state.maintenanceRecords,
                    onNavigateToManuals = { onNavigateToManuals(state.machine.id) },
                    onNavigateToAiAssistant = { onNavigateToAiAssistant(state.machine.id) },
                    onNavigateToTroubleshooting = { onNavigateToTroubleshooting(state.machine.id) },
                    onNavigateToMaintenanceHistory = { onNavigateToMaintenanceHistory(state.machine.id) },
                    modifier = Modifier.padding(paddingValues)
                )
            }
        }
    }
}

@Composable
private fun SegmentedMachineProfileContent(
    machine: Machine,
    documents: List<TechnicalDocument>,
    maintenanceRecords: List<MaintenanceRecord>,
    onNavigateToManuals: () -> Unit,
    onNavigateToAiAssistant: () -> Unit,
    onNavigateToTroubleshooting: () -> Unit,
    onNavigateToMaintenanceHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Specs & Limits", "Components", "Docs & Wiring", "Spare Parts", "History")
    var remoteBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(machine.id, machine.imagePath) {
        remoteBitmap = if (!machine.imagePath.isNullOrBlank() && !TokenManager.isEffectivelyOffline()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val url = URL("${ApiClient.getRootHostUrl()}api/v1/machines/${machine.id}/image")
                    url.openStream().use { BitmapFactory.decodeStream(it) }
                }.getOrNull()
            }
        } else {
            null
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Machine Banner + Photo Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(IndustrialNavy)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (remoteBitmap != null) {
                    Image(
                        bitmap = remoteBitmap!!.asImageBitmap(),
                        contentDescription = machine.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    Image(
                        painter = painterResource(id = AssetResources.getFallbackMachineImageRes(machine.id, machine.category)),
                        contentDescription = machine.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge(status = machine.operatingStatus)
                        Spacer(Modifier.width(8.dp))
                        Text(machine.id, color = SafetyOrangeLight, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Text(machine.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("${machine.manufacturer} • ${machine.modelNumber}", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                    Text("Serial: ${machine.serialNumber ?: "N/A"} • ${machine.locationBay ?: ""}", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                }
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(SafetyOrange.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${machine.healthScore}%", color = SafetyOrangeLight, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            if (machine.isDemoData) {
                Spacer(Modifier.height(6.dp))
                Surface(color = SafetyOrange.copy(alpha = 0.22f), shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = "DEMONSTRATION DATA – NOT MANUFACTURER-APPROVED DOCUMENTATION",
                        color = SafetyOrangeLight,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onNavigateToAiAssistant,
                    colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(Icons.Default.SmartToy, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ask AI", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onNavigateToTroubleshooting,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Build, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Troubleshoot", color = Color.White, fontSize = 12.sp)
                }
            }
        }

        // Segmented Section Tabs
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.White,
            contentColor = IndustrialNavy,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.sp
                        )
                    }
                )
            }
        }

        // Readable Tab Section Body
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    if (!machine.description.isNullOrBlank()) {
                        item {
                            IndustrialCard {
                                Text("Machine Overview", fontWeight = FontWeight.Bold, color = IndustrialNavy)
                                Spacer(Modifier.height(6.dp))
                                Text(machine.description!!, fontSize = 13.sp, color = IndustrialTextPrimary)
                            }
                        }
                    }
                    item {
                        IndustrialCard {
                            Text("Technical Specifications", fontWeight = FontWeight.Bold, color = IndustrialNavy)
                            Spacer(Modifier.height(8.dp))
                            if (machine.specifications.isEmpty()) {
                                Text("No specifications listed.", color = IndustrialTextSecondary, fontSize = 12.sp)
                            } else {
                                machine.specifications.forEach { (k, v) ->
                                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.SpaceBetween) {
                                        Text(k, color = IndustrialTextSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                        Text(v.toString(), fontWeight = FontWeight.SemiBold, color = IndustrialTextPrimary, fontSize = 13.sp)
                                    }
                                    HorizontalDivider(color = IndustrialBorder.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                    item {
                        IndustrialCard {
                            Text("Operating Details & Safety Limits", fontWeight = FontWeight.Bold, color = IndustrialNavy)
                            Spacer(Modifier.height(8.dp))
                            if (machine.operatingLimits.isEmpty()) {
                                Text("No operating thresholds specified.", color = IndustrialTextSecondary, fontSize = 12.sp)
                            } else {
                                machine.operatingLimits.forEach { (k, v) ->
                                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), Arrangement.SpaceBetween) {
                                        Text(k, color = IndustrialTextSecondary, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                        Text(v.toString(), fontWeight = FontWeight.Bold, color = SafetyOrangeDark, fontSize = 13.sp)
                                    }
                                    HorizontalDivider(color = IndustrialBorder.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (machine.components.isEmpty()) {
                        item { Text("No sub-components listed for ${machine.id}.", color = IndustrialTextSecondary) }
                    } else {
                        items(machine.components) { comp ->
                            IndustrialCard {
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(comp.name, fontWeight = FontWeight.Bold, color = IndustrialTextPrimary)
                                        Text("Part #: ${comp.partNumber ?: "N/A"}", fontSize = 12.sp, color = IndustrialTextSecondary)
                                    }
                                    StatusBadge(status = comp.status)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        Button(
                            onClick = onNavigateToManuals,
                            colors = ButtonDefaults.buttonColors(containerColor = IndustrialNavy),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.MenuBook, null, tint = SafetyOrange, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open Full Document & PDF Viewer", color = Color.White)
                        }
                    }
                    items(documents) { doc ->
                        IndustrialCard(onClick = onNavigateToManuals) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Description, null, tint = SafetyOrange, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(doc.title, fontWeight = FontWeight.Bold, color = IndustrialTextPrimary)
                                    Text("${doc.category} • ${doc.version} • ${doc.pageCount} pages", fontSize = 12.sp, color = IndustrialTextSecondary)
                                }
                                Icon(Icons.Default.ChevronRight, null, tint = IndustrialTextSecondary)
                            }
                        }
                    }
                }
                3 -> {
                    if (machine.spareParts.isEmpty()) {
                        item { Text("No spare parts registered for ${machine.id}.", color = IndustrialTextSecondary) }
                    } else {
                        items(machine.spareParts) { sp ->
                            IndustrialCard {
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(sp.name, fontWeight = FontWeight.Bold, color = IndustrialTextPrimary)
                                        Text("Part #: ${sp.partNumber} • ${sp.category}", fontSize = 12.sp, color = IndustrialTextSecondary)
                                    }
                                    Text("${sp.inStockQty} in stock", fontWeight = FontWeight.Bold, color = if (sp.inStockQty > 0) StatusGreen else StatusRed, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
                4 -> {
                    item {
                        OutlinedButton(onClick = onNavigateToMaintenanceHistory, modifier = Modifier.fillMaxWidth()) {
                            Text("Manage Full Maintenance Log & Add Record", color = IndustrialNavy, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (maintenanceRecords.isEmpty()) {
                        item { Text("No previous maintenance history recorded.", color = IndustrialTextSecondary) }
                    } else {
                        items(maintenanceRecords) { rec ->
                            IndustrialCard {
                                Text(rec.faultTitle, fontWeight = FontWeight.Bold, color = IndustrialTextPrimary)
                                Text("${rec.datePerformed} • Tech: ${rec.technicianName}", fontSize = 11.sp, color = SafetyOrangeDark)
                                Spacer(Modifier.height(4.dp))
                                Text(rec.actionTaken, fontSize = 12.sp, color = IndustrialTextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}
