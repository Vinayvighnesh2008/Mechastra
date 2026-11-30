package com.mechastra.app.data.model

import com.google.gson.annotations.SerializedName

data class TroubleshootingGuide(
    val id: String,
    @SerializedName("machine_id") val machineId: String,
    @SerializedName("fault_code") val faultCode: String,
    val title: String,
    val symptom: String,
    val severity: String = "MEDIUM",
    @SerializedName("root_causes") val rootCauses: List<String> = emptyList(),
    @SerializedName("inspection_steps") val inspectionSteps: List<String> = emptyList(),
    @SerializedName("safety_precautions") val safetyPrecautions: List<String> = emptyList(),
    @SerializedName("required_spares") val requiredSpares: List<String> = emptyList(),
    @SerializedName("source_doc_reference") val sourceDocReference: String? = null
)

data class MaintenanceRecord(
    val id: String,
    @SerializedName("machine_id") val machineId: String,
    @SerializedName("fault_title") val faultTitle: String,
    @SerializedName("action_taken") val actionTaken: String,
    @SerializedName("replaced_parts") val replacedParts: List<String> = emptyList(),
    @SerializedName("technician_name") val technicianName: String,
    @SerializedName("downtime_minutes") val downtimeMinutes: Int = 0,
    val status: String = "RESOLVED",
    @SerializedName("technician_notes") val technicianNotes: String? = null,
    @SerializedName("date_performed") val datePerformed: String
)

data class MaintenanceRecordCreate(
    @SerializedName("machine_id") val machineId: String,
    @SerializedName("fault_title") val faultTitle: String,
    @SerializedName("action_taken") val actionTaken: String,
    @SerializedName("replaced_parts") val replacedParts: List<String> = emptyList(),
    @SerializedName("technician_name") val technicianName: String,
    @SerializedName("downtime_minutes") val downtimeMinutes: Int = 0,
    val status: String = "RESOLVED",
    @SerializedName("technician_notes") val technicianNotes: String? = null
)

data class TroubleshootingGuideCreate(
    @SerializedName("machine_id") val machineId: String,
    @SerializedName("fault_code") val faultCode: String,
    val title: String,
    val symptom: String,
    val severity: String = "MEDIUM",
    @SerializedName("root_causes") val rootCauses: List<String> = emptyList(),
    @SerializedName("inspection_steps") val inspectionSteps: List<String> = emptyList(),
    @SerializedName("safety_precautions") val safetyPrecautions: List<String> = emptyList(),
    @SerializedName("required_spares") val requiredSpares: List<String> = emptyList(),
    @SerializedName("source_doc_reference") val sourceDocReference: String? = null
)

