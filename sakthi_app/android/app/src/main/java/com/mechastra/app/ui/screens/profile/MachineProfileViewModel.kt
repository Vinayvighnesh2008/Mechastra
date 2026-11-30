package com.mechastra.app.ui.screens.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mechastra.app.data.model.Machine
import com.mechastra.app.data.model.MaintenanceRecord
import com.mechastra.app.data.model.TechnicalDocument
import com.mechastra.app.data.repository.MachineRepository
import com.mechastra.app.data.repository.MaintenanceRepository
import com.mechastra.app.util.TokenManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface MachineProfileUiState {
    object Loading : MachineProfileUiState
    data class Success(
        val machine: Machine,
        val documents: List<TechnicalDocument>,
        val maintenanceRecords: List<MaintenanceRecord>
    ) : MachineProfileUiState
    data class Error(val message: String) : MachineProfileUiState
}

class MachineProfileViewModel @JvmOverloads constructor(
    application: Application,
    private val machineRepository: MachineRepository = MachineRepository(),
    private val maintenanceRepository: MaintenanceRepository = MaintenanceRepository()
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<MachineProfileUiState>(MachineProfileUiState.Loading)
    val uiState: StateFlow<MachineProfileUiState> = _uiState.asStateFlow()

    fun loadMachineProfile(machineId: String) {
        _uiState.value = MachineProfileUiState.Loading
        viewModelScope.launch {
            val machineResult = machineRepository.getMachineById(machineId)
            if (machineResult.isSuccess) {
                val machine = machineResult.getOrThrow()
                TokenManager.recordRecentMachine(getApplication(), machine.id)
                val docResult = machineRepository.getMachineDocuments(machine.id)
                val histResult = maintenanceRepository.getMaintenanceRecords(machine.id)
                _uiState.value = MachineProfileUiState.Success(
                    machine = machine,
                    documents = docResult.getOrDefault(emptyList()),
                    maintenanceRecords = histResult.getOrDefault(emptyList())
                )
            } else {
                _uiState.value = MachineProfileUiState.Error(
                    machineResult.exceptionOrNull()?.message ?: "Failed to load machine profile."
                )
            }
        }
    }
}
