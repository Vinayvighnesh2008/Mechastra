package com.mechastra.app.ui.screens.troubleshooting

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mechastra.app.data.model.TroubleshootingGuide
import com.mechastra.app.data.repository.MaintenanceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface TroubleshootingUiState {
    object Loading : TroubleshootingUiState
    data class Success(val guides: List<TroubleshootingGuide>) : TroubleshootingUiState
    data class Error(val message: String) : TroubleshootingUiState
}

class TroubleshootingViewModel @JvmOverloads constructor(
    private val maintenanceRepository: MaintenanceRepository = MaintenanceRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<TroubleshootingUiState>(TroubleshootingUiState.Loading)
    val uiState: StateFlow<TroubleshootingUiState> = _uiState.asStateFlow()

    fun loadGuides(machineId: String) {
        _uiState.value = TroubleshootingUiState.Loading
        viewModelScope.launch {
            val result = maintenanceRepository.getTroubleshootingGuides(machineId)
            if (result.isSuccess) {
                _uiState.value = TroubleshootingUiState.Success(result.getOrThrow())
            } else {
                _uiState.value = TroubleshootingUiState.Error(
                    result.exceptionOrNull()?.message ?: "Failed to load troubleshooting guides."
                )
            }
        }
    }
}

