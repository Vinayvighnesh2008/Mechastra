package com.mechastra.app.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.mechastra.app.data.model.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.sqrt

class LocalPlantDb private constructor(private val appContext: Context) :
    SQLiteOpenHelper(appContext, DB_NAME, null, DB_VERSION) {

    private val gson = Gson()

    companion object {
        private const val DB_NAME = "mechastra_local_rag.db"
        private const val DB_VERSION = 2

        @Volatile
        private var instance: LocalPlantDb? = null

        fun getInstance(context: Context): LocalPlantDb {
            return instance ?: synchronized(this) {
                instance ?: LocalPlantDb(context.applicationContext).also { instance = it }
            }
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE machines (
                id TEXT PRIMARY KEY,
                qr_code TEXT UNIQUE NOT NULL,
                qr_token TEXT NOT NULL,
                qr_active INTEGER DEFAULT 1,
                name TEXT NOT NULL,
                category TEXT NOT NULL,
                manufacturer TEXT NOT NULL,
                model_number TEXT NOT NULL,
                serial_number TEXT,
                location_bay TEXT,
                installation_date TEXT,
                description TEXT,
                specifications_json TEXT,
                operating_limits_json TEXT,
                operating_status TEXT DEFAULT 'OPERATIONAL',
                health_score INTEGER DEFAULT 95,
                is_active INTEGER DEFAULT 1,
                is_demo_data INTEGER DEFAULT 1
            )
        """)

        db.execSQL("""
            CREATE TABLE components (
                id TEXT PRIMARY KEY,
                machine_id TEXT NOT NULL,
                name TEXT NOT NULL,
                part_number TEXT,
                specifications_json TEXT,
                status TEXT DEFAULT 'GOOD'
            )
        """)

        db.execSQL("""
            CREATE TABLE spare_parts (
                id TEXT PRIMARY KEY,
                machine_id TEXT NOT NULL,
                component_id TEXT,
                name TEXT NOT NULL,
                part_number TEXT NOT NULL,
                category TEXT DEFAULT 'MECHANICAL',
                lead_time_days INTEGER DEFAULT 3,
                in_stock_qty INTEGER DEFAULT 0,
                unit_cost REAL DEFAULT 0.0
            )
        """)

        db.execSQL("""
            CREATE TABLE documents (
                id TEXT PRIMARY KEY,
                machine_id TEXT NOT NULL,
                title TEXT NOT NULL,
                category TEXT NOT NULL,
                version TEXT DEFAULT 'v1.0',
                is_current INTEGER DEFAULT 1,
                asset_path TEXT NOT NULL,
                mime_type TEXT DEFAULT 'application/pdf',
                page_count INTEGER DEFAULT 1,
                last_updated TEXT
            )
        """)

        db.execSQL("""
            CREATE TABLE document_chunks (
                id TEXT PRIMARY KEY,
                document_id TEXT NOT NULL,
                machine_id TEXT NOT NULL,
                page_number INTEGER DEFAULT 1,
                section_header TEXT,
                content TEXT NOT NULL,
                embedding_json TEXT NOT NULL
            )
        """)

        db.execSQL("""
            CREATE TABLE troubleshooting_guides (
                id TEXT PRIMARY KEY,
                machine_id TEXT NOT NULL,
                fault_code TEXT NOT NULL,
                title TEXT NOT NULL,
                symptom TEXT NOT NULL,
                severity TEXT DEFAULT 'MEDIUM',
                root_causes_json TEXT,
                inspection_steps_json TEXT,
                safety_precautions_json TEXT,
                required_spares_json TEXT,
                source_doc_reference TEXT
            )
        """)

        db.execSQL("""
            CREATE TABLE maintenance_records (
                id TEXT PRIMARY KEY,
                machine_id TEXT NOT NULL,
                fault_title TEXT NOT NULL,
                action_taken TEXT NOT NULL,
                replaced_parts_json TEXT,
                technician_name TEXT NOT NULL,
                downtime_minutes INTEGER DEFAULT 0,
                status TEXT DEFAULT 'RESOLVED',
                technician_notes TEXT,
                date_performed TEXT NOT NULL
            )
        """)

        db.execSQL("""
            CREATE TABLE chat_sessions (
                id TEXT PRIMARY KEY,
                machine_id TEXT NOT NULL,
                title TEXT NOT NULL,
                language TEXT DEFAULT 'en',
                created_at TEXT NOT NULL,
                updated_at TEXT NOT NULL
            )
        """)

        db.execSQL("""
            CREATE TABLE chat_messages (
                id TEXT PRIMARY KEY,
                session_id TEXT NOT NULL,
                role TEXT NOT NULL,
                text TEXT NOT NULL,
                structured_json TEXT,
                has_image INTEGER DEFAULT 0,
                created_at TEXT NOT NULL
            )
        """)

        seedDemonstrationMachines(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        listOf(
            "chat_messages", "chat_sessions", "maintenance_records", "troubleshooting_guides",
            "document_chunks", "documents", "spare_parts", "components", "machines"
        ).forEach { db.execSQL("DROP TABLE IF EXISTS $it") }
        onCreate(db)
    }

    private fun seedDemonstrationMachines(db: SQLiteDatabase) {
        // Seed CNC001
        insertMachine(
            db, "CNC001", "mechastra://machine/CNC001?token=TKN-CNC001-SECURE", "TKN-CNC001-SECURE",
            "CNC Milling Machine", "CNC Milling", "ABC Industries (Demo)", "CNC-X500", "DEMO-CNC001-2026",
            "Bay 1 - Machining Shop (Demo)", "2024-02-15",
            "[DEMONSTRATION DATA] High-speed CNC vertical milling center equipped with 22.4 kW direct-drive spindle and 480V VFD.",
            mapOf("Spindle Speed" to "12,000 RPM", "Motor Power" to "22.4 kW (30 hp)", "Operating Voltage" to "480 VAC 3-Phase", "Spindle Taper" to "CAT 40"),
            mapOf("Max Motor Temp" to "65 C", "Max Vibration" to "1.8 mm/s RMS", "Min Chiller Flow" to "3.2 L/min"),
            "OPERATIONAL", 94
        )
        insertComponent(db, "CMP-CNC001-SPINDLE", "CNC001", "Main Spindle Motor Assembly", "CNC-SP-X500", "GOOD")
        insertComponent(db, "CMP-CNC001-COOL", "CNC001", "Spindle Chiller & Coolant Pump", "CNC-COOL-300", "GOOD")
        insertSpare(db, "SP-CNC001-BRG", "CNC001", "CMP-CNC001-SPINDLE", "Ceramic Angular Bearing Set 7014C", "DEMO-BRG-7014C", "MECHANICAL", 2, 6, 340.0)
        insertSpare(db, "SP-CNC001-BELT", "CNC001", "CMP-CNC001-SPINDLE", "Polyurethane Spindle Drive Belt", "DEMO-BELT-540HTD", "MECHANICAL", 1, 10, 85.0)
        insertSpare(db, "SP-CNC001-FLTR", "CNC001", "CMP-CNC001-COOL", "50-Micron Coolant Canister Filter", "DEMO-FLTR-50U", "CONSUMABLE", 1, 20, 28.5)

        insertDocWithChunks(
            db, "DOC-CNC001-MANUAL", "CNC001", "CNC-X500 Service & Overheating Manual (Demo)",
            "SERVICE_MANUAL", "v2.0", "sample_manuals/demo_cnc001_service_manual.pdf", "application/pdf", 3,
            listOf(
                Triple(1, "Section 1: Overview & Specifications",
                    "Machine Name: CNC Milling Machine (ID: CNC001, Model: CNC-X500, Manufacturer: ABC Industries). Main Spindle Motor Rated Power: 22.4 kW (30 hp), 12,000 RPM, CAT-40 taper. Electrical Supply: 480 VAC 3-Phase through Main Disconnect Q1 and Terminal Block TB1. Minimum chiller flow 3.2 L/min at 4.5 to 5.0 bar. Maximum stator motor temperature 65 C."),
                Triple(2, "Section 4.3: Spindle Motor Overheating Diagnostics (Error E-504)",
                    "Motor overheating alarm E-504 occurs when stator thermistor exceeds 65 C due to excessive thermal load or restricted cooling jacket flow. Primary causes: (1) Chiller coolant flow dropped below 3.2 L/min or clogged 50-micron filter (DEMO-FLTR-50U), (2) Radiator cooling fins blocked by oily swarf mist, (3) Degraded preload in Ceramic Spindle Bearing 7014C (DEMO-BRG-7014C) or loose drive belt (DEMO-BELT-540HTD). Safe inspection: check sight glass and chiller pressure gauge (4.8 bar). LOTO Step 1: Isolate 480V main breaker Q1 and wait 15 minutes for VFD capacitor discharge below 50V before opening panels."),
                Triple(3, "Section 6.2: Cabinet Wiring TB1 & Interlocks",
                    "Terminal Block TB1 feeds VFD-M1 Spindle Drive and Chiller Relay K12. 24 VDC safety interlock circuit on Terminal 104 connects E-Stop S1 and flow switch DI-16. Electrical checks must only be done by qualified electrical technicians after full LOTO.")
            )
        )
        insertDocWithChunks(
            db, "DOC-CNC001-WIRING", "CNC001", "CNC001 480V Cabinet & K12 Wiring Diagram (Demo)",
            "WIRING_DIAGRAM", "Rev 2.1", "sample_manuals/CNC001_wiring_diagram.png", "image/png", 1,
            listOf(
                Triple(1, "Wiring Diagram TB1/K12",
                    "480V 3-phase supply L1/L2/L3 Bus feeds Main Breaker Q1 -> Terminal Block TB1 -> VFD-M1. 24 VDC Interlock Relay K12 connects Terminal 104, E-Stop S1, and Chiller Flow Switch DI-16.")
            )
        )
        insertDocWithChunks(
            db, "DOC-CNC001-CAD", "CNC001", "Spindle Cartridge Cross-Section Drawing 2D (Demo)",
            "TECHNICAL_DRAWING", "v3.0", "sample_manuals/CNC001_cad_drawing.png", "image/png", 1,
            listOf(
                Triple(1, "Spindle Assembly 2D Blueprint",
                    "CAT-40 Spindle Cartridge cross section showing Upper & Lower Ceramic Bearing 7014C sets (Preload 420 N, TIR <= 0.002 mm) and cooling jacket circulation passages.")
            )
        )
        insertGuide(
            db, "TG-CNC001-01", "CNC001", "ERR-E504", "Spindle Motor Overheating (> 65 C)",
            "Spindle shuts down with alarm E-504 and motor thermistor temperature exceeds 65 C.", "HIGH",
            listOf("Restricted chiller coolant flow (< 3.2 L/min)", "Blocked radiator fins", "Bearing 7014C wear or belt slip"),
            listOf("Verify chiller flow gauge (4.8 bar).", "Apply LOTO at 480V breaker Q1 and wait 15 min for VFD discharge.", "Replace 50-micron filter (DEMO-FLTR-50U) and clean radiator with 2-bar dry air.", "Inspect Ceramic Bearing 7014C (DEMO-BRG-7014C) and belt (DEMO-BELT-540HTD)."),
            listOf("Apply Lockout/Tagout (LOTO) at 480V main disconnect Q1 before opening cabinet panels.", "Wait 15 minutes for VFD DC bus capacitor discharge below 50V.", "Electrical and bearing overhaul must only be performed by qualified maintenance technicians."),
            listOf("Ceramic Bearing 7014C (DEMO-BRG-7014C)", "50-Micron Filter (DEMO-FLTR-50U)", "Drive Belt (DEMO-BELT-540HTD)"),
            "CNC-X500 Service Manual (Demo), Page 2, Sec 4.3"
        )
        insertMaintenance(
            db, "MR-CNC001-01", "CNC001", "Quarterly Chiller Filter Replacement & Thermal Check",
            "Replaced 50-micron coolant filter and cleaned radiator coils; spindle peak temperature stabilized at 51 C.",
            listOf("DEMO-FLTR-50U"), "Rajesh Kumar", 60, "RESOLVED", "Operating normally within limits.", "2026-10-28 11:30"
        )

        // Seed HYD001
        insertMachine(
            db, "HYD001", "mechastra://machine/HYD001?token=TKN-HYD001-SECURE", "TKN-HYD001-SECURE",
            "Industrial Hydraulic Press", "Hydraulic Press", "Apex Heavy Machinery (Demo)", "HYD-800X", "DEMO-HYD001-2026",
            "Bay 2 - Heavy Stamping Line (Demo)", "2023-07-10",
            "[DEMONSTRATION DATA] 800-Ton dual-ram industrial hydraulic press with 75 kW axial piston pump and light curtains.",
            mapOf("Pressing Force" to "8,000 kN (800 Ton)", "Max Circuit Pressure" to "315 bar", "Motor Power" to "75 kW", "Oil Reservoir" to "1,200 Liters ISO VG 46"),
            mapOf("Max Hydraulic Temp" to "55 C", "Max Pressure" to "330 bar", "Light Curtain" to "Active Interlock"),
            "WARNING", 88
        )
        insertComponent(db, "CMP-HYD001-RAM", "HYD001", "Main Hydraulic Ram Cylinder", "HYD-CYL-800", "INSPECTION_REQUIRED")
        insertComponent(db, "CMP-HYD001-PUMP", "HYD001", "75kW Axial Piston Pump & Motor", "HYD-PMP-250", "GOOD")
        insertSpare(db, "SP-HYD001-SEAL", "HYD001", "CMP-HYD001-RAM", "High-Pressure Ram Seal Kit", "DEMO-SEAL-800P", "HYDRAULIC", 4, 3, 850.0)
        insertSpare(db, "SP-HYD001-VALVE", "HYD001", "CMP-HYD001-PUMP", "Proportional Relief Cartridge", "DEMO-VALVE-315", "HYDRAULIC", 5, 2, 620.0)
        insertDocWithChunks(
            db, "DOC-HYD001-MANUAL", "HYD001", "HYD-800X Hydraulic Overhaul Manual (Demo)",
            "SERVICE_MANUAL", "v1.0", "sample_manuals/demo_hyd001_service_manual.pdf", "application/pdf", 2,
            listOf(
                Triple(1, "Section 1: Press Specifications & Oil Limits",
                    "Industrial Hydraulic Press (HYD001, Model HYD-800X). Pressing force 800 Ton (8,000 kN) at 315 bar pressure. Oil Reservoir: 1,200 Liters ISO VG 46. Max oil temperature 55 C."),
                Triple(2, "Section 5.1: Ram Drift, Pressure Loss & Motor Overload (ERR-HYD12)",
                    "Ram creep or pressure drop under dwell load occurs from worn piston seal (DEMO-SEAL-800P) internal leakage or contaminated relief valve seat (DEMO-VALVE-315). 75 kW pump motor overheating occurs when hydraulic heat exchanger is fouled. SAFETY: Mechanically pin steel safety drop-bars in die space and bleed hydraulic accumulators to 0 bar before servicing.")
            )
        )
        insertGuide(
            db, "TG-HYD001-01", "HYD001", "ERR-HYD12", "Hydraulic Ram Creep & Pressure Drop",
            "Press slide creeps > 0.5 mm under dwell load or pressure drops below 280 bar.", "CRITICAL",
            listOf("Worn polyurethane ram seal kit (DEMO-SEAL-800P)", "Fouled relief valve seat (DEMO-VALVE-315)"),
            listOf("Insert steel safety drop-bars physically inside die space.", "Isolate electrical mains via LOTO and bleed accumulator to 0 bar.", "Inspect relief cartridge and replace Ram Seal Kit (DEMO-SEAL-800P)."),
            listOf("DANGER: Never enter die zone without mechanical safety drop-bars engaged.", "Verify 0 bar residual hydraulic gauge pressure prior to opening manifolds."),
            listOf("Ram Seal Kit (DEMO-SEAL-800P)", "Proportional Relief Cartridge (DEMO-VALVE-315)"),
            "HYD-800X Manual (Demo), Page 2, Sec 5.1"
        )
        insertMaintenance(
            db, "MR-HYD001-01", "HYD001", "Proportional Valve Flush & Oil Analysis",
            "Cleaned relief valve spool and performed 4-hour bypass filtration.",
            listOf("DEMO-VALVE-315"), "Rajesh Kumar", 150, "MONITORING", "Schedule seal replacement at next weekend PM.", "2026-10-20 15:00"
        )

        // Seed PUMP001
        insertMachine(
            db, "PUMP001", "mechastra://machine/PUMP001?token=TKN-PUMP001-SECURE", "TKN-PUMP001-SECURE",
            "Industrial Water Pump", "Centrifugal Pump", "HydroFlow Industrial (Demo)", "WP-450 Centrifugal", "DEMO-PUMP001-2026",
            "Bay 3 - Plant Cooling Station (Demo)", "2024-06-01",
            "[DEMONSTRATION DATA] 18.5 kW TEFC 415 VAC centrifugal cooling water pump delivering 450 L/min at 65m head.",
            mapOf("Rated Flow" to "450 L/min", "Rated Head" to "65 meters", "Drive Motor" to "18.5 kW 415 VAC 3-Phase", "Speed" to "1,450 RPM"),
            mapOf("Max Bearing Temp" to "70 C", "Max Vibration" to "2.2 mm/s RMS", "Discharge Pressure" to "4.5 - 6.0 bar"),
            "OPERATIONAL", 96
        )
        insertComponent(db, "CMP-PUMP001-MOTOR", "PUMP001", "18.5kW TEFC Electric Drive Motor", "HF-MTR-185", "GOOD")
        insertComponent(db, "CMP-PUMP001-SEAL", "PUMP001", "SiC Mechanical Shaft Seal", "HF-SEAL-P450", "GOOD")
        insertSpare(db, "SP-PUMP001-SEAL", "PUMP001", "CMP-PUMP001-SEAL", "Mechanical Seal Cartridge SiC", "DEMO-SEAL-P450", "HYDRAULIC", 2, 5, 210.0)
        insertSpare(db, "SP-PUMP001-BRG", "PUMP001", "CMP-PUMP001-MOTOR", "Deep Groove Bearing 6309-2Z", "DEMO-BRG-6309", "MECHANICAL", 1, 8, 65.0)
        insertDocWithChunks(
            db, "DOC-PUMP001-MANUAL", "PUMP001", "WP-450 Water Pump Service Manual (Demo)",
            "SERVICE_MANUAL", "v1.0", "sample_manuals/demo_pump001_service_manual.pdf", "application/pdf", 2,
            listOf(
                Triple(1, "Section 1: Water Pump Specifications",
                    "Industrial Water Pump (PUMP001, WP-450 Centrifugal). 450 L/min at 65m head, 18.5 kW TEFC 415 VAC motor at 1450 RPM."),
                Triple(2, "Section 3.4: Motor Overheating, Cavitation & Mechanical Seal Diagnostics",
                    "Motor overheating is caused by 415V phase imbalance, blocked motor fan shroud, or failing bearing 6309-2Z (DEMO-BRG-6309). Cavitation occurs from clogged suction strainer or low NPSH. Lockout/Tagout 415V starter panel and close suction/discharge valves before servicing SiC Mechanical Seal (DEMO-SEAL-P450).")
            )
        )
        insertGuide(
            db, "TG-PUMP001-01", "PUMP001", "ERR-PMP04", "Cavitation, Seal Leak & Motor Overload",
            "Cavitation rattle at pump casing, pressure hunting < 4.5 bar, or motor thermal overload.", "MEDIUM",
            listOf("Clogged suction strainer", "Worn SiC seal (DEMO-SEAL-P450)", "Failing motor bearing 6309-2Z (DEMO-BRG-6309)"),
            listOf("Check suction isolation valve and clean basket strainer.", "Apply 415V LOTO at MCC starter before removing coupling guard.", "Replace Mechanical Seal (DEMO-SEAL-P450) or Bearing 6309-2Z if > 70 C."),
            listOf("Apply LOTO on 415VAC starter breaker before touching coupling or motor.", "Close suction and discharge valves and drain casing prior to seal removal."),
            listOf("Mechanical Seal (DEMO-SEAL-P450)", "Deep Groove Bearing 6309-2Z (DEMO-BRG-6309)"),
            "WP-450 Manual (Demo), Page 2, Sec 3.4"
        )
        insertMaintenance(
            db, "MR-PUMP001-01", "PUMP001", "Laser Shaft Alignment & Strainer Clean",
            "Cleaned suction strainer and aligned coupling to 0.02 mm offset.",
            emptyList(), "Arjun Nair", 40, "RESOLVED", "Bearing temperature nominal at 41 C.", "2026-11-04 09:45"
        )
    }

    private fun insertMachine(
        db: SQLiteDatabase, id: String, qrCode: String, qrToken: String,
        name: String, cat: String, mfr: String, model: String, serial: String,
        bay: String, installDate: String, desc: String,
        specs: Map<String, Any>, limits: Map<String, Any>, status: String, health: Int
    ) {
        val cv = ContentValues().apply {
            put("id", id); put("qr_code", qrCode); put("qr_token", qrToken); put("qr_active", 1)
            put("name", name); put("category", cat); put("manufacturer", mfr); put("model_number", model)
            put("serial_number", serial); put("location_bay", bay); put("installation_date", installDate)
            put("description", desc); put("specifications_json", gson.toJson(specs))
            put("operating_limits_json", gson.toJson(limits)); put("operating_status", status)
            put("health_score", health); put("is_active", 1); put("is_demo_data", 1)
        }
        db.insert("machines", null, cv)
    }

    private fun insertComponent(db: SQLiteDatabase, id: String, mId: String, name: String, partNo: String, status: String) {
        val cv = ContentValues().apply {
            put("id", id); put("machine_id", mId); put("name", name); put("part_number", partNo); put("status", status)
        }
        db.insert("components", null, cv)
    }

    private fun insertSpare(db: SQLiteDatabase, id: String, mId: String, compId: String?, name: String, partNo: String, cat: String, lead: Int, stock: Int, cost: Double) {
        val cv = ContentValues().apply {
            put("id", id); put("machine_id", mId); put("component_id", compId); put("name", name)
            put("part_number", partNo); put("category", cat); put("lead_time_days", lead); put("in_stock_qty", stock); put("unit_cost", cost)
        }
        db.insert("spare_parts", null, cv)
    }

    private fun insertDocWithChunks(
        db: SQLiteDatabase, docId: String, mId: String, title: String, cat: String, ver: String,
        assetPath: String, mime: String, pages: Int, chunks: List<Triple<Int, String, String>>
    ) {
        val dcv = ContentValues().apply {
            put("id", docId); put("machine_id", mId); put("title", title); put("category", cat)
            put("version", ver); put("is_current", 1); put("asset_path", assetPath)
            put("mime_type", mime); put("page_count", pages); put("last_updated", "2026-11-11")
        }
        db.insert("documents", null, dcv)
        chunks.forEachIndexed { idx, (pageNo, header, body) ->
            val vec = computeEmbedding(body)
            val ccv = ContentValues().apply {
                put("id", "${docId}_CHK_$idx"); put("document_id", docId); put("machine_id", mId)
                put("page_number", pageNo); put("section_header", header); put("content", body)
                put("embedding_json", gson.toJson(vec))
            }
            db.insert("document_chunks", null, ccv)
        }
    }

    private fun insertGuide(
        db: SQLiteDatabase, id: String, mId: String, code: String, title: String, symptom: String,
        sev: String, causes: List<String>, steps: List<String>, safety: List<String>, spares: List<String>, ref: String
    ) {
        val cv = ContentValues().apply {
            put("id", id); put("machine_id", mId); put("fault_code", code); put("title", title)
            put("symptom", symptom); put("severity", sev)
            put("root_causes_json", gson.toJson(causes)); put("inspection_steps_json", gson.toJson(steps))
            put("safety_precautions_json", gson.toJson(safety)); put("required_spares_json", gson.toJson(spares))
            put("source_doc_reference", ref)
        }
        db.insert("troubleshooting_guides", null, cv)
    }

    private fun insertMaintenance(
        db: SQLiteDatabase, id: String, mId: String, title: String, action: String, parts: List<String>,
        tech: String, downtime: Int, status: String, notes: String, dateStr: String
    ) {
        val cv = ContentValues().apply {
            put("id", id); put("machine_id", mId); put("fault_title", title); put("action_taken", action)
            put("replaced_parts_json", gson.toJson(parts)); put("technician_name", tech)
            put("downtime_minutes", downtime); put("status", status); put("technician_notes", notes)
            put("date_performed", dateStr)
        }
        db.insert("maintenance_records", null, cv)
    }

    // --- Semantic Vector Math ---
    fun computeEmbedding(text: String, dim: Int = 384): FloatArray {
        val vec = FloatArray(dim)
        val tokens = text.lowercase().replace(Regex("[^a-z0-9\\s_-]"), " ").split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return vec
        tokens.forEachIndexed { idx, tok ->
            val h = ((tok.hashCode() % dim) + dim) % dim
            vec[h] += 1.0f + (1.0f / (idx + 1.0f))
            if (tok.length >= 3) {
                for (j in 0..tok.length - 3) {
                    val tri = tok.substring(j, j + 3)
                    val th = ((tri.hashCode() % dim) + dim) % dim
                    vec[th] += 0.35f
                }
            }
            if (idx > 0) {
                val bi = "${tokens[idx - 1]}_$tok"
                val bh = ((bi.hashCode() % dim) + dim) % dim
                vec[bh] += 0.65f
            }
        }
        var norm = 0f
        for (v in vec) norm += v * v
        val len = sqrt(norm)
        if (len > 0f) {
            for (i in vec.indices) vec[i] /= len
        }
        return vec
    }

    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        var dot = 0f
        var na = 0f
        var nb = 0f
        val size = minOf(a.size, b.size)
        for (i in 0 until size) {
            dot += a[i] * b[i]
            na += a[i] * a[i]
            nb += b[i] * b[i]
        }
        val denom = sqrt(na) * sqrt(nb)
        return if (denom > 0f) dot / denom else 0f
    }

    // --- Query Helpers ---
    fun getMachines(query: String? = null): List<MachineListItem> {
        val db = readableDatabase
        val list = mutableListOf<MachineListItem>()
        db.rawQuery("SELECT id, qr_code, qr_active, name, category, manufacturer, model_number, location_bay, operating_status, health_score, is_active, is_demo_data FROM machines WHERE is_active = 1", null).use { c ->
            while (c.moveToNext()) {
                val item = MachineListItem(
                    id = c.getString(0), qrCode = c.getString(1), qrActive = c.getInt(2) == 1,
                    name = c.getString(3), category = c.getString(4), manufacturer = c.getString(5),
                    modelNumber = c.getString(6), locationBay = c.getString(7),
                    operatingStatus = c.getString(8), healthScore = c.getInt(9),
                    isActive = c.getInt(10) == 1, isDemoData = c.getInt(11) == 1
                )
                if (query.isNullOrBlank() ||
                    item.id.contains(query, true) || item.name.contains(query, true) ||
                    item.manufacturer.contains(query, true) || item.category.contains(query, true)
                ) {
                    list.add(item)
                }
            }
        }
        return list
    }

    fun getMachineById(id: String): Machine? {
        val db = readableDatabase
        val mapType = object : TypeToken<Map<String, Any>>() {}.type
        db.rawQuery("SELECT id, qr_code, qr_token, qr_active, name, category, manufacturer, model_number, serial_number, location_bay, installation_date, description, specifications_json, operating_limits_json, operating_status, health_score, is_active, is_demo_data FROM machines WHERE UPPER(id) = UPPER(?) AND is_active = 1", arrayOf(id)).use { c ->
            if (!c.moveToFirst()) return null
            val mId = c.getString(0)
            val specs: Map<String, Any> = gson.fromJson(c.getString(12) ?: "{}", mapType) ?: emptyMap()
            val limits: Map<String, Any> = gson.fromJson(c.getString(13) ?: "{}", mapType) ?: emptyMap()
            return Machine(
                id = mId, qrCode = c.getString(1), qrToken = c.getString(2), qrActive = c.getInt(3) == 1,
                name = c.getString(4), category = c.getString(5), manufacturer = c.getString(6),
                modelNumber = c.getString(7), serialNumber = c.getString(8), locationBay = c.getString(9),
                installationDate = c.getString(10), description = c.getString(11),
                specifications = specs, operatingLimits = limits, operatingStatus = c.getString(14),
                healthScore = c.getInt(15), isActive = c.getInt(16) == 1, isDemoData = c.getInt(17) == 1,
                components = getComponents(mId), spareParts = getSpareParts(mId)
            )
        }
    }

    fun verifyMachineQr(rawPayload: String): Result<Machine> {
        val trimmed = rawPayload.trim()
        var extractedId = trimmed
        var token: String? = null
        if (trimmed.startsWith("mechastra://")) {
            val pathPart = trimmed.substringAfter("mechastra://machine/").substringBefore("?")
            extractedId = pathPart.trim('/')
            if (trimmed.contains("?token=")) {
                token = trimmed.substringAfter("?token=").substringBefore("&")
            }
        } else if (trimmed.contains(":")) {
            extractedId = trimmed.substringAfterLast(":").substringBefore("?")
        }
        val machine = getMachineById(extractedId) ?: return Result.failure(Exception("Unregistered or invalid QR code: '$trimmed'"))
        if (!machine.qrActive) return Result.failure(Exception("QR code for '${machine.id}' is deactivated."))
        if (token != null && token != machine.qrToken) return Result.failure(Exception("Revoked QR token for '${machine.id}'."))
        return Result.success(machine)
    }

    fun getComponents(machineId: String): List<MachineComponent> {
        val list = mutableListOf<MachineComponent>()
        readableDatabase.rawQuery("SELECT id, name, part_number, status FROM components WHERE UPPER(machine_id) = UPPER(?)", arrayOf(machineId)).use { c ->
            while (c.moveToNext()) {
                list.add(MachineComponent(c.getString(0), c.getString(1), c.getString(2), emptyMap(), c.getString(3)))
            }
        }
        return list
    }

    fun getSpareParts(machineId: String): List<SparePart> {
        val list = mutableListOf<SparePart>()
        readableDatabase.rawQuery("SELECT id, name, part_number, category, lead_time_days, in_stock_qty, unit_cost FROM spare_parts WHERE UPPER(machine_id) = UPPER(?)", arrayOf(machineId)).use { c ->
            while (c.moveToNext()) {
                list.add(SparePart(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getInt(4), c.getInt(5), c.getDouble(6)))
            }
        }
        return list
    }

    fun getDocuments(machineId: String, category: String? = null): List<TechnicalDocument> {
        val list = mutableListOf<TechnicalDocument>()
        readableDatabase.rawQuery("SELECT id, machine_id, title, category, version, is_current, asset_path, mime_type, page_count, last_updated FROM documents WHERE UPPER(machine_id) = UPPER(?) AND is_current = 1", arrayOf(machineId)).use { c ->
            while (c.moveToNext()) {
                val cat = c.getString(3)
                if (category.isNullOrBlank() || category == "ALL" || cat.equals(category, true)) {
                    list.add(
                        TechnicalDocument(
                            id = c.getString(0), machineId = c.getString(1), title = c.getString(2),
                            category = cat, version = c.getString(4), isCurrent = c.getInt(5) == 1,
                            filePath = c.getString(6), mimeType = c.getString(7),
                            pageCount = c.getInt(8), isDemoData = true, lastUpdated = c.getString(9)
                        )
                    )
                }
            }
        }
        return list
    }

    fun copyAssetDocToCache(doc: TechnicalDocument): File? {
        return try {
            val cacheDir = File(appContext.cacheDir, "mechastra_docs").apply { mkdirs() }
            val ext = when {
                doc.mimeType.contains("png") -> "png"
                doc.mimeType.contains("jpeg") || doc.mimeType.contains("jpg") -> "jpg"
                else -> "pdf"
            }
            val out = File(cacheDir, "${doc.id}_${doc.version.replace(" ", "_")}.$ext")
            if (out.exists() && out.length() > 0L) return out
            if (doc.filePath.startsWith("sample_manuals/")) {
                appContext.assets.open(doc.filePath).use { inp ->
                    out.outputStream().use { outStream -> inp.copyTo(outStream) }
                }
                out
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    data class StoredChunk(val docId: String, val docTitle: String, val pageNo: Int, val section: String, val content: String, val embedding: FloatArray)

    fun getCurrentChunks(machineId: String): List<StoredChunk> {
        val list = mutableListOf<StoredChunk>()
        val floatArrType = object : TypeToken<FloatArray>() {}.type
        readableDatabase.rawQuery("""
            SELECT c.document_id, d.title || ' (' || d.version || ')', c.page_number, c.section_header, c.content, c.embedding_json
            FROM document_chunks c
            JOIN documents d ON c.document_id = d.id
            WHERE UPPER(c.machine_id) = UPPER(?) AND d.is_current = 1
        """, arrayOf(machineId)).use { c ->
            while (c.moveToNext()) {
                val vec: FloatArray = gson.fromJson(c.getString(5), floatArrType) ?: FloatArray(384)
                list.add(StoredChunk(c.getString(0), c.getString(1), c.getInt(2), c.getString(3) ?: "General", c.getString(4), vec))
            }
        }
        return list
    }

    fun getTroubleshootingGuides(machineId: String): List<TroubleshootingGuide> {
        val list = mutableListOf<TroubleshootingGuide>()
        val listType = object : TypeToken<List<String>>() {}.type
        readableDatabase.rawQuery("SELECT id, machine_id, fault_code, title, symptom, severity, root_causes_json, inspection_steps_json, safety_precautions_json, required_spares_json, source_doc_reference FROM troubleshooting_guides WHERE UPPER(machine_id) = UPPER(?)", arrayOf(machineId)).use { c ->
            while (c.moveToNext()) {
                list.add(
                    TroubleshootingGuide(
                        id = c.getString(0), machineId = c.getString(1), faultCode = c.getString(2),
                        title = c.getString(3), symptom = c.getString(4), severity = c.getString(5),
                        rootCauses = gson.fromJson(c.getString(6) ?: "[]", listType) ?: emptyList(),
                        inspectionSteps = gson.fromJson(c.getString(7) ?: "[]", listType) ?: emptyList(),
                        safetyPrecautions = gson.fromJson(c.getString(8) ?: "[]", listType) ?: emptyList(),
                        requiredSpares = gson.fromJson(c.getString(9) ?: "[]", listType) ?: emptyList(),
                        sourceDocReference = c.getString(10)
                    )
                )
            }
        }
        return list
    }

    fun getMaintenanceRecords(machineId: String): List<MaintenanceRecord> {
        val list = mutableListOf<MaintenanceRecord>()
        val listType = object : TypeToken<List<String>>() {}.type
        readableDatabase.rawQuery("SELECT id, machine_id, fault_title, action_taken, replaced_parts_json, technician_name, downtime_minutes, status, technician_notes, date_performed FROM maintenance_records WHERE UPPER(machine_id) = UPPER(?) ORDER BY date_performed DESC", arrayOf(machineId)).use { c ->
            while (c.moveToNext()) {
                list.add(
                    MaintenanceRecord(
                        id = c.getString(0), machineId = c.getString(1), faultTitle = c.getString(2),
                        actionTaken = c.getString(3), replacedParts = gson.fromJson(c.getString(4) ?: "[]", listType) ?: emptyList(),
                        technicianName = c.getString(5), downtimeMinutes = c.getInt(6),
                        status = c.getString(7), technicianNotes = c.getString(8), datePerformed = c.getString(9)
                    )
                )
            }
        }
        return list
    }

    fun createMaintenanceRecord(req: MaintenanceRecordCreate): MaintenanceRecord {
        val now = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val recId = "MR-${UUID.randomUUID().toString().take(8).uppercase()}"
        val cv = ContentValues().apply {
            put("id", recId); put("machine_id", req.machineId); put("fault_title", req.faultTitle)
            put("action_taken", req.actionTaken); put("replaced_parts_json", gson.toJson(req.replacedParts))
            put("technician_name", req.technicianName); put("downtime_minutes", req.downtimeMinutes)
            put("status", req.status); put("technician_notes", req.technicianNotes); put("date_performed", now)
        }
        writableDatabase.insert("maintenance_records", null, cv)
        return MaintenanceRecord(recId, req.machineId, req.faultTitle, req.actionTaken, req.replacedParts, req.technicianName, req.downtimeMinutes, req.status, req.technicianNotes, now)
    }

    // --- Chat History Persistence in Local SQLite ---
    fun ensureChatSession(sessionId: String?, machineId: String, title: String, language: String): String {
        val now = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).format(Date())
        if (!sessionId.isNullOrBlank()) {
            readableDatabase.rawQuery("SELECT id FROM chat_sessions WHERE id = ?", arrayOf(sessionId)).use { c ->
                if (c.moveToFirst()) {
                    val upd = ContentValues().apply { put("updated_at", now) }
                    writableDatabase.update("chat_sessions", upd, "id = ?", arrayOf(sessionId))
                    return sessionId
                }
            }
        }
        val sid = sessionId ?: "SES-${UUID.randomUUID().toString().take(10).uppercase()}"
        val cv = ContentValues().apply {
            put("id", sid); put("machine_id", machineId)
            put("title", title.take(48).ifBlank { "$machineId Consultation" })
            put("language", language); put("created_at", now); put("updated_at", now)
        }
        writableDatabase.insert("chat_sessions", null, cv)
        return sid
    }

    fun saveChatMessage(sessionId: String, role: String, text: String, response: AiAskResponse? = null, hasImage: Boolean = false) {
        val now = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault()).format(Date())
        val cv = ContentValues().apply {
            put("id", "MSG-${UUID.randomUUID().toString().take(10).uppercase()}")
            put("session_id", sessionId); put("role", role); put("text", text)
            put("structured_json", response?.let { gson.toJson(it) })
            put("has_image", if (hasImage) 1 else 0); put("created_at", now)
        }
        writableDatabase.insert("chat_messages", null, cv)
    }

    fun getChatSessions(machineId: String): List<ChatSessionDto> {
        val list = mutableListOf<ChatSessionDto>()
        readableDatabase.rawQuery("SELECT id, machine_id, title, language, created_at, updated_at FROM chat_sessions WHERE UPPER(machine_id) = UPPER(?) ORDER BY updated_at DESC", arrayOf(machineId)).use { c ->
            while (c.moveToNext()) {
                list.add(ChatSessionDto(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5)))
            }
        }
        return list
    }

    fun getSessionMessages(sessionId: String): List<ChatMessageDto> {
        val list = mutableListOf<ChatMessageDto>()
        readableDatabase.rawQuery("SELECT id, session_id, role, text, structured_json, has_image, created_at FROM chat_messages WHERE session_id = ? ORDER BY created_at ASC", arrayOf(sessionId)).use { c ->
            while (c.moveToNext()) {
                val rawResp = c.getString(4)
                val parsed = rawResp?.let { runCatching { gson.fromJson(it, AiAskResponse::class.java) }.getOrNull() }
                list.add(ChatMessageDto(c.getString(0), c.getString(1), c.getString(2), c.getString(3), parsed, c.getInt(5) == 1, c.getString(6)))
            }
        }
        return list
    }

    fun clearChatSession(sessionId: String) {
        writableDatabase.delete("chat_messages", "session_id = ?", arrayOf(sessionId))
        writableDatabase.delete("chat_sessions", "id = ?", arrayOf(sessionId))
    }

    // --- Online -> Local Cache Sync Helpers (for Offline Disconnection Continuity) ---
    fun upsertMachineListFromServer(list: List<MachineListItem>) {
        val db = writableDatabase
        for (m in list) {
            val existing = getMachineById(m.id)
            if (existing == null) {
                val cv = ContentValues().apply {
                    put("id", m.id); put("qr_code", m.qrCode); put("qr_token", ""); put("qr_active", if (m.qrActive) 1 else 0)
                    put("name", m.name); put("category", m.category); put("manufacturer", m.manufacturer)
                    put("model_number", m.modelNumber); put("location_bay", m.locationBay)
                    put("operating_status", m.operatingStatus); put("health_score", m.healthScore)
                    put("is_active", if (m.isActive) 1 else 0); put("is_demo_data", if (m.isDemoData) 1 else 0)
                }
                db.insertWithOnConflict("machines", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }
        }
    }

    fun upsertMachineFromServer(m: Machine) {
        val db = writableDatabase
        val cv = ContentValues().apply {
            put("id", m.id); put("qr_code", m.qrCode); put("qr_token", m.qrToken); put("qr_active", if (m.qrActive) 1 else 0)
            put("name", m.name); put("category", m.category); put("manufacturer", m.manufacturer)
            put("model_number", m.modelNumber); put("serial_number", m.serialNumber)
            put("location_bay", m.locationBay); put("installation_date", m.installationDate)
            put("description", m.description ?: "")
            put("specifications_json", gson.toJson(m.specifications))
            put("operating_limits_json", gson.toJson(m.operatingLimits))
            put("operating_status", m.operatingStatus); put("health_score", m.healthScore)
            put("is_active", if (m.isActive) 1 else 0); put("is_demo_data", if (m.isDemoData) 1 else 0)
        }
        db.insertWithOnConflict("machines", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        m.components.forEach { c ->
            val ccv = ContentValues().apply {
                put("id", c.id); put("machine_id", m.id); put("name", c.name); put("part_number", c.partNumber); put("status", c.status)
            }
            db.insertWithOnConflict("components", null, ccv, SQLiteDatabase.CONFLICT_REPLACE)
        }
        upsertSparePartsFromServer(m.id, m.spareParts)
    }

    fun upsertSparePartsFromServer(machineId: String, spares: List<SparePart>) {
        val db = writableDatabase
        spares.forEach { sp ->
            val cv = ContentValues().apply {
                put("id", sp.id); put("machine_id", machineId); put("name", sp.name); put("part_number", sp.partNumber)
                put("category", sp.category); put("lead_time_days", sp.leadTimeDays); put("in_stock_qty", sp.inStockQty); put("unit_cost", sp.unitCost)
            }
            db.insertWithOnConflict("spare_parts", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    fun upsertDocumentsFromServer(machineId: String, docs: List<TechnicalDocument>) {
        val db = writableDatabase
        docs.forEach { d ->
            val cv = ContentValues().apply {
                put("id", d.id); put("machine_id", machineId); put("title", d.title); put("category", d.category)
                put("version", d.version); put("is_current", if (d.isCurrent) 1 else 0)
                put("asset_path", d.filePath ?: ""); put("mime_type", d.mimeType)
                put("page_count", d.pageCount); put("last_updated", d.lastUpdated)
            }
            db.insertWithOnConflict("documents", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    fun deleteMachineLocal(machineId: String) {
        val db = writableDatabase
        db.delete("document_chunks", "UPPER(machine_id) = UPPER(?)", arrayOf(machineId))
        db.delete("documents", "UPPER(machine_id) = UPPER(?)", arrayOf(machineId))
        db.delete("spare_parts", "UPPER(machine_id) = UPPER(?)", arrayOf(machineId))
        db.delete("components", "UPPER(machine_id) = UPPER(?)", arrayOf(machineId))
        db.delete("machines", "UPPER(id) = UPPER(?)", arrayOf(machineId))
    }
}

