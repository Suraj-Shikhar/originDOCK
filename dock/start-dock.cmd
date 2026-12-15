@echo off
rem Double-click to start the originDOCK PC helper (keeps running in this window).
cd /d "%~dp0.."
python dock\server.py
pause
