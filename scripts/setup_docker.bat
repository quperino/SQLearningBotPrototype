@echo off
setlocal enabledelayedexpansion

cd /d "%~dp0.."

docker info >nul 2>&1
if %errorlevel% neq 0 (
    echo Docker is not running. Attempting to start Docker...
    if exist "C:\Program Files\Docker\Docker\Docker Desktop.exe" (
        start "" "C:\Program Files\Docker\Docker\Docker Desktop.exe"
        echo Waiting for Docker to start...
        timeout /t 10 /nobreak >nul
    ) else (
        echo Cannot start Docker automatically. Please start Docker manually.
        exit /b 1
    )
    :wait_docker
    docker info >nul 2>&1
    if %errorlevel% neq 0 (
        echo Waiting for Docker daemon...
        timeout /t 2 /nobreak >nul
        goto wait_docker
    )
)

echo Pulling required images...
docker compose pull

for /f "tokens=*" %%i in ('docker compose config --volumes 2^>nul') do set VOLUMES=%%i
if defined VOLUMES (
    echo Checking volumes defined in docker-compose.yml...
    for %%v in (%VOLUMES%) do (
        docker volume ls -q -f name=%%v | findstr /i "^%%v$" >nul
        if !errorlevel! equ 0 (
            echo   Volume %%v exists.
        ) else (
            echo   Volume %%v does not exist, will be created on start.
        )
    )
) else (
    echo No volumes defined in docker-compose.yml.
)

docker ps -a --format "{{.Names}}" | findstr /i "sqlearning_postgres" >nul
if %errorlevel% equ 0 (
    echo Containers already exist. Starting them...
    docker compose start
) else (
    echo Creating new containers...
    docker compose up -d
)

echo Waiting for PostgreSQL...
:wait_postgres
docker exec sqlearning_postgres pg_isready -U admin >nul 2>&1
if %errorlevel% neq 0 (
    timeout /t 2 /nobreak >nul
    goto wait_postgres
)
echo PostgreSQL is ready.

echo Waiting for RabbitMQ...
:wait_rabbitmq
docker exec sqlearning_rabbitmq rabbitmq-diagnostics -q ping >nul 2>&1
if %errorlevel% neq 0 (
    timeout /t 2 /nobreak >nul
    goto wait_rabbitmq
)
echo RabbitMQ is ready.

echo Waiting for Ollama API...
:wait_ollama
curl -s http://localhost:11434/api/tags >nul 2>&1
if %errorlevel% neq 0 (
    timeout /t 2 /nobreak >nul
    goto wait_ollama
)
echo Ollama API is ready.

set MODEL_NAME=qwen3:4b
docker exec sqlearning_ollama ollama list | findstr /i "%MODEL_NAME%" >nul
if %errorlevel% equ 0 (
    echo Model %MODEL_NAME% already exists.
) else (
    echo Model %MODEL_NAME% not found. Pulling (this may take a while)...
    docker exec sqlearning_ollama ollama pull %MODEL_NAME%
)

echo Infrastructure is ready. You can now run the application using run_app.bat