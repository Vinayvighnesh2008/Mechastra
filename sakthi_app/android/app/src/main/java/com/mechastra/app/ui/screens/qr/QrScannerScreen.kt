package com.mechastra.app.ui.screens.qr

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.mechastra.app.theme.*
import com.mechastra.app.ui.components.MechastraTopBar
import java.util.concurrent.Executors

@Composable
fun QrScannerScreen(
    onMachineFound: (String) -> Unit,
    onBackClick: () -> Unit,
    viewModel: QrScannerViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var showManualInputDialog by remember { mutableStateOf(false) }
    var manualMachineId by remember { mutableStateOf("") }
    var isTorchEnabled by remember { mutableStateOf(false) }
    var cameraControl: CameraControl? by remember { mutableStateOf(null) }

    // Handle scan success
    LaunchedEffect(uiState) {
        if (uiState is QrScanUiState.Success) {
            val machine = (uiState as QrScanUiState.Success).machine
            onMachineFound(machine.id)
        }
    }

    Scaffold(
        topBar = {
            MechastraTopBar(
                title = "QR Code Scanner",
                subtitle = "Align machine tag in reticle",
                showBackButton = true,
                onBackClick = onBackClick,
                actions = {
                    IconButton(onClick = {
                        isTorchEnabled = !isTorchEnabled
                        cameraControl?.enableTorch(isTorchEnabled)
                    }) {
                        Icon(
                            imageVector = if (isTorchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Torch",
                            tint = if (isTorchEnabled) SafetyOrange else Color.White
                        )
                    }
                    IconButton(onClick = { showManualInputDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Keyboard,
                            contentDescription = "Manual Input",
                            tint = Color.White
                        )
                    }
                }
            )
        },
        containerColor = Color.Black
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (hasCameraPermission) {
                CameraPreviewWithAnalyzer(
                    onQrScanned = { qr ->
                        viewModel.processQrCode(qr)
                    },
                    onCameraReady = { control ->
                        cameraControl = control
                    }
                )
            } else {
                // Permission Denied Fallback
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Camera Required",
                        tint = SafetyOrange,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Camera Permission Required",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "MECHASTRA uses the device camera to scan industrial machine QR codes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
                    ) {
                        Text("Grant Camera Permission")
                    }
                }
            }

            // Industrial Scanning Overlay & Animated Reticle
            ScannerOverlay()

            // Bottom action panel
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(IndustrialNavy.copy(alpha = 0.85f))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "TARGETING INDUSTRIAL ASSET",
                    style = MaterialTheme.typography.labelMedium,
                    color = SafetyOrangeLight,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Hold steady. Automatic detection active for registered plant machines.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { showManualInputDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SafetyOrange),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SafetyOrange)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Enter Machine ID Manually")
                    }
                }
            }

            // Loading indicator while resolving machine from backend
            if (uiState is QrScanUiState.Loading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = SafetyOrange)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Retrieving Machine Digital Profile...",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Error Dialog
            if (uiState is QrScanUiState.Error) {
                val errorMsg = (uiState as QrScanUiState.Error).message
                AlertDialog(
                    onDismissRequest = { viewModel.resetScanner() },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = StatusRed)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Machine QR Error", fontWeight = FontWeight.Bold)
                        }
                    },
                    text = {
                        Text(errorMsg)
                    },
                    confirmButton = {
                        Button(
                            onClick = { viewModel.resetScanner() },
                            colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
                        ) {
                            Text("Retry Scanning")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            viewModel.resetScanner()
                            showManualInputDialog = true
                        }) {
                            Text("Enter ID Manually")
                        }
                    }
                )
            }

            // Manual Input Dialog
            if (showManualInputDialog) {
                AlertDialog(
                    onDismissRequest = { showManualInputDialog = false },
                    title = {
                        Text("Lookup Machine ID", fontWeight = FontWeight.Bold, color = IndustrialTextPrimary)
                    },
                    text = {
                        Column {
                            Text(
                                "Enter the registered Machine ID or deep-link QR string:",
                                style = MaterialTheme.typography.bodyMedium,
                                color = IndustrialTextSecondary
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = manualMachineId,
                                onValueChange = { manualMachineId = it },
                                placeholder = { Text("e.g. CNC001") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (manualMachineId.isNotBlank()) {
                                    showManualInputDialog = false
                                    viewModel.processQrCode(manualMachineId.trim())
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
                        ) {
                            Text("Lookup & Verify QR", color = Color.White)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showManualInputDialog = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ScannerOverlay() {
    val infiniteTransition = rememberInfiniteTransition(label = "laser")
    val laserY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laserY"
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Target Box
        Box(
            modifier = Modifier
                .size(260.dp)
                .border(2.dp, SafetyOrange.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
        ) {
            // Corner Reticles
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 6.dp.toPx()
                val cornerLength = 32.dp.toPx()
                val color = SafetyOrange

                // Top Left
                drawLine(color, Offset(0f, 0f), Offset(cornerLength, 0f), stroke)
                drawLine(color, Offset(0f, 0f), Offset(0f, cornerLength), stroke)

                // Top Right
                drawLine(color, Offset(size.width, 0f), Offset(size.width - cornerLength, 0f), stroke)
                drawLine(color, Offset(size.width, 0f), Offset(size.width, cornerLength), stroke)

                // Bottom Left
                drawLine(color, Offset(0f, size.height), Offset(cornerLength, size.height), stroke)
                drawLine(color, Offset(0f, size.height), Offset(0f, size.height - cornerLength), stroke)

                // Bottom Right
                drawLine(color, Offset(size.width, size.height), Offset(size.width - cornerLength, size.height), stroke)
                drawLine(color, Offset(size.width, size.height), Offset(size.width, size.height - cornerLength), stroke)

                // Laser scanline
                val lineY = size.height * laserY
                drawLine(
                    color = SafetyOrangeLight,
                    start = Offset(0f, lineY),
                    end = Offset(size.width, lineY),
                    strokeWidth = 3.dp.toPx()
                )
            }
        }
    }
}

@OptIn(ExperimentalGetImage::class)
@Composable
private fun CameraPreviewWithAnalyzer(
    onQrScanned: (String) -> Unit,
    onCameraReady: (CameraControl) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)

            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val barcodeScanner = BarcodeScanning.getClient()

                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                    val mediaImage = imageProxy.image
                    if (mediaImage != null) {
                        val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                        barcodeScanner.process(inputImage)
                            .addOnSuccessListener { barcodes ->
                                for (barcode in barcodes) {
                                    if (barcode.valueType == Barcode.TYPE_TEXT ||
                                        barcode.valueType == Barcode.TYPE_URL ||
                                        barcode.format == Barcode.FORMAT_QR_CODE
                                    ) {
                                        val raw = barcode.rawValue
                                        if (!raw.isNullOrBlank()) {
                                            onQrScanned(raw)
                                        }
                                    }
                                }
                            }
                            .addOnCompleteListener {
                                imageProxy.close()
                            }
                    } else {
                        imageProxy.close()
                    }
                }

                try {
                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                    onCameraReady(camera.cameraControl)
                } catch (exc: Exception) {
                    exc.printStackTrace()
                }
            }, ContextCompat.getMainExecutor(ctx))

            previewView
        },
        modifier = Modifier.fillMaxSize()
    )
}

