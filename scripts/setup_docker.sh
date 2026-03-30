#!/bin/bash
set -e

cd "$(dirname "$0")/.."

if ! docker info > /dev/null 2>&1; then
    echo "Docker is not running. Attempting to start Docker..."
    if command -v systemctl > /dev/null 2>&1; then
        sudo systemctl start docker
    elif [ -d "/Applications/Docker.app" ]; then
        open -a Docker
        echo "Waiting for Docker to start..."
        sleep 10
    else
        echo "Cannot start Docker automatically. Please start Docker manually."
        exit 1
    fi
    until docker info > /dev/null 2>&1; do
        echo "Waiting for Docker daemon..."
        sleep 2
    done
fi

echo "Pulling required images..."
docker compose pull

VOLUMES=$(docker compose config --volumes)
if [ -n "$VOLUMES" ]; then
    echo "Checking volumes defined in docker-compose.yml..."
    for vol in $VOLUMES; do
        if docker volume ls -q -f name="$vol" | grep -q "^$vol$"; then
            echo "  Volume $vol exists."
        else
            echo "  Volume $vol does not exist, will be created on start."
        fi
    done
else
    echo "No volumes defined in docker-compose.yml."
fi

if docker ps -a --format "{{.Names}}" | grep -q "sqlearning_postgres"; then
    echo "Containers already exist. Starting them..."
    docker compose start
else
    echo "Creating new containers..."
    docker compose up -d
fi

echo "Waiting for PostgreSQL..."
until docker exec sqlearning_postgres pg_isready -U admin > /dev/null 2>&1; do
    sleep 2
done
echo "PostgreSQL is ready."

echo "Waiting for RabbitMQ..."
until docker exec sqlearning_rabbitmq rabbitmq-diagnostics -q ping > /dev/null 2>&1; do
    sleep 2
done
echo "RabbitMQ is ready."

echo "Waiting for Ollama API..."
until curl -s http://localhost:11434/api/tags > /dev/null 2>&1; do
    sleep 2
done
echo "Ollama API is ready."

MODEL_NAME="qwen3:4b"
if docker exec sqlearning_ollama ollama list | grep -q "$MODEL_NAME"; then
    echo "Model $MODEL_NAME already exists."
else
    echo "Model $MODEL_NAME not found. Pulling (this may take a while)..."
    docker exec sqlearning_ollama ollama pull "$MODEL_NAME"
fi

echo "Infrastructure is ready. You can now run the application using run-app.sh"