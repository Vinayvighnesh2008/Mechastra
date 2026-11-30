package com.mechastra.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.annotation.DrawableRes
import com.mechastra.app.R
import java.io.ByteArrayOutputStream

object AssetResources {

    @DrawableRes
    fun getFallbackMachineImageRes(machineId: String, category: String = ""): Int {
        return when {
            machineId.contains("HYD", ignoreCase = true) || category.contains("Hydraulic", ignoreCase = true) -> R.drawable.machine_hyd_press
            machineId.contains("PUMP", ignoreCase = true) || category.contains("Pump", ignoreCase = true) -> R.drawable.machine_pump
            machineId.contains("ROBOT", ignoreCase = true) -> R.drawable.machine_robot_weld
            else -> R.drawable.machine_cnc_mill
        }
    }

    @DrawableRes
    fun getFallbackDocumentImageRes(machineId: String, category: String): Int {
        return when (category.uppercase()) {
            "WIRING_DIAGRAM" -> R.drawable.manual_wiring_diagram
            "TECHNICAL_DRAWING" -> R.drawable.manual_cad_drawing
            else -> when {
                machineId.contains("HYD", ignoreCase = true) -> R.drawable.manual_service_hyd
                machineId.contains("ROBOT", ignoreCase = true) -> R.drawable.manual_service_robot
                else -> R.drawable.manual_service_cnc
            }
        }
    }

    fun encodeBitmapToBase64(bitmap: Bitmap, maxDim: Int = 960): String {
        val ratio = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height, 1.0f)
        val scaled = if (ratio < 1.0f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt().coerceAtLeast(1),
                (bitmap.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 84, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    fun decodeAndEncodeUriToBase64(context: Context, uri: Uri, maxDim: Int = 960): Pair<Bitmap?, String?> {
        return try {
            val stream = context.contentResolver.openInputStream(uri) ?: return null to null
            val bmp = stream.use { BitmapFactory.decodeStream(it) } ?: return null to null
            val b64 = encodeBitmapToBase64(bmp, maxDim)
            bmp to b64
        } catch (e: Exception) {
            null to null
        }
    }
}
