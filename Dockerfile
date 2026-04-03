# Etapa 1: builder
FROM eclipse-temurin:17-jdk-alpine AS builder

WORKDIR /app

# Copiar solo lo necesario para descargar dependencias (cacheo eficiente)
COPY gradlew .
COPY gradle gradle
COPY build.gradle settings.gradle ./

# Dar permisos y precargar dependencias
RUN chmod +x gradlew && ./gradlew dependencies --no-daemon

# Ahora copiar el código fuente y construir el JAR
COPY src src
RUN ./gradlew clean bootJar -x test --no-daemon

# Etapa 2: runtime
FROM eclipse-temurin:17-jdk-alpine

# Crear usuario no root para seguridad
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

# Copiar el JAR desde la etapa builder
COPY --from=builder /app/build/libs/*.jar app.jar

# Crear directorio de uploads y asignar propietario
RUN mkdir /uploads && chown appuser:appgroup /uploads

# Exponer puerto
EXPOSE 8080

# Cambiar a usuario no root
USER appuser

# Variables de entorno (pueden sobrescribirse en tiempo de ejecución)
ENV SPRING_PROFILES_ACTIVE=prod

# Punto de entrada (formato exec)
ENTRYPOINT ["java", "-jar", "app.jar"]