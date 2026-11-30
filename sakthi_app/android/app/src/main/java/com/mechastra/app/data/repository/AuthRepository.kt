package com.mechastra.app.data.repository

import android.content.Context
import com.google.gson.JsonParser
import com.mechastra.app.data.model.*
import com.mechastra.app.data.remote.ApiClient
import com.mechastra.app.util.TokenManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun parseApiError(errorBody: String?, fallback: String): String {
    if (errorBody.isNullOrBlank()) return fallback
    return try {
        val obj = JsonParser.parseString(errorBody).asJsonObject
        obj.get("detail")?.asString ?: fallback
    } catch (_: Exception) {
        fallback
    }
}

class AuthRepository {

    suspend fun login(context: Context, username: String, password: String): Result<LoginResponse> =
        withContext(Dispatchers.IO) {
            try {
                val res = ApiClient.service.login(username.trim(), password)
                if (res.isSuccessful && res.body() != null) {
                    val body = res.body()!!
                    TokenManager.saveSession(
                        context = context,
                        token = body.accessToken,
                        userId = body.userId,
                        username = body.username,
                        fullName = body.fullName,
                        role = body.role,
                        mustChangePassword = body.mustChangePassword
                    )
                    Result.success(body)
                } else {
                    val err = parseApiError(res.errorBody()?.string(), "Invalid username or password.")
                    Result.failure(Exception(err))
                }
            } catch (e: Exception) {
                Result.failure(Exception("Cannot reach MECHASTRA server: ${e.message}"))
            }
        }

    suspend fun forgotPassword(usernameOrEmail: String, newPassword: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val res = ApiClient.service.forgotPassword(
                    ForgotPasswordRequest(usernameOrEmail.trim(), newPassword)
                )
                if (res.isSuccessful) {
                    Result.success("Password reset successfully.")
                } else {
                    Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Password reset failed.")))
                }
            } catch (e: Exception) {
                Result.failure(Exception("Server connection failed: ${e.message}"))
            }
        }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val res = ApiClient.service.changePassword(ChangePasswordRequest(currentPassword, newPassword))
                if (res.isSuccessful) Result.success("Password changed.")
                else Result.failure(Exception(parseApiError(res.errorBody()?.string(), "Failed to change password.")))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun checkServerHealth(): Boolean = withContext(Dispatchers.IO) {
        try {
            ApiClient.service.healthCheck().isSuccessful
        } catch (_: Exception) {
            false
        }
    }
}

