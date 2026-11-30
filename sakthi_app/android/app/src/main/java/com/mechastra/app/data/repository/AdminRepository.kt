package com.mechastra.app.data.repository

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.mechastra.app.data.model.*
import com.mechastra.app.data.remote.ApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

class AdminRepository {

    suspend fun createMachine(request: MachineCreateRequest): Result<Machine> = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.service.createMachine(request)
            if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
            else Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Failed to create machine.")))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateMachine(machineId: String, update: MachineUpdateRequest): Result<Machine> =
        withContext(Dispatchers.IO) {
            try {
                val res = ApiClient.service.updateMachine(machineId, update)
                if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
                else Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Update failed.")))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun deactivateMachine(machineId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.service.deactivateMachine(machineId)
            if (res.isSuccessful) Result.success(Unit)
            else Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Deactivation failed.")))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteMachine(machineId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.service.deleteMachine(machineId)
            if (res.isSuccessful) {
                com.mechastra.app.data.local.LocalPlantDb.getInstance(
                    com.mechastra.app.MechastraApplication.appContext
                ).deleteMachineLocal(machineId)
                Result.success(Unit)
            } else Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Delete failed.")))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun regenerateQr(machineId: String): Result<Machine> = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.service.regenerateQr(machineId)
            if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
            else Result.failure(Exception(parseApiError(res.errorBody()?.string(), "QR regeneration failed.")))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deactivateQr(machineId: String): Result<Machine> = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.service.deactivateQr(machineId)
            if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
            else Result.failure(Exception(parseApiError(res.errorBody()?.string(), "QR deactivation failed.")))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchQrPngBytes(machineId: String): Result<ByteArray> = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.service.downloadQrImage(machineId)
            if (res.isSuccessful && res.body() != null) Result.success(res.body()!!.bytes())
            else Result.failure(Exception("Could not load QR image."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun uploadDocumentFromUri(
        context: Context,
        machineId: String,
        title: String,
        category: String,
        version: String,
        uri: Uri,
        notes: String? = null
    ): Result<TechnicalDocument> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri) ?: "application/pdf"
            var fileName = "document.pdf"
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIndex >= 0) {
                    fileName = cursor.getString(nameIndex) ?: fileName
                }
            }
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(Exception("Unable to read selected file."))

            val filePart = MultipartBody.Part.createFormData(
                "file",
                fileName,
                bytes.toRequestBody(mimeType.toMediaType())
            )
            val textPlain = "text/plain".toMediaType()
            val res = ApiClient.service.uploadDocument(
                machineId = machineId.toRequestBody(textPlain),
                title = title.toRequestBody(textPlain),
                category = category.toRequestBody(textPlain),
                version = version.toRequestBody(textPlain),
                file = filePart,
                extractedText = notes?.takeIf { it.isNotBlank() }?.toRequestBody(textPlain)
            )
            if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
            else Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Document upload failed.")))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addComponent(machineId: String, req: ComponentCreateRequest): Result<MachineComponent> =
        withContext(Dispatchers.IO) {
            try {
                val res = ApiClient.service.addComponent(machineId, req)
                if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
                else Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Failed to add component.")))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun addSparePart(machineId: String, req: SparePartCreateRequest): Result<SparePart> =
        withContext(Dispatchers.IO) {
            try {
                val res = ApiClient.service.addSparePart(machineId, req)
                if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
                else Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Failed to add spare part.")))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun createTroubleshootingGuide(req: TroubleshootingGuideCreate): Result<TroubleshootingGuide> =
        withContext(Dispatchers.IO) {
            try {
                val res = ApiClient.service.createTroubleshootingGuide(req)
                if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
                else Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Failed to add fault guide.")))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun listUsers(): Result<List<UserAccount>> = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.service.listUsers()
            if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
            else Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Failed to load accounts.")))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createUser(req: UserCreateRequest): Result<UserAccount> = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.service.createUser(req)
            if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
            else Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Failed to create account.")))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleUserActive(userId: String, active: Boolean): Result<UserAccount> = withContext(Dispatchers.IO) {
        try {
            val res = ApiClient.service.updateUser(userId, mapOf("is_active" to active))
            if (res.isSuccessful && res.body() != null) Result.success(res.body()!!)
            else Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Update failed.")))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

