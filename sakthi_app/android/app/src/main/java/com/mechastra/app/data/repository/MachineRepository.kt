package com.mechastra.app.data.repository

import android.content.Context
import com.mechastra.app.MechastraApplication
import com.mechastra.app.data.local.LocalPlantDb
import com.mechastra.app.data.model.Machine
import com.mechastra.app.data.model.MachineListItem
import com.mechastra.app.data.model.SparePart
import com.mechastra.app.data.model.TechnicalDocument
import com.mechastra.app.data.remote.ApiClient
import com.mechastra.app.util.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

class MachineRepository {

    private fun localDb(): LocalPlantDb = LocalPlantDb.getInstance(MechastraApplication.appContext)

    suspend fun getMachines(query: String? = null, includeInactive: Boolean = false): Result<List<MachineListItem>> =
        withContext(Dispatchers.IO) {
            if (TokenManager.isOfflineMode) {
                return@withContext Result.success(localDb().getMachines(query))
            }
            try {
                val res = ApiClient.service.getMachines(query, includeInactive)
                if (res.isSuccessful && res.body() != null) {
                    TokenManager.markOnlineSuccess()
                    val list = res.body()!!
                    if (query.isNullOrBlank()) localDb().upsertMachineListFromServer(list)
                    Result.success(list)
                } else {
                    if (res.code() == 401 && !TokenManager.accessToken.isNullOrBlank()) {
                        TokenManager.handleUnauthorized(MechastraApplication.appContext)
                        return@withContext Result.failure(Exception("Session expired (401). Please sign in again."))
                    }
                    Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Failed to fetch machines.")))
                }
            } catch (e: IOException) {
                TokenManager.markOfflineFallback()
                Result.success(localDb().getMachines(query))
            } catch (e: Exception) {
                Result.failure(Exception("Backend connection error: ${e.message}"))
            }
        }

    suspend fun getMachineById(id: String): Result<Machine> = withContext(Dispatchers.IO) {
        if (TokenManager.isOfflineMode) {
            val local = localDb().getMachineById(id)
            return@withContext if (local != null) Result.success(local)
            else Result.failure(Exception("Machine '$id' not found in local plant database."))
        }
        try {
            val res = ApiClient.service.getMachineById(id)
            if (res.isSuccessful && res.body() != null) {
                TokenManager.markOnlineSuccess()
                val machine = res.body()!!
                localDb().upsertMachineFromServer(machine)
                Result.success(machine)
            } else {
                if (res.code() == 401 && !TokenManager.accessToken.isNullOrBlank()) {
                    TokenManager.handleUnauthorized(MechastraApplication.appContext)
                    return@withContext Result.failure(Exception("Session expired (401). Please sign in again."))
                }
                Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Machine '$id' not found.")))
            }
        } catch (e: IOException) {
            TokenManager.markOfflineFallback()
            val local = localDb().getMachineById(id)
            if (local != null) Result.success(local)
            else Result.failure(Exception("Backend unreachable and machine '$id' not found locally."))
        } catch (e: Exception) {
            Result.failure(Exception("Backend connection error: ${e.message}"))
        }
    }

    suspend fun getMachineByQr(qrCode: String): Result<Machine> = withContext(Dispatchers.IO) {
        if (TokenManager.isOfflineMode) {
            return@withContext localDb().verifyMachineQr(qrCode)
        }
        try {
            val res = ApiClient.service.verifyMachineQr(mapOf("qr_code" to qrCode.trim()))
            if (res.isSuccessful && res.body() != null) {
                TokenManager.markOnlineSuccess()
                val machine = res.body()!!
                localDb().upsertMachineFromServer(machine)
                Result.success(machine)
            } else {
                // Live server explicitly rejected QR (404/403): never fall back to local DB
                Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Invalid or unregistered QR code: '$qrCode'")))
            }
        } catch (e: IOException) {
            TokenManager.markOfflineFallback()
            localDb().verifyMachineQr(qrCode)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to verify QR with backend: ${e.message}"))
        }
    }

    suspend fun getMachineDocuments(
        machineId: String,
        category: String? = null,
        currentOnly: Boolean = true
    ): Result<List<TechnicalDocument>> = withContext(Dispatchers.IO) {
        if (TokenManager.isOfflineMode) {
            return@withContext Result.success(localDb().getDocuments(machineId, category))
        }
        try {
            val res = ApiClient.service.getMachineDocuments(machineId, category, currentOnly)
            if (res.isSuccessful && res.body() != null) {
                TokenManager.markOnlineSuccess()
                val docs = res.body()!!
                if (category.isNullOrBlank()) localDb().upsertDocumentsFromServer(machineId, docs)
                Result.success(docs)
            } else {
                Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Failed to fetch documents.")))
            }
        } catch (e: IOException) {
            TokenManager.markOfflineFallback()
            Result.success(localDb().getDocuments(machineId, category))
        } catch (e: Exception) {
            Result.failure(Exception("Backend connection error: ${e.message}"))
        }
    }

    suspend fun getSpareParts(machineId: String): Result<List<SparePart>> = withContext(Dispatchers.IO) {
        if (TokenManager.isOfflineMode) {
            return@withContext Result.success(localDb().getSpareParts(machineId))
        }
        try {
            val res = ApiClient.service.getSpareParts(machineId)
            if (res.isSuccessful && res.body() != null) {
                TokenManager.markOnlineSuccess()
                val spares = res.body()!!
                localDb().upsertSparePartsFromServer(machineId, spares)
                Result.success(spares)
            } else {
                Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Failed to load spare parts.")))
            }
        } catch (e: IOException) {
            TokenManager.markOfflineFallback()
            Result.success(localDb().getSpareParts(machineId))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadDocumentToCache(context: Context, doc: TechnicalDocument): Result<File> =
        withContext(Dispatchers.IO) {
            if (TokenManager.isOfflineMode) {
                val cached = localDb().copyAssetDocToCache(doc)
                return@withContext if (cached != null) Result.success(cached)
                else Result.failure(Exception("No cached or offline manual copy available for '${doc.title}'."))
            }
            try {
                val res = ApiClient.service.downloadDocument(doc.id)
                if (res.isSuccessful && res.body() != null) {
                    TokenManager.markOnlineSuccess()
                    val docsDir = File(context.cacheDir, "mechastra_docs").apply { mkdirs() }
                    val ext = when {
                        doc.mimeType.contains("png") -> "png"
                        doc.mimeType.contains("jpeg") || doc.mimeType.contains("jpg") -> "jpg"
                        else -> "pdf"
                    }
                    val target = File(docsDir, "${doc.id}_${doc.version.replace(" ", "_")}.$ext")
                    res.body()!!.byteStream().use { input ->
                        target.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    Result.success(target)
                } else {
                    Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Document file unavailable on server.")))
                }
            } catch (e: IOException) {
                TokenManager.markOfflineFallback()
                val cached = localDb().copyAssetDocToCache(doc)
                if (cached != null) Result.success(cached)
                else Result.failure(Exception("Backend unreachable and '${doc.title}' is not cached locally yet."))
            } catch (e: Exception) {
                Result.failure(Exception("Download failed: ${e.message}"))
            }
        }
}
