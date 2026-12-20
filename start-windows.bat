@echo off
title UQU-Hub
cd /d "%~dp0"
echo ==============================================
echo   UQU-Hub - starting
echo ==============================================
docker info >nul 2>&1
if errorlevel 1 (
  echo.
  echo Docker Desktop is not running.
  echo Open Docker Desktop, wait until it shows Engine running, then double-click this file again.
  echo.
  pause
  exit /b 1
)
echo The first start downloads everything and can take 5-10 minutes. Please wait...
echo.
docker compose up --build -d
if errorlevel 1 (
  echo.
  echo Starting failed. Take a screenshot of this window and send it.
  pause
  exit /b 1
)
echo.
echo Waiting for the application to be ready...
set /a tries=0
:wait
timeout /t 5 /nobreak >nul
curl -s http://localhost:8080/api/health | find "UP" >nul
if not errorlevel 1 goto ready
set /a tries+=1
if %tries% lss 60 goto wait
echo.
echo The application did not start. Last log lines:
docker compose logs app --tail 40
echo Take a screenshot of this window and send it.
pause
exit /b 1
:ready
start "" http://localhost:8080
echo.
echo ==============================================
echo   UQU-Hub is running:  http://localhost:8080
echo.
echo   Admin e-mail:     admin@uqu.edu.sa
echo   Admin password:   ChangeThisAdminPassword123!
echo.
echo   To stop it, double-click stop-windows.bat
echo ==============================================
pause
