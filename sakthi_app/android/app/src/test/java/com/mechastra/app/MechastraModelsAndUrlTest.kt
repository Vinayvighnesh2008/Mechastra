package com.mechastra.app

import android.app.Application
import com.google.gson.Gson
import com.mechastra.app.data.model.AiAskResponse
import com.mechastra.app.data.model.Machine
import com.mechastra.app.data.remote.ApiClient
import com.mechastra.app.ui.screens.admin.AdminViewModel
import com.mechastra.app.ui.screens.ai.AiAssistantViewModel
import com.mechastra.app.ui.screens.auth.LoginViewModel
import com.mechastra.app.ui.screens.home.HomeViewModel
import com.mechastra.app.ui.screens.maintenance.MaintenanceViewModel
import com.mechastra.app.ui.screens.manuals.ManualsViewModel
import com.mechastra.app.ui.screens.profile.MachineProfileViewModel
import com.mechastra.app.ui.screens.qr.QrScannerViewModel
import com.mechastra.app.ui.screens.spares.SparePartsViewModel
import com.mechastra.app.ui.screens.troubleshooting.TroubleshootingViewModel
import com.mechastra.app.util.Constants
import org.junit.Assert.*
import org.junit.Test

class MechastraModelsAndUrlTest {

    @Test
    fun `api client formats custom host IP cleanly`() {
        ApiClient.updateBaseUrl("192.168.1.45:8000")
        assertEquals("http://192.168.1.45:8000/api/v1/", Constants.BASE_URL)

        ApiClient.updateBaseUrl("http://10.0.2.2:8000/api/v1")
        assertEquals("http://10.0.2.2:8000/api/v1/", Constants.BASE_URL)

        assertFalse("Physical device default must not assume localhost", Constants.DEFAULT_LAN_BASE_URL.contains("127.0.0.1"))
    }

    @Test
    fun `structured 7-section AI RAG response deserializes completely`() {
        val json = """
        {
          "machine_id": "CNC001",
          "machine_name": "CNC Milling Machine",
          "session_id": "SES-ABC123",
          "question": "Why is my machine motor overheating?",
          "language": "en",
          "answer": "Spindle overheating triggered at 65 C.",
          "problem_understanding": "Excess thermal load in spindle stator.",
          "possible_causes": ["Restricted chiller flow", "Clogged radiator fins"],
          "initial_inspection": ["Check coolant sight-glass"],
          "step_by_step_guidance": ["1. Apply LOTO on Q1", "2. Replace 50u filter"],
          "safety_warnings": ["Disconnect 480V main breaker via LOTO"],
          "citations": [
            {
              "document_id": "DOC-CNC001-MANUAL",
              "document_title": "CNC-X500 Service Manual (v2.0)",
              "page_number": 2,
              "section_header": "Section 4.3",
              "excerpt": "Verify chiller flow >= 3.2 L/min."
            }
          ],
          "suggested_parts": ["DEMO-FLTR-50U"],
          "is_grounded": true,
          "llm_provider_used": "openai:gpt-4o-mini"
        }
        """.trimIndent()

        val resp = Gson().fromJson(json, AiAskResponse::class.java)
        assertEquals("CNC001", resp.machineId)
        assertEquals("Excess thermal load in spindle stator.", resp.problemUnderstanding)
        assertEquals(2, resp.possibleCauses.size)
        assertEquals(2, resp.stepByStepGuidance.size)
        assertEquals(1, resp.citations.size)
        assertEquals(2, resp.citations[0].pageNumber)
        assertTrue(resp.isGrounded)
    }

    @Test
    fun `machine profile json deserializes dynamically with qr token`() {
        val json = """
        {
          "id": "PUMP001",
          "qr_code": "mechastra://machine/PUMP001?token=TKN-PUMP001-SECURE",
          "qr_token": "TKN-PUMP001-SECURE",
          "qr_active": true,
          "name": "Industrial Water Pump",
          "category": "Centrifugal Pump",
          "manufacturer": "HydroFlow Industrial (Demo)",
          "model_number": "WP-450",
          "operating_status": "OPERATIONAL",
          "health_score": 96,
          "is_active": true,
          "is_demo_data": true
        }
        """.trimIndent()

        val m = Gson().fromJson(json, Machine::class.java)
        assertEquals("PUMP001", m.id)
        assertEquals("TKN-PUMP001-SECURE", m.qrToken)
        assertTrue(m.qrActive)
        assertTrue(m.isDemoData)
    }

    @Test
    fun `all viewmodels expose public factory constructors for Compose`() {
        val appViewModels = listOf(
            LoginViewModel::class.java,
            HomeViewModel::class.java,
            AdminViewModel::class.java,
            AiAssistantViewModel::class.java,
            ManualsViewModel::class.java,
            MachineProfileViewModel::class.java
        )
        for (vmClass in appViewModels) {
            val ctor = vmClass.getConstructor(Application::class.java)
            assertNotNull("${vmClass.simpleName} must expose (Application) constructor", ctor)
        }

        val noArgViewModels = listOf(
            MaintenanceViewModel::class.java,
            QrScannerViewModel::class.java,
            TroubleshootingViewModel::class.java,
            SparePartsViewModel::class.java
        )
        for (vmClass in noArgViewModels) {
            val ctor = vmClass.getConstructor()
            assertNotNull("${vmClass.simpleName} must expose zero-arg constructor", ctor)
        }
    }
}

