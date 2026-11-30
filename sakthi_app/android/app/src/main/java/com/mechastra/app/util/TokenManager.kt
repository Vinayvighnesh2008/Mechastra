package com.mechastra.app.util

import android.content.Context
import android.content.SharedPreferences

object TokenManager {
    private const val PREF_AUTH = "mechastra_auth_session"
    private const val KEY_TOKEN = "jwt_access_token"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_USERNAME = "username"
    private const val KEY_FULL_NAME = "full_name"
    private const val KEY_ROLE = "user_role"
    private const val KEY_MUST_CHANGE_PWD = "must_change_password"
    private const val KEY_OFFLINE_MODE = "offline_mode"
    private const val KEY_RECENT_MACHINES = "recent_machine_ids"

    var accessToken: String? = null
        private set
    var userId: String? = null
        private set
    var username: String? = null
        private set
    var fullName: String? = null
        private set
    var role: String = "technician"
        private set
    var mustChangePassword: Boolean = false
        private set
    var isOfflineMode: Boolean = false
        private set
    var isUsingOfflineFallback: Boolean = false
        private set
    var sessionExpired: Boolean = false
        private set

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREF_AUTH, Context.MODE_PRIVATE)

    fun init(context: Context) {
        val p = prefs(context)
        accessToken = p.getString(KEY_TOKEN, null)
        userId = p.getString(KEY_USER_ID, null)
        username = p.getString(KEY_USERNAME, null)
        fullName = p.getString(KEY_FULL_NAME, null)
        role = p.getString(KEY_ROLE, "technician") ?: "technician"
        mustChangePassword = p.getBoolean(KEY_MUST_CHANGE_PWD, false)
        isOfflineMode = p.getBoolean(KEY_OFFLINE_MODE, false)
        isUsingOfflineFallback = false
        sessionExpired = false
    }

    fun saveSession(
        context: Context,
        token: String,
        userId: String,
        username: String,
        fullName: String?,
        role: String,
        mustChangePassword: Boolean
    ) {
        this.accessToken = token
        this.userId = userId
        this.username = username
        this.fullName = fullName
        this.role = role.lowercase()
        this.mustChangePassword = mustChangePassword
        this.isOfflineMode = false
        this.isUsingOfflineFallback = false
        this.sessionExpired = false

        prefs(context).edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_USER_ID, userId)
            .putString(KEY_USERNAME, username)
            .putString(KEY_FULL_NAME, fullName)
            .putString(KEY_ROLE, this.role)
            .putBoolean(KEY_MUST_CHANGE_PWD, mustChangePassword)
            .putBoolean(KEY_OFFLINE_MODE, false)
            .apply()
    }

    fun enterOfflineMode(context: Context) {
        this.accessToken = null
        this.userId = "offline-technician"
        this.username = "offline"
        this.fullName = "Offline Technician"
        this.role = "technician"
        this.mustChangePassword = false
        this.isOfflineMode = true
        this.isUsingOfflineFallback = false
        this.sessionExpired = false

        prefs(context).edit()
            .remove(KEY_TOKEN)
            .putString(KEY_USER_ID, this.userId)
            .putString(KEY_USERNAME, this.username)
            .putString(KEY_FULL_NAME, this.fullName)
            .putString(KEY_ROLE, this.role)
            .putBoolean(KEY_MUST_CHANGE_PWD, false)
            .putBoolean(KEY_OFFLINE_MODE, true)
            .apply()
    }

    fun markOnlineSuccess() {
        isUsingOfflineFallback = false
        sessionExpired = false
    }

    fun markOfflineFallback() {
        isUsingOfflineFallback = true
    }

    fun handleUnauthorized(context: Context) {
        sessionExpired = true
        clearSession(context, preserveExpiredFlag = true)
    }

    fun clearSession(context: Context, preserveExpiredFlag: Boolean = false) {
        accessToken = null
        userId = null
        username = null
        fullName = null
        role = "technician"
        mustChangePassword = false
        isOfflineMode = false
        isUsingOfflineFallback = false
        if (!preserveExpiredFlag) {
            sessionExpired = false
        }
        prefs(context).edit()
            .remove(KEY_TOKEN)
            .remove(KEY_USER_ID)
            .remove(KEY_USERNAME)
            .remove(KEY_FULL_NAME)
            .remove(KEY_ROLE)
            .remove(KEY_MUST_CHANGE_PWD)
            .remove(KEY_OFFLINE_MODE)
            .apply()
    }

    fun isLoggedIn(): Boolean = !accessToken.isNullOrBlank() || isOfflineMode
    fun isEffectivelyOffline(): Boolean = isOfflineMode || isUsingOfflineFallback
    fun isAdmin(): Boolean = role.equals("admin", ignoreCase = true) && !isOfflineMode

    fun recordRecentMachine(context: Context, machineId: String) {
        val current = getRecentMachines(context).toMutableList()
        current.removeAll { it.equals(machineId, ignoreCase = true) }
        current.add(0, machineId)
        val trimmed = current.take(5)
        prefs(context).edit().putString(KEY_RECENT_MACHINES, trimmed.joinToString(",")).apply()
    }

    fun getRecentMachines(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_RECENT_MACHINES, "") ?: ""
        return raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }
}

