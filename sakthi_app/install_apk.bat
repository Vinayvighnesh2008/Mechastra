@echo off
title MECHASTRA APK Installer
echo ========================================================
echo   MECHASTRA - Android APK Installer
echo ========================================================
echo.

set APK_PATH=%~dp0mechastra-app-debug.apk

if not exist "%APK_PATH%" (
    echo Error: APK file not found at %APK_PATH%
    pause
    exit /b 1
)

echo Checking for connected Android devices...
adb devices
echo.

echo Configuring USB port forwarding (adb reverse tcp:8000 tcp:8000)...
adb reverse tcp:8000 tcp:8000
echo.

echo Installing %APK_PATH% ...
adb install -r "%APK_PATH%"

if %ERRORLEVEL% EQU 0 (
    echo.
    echo ========================================================
    echo   Installation Successful!
    echo   Launch 'MECHASTRA' from your phone's app drawer.
    echo ========================================================
) else (
    echo.
    echo Installation failed or no device found.
    echo Make sure USB Debugging is turned ON in Developer Options,
    echo or transfer '%APK_PATH%' directly to your phone.
)

echo.
pause
