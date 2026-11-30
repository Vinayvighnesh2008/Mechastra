package com.mechastra.app.util

import android.content.Context
import android.os.Build

object Constants {
    const val EMULATOR_BASE_URL = "http://10.0.2.2:8000/api/v1/"
    const val DEFAULT_LAN_BASE_URL = "http://172.17.10.16:8000/api/v1/"
    const val USB_ADB_BASE_URL = "http://127.0.0.1:8000/api/v1/"

    fun isEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT ?: ""
        val model = Build.MODEL ?: ""
        val manufacturer = Build.MANUFACTURER ?: ""
        val brand = Build.BRAND ?: ""
        val device = Build.DEVICE ?: ""
        val product = Build.PRODUCT ?: ""
        return (fingerprint.startsWith("generic")
                || fingerprint.startsWith("unknown")
                || model.contains("google_sdk")
                || model.contains("Emulator")
                || model.contains("Android SDK built for x86")
                || manufacturer.contains("Genymotion")
                || (brand.startsWith("generic") && device.startsWith("generic"))
                || "google_sdk" == product)
    }

    // Physical phones default to the computer's LAN IPv4 (never 127.0.0.1 localhost)
    val DEFAULT_BASE_URL: String = if (isEmulator()) {
        EMULATOR_BASE_URL
    } else {
        DEFAULT_LAN_BASE_URL
    }

    var BASE_URL: String = DEFAULT_BASE_URL

    const val PREFS_NAME = "mechastra_prefs"
    const val KEY_BASE_URL = "custom_base_url"

    fun normalizeServerUrl(rawUrl: String): String {
        var cleaned = rawUrl.trim()
        if (cleaned.isBlank()) return DEFAULT_BASE_URL
        if (!cleaned.startsWith("http://") && !cleaned.startsWith("https://")) {
            cleaned = "http://$cleaned"
        }
        if (!cleaned.endsWith("/api/v1/") && !cleaned.endsWith("/api/v1")) {
            cleaned = cleaned.trimEnd('/') + "/api/v1/"
        } else if (!cleaned.endsWith("/")) {
            cleaned = "$cleaned/"
        }
        return cleaned
    }

    fun getDisplayHost(): String =
        BASE_URL.removePrefix("http://").removePrefix("https://").removeSuffix("api/v1/").trimEnd('/')

    fun initFromPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.getString(KEY_BASE_URL, null)?.let { saved ->
            if (saved.isNotBlank()) {
                BASE_URL = normalizeServerUrl(saved)
            }
        }
    }

    fun saveBaseUrl(context: Context, baseUrl: String) {
        val normalized = normalizeServerUrl(baseUrl)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_BASE_URL, normalized).apply()
        BASE_URL = normalized
    }
}
