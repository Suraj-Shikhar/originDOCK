@echo off
rem Double-click to start the A50 Dock PC helper (keeps running in this window).
cd /d "%~dp0.."
python dock\server.py
pause
