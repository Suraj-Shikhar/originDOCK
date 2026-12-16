@echo off
rem Builds "originDOCK Helper.exe" (one file, no Python needed on the user's PC). Needs: pip install pyinstaller
cd /d "%~dp0"
if not exist audio\audio.exe C:\Windows\Microsoft.NET\Framework64\v4.0.30319\csc.exe /nologo /out:audio\audio.exe audio\audio.cs
python -m PyInstaller --noconfirm --onefile --windowed --name "originDOCK Helper" --icon "%~dp0origindock.ico" ^
  --distpath ..\dist --workpath ..\build\helper --specpath ..\build\helper ^
  --add-data "%~dp0ui;ui" --add-data "%~dp0audio\audio.exe;audio" --add-data "%~dp0origindock.ico;." ^
  --add-data "%~dp0nowplaying.ps1;." --add-data "%~dp0btbattery.ps1;." --add-data "%~dp0pc.ps1;." --add-data "%~dp0..\files\obs.ps1;." ^
  server.py
