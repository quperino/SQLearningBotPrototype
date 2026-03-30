@echo off
setlocal enabledelayedexpansion

cd /d "%~dp0.."

set MODEL_NAME=qwen3:4b
set JAR_PATH=app\target\app-1.0-SNAPSHOT.jar

echo Checking infrastructure...

set POSTGRES_OK=0
set RABBITMQ_OK=0
set OLLAMA_OK=0

:: Функция проверки контейнера
call :check_container "sqlearning_postgres" "PostgreSQL"
if %errorlevel% equ 0 set POSTGRES_OK=1
call :check_container "sqlearning_rabbitmq" "RabbitMQ"
if %errorlevel% equ 0 set RABBITMQ_OK=1
call :check_container "sqlearning_ollama" "Ollama"
if %errorlevel% equ 0 set OLLAMA_OK=1

if %POSTGRES_OK% equ 0 (
    echo One or more containers are missing or not running.
    echo Please run setup_docker.bat to start the infrastructure.
    exit /b 1
)
if %RABBITMQ_OK% equ 0 (
    echo One or more containers are missing or not running.
    echo Please run setup_docker.bat to start the infrastructure.
    exit /b 1
)
if %OLLAMA_OK% equ 0 (
    echo One or more containers are missing or not running.
    echo Please run setup_docker.bat to start the infrastructure.
    exit /b 1
)

echo.
echo Checking model in Ollama...
docker exec sqlearning_ollama ollama list | findstr /i "%MODEL_NAME%" >nul
if %errorlevel% equ 0 (
    echo Model %MODEL_NAME% is already loaded
) else (
    echo Model %MODEL_NAME% not found in Ollama.
    echo Run setup_docker.bat to load the model, or execute:
    echo   docker exec sqlearning_ollama ollama pull %MODEL_NAME%
    exit /b 1
)

echo.
echo Infrastructure is ready.

echo.
echo Building project (mvn clean install)...
mvn clean install 2>&1 | findstr /R "\[INFO\] Reactor Summary \[INFO\] BUILD SUCCESS \[INFO\] Total time \[INFO\] Finished at"

if exist "%JAR_PATH%" (
    echo.
    echo Starting application...
    java -jar "%JAR_PATH%"
) else (
    echo Error: file %JAR_PATH% not found after build.
    exit /b 1
)

exit /b 0

:check_container
    set name=%~1
    set desc=%~2
    docker ps -a --format "{{.Names}}" | findstr /i "^%name%$" >nul
    if %errorlevel% equ 0 (
        docker ps --format "{{.Names}}" | findstr /i "^%name%$" >nul
        if %errorlevel% equ 0 (
            echo ✓ Container %desc% (%name%^) is running
            exit /b 0
        ) else (
            echo ✗ Container %desc% (%name%^) exists but is not running
            exit /b 1
        )
    ) else (
        echo ✗ Container %desc% (%name%^) not found
        exit /b 1
    )