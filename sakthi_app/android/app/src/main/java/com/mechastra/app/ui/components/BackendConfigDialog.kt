package com.mechastra.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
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
import com.mechastra.app.data.remote.ApiClient
import com.mechastra.app.data.remote.HealthProbeResult
import com.mechastra.app.theme.*
import com.mechastra.app.util.Constants
import kotlinx.coroutines.launch

@Composable
fun BackendServerConfigDialog(
    currentUrl: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var urlInput by remember { mutableStateOf(currentUrl) }
    var testing by remember { mutableStateOf(false) }
    var probeResult by remember { mutableStateOf<HealthProbeResult?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Dns, null, tint = SafetyOrange)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Backend Server Configuration", fontWeight = FontWeight.Bold, color = IndustrialNavy, fontSize = 17.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Do not use 127.0.0.1 on a physical phone unless using USB adb reverse. Pick your connection preset or enter your server's LAN/HTTPS URL:",
                    fontSize = 11.sp,
                    color = IndustrialTextSecondary
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = urlInput.contains("172.17.10.16"),
                        onClick = { urlInput = Constants.DEFAULT_LAN_BASE_URL; probeResult = null },
                        label = { Text("PC LAN", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = urlInput.contains("10.0.2.2"),
                        onClick = { urlInput = Constants.EMULATOR_BASE_URL; probeResult = null },
                        label = { Text("Emulator", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = urlInput.contains("127.0.0.1"),
                        onClick = { urlInput = Constants.USB_ADB_BASE_URL; probeResult = null },
                        label = { Text("USB adb", fontSize = 10.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it; probeResult = null },
                    label = { Text("Backend Base URL") },
                    placeholder = { Text("http://192.168.1.x:8000/api/v1/") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        testing = true
                        probeResult = null
                        scope.launch {
                            probeResult = ApiClient.probeServerHealth(urlInput)
                            testing = false
                        }
                    },
                    enabled = !testing && urlInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, IndustrialNavy)
                ) {
                    if (testing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SafetyOrange)
                        Spacer(Modifier.width(8.dp))
                        Text("Testing /api/v1/health...", color = IndustrialNavy, fontSize = 12.sp)
                    } else {
                        Icon(Icons.Default.NetworkCheck, null, tint = IndustrialNavy, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Test Backend Health (/health)", color = IndustrialNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                probeResult?.let { res ->
                    Surface(
                        color = if (res.ok) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, if (res.ok) StatusGreen.copy(alpha = 0.4f) else StatusRed.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = res.summary,
                                color = if (res.ok) Color(0xFF1B5E20) else StatusRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!res.ok) {
                                Text(
                                    text = "On PC run: uvicorn app.main:app --host 0.0.0.0 --port 8000 (and open firewall port 8000).",
                                    color = IndustrialTextSecondary,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(Constants.normalizeServerUrl(urlInput)) },
                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
            ) {
                Text("Save & Connect", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

