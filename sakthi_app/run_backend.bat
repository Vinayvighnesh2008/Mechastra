@echo off
title MECHASTRA Backend Server
echo ========================================================
echo   MECHASTRA - Industrial AI Machine Assistant Backend
echo ========================================================
echo.

cd /d "%~dp0backend"

if not exist ".venv\Scripts\activate.bat" (
    echo Python virtual environment not found in backend\.venv
    echo Creating virtual environment...
    python -m venv .venv
    call .venv\Scripts\activate.bat
    pip install -r requirements.txt
) else (
    call .venv\Scripts\activate.bat
)

echo Starting MECHASTRA FastAPI Server on http://0.0.0.0:8000 ...
echo Swagger API Documentation: http://localhost:8000/docs
echo.
python -m uvicorn app.main:app --host 0.0.0.0 --port 8000 --reload
pause

