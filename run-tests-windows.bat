@echo off
title UQU-Hub tests
cd /d "%~dp0"
docker info >nul 2>&1
if errorlevel 1 (
  echo Docker Desktop is not running. Open it first, then run this file again.
  pause
  exit /b 1
)
echo Running the automated tests. The first run downloads libraries (internet needed) and can take several minutes; later runs reuse them...
docker run --rm -v "%cd%":/app -v uqu-hub-maven:/root/.m2 -w /app maven:3.9.9-eclipse-temurin-17 mvn -B test
echo.
echo If you see BUILD SUCCESS and Failures: 0, Errors: 0 above, all tests passed.
echo Take a screenshot of this window for the report.
pause
