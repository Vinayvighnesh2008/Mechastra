package com.mechastra.app.data.model

import com.google.gson.annotations.SerializedName

enum class DocumentCategory(val label: String) {
    ALL("All"),
    SERVICE_MANUAL("Service Manuals"),
    TECHNICAL_DRAWING("Technical Drawings"),
    WIRING_DIAGRAM("Wiring Diagrams"),
    SPARE_PARTS_RECORD("Spare-Part Records"),
    MAINTENANCE_DOC("Maintenance Docs"),
    MACHINE_IMAGE("Machine Images")
}

data class TechnicalDocument(
    val id: String,
    @SerializedName("machine_id") val machineId: String,
    val title: String,
    val category: String,
    val version: String = "v1.0",
    @SerializedName("is_current") val isCurrent: Boolean = true,
    @SerializedName("supersedes_document_id") val supersedesDocumentId: String? = null,
    @SerializedName("file_path") val filePath: String,
    @SerializedName("file_size_bytes") val fileSizeBytes: Long = 0,
    @SerializedName("mime_type") val mimeType: String = "application/pdf",
    @SerializedName("page_count") val pageCount: Int = 1,
    @SerializedName("is_demo_data") val isDemoData: Boolean = false,
    @SerializedName("last_updated") val lastUpdated: String? = null
)
