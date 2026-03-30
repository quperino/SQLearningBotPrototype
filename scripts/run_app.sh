#!/bin/bash
set -e

cd "$(dirname "$0")/.."

MODEL_NAME="qwen3:4b"
JAR_PATH="app/target/app-1.0-SNAPSHOT.jar"

RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[0;33m'
NC='\033[0m' # No Color

check_container() {
    local name=$1
    local description=$2

    if docker ps -a --format "{{.Names}}" | grep -q "^${name}$"; then
        # Container exists
        if docker ps --format "{{.Names}}" | grep -q "^${name}$"; then
            echo -e "${GREEN}✓ Container ${description} (${name}) is running${NC}"
            return 0
        else
            echo -e "${RED}✗ Container ${description} (${name}) exists but is not running${NC}"
            return 1
        fi
    else
        echo -e "${RED}✗ Container ${description} (${name}) not found${NC}"
        return 1
    fi
}

echo "Checking infrastructure..."

POSTGRES_OK=0
RABBITMQ_OK=0
OLLAMA_OK=0

check_container "sqlearning_postgres" "PostgreSQL" && POSTGRES_OK=1
check_container "sqlearning_rabbitmq" "RabbitMQ" && RABBITMQ_OK=1
check_container "sqlearning_ollama" "Ollama" && OLLAMA_OK=1

if [ $POSTGRES_OK -eq 0 ] || [ $RABBITMQ_OK -eq 0 ] || [ $OLLAMA_OK -eq 0 ]; then
    echo -e "${YELLOW}One or more containers are missing or not running.${NC}"
    echo -e "${YELLOW}Please run ./setup_docker.sh to start the infrastructure.${NC}"
    exit 1
fi

echo -e "\nChecking model in Ollama..."
if docker exec sqlearning_ollama ollama list | grep -q "$MODEL_NAME"; then
    echo -e "${GREEN}✓ Model $MODEL_NAME is already loaded${NC}"
else
    echo -e "${YELLOW}Model $MODEL_NAME not found in Ollama.${NC}"
    echo -e "${YELLOW}Run ./setup_docker.sh to load the model, or execute:${NC}"
    echo -e "${YELLOW}  docker exec sqlearning_ollama ollama pull $MODEL_NAME${NC}"
    exit 1
fi

echo -e "\n${GREEN}Infrastructure is ready.${NC}"

echo -e "\nBuilding project (mvn clean install)..."
mvn clean install 2>&1 | grep -E "\[INFO\] Reactor Summary|\[INFO\] BUILD SUCCESS|\[INFO\] Total time|\[INFO\] Finished at"

if [ -f "$JAR_PATH" ]; then
    echo -e "\nStarting application..."
    java -jar "$JAR_PATH"
else
    echo -e "${RED}Error: file $JAR_PATH not found after build.${NC}"
    exit 1
fi