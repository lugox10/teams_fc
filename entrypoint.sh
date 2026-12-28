#!/bin/sh
echo "Iniciando aplicaciÃ³n..."
exec java -jar /app/app.jar
RUN sed -i 's/\r$//' /entrypoint.sh
