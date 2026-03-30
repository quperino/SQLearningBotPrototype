@echo off
setlocal enabledelayedexpansion

cd /d "%~dp0.."

if not exist "docker-compose.yml" (
    echo docker-compose.yml not found in current directory.
    exit /b 1
)

echo Stopping and removing containers and volumes defined in docker-compose.yml...
docker compose down -v

echo All containers and volumes from this project have been removed.