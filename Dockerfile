FROM eclipse-temurin:17-jdk-alpine

# Crear grupo y usuario no root
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

# Copiar el JAR que ya construyó Jenkins
COPY build/libs/*.jar app.jar

# Crear directorio /uploads (en la imagen, pero será sobreescrito por volumen)
RUN mkdir -p /uploads && chown appuser:appgroup /uploads

# Copiar script de entrada y dar permisos
COPY entrypoint.sh /entrypoint.sh
RUN chmod +x /entrypoint.sh

EXPOSE 8080

# Usar root para el entrypoint (necesario para poder hacer chown del volumen)
USER root

ENTRYPOINT ["/entrypoint.sh"]