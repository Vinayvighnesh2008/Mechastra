package com.mechastra.app.ui.screens.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mechastra.app.data.model.Machine
import com.mechastra.app.data.model.MachineListItem
import com.mechastra.app.data.remote.ApiClient
import com.mechastra.app.data.repository.MachineRepository
import com.mechastra.app.util.Constants
import com.mechastra.app.util.TokenManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface HomeUiState {
    object Loading : HomeUiState
    data class Success(
        val activeMachine: Machine,
        val availableMachines: List<MachineListItem>,
        val recentMachines: List<MachineListItem>,
        val searchQuery: String = "",
        val serverUrl: String
    ) : HomeUiState
    data class Error(val message: String) : HomeUiState
}

class HomeViewModel @JvmOverloads constructor(
    application: Application,
    private val machineRepository: MachineRepository = MachineRepository()
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var currentMachineId: String = ""
    private var currentSearchQuery: String = ""
    private var allMachinesCache: List<MachineListItem> = emptyList()

    init {
        loadDashboardData()
    }

    fun loadDashboardData(preferredMachineId: String? = null) {
        _uiState.value = HomeUiState.Loading
        viewModelScope.launch {
            val listRes = machineRepository.getMachines(query = currentSearchQuery.takeIf { it.isNotBlank() })
            if (listRes.isFailure) {
                _uiState.value = HomeUiState.Error(
                    listRes.exceptionOrNull()?.message ?: "Failed to connect to MECHASTRA backend."
                )
                return@launch
            }

            val machines = listRes.getOrThrow()
            if (currentSearchQuery.isBlank()) {
                allMachinesCache = machines
            }

            val recentIds = TokenManager.getRecentMachines(getApplication())
            val targetId = preferredMachineId?.takeIf { it.isNotBlank() }
                ?: currentMachineId.takeIf { it.isNotBlank() }
                ?: recentIds.firstOrNull { id -> machines.any { it.id == id } }
                ?: machines.firstOrNull()?.id

            if (targetId == null) {
                _uiState.value = HomeUiState.Error("No active machines registered in database.")
                return@launch
            }

            val detailRes = machineRepository.getMachineById(targetId)
                .let { res -> if (res.isFailure && machines.isNotEmpty()) machineRepository.getMachineById(machines.first().id) else res }

            if (detailRes.isSuccess) {
                val active = detailRes.getOrThrow()
                currentMachineId = active.id
                TokenManager.recordRecentMachine(getApplication(), active.id)
                val recentObjects = TokenManager.getRecentMachines(getApplication())
                    .mapNotNull { rId -> allMachinesCache.firstOrNull { it.id == rId } }

                _uiState.value = HomeUiState.Success(
                    activeMachine = active,
                    availableMachines = machines,
                    recentMachines = recentObjects,
                    searchQuery = currentSearchQuery,
                    serverUrl = Constants.BASE_URL
                )
            } else {
                _uiState.value = HomeUiState.Error(
                    detailRes.exceptionOrNull()?.message ?: "Could not load active machine profile."
                )
            }
        }
    }

    fun onSearchQueryChanged(q: String) {
        currentSearchQuery = q
        val current = _uiState.value
        if (current is HomeUiState.Success) {
            val trimmed = q.trim().lowercase()
            val instantFiltered = if (trimmed.isBlank()) {
                allMachinesCache
            } else {
                allMachinesCache.filter {
                    it.id.lowercase().contains(trimmed) ||
                    it.name.lowercase().contains(trimmed) ||
                    it.manufacturer.lowercase().contains(trimmed) ||
                    it.category.lowercase().contains(trimmed)
                }
            }
            _uiState.value = current.copy(
                availableMachines = instantFiltered,
                searchQuery = q
            )
        }
        viewModelScope.launch {
            val res = machineRepository.getMachines(query = q.takeIf { it.isNotBlank() })
            val latest = _uiState.value
            if (res.isSuccess && latest is HomeUiState.Success && currentSearchQuery == q) {
                val list = res.getOrThrow()
                if (q.isBlank()) allMachinesCache = list
                _uiState.value = latest.copy(
                    availableMachines = list,
                    searchQuery = q
                )
            }
        }
    }

    fun switchActiveMachine(newMachineId: String) {
        currentMachineId = newMachineId
        currentSearchQuery = ""
        val current = _uiState.value
        if (current !is HomeUiState.Success) {
            loadDashboardData(newMachineId)
            return
        }
        viewModelScope.launch {
            val detailRes = machineRepository.getMachineById(newMachineId)
            if (detailRes.isSuccess) {
                val active = detailRes.getOrThrow()
                TokenManager.recordRecentMachine(getApplication(), active.id)
                val recentObjects = TokenManager.getRecentMachines(getApplication())
                    .mapNotNull { rId -> allMachinesCache.firstOrNull { it.id == rId } }
                val latest = _uiState.value
                if (latest is HomeUiState.Success) {
                    _uiState.value = latest.copy(
                        activeMachine = active,
                        availableMachines = allMachinesCache.ifEmpty { latest.availableMachines },
                        recentMachines = recentObjects,
                        searchQuery = ""
                    )
                }
            }
        }
    }

    fun updateServerUrl(newUrl: String) {
        ApiClient.updateBaseUrl(newUrl)
        Constants.saveBaseUrl(getApplication(), Constants.BASE_URL)
        loadDashboardData()
    }

    fun logout() {
        TokenManager.clearSession(getApplication())
    }
}
