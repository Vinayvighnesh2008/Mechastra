@echo off
title MECHASTRA Industrial Backend Server
echo Starting MECHASTRA Backend on http://0.0.0.0:8000 (PC: http://localhost:8000)...
cd /d "%~dp0backend"
start "" "http://localhost:8000"
".venv\Scripts\python.exe" -m uvicorn app.main:app --host 0.0.0.0 --port 8000
pause

