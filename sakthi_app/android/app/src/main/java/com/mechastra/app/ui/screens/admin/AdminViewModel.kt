package com.mechastra.app.ui.screens.admin

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mechastra.app.data.model.*
import com.mechastra.app.data.repository.AdminRepository
import com.mechastra.app.data.repository.MachineRepository
import com.mechastra.app.data.repository.MaintenanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AdminUiState(
    val isLoading: Boolean = false,
    val machines: List<MachineListItem> = emptyList(),
    val users: List<UserAccount> = emptyList(),
    val error: String? = null,
    val statusMessage: String? = null,
    val editingFullMachine: Machine? = null,
    val qrDialogMachine: Machine? = null,
    val qrBitmap: Bitmap? = null,
    val isQrBusy: Boolean = false
)

class AdminViewModel @JvmOverloads constructor(
    application: Application,
    private val adminRepository: AdminRepository = AdminRepository(),
    private val machineRepository: MachineRepository = MachineRepository(),
    private val maintenanceRepository: MaintenanceRepository = MaintenanceRepository()
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        refreshAll()
    }

    fun refreshAll() {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            val mRes = machineRepository.getMachines(includeInactive = true)
            val uRes = adminRepository.listUsers()
            val errMsg = mRes.exceptionOrNull()?.message ?: uRes.exceptionOrNull()?.message
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                machines = mRes.getOrDefault(emptyList()),
                users = uRes.getOrDefault(emptyList()),
                error = errMsg
            )
        }
    }

    fun createMachine(
        id: String?,
        name: String,
        category: String,
        manufacturer: String,
        modelNumber: String,
        serialNumber: String?,
        locationBay: String?,
        description: String?,
        specsText: String,
        pendingAttachment: Triple<String, String, Uri>? = null
    ) {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            val specsMap = mutableMapOf<String, Any>()
            specsText.lines().forEach { line ->
                val idx = line.indexOf(":")
                if (idx > 0) {
                    specsMap[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
                }
            }
            val req = MachineCreateRequest(
                id = id?.trim()?.takeIf { it.isNotBlank() },
                name = name.trim(),
                category = category.trim(),
                manufacturer = manufacturer.trim(),
                modelNumber = modelNumber.trim(),
                serialNumber = serialNumber?.trim()?.takeIf { it.isNotBlank() },
                locationBay = locationBay?.trim()?.takeIf { it.isNotBlank() },
                description = description?.trim() ?: "",
                specifications = specsMap
            )
            val res = adminRepository.createMachine(req)
            if (res.isSuccess) {
                val created = res.getOrThrow()
                if (pendingAttachment != null) {
                    val (title, cat, uri) = pendingAttachment
                    adminRepository.uploadDocumentFromUri(
                        getApplication(), created.id, title, cat, "v1.0", uri
                    )
                }
                refreshAll()
                openQrModalForMachine(created)
                _uiState.value = _uiState.value.copy(
                    statusMessage = "Machine '${created.id}' saved and QR generated!"
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = res.exceptionOrNull()?.message ?: "Could not create machine."
                )
            }
        }
    }

    fun loadMachineForEdit(machineId: String) {
        viewModelScope.launch {
            val res = machineRepository.getMachineById(machineId)
            if (res.isSuccess) {
                _uiState.value = _uiState.value.copy(editingFullMachine = res.getOrThrow())
            } else {
                _uiState.value = _uiState.value.copy(error = res.exceptionOrNull()?.message ?: "Could not load machine details.")
            }
        }
    }

    fun closeEditModal() {
        _uiState.value = _uiState.value.copy(editingFullMachine = null)
    }

    fun updateMachine(
        machineId: String,
        name: String,
        category: String,
        manufacturer: String,
        model: String,
        serial: String?,
        bay: String,
        desc: String,
        specsText: String,
        status: String
    ) {
        viewModelScope.launch {
            val specsMap = mutableMapOf<String, Any>()
            specsText.lines().forEach { line ->
                val idx = line.indexOf(":")
                if (idx > 0) {
                    specsMap[line.substring(0, idx).trim()] = line.substring(idx + 1).trim()
                }
            }
            val res = adminRepository.updateMachine(
                machineId,
                MachineUpdateRequest(
                    name = name.trim(),
                    category = category.trim().takeIf { it.isNotBlank() },
                    manufacturer = manufacturer.trim().takeIf { it.isNotBlank() },
                    modelNumber = model.trim(),
                    serialNumber = serial?.trim()?.takeIf { it.isNotBlank() },
                    locationBay = bay.trim(),
                    description = desc.trim(),
                    specifications = specsMap.takeIf { it.isNotEmpty() },
                    operatingStatus = status.trim().uppercase(),
                    isActive = true
                )
            )
            _uiState.value = _uiState.value.copy(editingFullMachine = null)
            if (res.isSuccess) {
                _uiState.value = _uiState.value.copy(statusMessage = "Updated '$machineId'.")
                refreshAll()
            } else {
                _uiState.value = _uiState.value.copy(error = res.exceptionOrNull()?.message)
            }
        }
    }

    fun mergeMachineSpecs(machineId: String, specKey: String, specValue: String) {
        viewModelScope.launch {
            val currentRes = machineRepository.getMachineById(machineId)
            val merged = (currentRes.getOrNull()?.specifications ?: emptyMap()).toMutableMap()
            merged[specKey.trim()] = specValue.trim()
            val res = adminRepository.updateMachine(machineId, MachineUpdateRequest(specifications = merged))
            if (res.isSuccess) {
                _uiState.value = _uiState.value.copy(statusMessage = "Updated specification '$specKey' on $machineId.")
                refreshAll()
            } else {
                _uiState.value = _uiState.value.copy(error = res.exceptionOrNull()?.message)
            }
        }
    }

    fun addMaintenanceRecord(
        machineId: String,
        faultTitle: String,
        actionTaken: String,
        techName: String,
        downtimeMinutes: Int,
        replacedPartsCsv: String,
        notes: String?
    ) {
        viewModelScope.launch {
            val parts = replacedPartsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
            val res = maintenanceRepository.createMaintenanceRecord(
                MaintenanceRecordCreate(
                    machineId = machineId,
                    faultTitle = faultTitle.trim(),
                    actionTaken = actionTaken.trim(),
                    replacedParts = parts,
                    technicianName = techName.trim().ifBlank { "Administrator" },
                    downtimeMinutes = downtimeMinutes,
                    status = "RESOLVED",
                    technicianNotes = notes?.trim()?.takeIf { it.isNotBlank() }
                )
            )
            if (res.isSuccess) _uiState.value = _uiState.value.copy(statusMessage = "Added maintenance log on $machineId.")
            else _uiState.value = _uiState.value.copy(error = res.exceptionOrNull()?.message)
        }
    }

    fun deactivateMachine(machineId: String) {
        viewModelScope.launch {
            val res = adminRepository.deactivateMachine(machineId)
            if (res.isSuccess) {
                _uiState.value = _uiState.value.copy(statusMessage = "Machine '$machineId' deactivated.")
                refreshAll()
            } else {
                _uiState.value = _uiState.value.copy(error = res.exceptionOrNull()?.message)
            }
        }
    }

    fun deleteMachine(machineId: String) {
        viewModelScope.launch {
            val res = adminRepository.deleteMachine(machineId)
            if (res.isSuccess) {
                _uiState.value = _uiState.value.copy(statusMessage = "Machine '$machineId' deleted.")
                refreshAll()
            } else {
                _uiState.value = _uiState.value.copy(error = res.exceptionOrNull()?.message)
            }
        }
    }

    fun uploadDocument(machineId: String, title: String, category: String, version: String, uri: Uri) {
        _uiState.value = _uiState.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            val res = adminRepository.uploadDocumentFromUri(getApplication(), machineId, title, category, version, uri)
            if (res.isSuccess) {
                val d = res.getOrThrow()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    statusMessage = "Uploaded '${d.title}' (${d.version}, ${d.pageCount} pgs) and indexed for AI RAG!"
                )
                refreshAll()
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = res.exceptionOrNull()?.message ?: "Upload failed."
                )
            }
        }
    }

    fun openQrModal(machineId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isQrBusy = true, qrBitmap = null)
            val mRes = machineRepository.getMachineById(machineId)
            val machine = mRes.getOrNull()
            if (machine != null) {
                openQrModalForMachine(machine)
            } else {
                // Might be inactive; still fetch QR image by ID
                val pngRes = adminRepository.fetchQrPngBytes(machineId)
                val bmp = pngRes.getOrNull()?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                _uiState.value = _uiState.value.copy(
                    isQrBusy = false,
                    qrBitmap = bmp,
                    error = if (bmp == null) "Could not load QR image." else null
                )
            }
        }
    }

    private fun openQrModalForMachine(machine: Machine) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(qrDialogMachine = machine, isQrBusy = true)
            val pngRes = adminRepository.fetchQrPngBytes(machine.id)
            val bmp = pngRes.getOrNull()?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
            _uiState.value = _uiState.value.copy(qrBitmap = bmp, isQrBusy = false)
        }
    }

    fun closeQrModal() {
        _uiState.value = _uiState.value.copy(qrDialogMachine = null, qrBitmap = null)
    }

    fun regenerateQr(machineId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isQrBusy = true)
            val res = adminRepository.regenerateQr(machineId)
            if (res.isSuccess) {
                openQrModalForMachine(res.getOrThrow())
                _uiState.value = _uiState.value.copy(statusMessage = "QR regenerated! Previous QR invalidated.")
                refreshAll()
            } else {
                _uiState.value = _uiState.value.copy(isQrBusy = false, error = res.exceptionOrNull()?.message)
            }
        }
    }

    fun deactivateQr(machineId: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isQrBusy = true)
            val res = adminRepository.deactivateQr(machineId)
            if (res.isSuccess) {
                _uiState.value = _uiState.value.copy(
                    isQrBusy = false,
                    qrDialogMachine = res.getOrThrow(),
                    statusMessage = "QR tag deactivated."
                )
                refreshAll()
            } else {
                _uiState.value = _uiState.value.copy(isQrBusy = false, error = res.exceptionOrNull()?.message)
            }
        }
    }

    fun addComponent(machineId: String, name: String, partNumber: String) {
        viewModelScope.launch {
            val res = adminRepository.addComponent(machineId, ComponentCreateRequest(name, partNumber))
            if (res.isSuccess) _uiState.value = _uiState.value.copy(statusMessage = "Added component '$name'.")
            else _uiState.value = _uiState.value.copy(error = res.exceptionOrNull()?.message)
        }
    }

    fun addSparePart(machineId: String, name: String, partNumber: String, qty: Int, cost: Double) {
        viewModelScope.launch {
            val res = adminRepository.addSparePart(
                machineId, SparePartCreateRequest(name, partNumber, inStockQty = qty, unitCost = cost)
            )
            if (res.isSuccess) _uiState.value = _uiState.value.copy(statusMessage = "Added spare part '$partNumber'.")
            else _uiState.value = _uiState.value.copy(error = res.exceptionOrNull()?.message)
        }
    }

    fun addFaultGuide(machineId: String, code: String, title: String, symptom: String, cause: String, step: String, safety: String) {
        viewModelScope.launch {
            val res = adminRepository.createTroubleshootingGuide(
                TroubleshootingGuideCreate(
                    machineId = machineId,
                    faultCode = code,
                    title = title,
                    symptom = symptom,
                    rootCauses = cause.split(";").map { it.trim() }.filter { it.isNotBlank() },
                    inspectionSteps = step.split(";").map { it.trim() }.filter { it.isNotBlank() },
                    safetyPrecautions = safety.split(";").map { it.trim() }.filter { it.isNotBlank() }
                )
            )
            if (res.isSuccess) _uiState.value = _uiState.value.copy(statusMessage = "Added fault record '$code'.")
            else _uiState.value = _uiState.value.copy(error = res.exceptionOrNull()?.message)
        }
    }

    fun createUser(username: String, email: String, password: String, fullName: String, role: String) {
        viewModelScope.launch {
            val res = adminRepository.createUser(UserCreateRequest(username, email, password, fullName, role))
            if (res.isSuccess) {
                _uiState.value = _uiState.value.copy(statusMessage = "Account created for $username.")
                refreshAll()
            } else {
                _uiState.value = _uiState.value.copy(error = res.exceptionOrNull()?.message)
            }
        }
    }

    fun toggleUserActive(userId: String, active: Boolean) {
        viewModelScope.launch {
            val res = adminRepository.toggleUserActive(userId, active)
            if (res.isSuccess) refreshAll()
            else _uiState.value = _uiState.value.copy(error = res.exceptionOrNull()?.message)
        }
    }

    fun clearNotices() {
        _uiState.value = _uiState.value.copy(error = null, statusMessage = null)
    }
}

