@echo off
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0lan-info.ps1" %*
echo.
pause
