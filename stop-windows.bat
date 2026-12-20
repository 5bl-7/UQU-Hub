@echo off
cd /d "%~dp0"
docker compose down
echo UQU-Hub stopped. Your data is kept.
pause
