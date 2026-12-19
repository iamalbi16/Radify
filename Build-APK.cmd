@echo off
setlocal
cd /d "%~dp0"
set "PSHOST=pwsh.exe"
where pwsh.exe >nul 2>nul
if errorlevel 1 (
    set "PSHOST=powershell.exe"
    if exist "%ProgramFiles%\PowerShell\7\pwsh.exe" set "PSHOST=%ProgramFiles%\PowerShell\7\pwsh.exe"
)
"%PSHOST%" -NoProfile -File "%~dp0build-support\Build-Compact.ps1"
set "RESULT=%ERRORLEVEL%"
if not "%RESULT%"=="0" echo Build stopped. See the error above. Re-run after fixing it.
pause
exit /b %RESULT%
