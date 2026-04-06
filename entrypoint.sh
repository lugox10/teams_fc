#!/bin/sh
if [ -d "/uploads" ]; then
    echo "Ajustando permisos de /uploads..."
    chown -R appuser:appgroup /uploads
else
    echo "Directorio /uploads no existe, se creará..."
    mkdir -p /uploads
    chown -R appuser:appgroup /uploads
fi
exec su -c "java -jar /app/app.jar" appuser