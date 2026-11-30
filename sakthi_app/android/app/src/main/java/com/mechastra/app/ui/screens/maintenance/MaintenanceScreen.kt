package com.mechastra.app.ui.screens.maintenance

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mechastra.app.data.model.MaintenanceRecord
import com.mechastra.app.theme.*
import com.mechastra.app.ui.components.IndustrialCard
import com.mechastra.app.ui.components.MechastraTopBar
import com.mechastra.app.ui.components.StatusBadge

@Composable
fun MaintenanceScreen(
    machineId: String,
    onNavigateBack: () -> Unit,
    viewModel: MaintenanceViewModel = viewModel()
) {
    LaunchedEffect(machineId) {
        viewModel.loadRecords(machineId)
    }

    val uiState by viewModel.uiState.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            MechastraTopBar(
                title = "Maintenance History",
                subtitle = "Service Records for $machineId",
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = SafetyOrange,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = "Log Service")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Log Maintenance", fontWeight = FontWeight.Bold)
            }
        },
        containerColor = IndustrialBg
    ) { paddingValues ->
        when (val state = uiState) {
            is MaintenanceUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = SafetyOrange)
                }
            }
            is MaintenanceUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = StatusRed, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("History Error", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(state.message, color = IndustrialTextSecondary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.loadRecords(machineId) },
                            colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }
            is MaintenanceUiState.Success -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Text(
                            text = "Historical Service & Repair Logs (${state.records.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = IndustrialNavy
                        )
                    }

                    if (state.records.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No previous maintenance records logged for this machine.",
                                    color = IndustrialTextSecondary
                                )
                            }
                        }
                    } else {
                        items(state.records) { record ->
                            MaintenanceRecordCard(record = record)
                        }
                    }

                    // Spacer for FAB clearance
                    item {
                        Spacer(modifier = Modifier.height(72.dp))
                    }
                }
            }
        }

        // Add Record Dialog
        if (showAddDialog) {
            AddMaintenanceRecordDialog(
                onDismiss = { showAddDialog = false },
                onSubmit = { fault, action, tech, downtime, parts, notes ->
                    viewModel.submitMaintenanceRecord(
                        faultTitle = fault,
                        actionTaken = action,
                        technicianName = tech,
                        downtimeMinutes = downtime,
                        replacedParts = parts,
                        technicianNotes = notes
                    )
                    showAddDialog = false
                }
            )
        }
    }
}

@Composable
private fun MaintenanceRecordCard(record: MaintenanceRecord) {
    IndustrialCard(elevation = 2.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = record.datePerformed,
                style = MaterialTheme.typography.labelMedium,
                color = IndustrialTextSecondary,
                fontSize = 12.sp
            )
            StatusBadge(status = record.status)
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = record.faultTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = IndustrialTextPrimary
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Action: ${record.actionTaken}",
            style = MaterialTheme.typography.bodyMedium,
            color = IndustrialTextPrimary,
            fontSize = 13.sp
        )

        if (record.replacedParts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Build, contentDescription = null, tint = SafetyOrange, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Parts Replaced: ${record.replacedParts.joinToString(", ")}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = IndustrialSlate,
                    fontSize = 12.sp
                )
            }
        }

        if (!record.technicianNotes.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                color = Color(0xFFF1F5F9),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Notes: ${record.technicianNotes}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = IndustrialTextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Technician: ${record.technicianName}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = IndustrialNavy
            )
            Text(
                text = "Downtime: ${record.downtimeMinutes} min",
                style = MaterialTheme.typography.labelMedium,
                color = IndustrialTextSecondary
            )
        }
    }
}

@Composable
private fun AddMaintenanceRecordDialog(
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, Int, List<String>, String?) -> Unit
) {
    var faultTitle by remember { mutableStateOf("") }
    var actionTaken by remember { mutableStateOf("") }
    var technicianName by remember { mutableStateOf("Rajesh Kumar") }
    var downtimeStr by remember { mutableStateOf("45") }
    var partsStr by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Maintenance Work Order", fontWeight = FontWeight.Bold) },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    OutlinedTextField(
                        value = faultTitle,
                        onValueChange = { faultTitle = it },
                        label = { Text("Fault or Maintenance Title") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = actionTaken,
                        onValueChange = { actionTaken = it },
                        label = { Text("Repairs & Corrective Actions") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
                item {
                    OutlinedTextField(
                        value = technicianName,
                        onValueChange = { technicianName = it },
                        label = { Text("Technician Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = downtimeStr,
                        onValueChange = { downtimeStr = it },
                        label = { Text("Machine Downtime (minutes)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = partsStr,
                        onValueChange = { partsStr = it },
                        label = { Text("Replaced Parts (comma separated)") },
                        placeholder = { Text("HAAS-BRG-7014C, O-Ring") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Technician Observations / Notes") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (faultTitle.isNotBlank() && actionTaken.isNotBlank()) {
                        val downtime = downtimeStr.toIntOrNull() ?: 0
                        val parts = partsStr.split(",")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                        onSubmit(faultTitle, actionTaken, technicianName, downtime, parts, notes.ifBlank { null })
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
            ) {
                Text("Submit Record")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

