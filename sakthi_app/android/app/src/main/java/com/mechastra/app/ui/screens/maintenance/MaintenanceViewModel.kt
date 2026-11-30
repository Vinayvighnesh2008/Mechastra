package com.mechastra.app.ui.screens.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mechastra.app.data.model.MaintenanceRecord
import com.mechastra.app.data.model.MaintenanceRecordCreate
import com.mechastra.app.data.repository.MaintenanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface MaintenanceUiState {
    object Loading : MaintenanceUiState
    data class Success(val records: List<MaintenanceRecord>) : MaintenanceUiState
    data class Error(val message: String) : MaintenanceUiState
}

class MaintenanceViewModel @JvmOverloads constructor(
    private val maintenanceRepository: MaintenanceRepository = MaintenanceRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<MaintenanceUiState>(MaintenanceUiState.Loading)
    val uiState: StateFlow<MaintenanceUiState> = _uiState.asStateFlow()

    private var currentMachineId: String = ""

    fun loadRecords(machineId: String) {
        currentMachineId = machineId
        _uiState.value = MaintenanceUiState.Loading
        viewModelScope.launch {
            val result = maintenanceRepository.getMaintenanceRecords(machineId)
            if (result.isSuccess) {
                _uiState.value = MaintenanceUiState.Success(result.getOrThrow())
            } else {
                _uiState.value = MaintenanceUiState.Error(
                    result.exceptionOrNull()?.message ?: "Failed to fetch maintenance history."
                )
            }
        }
    }

    fun submitMaintenanceRecord(
        faultTitle: String,
        actionTaken: String,
        technicianName: String,
        downtimeMinutes: Int,
        replacedParts: List<String>,
        technicianNotes: String?
    ) {
        viewModelScope.launch {
            val recordCreate = MaintenanceRecordCreate(
                machineId = currentMachineId,
                faultTitle = faultTitle,
                actionTaken = actionTaken,
                technicianName = technicianName,
                downtimeMinutes = downtimeMinutes,
                replacedParts = replacedParts,
                technicianNotes = technicianNotes
            )
            val result = maintenanceRepository.createMaintenanceRecord(recordCreate)
            if (result.isSuccess) {
                loadRecords(currentMachineId)
            }
        }
    }
}

