pipeline {
    agent any

    environment {
        DOCKER_IMAGE = 'andrexluqo/teams-fc'
        DOCKER_TAG = "${env.BUILD_NUMBER}"
        APP_DIR = '/opt/teams_fc'
        HEALTH_URL = 'http://localhost:8080/health'
        HEALTH_TIMEOUT = '60'
        COMPOSE = '/usr/local/bin/docker-compose'
    }

    stages {

        stage('🔨 Build JAR') {
            steps {
                sh 'chmod +x gradlew'
                sh './gradlew clean bootJar -x test --no-daemon'
            }
            post {
                success { echo '✅ JAR construido' }
                failure { error '❌ Falló compilación' }
            }
        }

        stage('🐳 Build Docker Image') {
            steps {
                sh "docker build -t ${DOCKER_IMAGE}:${DOCKER_TAG} ."
                sh "docker tag ${DOCKER_IMAGE}:${DOCKER_TAG} ${DOCKER_IMAGE}:latest"
            }
        }

        stage('🚀 Deploy to Production') {
            steps {
                script {

                    // Verificar docker-compose disponible
                    sh """
                        echo '🔍 Verificando docker-compose...'
                        which ${COMPOSE}
                        ${COMPOSE} --version
                    """

                    // Guardar contenedor actual
                    def oldContainerId = sh(
                        script: "docker ps -q --filter 'name=teamsfc-app'",
                        returnStdout: true
                    ).trim()

                    sh """
                        cd ${APP_DIR}

                        echo '🛑 Deteniendo contenedor actual...'
                        ${COMPOSE} stop app || true

                        echo '🗑️ Eliminando contenedor viejo...'
                        ${COMPOSE} rm -f app || true

                        echo '🚀 Desplegando nueva versión (${DOCKER_TAG})...'
                        ${COMPOSE} up -d --build app
                    """

                    // =========================
                    // HEALTH CHECK
                    // =========================
                    def maxRetries = (HEALTH_TIMEOUT.toInteger() / 5)
                    def healthy = false

                    for (int i = 0; i < maxRetries; i++) {
                        sleep 5

                        def httpCode = sh(
                            script: "curl -s -o /dev/null -w '%{http_code}' ${HEALTH_URL} --connect-timeout 3",
                            returnStdout: true
                        ).trim()

                        if (httpCode == '200') {
                            healthy = true
                            echo "✅ App saludable (HTTP ${httpCode}) - ${(i+1)*5}s"
                            break
                        }

                        echo "⏳ Esperando respuesta... (${(i+1)*5}/${HEALTH_TIMEOUT}s) - HTTP ${httpCode}"
                    }

                    // =========================
                    // ROLLBACK
                    // =========================
                    if (!healthy) {
                        echo "❌ Health check falló"

                        if (oldContainerId) {
                            sh """
                                cd ${APP_DIR}
                                echo '🔄 Intentando rollback...'
                                ${COMPOSE} up -d app
                            """
                        }

                        error("Deployment failed - Health check timeout")
                    }

                    // =========================
                    // CLEANUP + STATUS
                    // =========================
                    sh """
                        cd ${APP_DIR}

                        echo '🧹 Limpiando imágenes antiguas...'
                        docker image prune -af --filter "until=24h" || true

                        echo '📊 Estado final:'
                        ${COMPOSE} ps

                        echo '📝 Últimos logs:'
                        ${COMPOSE} logs --tail=20 app
                    """
                }
            }
        }
    }

    post {
        always {
            cleanWs()
        }

        success {
            echo """
                ┌─────────────────────────────────────┐
                │  🎉 DEPLOYMENT EXITOSO 🎉           │
                ├─────────────────────────────────────┤
                │  Versión: ${env.DOCKER_TAG}         │
                │  Imagen: ${env.DOCKER_IMAGE}        │
                │  Fecha: ${new Date()}               │
                └─────────────────────────────────────┘
            """
        }

        failure {
            echo """
                ┌─────────────────────────────────────┐
                │  ❌ DEPLOYMENT FALLIDO ❌           │
                ├─────────────────────────────────────┤
                │  Versión: ${env.DOCKER_TAG}         │
                │  Revisa los logs arriba             │
                └─────────────────────────────────────┘
            """
        }
    }
}