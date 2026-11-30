package com.mechastra.app.ui.screens.qr

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mechastra.app.data.model.Machine
import com.mechastra.app.data.repository.MachineRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface QrScanUiState {
    object Scanning : QrScanUiState
    object Loading : QrScanUiState
    data class Success(val machine: Machine) : QrScanUiState
    data class Error(val message: String) : QrScanUiState
}

class QrScannerViewModel @JvmOverloads constructor(
    private val machineRepository: MachineRepository = MachineRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow<QrScanUiState>(QrScanUiState.Scanning)
    val uiState: StateFlow<QrScanUiState> = _uiState.asStateFlow()

    @Volatile
    private var hasScanned = false

    fun processQrCode(qrPayload: String) {
        if (hasScanned || qrPayload.isBlank()) return
        hasScanned = true
        _uiState.value = QrScanUiState.Loading

        viewModelScope.launch {
            val result = machineRepository.getMachineByQr(qrPayload)
            if (result.isSuccess) {
                _uiState.value = QrScanUiState.Success(result.getOrThrow())
            } else {
                _uiState.value = QrScanUiState.Error(
                    result.exceptionOrNull()?.message ?: "Unregistered or invalid machine QR code."
                )
            }
        }
    }

    fun resetScanner() {
        hasScanned = false
        _uiState.value = QrScanUiState.Scanning
    }
}

