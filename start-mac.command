#!/bin/bash
cd "$(dirname "$0")"
if ! docker info >/dev/null 2>&1; then echo "Open Docker Desktop first, then run this again."; read -r; exit 1; fi
echo "Starting UQU-Hub (first start can take 5-10 minutes)..."
docker compose up --build -d || { echo "Starting failed. Send a screenshot."; read -r; exit 1; }
for i in $(seq 1 60); do
  if curl -s http://localhost:8080/api/health | grep -q UP; then
    open http://localhost:8080
    echo "UQU-Hub is running: http://localhost:8080"
    echo "Admin: admin@uqu.edu.sa / ChangeThisAdminPassword123!"
    read -r; exit 0
  fi
  sleep 5
done
docker compose logs app --tail 40; echo "The application did not start. Send a screenshot."; read -r
