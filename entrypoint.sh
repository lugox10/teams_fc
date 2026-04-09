#!/bin/sh
if [ -d "/app/uploads" ]; then
    echo "Ajustando permisos de /app/uploads..."
    chown -R appuser:appgroup /app/uploads
else
    echo "Directorio /app/uploads no existe, se creará..."
    mkdir -p /app/uploads
    chown -R appuser:appgroup /app/uploads
fi
exec su -c "java -jar /app/app.jar" appuser