package com.mechastra.app.ui.screens.spares

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mechastra.app.data.model.SparePart
import com.mechastra.app.data.repository.MachineRepository
import com.mechastra.app.theme.*
import com.mechastra.app.ui.components.IndustrialCard
import com.mechastra.app.ui.components.MechastraTopBar
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SparePartsUiState {
    object Loading : SparePartsUiState
    data class Success(val parts: List<SparePart>, val search: String = "") : SparePartsUiState
    data class Error(val message: String) : SparePartsUiState
}

class SparePartsViewModel @JvmOverloads constructor(
    private val repo: MachineRepository = MachineRepository()
) : ViewModel() {
    private val _uiState = MutableStateFlow<SparePartsUiState>(SparePartsUiState.Loading)
    val uiState: StateFlow<SparePartsUiState> = _uiState.asStateFlow()
    private var allParts: List<SparePart> = emptyList()

    fun load(machineId: String) {
        _uiState.value = SparePartsUiState.Loading
        viewModelScope.launch {
            val res = repo.getSpareParts(machineId)
            if (res.isSuccess) {
                allParts = res.getOrThrow()
                _uiState.value = SparePartsUiState.Success(allParts)
            } else {
                _uiState.value = SparePartsUiState.Error(res.exceptionOrNull()?.message ?: "Could not load spare parts.")
            }
        }
    }

    fun filter(query: String) {
        val filtered = if (query.isBlank()) allParts else allParts.filter {
            it.name.contains(query, true) || it.partNumber.contains(query, true) || it.category.contains(query, true)
        }
        _uiState.value = SparePartsUiState.Success(filtered, query)
    }
}

@Composable
fun SparePartsScreen(
    machineId: String,
    onNavigateBack: () -> Unit,
    viewModel: SparePartsViewModel = viewModel()
) {
    LaunchedEffect(machineId) { viewModel.load(machineId) }
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            MechastraTopBar(
                title = "Spare Parts BOM",
                subtitle = "Asset ID: $machineId",
                showBackButton = true,
                onBackClick = onNavigateBack
            )
        },
        containerColor = IndustrialBg
    ) { paddingValues ->
        when (val state = uiState) {
            is SparePartsUiState.Loading -> Box(Modifier.fillMaxSize().padding(paddingValues), Alignment.Center) {
                CircularProgressIndicator(color = SafetyOrange)
            }
            is SparePartsUiState.Error -> Box(Modifier.fillMaxSize().padding(paddingValues).padding(24.dp), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Warning, null, tint = StatusRed, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(10.dp))
                    Text(state.message, color = IndustrialTextSecondary)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { viewModel.load(machineId) }, colors = ButtonDefaults.buttonColors(containerColor = SafetyOrange)) {
                        Text("Retry", color = Color.White)
                    }
                }
            }
            is SparePartsUiState.Success -> {
                Column(Modifier.fillMaxSize().padding(paddingValues).padding(16.dp)) {
                    OutlinedTextField(
                        value = state.search,
                        onValueChange = viewModel::filter,
                        placeholder = { Text("Search spare parts or OEM part number...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    if (state.parts.isEmpty()) {
                        Box(Modifier.fillMaxSize(), Alignment.Center) {
                            Text("No spare parts registered for $machineId.", color = IndustrialTextSecondary)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(state.parts) { sp ->
                                IndustrialCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Icon(Icons.Default.Inventory2, null, tint = IndustrialNavy, modifier = Modifier.size(28.dp))
                                            Spacer(Modifier.width(12.dp))
                                            Column {
                                                Text(sp.name, fontWeight = FontWeight.Bold, color = IndustrialTextPrimary)
                                                Text("Part #: ${sp.partNumber} • ${sp.category}", fontSize = 12.sp, color = IndustrialTextSecondary)
                                                Text("Lead time: ${sp.leadTimeDays} days • Est. \$${sp.unitCost}", fontSize = 11.sp, color = IndustrialTextSecondary)
                                            }
                                        }
                                        val stockColor = when {
                                            sp.inStockQty <= 0 -> StatusRed
                                            sp.inStockQty <= 3 -> StatusAmber
                                            else -> StatusGreen
                                        }
                                        Surface(color = stockColor.copy(alpha = 0.14f), shape = androidx.compose.foundation.shape.RoundedCornerShape(6.dp)) {
                                            Text(
                                                text = if (sp.inStockQty > 0) "${sp.inStockQty} in stock" else "OUT OF STOCK",
                                                color = stockColor,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

