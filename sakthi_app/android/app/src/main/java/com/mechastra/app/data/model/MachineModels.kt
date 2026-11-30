package com.mechastra.app.data.model

import com.google.gson.annotations.SerializedName

data class Machine(
    val id: String,
    @SerializedName("qr_code") val qrCode: String,
    @SerializedName("qr_token") val qrToken: String = "",
    @SerializedName("qr_active") val qrActive: Boolean = true,
    val name: String,
    val category: String,
    val manufacturer: String,
    @SerializedName("model_number") val modelNumber: String,
    @SerializedName("serial_number") val serialNumber: String?,
    @SerializedName("location_bay") val locationBay: String?,
    @SerializedName("installation_date") val installationDate: String?,
    val description: String? = "",
    val specifications: Map<String, Any> = emptyMap(),
    @SerializedName("operating_limits") val operatingLimits: Map<String, Any> = emptyMap(),
    @SerializedName("operating_status") val operatingStatus: String = "OPERATIONAL",
    @SerializedName("health_score") val healthScore: Int = 95,
    @SerializedName("image_path") val imagePath: String? = null,
    @SerializedName("is_active") val isActive: Boolean = true,
    @SerializedName("is_demo_data") val isDemoData: Boolean = false,
    val components: List<MachineComponent> = emptyList(),
    @SerializedName("spare_parts") val spareParts: List<SparePart> = emptyList()
)

data class MachineCreateRequest(
    val id: String? = null,
    val name: String,
    val category: String,
    val manufacturer: String,
    @SerializedName("model_number") val modelNumber: String,
    @SerializedName("serial_number") val serialNumber: String? = null,
    @SerializedName("location_bay") val locationBay: String? = null,
    @SerializedName("installation_date") val installationDate: String? = null,
    val description: String? = "",
    val specifications: Map<String, Any> = emptyMap(),
    @SerializedName("operating_limits") val operatingLimits: Map<String, Any> = emptyMap()
)

data class MachineUpdateRequest(
    val name: String? = null,
    val category: String? = null,
    val manufacturer: String? = null,
    @SerializedName("model_number") val modelNumber: String? = null,
    @SerializedName("serial_number") val serialNumber: String? = null,
    @SerializedName("location_bay") val locationBay: String? = null,
    val description: String? = null,
    val specifications: Map<String, Any>? = null,
    @SerializedName("operating_limits") val operatingLimits: Map<String, Any>? = null,
    @SerializedName("operating_status") val operatingStatus: String? = null,
    @SerializedName("is_active") val isActive: Boolean? = null
)

data class MachineComponent(
    val id: String,
    val name: String,
    @SerializedName("part_number") val partNumber: String?,
    val specifications: Map<String, Any> = emptyMap(),
    val status: String = "GOOD"
)

data class ComponentCreateRequest(
    val name: String,
    @SerializedName("part_number") val partNumber: String? = null,
    val specifications: Map<String, Any> = emptyMap(),
    val status: String = "GOOD"
)

data class SparePart(
    val id: String,
    val name: String,
    @SerializedName("part_number") val partNumber: String,
    val category: String = "MECHANICAL",
    @SerializedName("lead_time_days") val leadTimeDays: Int = 3,
    @SerializedName("in_stock_qty") val inStockQty: Int = 0,
    @SerializedName("unit_cost") val unitCost: Double = 0.0
)

data class SparePartCreateRequest(
    val name: String,
    @SerializedName("part_number") val partNumber: String,
    val category: String = "MECHANICAL",
    @SerializedName("lead_time_days") val leadTimeDays: Int = 3,
    @SerializedName("in_stock_qty") val inStockQty: Int = 0,
    @SerializedName("unit_cost") val unitCost: Double = 0.0
)

data class MachineListItem(
    val id: String,
    @SerializedName("qr_code") val qrCode: String,
    @SerializedName("qr_active") val qrActive: Boolean = true,
    val name: String,
    val category: String,
    val manufacturer: String,
    @SerializedName("model_number") val modelNumber: String,
    @SerializedName("location_bay") val locationBay: String?,
    @SerializedName("operating_status") val operatingStatus: String,
    @SerializedName("health_score") val healthScore: Int,
    @SerializedName("image_path") val imagePath: String? = null,
    @SerializedName("is_active") val isActive: Boolean = true,
    @SerializedName("is_demo_data") val isDemoData: Boolean = false
)
