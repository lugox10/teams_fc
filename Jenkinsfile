pipeline {
    agent any

    environment {
        DOCKER_IMAGE   = 'andrexluqo/teams-fc'
        DOCKER_TAG     = "${env.BUILD_NUMBER}"
        APP_DIR        = '/opt/teams_fc'
        HEALTH_URL     = 'http://localhost:8080/health'
        HEALTH_TIMEOUT = '60'
        COMPOSE        = '/usr/local/bin/docker-compose'
        APP_SERVICE    = 'app'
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
            post {
                success { echo "✅ Imagen construida: ${DOCKER_IMAGE}:${DOCKER_TAG}" }
            }
        }

        stage('🚀 Deploy to Production') {
            steps {
                script {
                    def previousTag = ''
                    def appRunningBefore = false

                    // Verifica que compose exista
                    sh """
                        echo '🔍 Verificando docker-compose...'
                        which ${COMPOSE}
                        ${COMPOSE} --version
                    """

                    // Guarda estado previo real del contenedor
                    appRunningBefore = sh(
                        script: "docker ps -q --filter 'name=teamsfc-app' | wc -l",
                        returnStdout: true
                    ).trim() != '0'

                    if (appRunningBefore) {
                        previousTag = sh(
                            script: """
                                docker inspect teamsfc-app --format '{{.Config.Image}}' 2>/dev/null \
                                | awk -F: '{print \$2}'
                            """,
                            returnStdout: true
                        ).trim()
                    }

                    echo "📦 Versión anterior detectada: ${previousTag ?: 'no detectada'}"

                    // Despliegue nuevo usando la versión nueva
                    sh """
                        cd ${APP_DIR}

                        echo '🚀 Desplegando nueva versión ${DOCKER_TAG}...'
                        APP_IMAGE_TAG=${DOCKER_TAG} ${COMPOSE} up -d --no-deps --force-recreate ${APP_SERVICE}
                    """

                    // Health check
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
                            echo "✅ App saludable (HTTP ${httpCode}) - ${(i + 1) * 5}s"
                            break
                        }

                        echo "⏳ Esperando respuesta... (${(i + 1) * 5}/${HEALTH_TIMEOUT}s) - HTTP ${httpCode}"
                    }

                    // Rollback real
                    if (!healthy) {
                        echo "❌ Health check falló"

                        if (previousTag) {
                            echo "🔄 Ejecutando rollback a ${previousTag}..."
                            sh """
                                cd ${APP_DIR}
                                APP_IMAGE_TAG=${previousTag} ${COMPOSE} up -d --no-deps --force-recreate ${APP_SERVICE}
                            """

                            sleep 5

                            def rollbackCode = sh(
                                script: "curl -s -o /dev/null -w '%{http_code}' ${HEALTH_URL} --connect-timeout 3",
                                returnStdout: true
                            ).trim()

                            if (rollbackCode != '200') {
                                error("Rollback ejecutado pero la app no quedó saludable. HTTP ${rollbackCode}")
                            }

                            echo "✅ Rollback completado y app saludable"
                        } else {
                            error("Deployment failed - no se pudo detectar versión anterior para rollback")
                        }
                    }

                    // Limpieza y estado final
                    sh """
                        cd ${APP_DIR}

                        echo '🧹 Limpiando imágenes antiguas...'
                        docker image prune -af --filter "until=24h" || true

                        echo '📊 Estado final:'
                        ${COMPOSE} ps

                        echo '📝 Últimos logs:'
                        ${COMPOSE} logs --tail=20 ${APP_SERVICE}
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