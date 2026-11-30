package com.mechastra.app.data.model

import com.google.gson.annotations.SerializedName

data class LoginResponse(
    @SerializedName("access_token") val accessToken: String,
    @SerializedName("token_type") val tokenType: String,
    @SerializedName("user_id") val userId: String,
    val username: String,
    val email: String?,
    @SerializedName("full_name") val fullName: String?,
    val role: String,
    @SerializedName("must_change_password") val mustChangePassword: Boolean = false
)

data class UserAccount(
    val id: String,
    val username: String,
    val email: String,
    @SerializedName("full_name") val fullName: String?,
    val role: String,
    @SerializedName("is_active") val isActive: Boolean = true,
    @SerializedName("must_change_password") val mustChangePassword: Boolean = false,
    @SerializedName("created_at") val createdAt: String? = null
)

data class UserCreateRequest(
    val username: String,
    val email: String,
    val password: String,
    @SerializedName("full_name") val fullName: String,
    val role: String = "technician"
)

data class ForgotPasswordRequest(
    @SerializedName("username_or_email") val usernameOrEmail: String,
    @SerializedName("new_password") val newPassword: String
)

data class ChangePasswordRequest(
    @SerializedName("current_password") val currentPassword: String,
    @SerializedName("new_password") val newPassword: String
)

