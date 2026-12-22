@echo off
title Stop sharing Cambio
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0stop-share.ps1"
echo.
pause
