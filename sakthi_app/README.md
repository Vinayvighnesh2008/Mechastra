# MECHASTRA – AI Machine Maintenance Assistant

**MECHASTRA** is an end-to-end industrial machine maintenance assistant built with **Kotlin + Jetpack Compose (Android)** and **Python FastAPI + RAG + Knowledge Graph + PostgreSQL/pgvector (SQLite local fallback)**.

> **Notice:** All pre-seeded machines (`CNC001`, `HYD001`, `PUMP001`), manuals, and fault histories are **DEMONSTRATION DATA – NOT ACTUAL MANUFACTURER-APPROVED DOCUMENTATION**.

---

## 1. Quick Start & Setup Instructions

### A. Configure Backend Environment Variables (API Keys Stay Strictly on Backend)
1. Copy `backend/.env.example` to `backend/.env`:
   ```env
   LLM_PROVIDER=auto
   OPENAI_API_KEY=your_openai_api_key_here
   OPENAI_MODEL=gpt-4o-mini
   # Or use Google Gemini:
   GEMINI_API_KEY=your_gemini_api_key_here
   LLM_MODEL=gemini-flash-latest
   # Optional PostgreSQL + pgvector (falls back cleanly to local SQLite if commented)
   # DATABASE_URL=postgresql+psycopg2://mechastra:industrial_secure_password_2026@localhost:5432/mechastra_db
   ```
2. Launch FastAPI Backend:
   Double-click [`run_backend.bat`](run_backend.bat) OR run:
   ```powershell
   cd backend
   .\.venv\Scripts\python.exe -m uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
   ```
   Swagger API Docs: `http://localhost:8000/docs`

### B. Install & Connect the Android APK
- Pre-built APK: [`mechastra-app-debug.apk`](mechastra-app-debug.apk) (or [`android/app/build/outputs/apk/debug/app-debug.apk`](android/app/build/outputs/apk/debug/app-debug.apk))
- On Android Studio Emulator: connect via `http://10.0.2.2:8000/api/v1/` (configured automatically).
- On a Physical Phone over Wi-Fi: tap **Configure Server** on Login/Home and enter `http://<YOUR_PC_WIFI_IP>:8000/api/v1/`.

---

## 2. Development-Only Demo Accounts

| Role | Username / Email | Password | Capabilities |
|---|---|---|---|
| **Admin** | `admin@mechastra.demo` | `MechAdmin@123` | Add/Edit/Deactivate/Delete machines, upload versioned PDFs/drawings/wiring/images, auto-generate/download/print/regenerate/deactivate QR codes, add parts/faults, manage user accounts |
| **Technician** | `technician@mechastra.demo` | `MechUser@123` | Dynamic QR scan, inspect segmented machine profile & spare parts, read downloaded PDF manuals & blueprints, voice/text/photo Ask AI RAG assistant, log repairs |

*All passwords are salted and hashed in DB with bcrypt (`must_change_password = True` for initial demo accounts; never hardcoded inside Android).*

---

## 3. Pre-Seeded Sample Demonstration Machines & QR Codes

| Machine ID | Name | Model / Manufacturer | Generated QR File |
|---|---|---|---|
| **`CNC001`** | CNC Milling Machine | `CNC-X500` / ABC Industries (Demo) | `qr_codes/CNC001.png` |
| **`HYD001`** | Industrial Hydraulic Press | `HYD-800X` / Apex Heavy Machinery (Demo) | `qr_codes/HYD001.png` |
| **`PUMP001`** | Industrial Water Pump | `WP-450 Centrifugal` / HydroFlow Industrial (Demo) | `qr_codes/PUMP001.png` |

---

## 4. Database Schema
PostgreSQL + pgvector DDL is provided in [`backend/schema.sql`](backend/schema.sql) and mirrored in [`backend/app/db/models.py`](backend/app/db/models.py):
- `users`: RBAC accounts (`admin`, `technician`), bcrypt hashes, `must_change_password`.
- `machines`: `id`, `qr_code` (`mechastra://machine/<id>?token=<token>`), `qr_token`, `qr_active`, `specifications` (JSONB), `operating_limits` (JSONB), `is_active`, `is_demo_data`.
- `components`, `spare_parts`: machine sub-assemblies & BOM inventory.
- `documents`, `document_chunks`: versioned docs (`is_current`, `supersedes_document_id`), page-by-page extracted PDF text, `Vector(384)` embeddings.
- `troubleshooting_guides`, `maintenance_records`: fault workflows & historical logs.
- `chat_sessions`, `chat_messages`: persisted multi-turn AI conversations per machine.

---

## 5. Backend REST API Reference (`/api/v1`)
- **Auth:** `POST /auth/token`, `GET /auth/me`, `POST /auth/forgot-password`, `POST /auth/change-password`, `GET|POST /auth/users`, `PATCH /auth/users/{id}`
- **Machines & QR:** `GET /machines?q=`, `GET /machines/{id}`, `POST /machines/qr/verify`, `GET /machines/qr/{qr}`, `POST /machines`, `PUT /machines/{id}`, `POST /machines/{id}/deactivate`, `DELETE /machines/{id}`, `GET /machines/{id}/qr-image`, `POST /machines/{id}/qr/regenerate`, `POST /machines/{id}/qr/deactivate`, `POST /machines/{id}/components`, `GET|POST /machines/{id}/spare-parts`
- **Documents:** `GET /documents/machine/{id}`, `POST /documents/upload` (PDF extraction + versioning), `PATCH /documents/{id}/version`, `GET /documents/{id}/download`
- **AI & Sessions:** `POST /ai/ask` (Multimodal Vision + 7-Section RAG + LOTO Safety), `GET /ai/languages`, `GET|POST /ai/sessions/{machine_id}`, `GET /ai/sessions/messages/{session_id}`, `DELETE /ai/sessions/{session_id}`
- **Troubleshooting & Maintenance:** `GET|POST /troubleshooting`, `GET|POST /maintenance`, `GET /maintenance/{id}/pdf`
