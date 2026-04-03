FROM eclipse-temurin:17-jdk-alpine

# Crear usuario no root (seguridad)
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

# Copiar el JAR que ya construyó Jenkins (asume que está en build/libs/*.jar)
COPY build/libs/*.jar app.jar

# Crear directorio para uploads y asignar propietario
RUN mkdir /uploads && chown appuser:appgroup /uploads

EXPOSE 8080

USER appuser

ENV SPRING_PROFILES_ACTIVE=prod

ENTRYPOINT ["java", "-jar", "app.jar"]