package com.mechastra.app.ui.screens.troubleshooting

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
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
import com.mechastra.app.data.model.TroubleshootingGuide
import com.mechastra.app.theme.*
import com.mechastra.app.ui.components.IndustrialCard
import com.mechastra.app.ui.components.MechastraTopBar
import com.mechastra.app.ui.components.SafetyBanner

@Composable
fun TroubleshootingScreen(
    machineId: String,
    onNavigateBack: () -> Unit,
    onNavigateToMaintenanceHistory: (String) -> Unit,
    viewModel: TroubleshootingViewModel = viewModel()
) {
    LaunchedEffect(machineId) {
        viewModel.loadGuides(machineId)
    }

    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            MechastraTopBar(
                title = "Troubleshooting Guides",
                subtitle = "Diagnostic Procedures for $machineId",
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        containerColor = IndustrialBg
    ) { paddingValues ->
        when (val state = uiState) {
            is TroubleshootingUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = SafetyOrange)
                }
            }
            is TroubleshootingUiState.Error -> {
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
                        Text("Troubleshooting Error", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(state.message, color = IndustrialTextSecondary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.loadGuides(machineId) },
                            colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }
            is TroubleshootingUiState.Success -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Text(
                            text = "Verified Fault Diagnosis Procedures (${state.guides.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = IndustrialNavy
                        )
                        Text(
                            text = "Step-by-step diagnostic workflows from verified OEM manuals. Technician safety verification required for high-voltage and hydraulic repairs.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IndustrialTextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    items(state.guides) { guide ->
                        TroubleshootingGuideCard(
                            guide = guide,
                            onLogFix = {
                                onNavigateToMaintenanceHistory(machineId)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TroubleshootingGuideCard(
    guide: TroubleshootingGuide,
    onLogFix: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var showSafetyVerificationDialog by remember { mutableStateOf(false) }
    var lotoConfirmed by remember { mutableStateOf(false) }
    var ppeConfirmed by remember { mutableStateOf(false) }
    var isSafetyUnlocked by remember { mutableStateOf(false) }

    IndustrialCard(
        elevation = 3.dp
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = when (guide.severity) {
                            "CRITICAL", "HIGH" -> StatusRed.copy(alpha = 0.15f)
                            "MEDIUM" -> StatusAmber.copy(alpha = 0.15f)
                            else -> StatusGreen.copy(alpha = 0.15f)
                        },
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${guide.faultCode} • ${guide.severity}",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = when (guide.severity) {
                                "CRITICAL", "HIGH" -> StatusRed
                                "MEDIUM" -> Color(0xFFC67C00)
                                else -> StatusGreen
                            },
                            fontSize = 11.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = guide.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            IconButton(onClick = { expanded = !expanded }) {
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Toggle"
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Symptom
        Text(
            text = "Symptom: ${guide.symptom}",
            style = MaterialTheme.typography.bodyMedium,
            color = IndustrialTextPrimary,
            fontSize = 13.sp
        )

        // Expanded details
        if (expanded) {
            Spacer(modifier = Modifier.height(12.dp))

            // Safety Warning Banner
            if (guide.safetyPrecautions.isNotEmpty()) {
                SafetyBanner(
                    warnings = guide.safetyPrecautions
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Root Causes
            Text(
                text = "POSSIBLE ROOT CAUSES:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = IndustrialNavy,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            guide.rootCauses.forEach { cause ->
                Row(
                    modifier = Modifier.padding(vertical = 2.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text("• ", color = SafetyOrange, fontWeight = FontWeight.Bold)
                    Text(cause, style = MaterialTheme.typography.bodyMedium, fontSize = 13.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Recommended Inspection Steps
            Text(
                text = "RECOMMENDED INSPECTION STEPS:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = IndustrialNavy,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            guide.inspectionSteps.forEachIndexed { idx, step ->
                var checked by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { checked = it },
                        colors = CheckboxDefaults.colors(checkedColor = SafetyOrange)
                    )
                    Text(
                        text = "${idx + 1}. $step",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 13.sp,
                        color = if (checked) IndustrialTextSecondary else IndustrialTextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Required Spare Parts
            if (guide.requiredSpares.isNotEmpty()) {
                Text(
                    text = "REQUIRED SPARE PARTS:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = IndustrialNavy,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                guide.requiredSpares.forEach { spare ->
                    Row(
                        modifier = Modifier.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(spare, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Source Reference
            if (guide.sourceDocReference != null) {
                Surface(
                    color = Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = IndustrialTextSecondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Reference: ${guide.sourceDocReference}",
                            style = MaterialTheme.typography.labelMedium,
                            color = IndustrialTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Safety Action Unlock Button / Log Fix
            if (!isSafetyUnlocked && (guide.severity == "CRITICAL" || guide.severity == "HIGH")) {
                Button(
                    onClick = { showSafetyVerificationDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Technician Safety Verification Required")
                }
            } else {
                Button(
                    onClick = onLogFix,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Repair Completed – Log Maintenance")
                }
            }
        }

        // Safety Verification Dialog
        if (showSafetyVerificationDialog) {
            AlertDialog(
                onDismissRequest = { showSafetyVerificationDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = StatusRed)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Safety Compliance Sign-Off", fontWeight = FontWeight.Bold)
                    }
                },
                text = {
                    Column {
                        Text(
                            "Before undertaking repairs on ${guide.title}, confirm safety compliance:",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = lotoConfirmed,
                                onCheckedChange = { lotoConfirmed = it },
                                colors = CheckboxDefaults.colors(checkedColor = StatusRed)
                            )
                            Text("Main 480V breaker locked out & tagged (LOTO)", fontSize = 13.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = ppeConfirmed,
                                onCheckedChange = { ppeConfirmed = it },
                                colors = CheckboxDefaults.colors(checkedColor = StatusRed)
                            )
                            Text("Personal Protective Equipment (PPE) donned", fontSize = 13.sp)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (lotoConfirmed && ppeConfirmed) {
                                isSafetyUnlocked = true
                                showSafetyVerificationDialog = false
                            }
                        },
                        enabled = lotoConfirmed && ppeConfirmed,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
                    ) {
                        Text("Confirm & Unlock Steps")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showSafetyVerificationDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

