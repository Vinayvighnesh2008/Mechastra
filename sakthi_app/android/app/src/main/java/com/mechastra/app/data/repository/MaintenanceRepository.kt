package com.mechastra.app.data.repository

import com.mechastra.app.MechastraApplication
import com.mechastra.app.data.local.LocalPlantDb
import com.mechastra.app.data.model.MaintenanceRecord
import com.mechastra.app.data.model.MaintenanceRecordCreate
import com.mechastra.app.data.model.TroubleshootingGuide
import com.mechastra.app.data.remote.ApiClient
import com.mechastra.app.util.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

class MaintenanceRepository {

    private fun localDb(): LocalPlantDb = LocalPlantDb.getInstance(MechastraApplication.appContext)

    suspend fun getTroubleshootingGuides(machineId: String): Result<List<TroubleshootingGuide>> =
        withContext(Dispatchers.IO) {
            if (TokenManager.isOfflineMode) {
                return@withContext Result.success(localDb().getTroubleshootingGuides(machineId))
            }
            try {
                val response = ApiClient.service.getTroubleshootingGuides(machineId)
                if (response.isSuccessful && response.body() != null) {
                    TokenManager.markOnlineSuccess()
                    Result.success(response.body()!!)
                } else {
                    Result.failure(Exception(parseApiError(response.errorBody()?.string(), "Failed to load troubleshooting guides.")))
                }
            } catch (e: IOException) {
                TokenManager.markOfflineFallback()
                Result.success(localDb().getTroubleshootingGuides(machineId))
            } catch (e: Exception) {
                Result.failure(Exception("Backend connection error: ${e.message}"))
            }
        }

    suspend fun getMaintenanceRecords(machineId: String): Result<List<MaintenanceRecord>> =
        withContext(Dispatchers.IO) {
            if (TokenManager.isOfflineMode) {
                return@withContext Result.success(localDb().getMaintenanceRecords(machineId))
            }
            try {
                val response = ApiClient.service.getMaintenanceRecords(machineId)
                if (response.isSuccessful && response.body() != null) {
                    TokenManager.markOnlineSuccess()
                    Result.success(response.body()!!)
                } else {
                    Result.failure(Exception(parseApiError(response.errorBody()?.string(), "Failed to load maintenance history.")))
                }
            } catch (e: IOException) {
                TokenManager.markOfflineFallback()
                Result.success(localDb().getMaintenanceRecords(machineId))
            } catch (e: Exception) {
                Result.failure(Exception("Backend connection error: ${e.message}"))
            }
        }

    suspend fun createMaintenanceRecord(record: MaintenanceRecordCreate): Result<MaintenanceRecord> =
        withContext(Dispatchers.IO) {
            if (TokenManager.isOfflineMode) {
                return@withContext Result.success(localDb().createMaintenanceRecord(record))
            }
            try {
                val response = ApiClient.service.createMaintenanceRecord(record)
                if (response.isSuccessful && response.body() != null) {
                    TokenManager.markOnlineSuccess()
                    Result.success(response.body()!!)
                } else {
                    Result.failure(Exception(parseApiError(response.errorBody()?.string(), "Failed to save maintenance record.")))
                }
            } catch (e: IOException) {
                TokenManager.markOfflineFallback()
                Result.success(localDb().createMaintenanceRecord(record))
            } catch (e: Exception) {
                Result.failure(Exception("Backend connection error: ${e.message}"))
            }
        }
}
