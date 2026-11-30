package com.mechastra.app.ui.screens.admin

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mechastra.app.data.model.Machine
import com.mechastra.app.data.model.MachineListItem
import com.mechastra.app.data.model.UserAccount
import com.mechastra.app.theme.*
import com.mechastra.app.ui.components.IndustrialCard
import com.mechastra.app.ui.components.MechastraTopBar
import com.mechastra.app.ui.components.StatusBadge
import java.io.FileOutputStream

@Composable
fun AdminDashboardScreen(
    onNavigateBack: () -> Unit,
    onNavigateToMachineProfile: (String) -> Unit,
    viewModel: AdminViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableStateOf(0) } // 0 = Machines, 1 = Accounts
    var showAddMachineDialog by remember { mutableStateOf(false) }
    var deleteConfirmMachineId by remember { mutableStateOf<String?>(null) }
    var uploadTargetMachineId by remember { mutableStateOf<String?>(null) }
    var manageItemsMachineId by remember { mutableStateOf<String?>(null) }
    var showAddUserDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            MechastraTopBar(
                title = "Admin Console",
                subtitle = "Asset Registry, QR Engine & Users",
                showBackButton = true,
                onBackClick = onNavigateBack,
                actions = {
                    IconButton(onClick = { viewModel.refreshAll() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    if (selectedTab == 0) showAddMachineDialog = true
                    else showAddUserDialog = true
                },
                containerColor = SafetyOrange,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (selectedTab == 0) "Add Machine" else "Add Account", fontWeight = FontWeight.Bold)
            }
        },
        containerColor = IndustrialBg
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // KPI Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(IndustrialNavy)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminKpiBox("Machines", "${uiState.machines.count { it.isActive }}", Modifier.weight(1f))
                AdminKpiBox("Active QRs", "${uiState.machines.count { it.isActive && it.qrActive }}", Modifier.weight(1f))
                AdminKpiBox("Accounts", "${uiState.users.size}", Modifier.weight(1f))
            }

            // Tab Switcher
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.White,
                contentColor = IndustrialNavy
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Machines & QR", fontWeight = FontWeight.Bold) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("User Accounts", fontWeight = FontWeight.Bold) }
                )
            }

            // Status / Error Banners
            uiState.statusMessage?.let { msg ->
                Surface(color = Color(0xFFE8F5E9), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(msg, color = Color(0xFF1B5E20), fontSize = 12.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.clearNotices() }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, null, tint = Color(0xFF1B5E20), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            uiState.error?.let { err ->
                Surface(color = Color(0xFFFFEBEE), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(err, color = StatusRed, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.clearNotices() }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, null, tint = StatusRed, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (uiState.isLoading) {
                LinearProgressIndicator(color = SafetyOrange, modifier = Modifier.fillMaxWidth())
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.machines) { m ->
                        AdminMachineCard(
                            machine = m,
                            onViewProfile = { onNavigateToMachineProfile(m.id) },
                            onManageQr = { viewModel.openQrModal(m.id) },
                            onUploadDocs = { uploadTargetMachineId = m.id },
                            onManageDetails = { manageItemsMachineId = m.id },
                            onEdit = { viewModel.loadMachineForEdit(m.id) },
                            onDeactivate = { viewModel.deactivateMachine(m.id) },
                            onDelete = { deleteConfirmMachineId = m.id }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(uiState.users) { u ->
                        AdminUserCard(
                            user = u,
                            onToggleActive = { viewModel.toggleUserActive(u.id, !u.isActive) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showAddMachineDialog) {
        AdminMachineFormDialog(
            existing = null,
            onDismiss = { showAddMachineDialog = false },
            onSaveNew = { id, name, cat, mfr, mdl, ser, bay, desc, specs, attachment ->
                showAddMachineDialog = false
                viewModel.createMachine(id, name, cat, mfr, mdl, ser, bay, desc, specs, attachment)
            },
            onSaveEdit = { _, _, _, _, _, _, _, _, _ -> }
        )
    }

    uiState.editingFullMachine?.let { m ->
        AdminMachineFormDialog(
            existing = m,
            onDismiss = { viewModel.closeEditModal() },
            onSaveNew = { _, _, _, _, _, _, _, _, _, _ -> },
            onSaveEdit = { name, cat, mfr, mdl, ser, bay, desc, specs, status ->
                viewModel.updateMachine(m.id, name, cat, mfr, mdl, ser, bay, desc, specs, status)
            }
        )
    }

    deleteConfirmMachineId?.let { targetId ->
        AlertDialog(
            onDismissRequest = { deleteConfirmMachineId = null },
            title = { Text("Delete Machine '$targetId'?", fontWeight = FontWeight.Bold, color = StatusRed) },
            text = { Text("This permanently deletes $targetId, its QR code, documents, spare parts, and maintenance records from the plant database.") },
            confirmButton = {
                Button(
                    onClick = {
                        deleteConfirmMachineId = null
                        viewModel.deleteMachine(targetId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
                ) { Text("Delete Permanently", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmMachineId = null }) { Text("Cancel") }
            }
        )
    }

    if (uploadTargetMachineId != null) {
        AdminUploadDocumentDialog(
            machineId = uploadTargetMachineId!!,
            onDismiss = { uploadTargetMachineId = null },
            onUpload = { title, category, version, uri ->
                val mid = uploadTargetMachineId!!
                uploadTargetMachineId = null
                viewModel.uploadDocument(mid, title, category, version, uri)
            }
        )
    }

    if (manageItemsMachineId != null) {
        AdminMachineAssetsDialog(
            machineId = manageItemsMachineId!!,
            onDismiss = { manageItemsMachineId = null },
            onAddComponent = { name, partNo ->
                viewModel.addComponent(manageItemsMachineId!!, name, partNo)
                manageItemsMachineId = null
            },
            onAddSpare = { name, partNo, qty, cost ->
                viewModel.addSparePart(manageItemsMachineId!!, name, partNo, qty, cost)
                manageItemsMachineId = null
            },
            onAddFault = { code, title, symptom, cause, step, safety ->
                viewModel.addFaultGuide(manageItemsMachineId!!, code, title, symptom, cause, step, safety)
                manageItemsMachineId = null
            },
            onAddSpec = { k, v ->
                viewModel.mergeMachineSpecs(manageItemsMachineId!!, k, v)
                manageItemsMachineId = null
            },
            onAddMaint = { faultTitle, actionTaken, tech, downtime, partsCsv, notes ->
                viewModel.addMaintenanceRecord(manageItemsMachineId!!, faultTitle, actionTaken, tech, downtime, partsCsv, notes)
                manageItemsMachineId = null
            }
        )
    }

    if (uiState.qrDialogMachine != null) {
        AdminQrCodeDialog(
            machine = uiState.qrDialogMachine!!,
            qrBitmap = uiState.qrBitmap,
            isBusy = uiState.isQrBusy,
            onDismiss = { viewModel.closeQrModal() },
            onDownload = { bmp ->
                val saved = saveQrPngToGallery(context, uiState.qrDialogMachine!!.id, bmp)
                Toast.makeText(
                    context,
                    if (saved) "QR PNG saved to Pictures/MECHASTRA_QR" else "Could not save PNG.",
                    Toast.LENGTH_LONG
                ).show()
            },
            onPrint = { bmp ->
                printQrBitmap(context, uiState.qrDialogMachine!!.id, bmp)
            },
            onRegenerate = { viewModel.regenerateQr(uiState.qrDialogMachine!!.id) },
            onDeactivate = { viewModel.deactivateQr(uiState.qrDialogMachine!!.id) }
        )
    }

    if (showAddUserDialog) {
        AdminAddUserDialog(
            onDismiss = { showAddUserDialog = false },
            onCreate = { u, email, pwd, full, role ->
                showAddUserDialog = false
                viewModel.createUser(u, email, pwd, full, role)
            }
        )
    }
}

@Composable
private fun AdminKpiBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(IndustrialSlate)
            .padding(vertical = 10.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = SafetyOrangeLight, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
        Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
    }
}

@Composable
private fun AdminMachineCard(
    machine: MachineListItem,
    onViewProfile: () -> Unit,
    onManageQr: () -> Unit,
    onUploadDocs: () -> Unit,
    onManageDetails: () -> Unit,
    onEdit: () -> Unit,
    onDeactivate: () -> Unit,
    onDelete: () -> Unit
) {
    IndustrialCard(onClick = onViewProfile) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(machine.id, color = SafetyOrangeDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusBadge(status = if (!machine.isActive) "OFFLINE" else machine.operatingStatus)
                    if (!machine.qrActive) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("QR OFF", color = StatusRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(machine.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = IndustrialTextPrimary)
                Text("${machine.manufacturer} • ${machine.modelNumber}", fontSize = 12.sp, color = IndustrialTextSecondary)
                machine.locationBay?.let {
                    Text(it, fontSize = 11.sp, color = IndustrialTextSecondary)
                }
            }
            IconButton(onClick = onManageQr) {
                Icon(Icons.Default.QrCode2, contentDescription = "QR", tint = IndustrialNavy, modifier = Modifier.size(28.dp))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedButton(onClick = onUploadDocs, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) {
                Icon(Icons.Default.UploadFile, null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Upload PDF", fontSize = 11.sp)
            }
            OutlinedButton(onClick = onManageDetails, modifier = Modifier.weight(1f), contentPadding = PaddingValues(6.dp)) {
                Icon(Icons.Default.AddCircleOutline, null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Parts/Fault", fontSize = 11.sp)
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = StatusBlue, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDeactivate, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Block, contentDescription = "Deactivate", tint = StatusAmber, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = StatusRed, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun AdminUserCard(user: UserAccount, onToggleActive: () -> Unit) {
    IndustrialCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(user.fullName ?: user.username, fontWeight = FontWeight.Bold, color = IndustrialTextPrimary)
                Text("${user.email} • Role: ${user.role.uppercase()}", fontSize = 12.sp, color = IndustrialTextSecondary)
                if (user.mustChangePassword) {
                    Text("Demo password rotation pending", fontSize = 10.sp, color = SafetyOrangeDark)
                }
            }
            Switch(checked = user.isActive, onCheckedChange = { onToggleActive() })
        }
    }
}

@Composable
private fun AdminMachineFormDialog(
    existing: Machine?,
    onDismiss: () -> Unit,
    onSaveNew: (String, String, String, String, String, String, String, String, String, Triple<String, String, Uri>?) -> Unit,
    onSaveEdit: (String, String, String, String, String, String, String, String, String) -> Unit
) {
    val ctx = LocalContext.current
    var id by remember { mutableStateOf(existing?.id ?: "") }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "CNC Milling") }
    var manufacturer by remember { mutableStateOf(existing?.manufacturer ?: "") }
    var model by remember { mutableStateOf(existing?.modelNumber ?: "") }
    var serial by remember { mutableStateOf(existing?.serialNumber ?: "") }
    var bay by remember { mutableStateOf(existing?.locationBay ?: "") }
    var desc by remember { mutableStateOf(existing?.description ?: "") }
    val initialSpecs = existing?.specifications?.entries?.joinToString("\n") { "${it.key}: ${it.value}" }
        ?: "Power: 22 kW\nVoltage: 480 VAC"
    var specs by remember { mutableStateOf(initialSpecs) }
    var status by remember { mutableStateOf(existing?.operatingStatus ?: "OPERATIONAL") }
    var attachedUri by remember { mutableStateOf<Uri?>(null) }
    var attachedFileName by remember { mutableStateOf<String?>(null) }
    var attachCategory by remember { mutableStateOf("SERVICE_MANUAL") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val pickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            attachedUri = uri
            attachedFileName = resolvePickedFileName(ctx, uri)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existing == null) "Register New Machine & Generate QR" else "Edit ${existing.id}",
                fontWeight = FontWeight.Bold,
                color = IndustrialNavy
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (validationError != null) {
                    Text(validationError!!, color = StatusRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                if (existing == null) {
                    OutlinedTextField(
                        value = id,
                        onValueChange = { id = it },
                        label = { Text("Machine ID (Leave blank to auto-generate)") },
                        placeholder = { Text("e.g. CNC002") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Machine Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = manufacturer,
                    onValueChange = { manufacturer = it },
                    label = { Text("Manufacturer *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model Number *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = serial,
                    onValueChange = { serial = it },
                    label = { Text("Serial Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bay,
                    onValueChange = { bay = it },
                    label = { Text("Installation Location / Bay") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = specs,
                    onValueChange = { specs = it },
                    label = { Text("Specifications (Key: Value per line)") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (existing == null) {
                    OutlinedButton(
                        onClick = { pickerLauncher.launch("*/*") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AttachFile, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(attachedFileName ?: "Attach PDF Manual / Drawing (Optional)", fontSize = 12.sp, maxLines = 1)
                    }
                } else {
                    OutlinedTextField(
                        value = status,
                        onValueChange = { status = it },
                        label = { Text("Operating Status (OPERATIONAL/WARNING/CRITICAL)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank() || model.isBlank() || manufacturer.isBlank() || category.isBlank()) {
                        validationError = "Please fill in all required fields (*)."
                        return@Button
                    }
                    if (existing == null) {
                        val attach = attachedUri?.let { Triple("$name Manual", attachCategory, it) }
                        onSaveNew(id, name, category, manufacturer, model, serial, bay, desc, specs, attach)
                    } else {
                        onSaveEdit(name, category, manufacturer, model, serial, bay, desc, specs, status)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
            ) {
                Text(if (existing == null) "Save & Auto-Generate QR" else "Save Changes", color = Color.White)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AdminUploadDocumentDialog(
    machineId: String,
    onDismiss: () -> Unit,
    onUpload: (String, String, String, Uri) -> Unit
) {
    val ctx = LocalContext.current
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("SERVICE_MANUAL") }
    var version by remember { mutableStateOf("v1.0") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf<String?>(null) }

    val categoryOptions = listOf(
        "SERVICE_MANUAL" to "PDF Manual",
        "TECHNICAL_DRAWING" to "2D/3D Drawing",
        "WIRING_DIAGRAM" to "Wiring",
        "SPARE_PARTS_RECORD" to "Spare Parts",
        "MAINTENANCE_DOC" to "Maint. Doc",
        "MACHINE_IMAGE" to "Photo"
    )
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedFileName = resolvePickedFileName(ctx, uri)
            if (title.isBlank()) {
                title = selectedFileName?.substringBeforeLast(".") ?: ""
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Upload Asset Document ($machineId)", fontWeight = FontWeight.Bold, color = IndustrialNavy) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Document Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = version, onValueChange = { version = it }, label = { Text("Version (e.g. v2.0)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Document Category:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = IndustrialNavy)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    categoryOptions.take(3).forEach { (code, label) ->
                        FilterChip(
                            selected = category == code,
                            onClick = { category = code },
                            label = { Text(label, fontSize = 10.sp, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    categoryOptions.drop(3).forEach { (code, label) ->
                        FilterChip(
                            selected = category == code,
                            onClick = { category = code },
                            label = { Text(label, fontSize = 10.sp, maxLines = 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Button(
                    onClick = { picker.launch("*/*") },
                    colors = ButtonDefaults.buttonColors(containerColor = IndustrialNavy),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.FileUpload, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(selectedFileName ?: "Choose PDF / Drawing / Photo", color = Color.White, maxLines = 1)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && selectedUri != null) {
                        onUpload(title, category, version, selectedUri!!)
                    }
                },
                enabled = title.isNotBlank() && selectedUri != null,
                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
            ) { Text("Upload & Index", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AdminMachineAssetsDialog(
    machineId: String,
    onDismiss: () -> Unit,
    onAddComponent: (String, String) -> Unit,
    onAddSpare: (String, String, Int, Double) -> Unit,
    onAddFault: (String, String, String, String, String, String) -> Unit,
    onAddSpec: (String, String) -> Unit,
    onAddMaint: (String, String, String, Int, String, String) -> Unit
) {
    var mode by remember { mutableStateOf(0) } // 0 Component, 1 Spare, 2 Fault, 3 Specs, 4 Maint Log
    var name by remember { mutableStateOf("") }
    var partNo by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("5") }
    var cost by remember { mutableStateOf("100.0") }
    var faultCode by remember { mutableStateOf("ERR-101") }
    var symptom by remember { mutableStateOf("") }
    var causes by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf("") }
    var safety by remember { mutableStateOf("Apply Lockout/Tagout (LOTO) before servicing.") }
    var specKey by remember { mutableStateOf("") }
    var specVal by remember { mutableStateOf("") }
    var maintTech by remember { mutableStateOf("Admin Engineer") }
    var maintDowntime by remember { mutableStateOf("30") }
    var maintPartsCsv by remember { mutableStateOf("") }
    var maintNotes by remember { mutableStateOf("") }

    val modes = listOf("Component", "Spare", "Fault", "Spec", "Maint Log")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manage Asset Records ($machineId)", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                    modes.take(3).forEachIndexed { idx, lbl ->
                        FilterChip(selected = mode == idx, onClick = { mode = idx }, label = { Text(lbl, fontSize = 10.sp) }, modifier = Modifier.weight(1f))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    modes.drop(3).forEachIndexed { offset, lbl ->
                        val idx = offset + 3
                        FilterChip(selected = mode == idx, onClick = { mode = idx }, label = { Text(lbl, fontSize = 10.sp) }, modifier = Modifier.weight(1f))
                    }
                }
                when (mode) {
                    2 -> {
                        OutlinedTextField(value = faultCode, onValueChange = { faultCode = it }, label = { Text("Fault Code") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Fault Title *") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = symptom, onValueChange = { symptom = it }, label = { Text("Symptom") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = causes, onValueChange = { causes = it }, label = { Text("Causes (semicolon ; separated)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = steps, onValueChange = { steps = it }, label = { Text("Steps (semicolon ; separated)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = safety, onValueChange = { safety = it }, label = { Text("Safety Rules (semicolon ; separated)") }, modifier = Modifier.fillMaxWidth())
                    }
                    3 -> {
                        OutlinedTextField(value = specKey, onValueChange = { specKey = it }, label = { Text("Specification Name * (e.g. Max RPM)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = specVal, onValueChange = { specVal = it }, label = { Text("Specification Value * (e.g. 14,000 RPM)") }, modifier = Modifier.fillMaxWidth())
                    }
                    4 -> {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Fault / Service Title *") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = symptom, onValueChange = { symptom = it }, label = { Text("Corrective Action Taken *") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = maintTech, onValueChange = { maintTech = it }, label = { Text("Technician Name") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = maintDowntime, onValueChange = { maintDowntime = it }, label = { Text("Downtime (minutes)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = maintPartsCsv, onValueChange = { maintPartsCsv = it }, label = { Text("Replaced Parts (comma separated)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = maintNotes, onValueChange = { maintNotes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                    }
                    else -> {
                        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name *") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = partNo, onValueChange = { partNo = it }, label = { Text("Part Number *") }, modifier = Modifier.fillMaxWidth())
                        if (mode == 1) {
                            OutlinedTextField(value = stock, onValueChange = { stock = it }, label = { Text("Stock Qty") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("Unit Cost") }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when (mode) {
                        0 -> if (name.isNotBlank()) onAddComponent(name, partNo)
                        1 -> if (name.isNotBlank() && partNo.isNotBlank()) onAddSpare(name, partNo, stock.toIntOrNull() ?: 0, cost.toDoubleOrNull() ?: 0.0)
                        2 -> if (name.isNotBlank()) onAddFault(faultCode, name, symptom, causes, steps, safety)
                        3 -> if (specKey.isNotBlank() && specVal.isNotBlank()) onAddSpec(specKey, specVal)
                        4 -> if (name.isNotBlank() && symptom.isNotBlank()) onAddMaint(name, symptom, maintTech, maintDowntime.toIntOrNull() ?: 0, maintPartsCsv, maintNotes)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
            ) { Text("Save", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun resolvePickedFileName(context: Context, uri: Uri): String {
    var result = uri.lastPathSegment ?: "Selected File"
    runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && idx >= 0) {
                result = cursor.getString(idx) ?: result
            }
        }
    }
    return result
}

@Composable
private fun AdminQrCodeDialog(
    machine: Machine,
    qrBitmap: Bitmap?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onDownload: (Bitmap) -> Unit,
    onPrint: (Bitmap) -> Unit,
    onRegenerate: () -> Unit,
    onDeactivate: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.QrCode2, null, tint = SafetyOrange)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Machine Asset QR (${machine.id})", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (machine.qrActive) "ACTIVE • Scan payload: ${machine.qrCode}" else "DEACTIVATED QR TAG",
                    color = if (machine.qrActive) StatusGreen else StatusRed,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .background(Color.White, RoundedCornerShape(12.dp))
                        .border(1.dp, IndustrialBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(color = SafetyOrange)
                    } else if (qrBitmap != null) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Machine QR",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().padding(8.dp)
                        )
                    } else {
                        Text("QR Image Unavailable", color = IndustrialTextSecondary)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { qrBitmap?.let(onDownload) },
                        enabled = qrBitmap != null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save PNG", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { qrBitmap?.let(onPrint) },
                        enabled = qrBitmap != null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Print, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Print QR", fontSize = 11.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onRegenerate,
                        colors = ButtonDefaults.buttonColors(containerColor = IndustrialNavy),
                        modifier = Modifier.weight(1f)
                    ) { Text("Regenerate", fontSize = 11.sp, color = Color.White) }
                    Button(
                        onClick = onDeactivate,
                        colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                        modifier = Modifier.weight(1f)
                    ) { Text("Deactivate", fontSize = 11.sp, color = Color.White) }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun AdminAddUserDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, String, String) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("technician") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Account", fontWeight = FontWeight.Bold, color = IndustrialNavy) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email / Username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Initial Password") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = role == "technician", onClick = { role = "technician" }, label = { Text("Technician") })
                    FilterChip(selected = role == "admin", onClick = { role = "admin" }, label = { Text("Admin") })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (email.isNotBlank() && password.length >= 6) {
                        onCreate(email, email, password, fullName.ifBlank { email }, role)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)
            ) { Text("Create", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

private fun saveQrPngToGallery(context: Context, machineId: String, bitmap: Bitmap): Boolean {
    return try {
        val filename = "MECHASTRA_${machineId}_QR_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/MECHASTRA_QR")
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            true
        } else {
            val dir = java.io.File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "MECHASTRA_QR").apply { mkdirs() }
            java.io.File(dir, filename).outputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            true
        }
    } catch (_: Exception) {
        false
    }
}

private fun printQrBitmap(context: Context, machineId: String, bitmap: Bitmap) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val adapter = object : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder("MECHASTRA_${machineId}_QR.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(1)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            val pdfDoc = PrintedPdfDocument(
                context,
                PrintAttributes.Builder()
                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                    .build()
            )
            val page = pdfDoc.startPage(0)
            val canvas = page.canvas
            val scale = minOf(
                (canvas.width - 100f) / bitmap.width,
                (canvas.height - 100f) / bitmap.height,
                1.5f
            )
            val drawW = bitmap.width * scale
            val drawH = bitmap.height * scale
            val left = (canvas.width - drawW) / 2f
            val top = (canvas.height - drawH) / 4f
            canvas.drawBitmap(bitmap, null, android.graphics.RectF(left, top, left + drawW, top + drawH), null)
            pdfDoc.finishPage(page)
            FileOutputStream(destination.fileDescriptor).use { out ->
                pdfDoc.writeTo(out)
            }
            pdfDoc.close()
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        }
    }
    printManager.print("MECHASTRA QR Tag - $machineId", adapter, null)
}

