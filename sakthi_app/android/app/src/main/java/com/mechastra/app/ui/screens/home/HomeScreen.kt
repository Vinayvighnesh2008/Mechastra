package com.mechastra.app.ui.screens.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mechastra.app.data.model.Machine
import com.mechastra.app.data.model.MachineListItem
import com.mechastra.app.theme.*
import com.mechastra.app.ui.components.BackendServerConfigDialog
import com.mechastra.app.ui.components.IndustrialCard
import com.mechastra.app.ui.components.MechastraTopBar
import com.mechastra.app.ui.components.StatusBadge
import com.mechastra.app.util.AssetResources
import com.mechastra.app.util.Constants
import com.mechastra.app.util.TokenManager

@Composable
fun HomeScreen(
    onNavigateToQrScanner: () -> Unit,
    onNavigateToProfile: (String) -> Unit,
    onNavigateToManuals: (String) -> Unit,
    onNavigateToSpareParts: (String) -> Unit,
    onNavigateToAiAssistant: (String) -> Unit,
    onNavigateToTroubleshooting: (String) -> Unit,
    onNavigateToMaintenanceHistory: (String) -> Unit,
    onNavigateToAdmin: () -> Unit,
    onLogout: () -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showServerDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadDashboardData()
    }

    Scaffold(
        topBar = {
            val roleLabel = if (TokenManager.isAdmin()) "ADMIN" else "TECHNICIAN"
            MechastraTopBar(
                title = "MECHASTRA",
                subtitle = "${TokenManager.fullName ?: TokenManager.username ?: "Operator"} • $roleLabel",
                onScanQrClick = onNavigateToQrScanner,
                actions = {
                    if (TokenManager.isAdmin()) {
                        IconButton(onClick = onNavigateToAdmin) {
                            Icon(Icons.Default.AdminPanelSettings, contentDescription = "Admin Console", tint = SafetyOrangeLight)
                        }
                    }
                    IconButton(onClick = { showServerDialog = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Server Settings", tint = Color.White)
                    }
                    IconButton(onClick = {
                        viewModel.logout()
                        onLogout()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout", tint = Color.White)
                    }
                }
            )
        },
        containerColor = IndustrialBg
    ) { paddingValues ->
        when (val state = uiState) {
            is HomeUiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = SafetyOrange)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Connecting to MECHASTRA Server...", color = IndustrialTextSecondary)
                    }
                }
            }
            is HomeUiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(paddingValues).padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (TokenManager.sessionExpired) Icons.Default.LockClock else Icons.Default.CloudOff,
                            contentDescription = null,
                            tint = StatusRed,
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (TokenManager.sessionExpired) "Session Expired" else "Backend Connection Error",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = IndustrialTextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(state.message, color = IndustrialTextSecondary, fontSize = 13.sp)
                        Spacer(modifier = Modifier.height(18.dp))
                        if (TokenManager.sessionExpired) {
                            Button(
                                onClick = {
                                    viewModel.logout()
                                    onLogout()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
                            ) {
                                Text("Sign In Again", color = Color.White)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        } else {
                            Button(onClick = { viewModel.loadDashboardData() }, colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)) {
                                Text("Retry Connection", color = Color.White)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        OutlinedButton(onClick = { showServerDialog = true }) {
                            Text("Configure Server URL", color = IndustrialNavy)
                        }
                    }
                }
            }
            is HomeUiState.Success -> {
                HomeDashboardContent(
                    activeMachine = state.activeMachine,
                    availableMachines = state.availableMachines,
                    recentMachines = state.recentMachines,
                    searchQuery = state.searchQuery,
                    onSearchChange = viewModel::onSearchQueryChanged,
                    onSelectMachine = viewModel::switchActiveMachine,
                    onNavigateToQrScanner = onNavigateToQrScanner,
                    onNavigateToProfile = { onNavigateToProfile(state.activeMachine.id) },
                    onNavigateToManuals = { onNavigateToManuals(state.activeMachine.id) },
                    onNavigateToSpareParts = { onNavigateToSpareParts(state.activeMachine.id) },
                    onNavigateToAiAssistant = { onNavigateToAiAssistant(state.activeMachine.id) },
                    onNavigateToTroubleshooting = { onNavigateToTroubleshooting(state.activeMachine.id) },
                    onNavigateToMaintenanceHistory = { onNavigateToMaintenanceHistory(state.activeMachine.id) },
                    onNavigateToAdmin = onNavigateToAdmin,
                    onSwitchToLiveSignIn = {
                        viewModel.logout()
                        onLogout()
                    },
                    modifier = Modifier.padding(paddingValues)
                )
            }
        }

        if (showServerDialog) {
            BackendServerConfigDialog(
                currentUrl = Constants.BASE_URL,
                onDismiss = { showServerDialog = false },
                onSave = { newUrl ->
                    showServerDialog = false
                    viewModel.updateServerUrl(newUrl)
                }
            )
        }
    }
}

@Composable
private fun HomeDashboardContent(
    activeMachine: Machine,
    availableMachines: List<MachineListItem>,
    recentMachines: List<MachineListItem>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onSelectMachine: (String) -> Unit,
    onNavigateToQrScanner: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToManuals: () -> Unit,
    onNavigateToSpareParts: () -> Unit,
    onNavigateToAiAssistant: () -> Unit,
    onNavigateToTroubleshooting: () -> Unit,
    onNavigateToMaintenanceHistory: () -> Unit,
    onNavigateToAdmin: () -> Unit,
    onSwitchToLiveSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveOffline = TokenManager.isEffectivelyOffline()
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            if (effectiveOffline) {
                Surface(
                    color = Color(0xFFFFF8E1),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, StatusAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.OfflineBolt, null, tint = SafetyOrangeDark, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("OFFLINE MODE • Local SQLite & Cached Manuals", color = SafetyOrangeDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("No backend connection (${Constants.getDisplayHost()}). Offline retrieval only (No Cloud LLM).", color = IndustrialTextSecondary, fontSize = 10.sp)
                            }
                        }
                        TextButton(onClick = onSwitchToLiveSignIn, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                            Text("Sign In", color = IndustrialNavy, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            } else {
                Surface(
                    color = Color(0xFFE8F5E9),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, StatusGreen.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CloudDone, null, tint = StatusGreen, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "ONLINE • Connected to ${Constants.getDisplayHost()}",
                            color = Color(0xFF1B5E20),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Admin Console Shortcut Banner (Visible exclusively for Admins)
        if (TokenManager.isAdmin()) {
            item {
                Surface(
                    onClick = onNavigateToAdmin,
                    color = IndustrialSlate,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AdminPanelSettings, null, tint = SafetyOrangeLight, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Admin Machine & QR Console", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Add machines, upload PDFs & generate/print QR codes", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                            }
                        }
                        Icon(Icons.Default.ChevronRight, null, tint = Color.White)
                    }
                }
            }
        }

        // Hero: Large QR Scanning Button
        item {
            Button(
                onClick = onNavigateToQrScanner,
                modifier = Modifier.fillMaxWidth().height(72.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange, contentColor = Color.White),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(44.dp).background(Color.White.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan QR", tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text("SCAN MACHINE QR", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                        Text("Scan asset QR tag to load verified profile & Ask AI", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.9f))
                    }
                }
            }
        }

        // Machine Search Option
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search machines by ID, name, manufacturer...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = IndustrialNavy) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Default.Clear, null)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SafetyOrange,
                    unfocusedBorderColor = IndustrialBorder,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = IndustrialTextPrimary,
                    unfocusedTextColor = IndustrialTextPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Registered & Recently Accessed Machines Strip
        val orderedAvailable = if (searchQuery.isNotBlank()) {
            availableMachines
        } else {
            val recentIds = recentMachines.map { it.id }
            val recentFirst = recentIds.mapNotNull { rid -> availableMachines.firstOrNull { it.id == rid } }
            val others = availableMachines.filter { it.id !in recentIds }
            (recentFirst + others).distinctBy { it.id }
        }
        if (orderedAvailable.isNotEmpty()) {
            item {
                Column {
                    Text(
                        text = if (searchQuery.isBlank()) "Plant Machines (${orderedAvailable.size})" else "Search Results (${orderedAvailable.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = IndustrialTextSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(orderedAvailable) { mItem ->
                            val selected = mItem.id == activeMachine.id
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectMachine(mItem.id) },
                                label = { Text("${mItem.id} • ${mItem.name}", fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IndustrialNavy,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color.White,
                                    labelColor = IndustrialTextPrimary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Active Machine Summary Card
        item {
            IndustrialCard(
                backgroundColor = IndustrialNavy,
                borderColor = IndustrialSlate,
                elevation = 4.dp,
                onClick = onNavigateToProfile
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = AssetResources.getFallbackMachineImageRes(activeMachine.id, activeMachine.category)),
                        contentDescription = activeMachine.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(76.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.5.dp, SafetyOrange.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(activeMachine.id, color = SafetyOrangeLight, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusBadge(status = activeMachine.operatingStatus)
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(activeMachine.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("${activeMachine.manufacturer} • ${activeMachine.modelNumber}", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, null, tint = SafetyOrange, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(activeMachine.locationBay ?: "Workshop Bay", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier.size(48.dp).clip(CircleShape).background(SafetyOrange.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${activeMachine.healthScore}%", fontWeight = FontWeight.Bold, color = SafetyOrangeLight, fontSize = 13.sp)
                        }
                        Text("Health", color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
                    }
                }
            }
        }

        // Dashboard Module Grid (All 6 Remaining Operations)
        item {
            Text("Maintenance Workspace", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = IndustrialNavy)
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardActionCard("Machine Details", "Profile, specs & limits", Icons.Default.Info, StatusBlue, onNavigateToProfile, Modifier.weight(1f))
                DashboardActionCard("Ask AI Assistant", "RAG diagnosis & vision", Icons.Default.SmartToy, SafetyOrange, onNavigateToAiAssistant, Modifier.weight(1f))
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardActionCard("Manuals & Drawings", "PDFs, CAD & wiring", Icons.AutoMirrored.Filled.MenuBook, Color(0xFF673AB7), onNavigateToManuals, Modifier.weight(1f))
                DashboardActionCard("Spare Parts", "BOM stock & part IDs", Icons.Default.Inventory2, Color(0xFF00897B), onNavigateToSpareParts, Modifier.weight(1f))
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DashboardActionCard("Troubleshooting Guide", "Verified fault steps", Icons.Default.Build, StatusAmber, onNavigateToTroubleshooting, Modifier.weight(1f))
                DashboardActionCard("Maintenance History", "Logs & past repairs", Icons.Default.History, StatusGreen, onNavigateToMaintenanceHistory, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DashboardActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IndustrialCard(modifier = modifier, onClick = onClick, elevation = 2.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(iconColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = title, tint = iconColor, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = IndustrialTextPrimary, fontSize = 13.sp)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = IndustrialTextSecondary, fontSize = 11.sp, maxLines = 2)
            }
        }
    }
}
