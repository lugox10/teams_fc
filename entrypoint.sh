#!/bin/sh
set -e

echo "Ajustando permisos de /app/uploads..."
mkdir -p /app/uploads
chown -R 100:101 /app/uploads 2>/dev/null || true

echo "Iniciando aplicación..."
exec java -jar /app/app.jar