@echo off
cd /d "%~dp0"
title Campus Hub 2 - Local Server
powershell.exe -NoProfile -STA -File ".\Start.ps1"
if errorlevel 1 pause
