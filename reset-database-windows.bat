@echo off
cd /d "%~dp0"
echo This deletes ALL users, bookings and uploaded files and starts with an empty database.
set /p ok=Type YES to continue: 
if /i not "%ok%"=="YES" exit /b 0
docker compose down -v
echo Database cleared. Double-click start-windows.bat to start again.
pause
