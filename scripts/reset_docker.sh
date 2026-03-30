#!/bin/bash
set -e

cd "$(dirname "$0")/.."

if [ ! -f "docker-compose.yml" ]; then
    echo "docker-compose.yml not found in current directory."
    exit 1
fi

echo "Stopping and removing containers and volumes defined in docker-compose.yml..."
docker compose down -v

echo "All containers and volumes from this project have been removed."