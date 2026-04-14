pipeline {
    agent any

    environment {
        DOCKER_CREDENTIALS_ID = 'docker-hub-credentials'
        DOCKER_IMAGE = 'andrexluqo/teams-fc'
        DOCKER_TAG = "${env.BUILD_NUMBER}"
        APP_DIR = '/opt/teams_fc'
        HEALTH_URL = 'http://localhost:8080/teams-fc/'
        HEALTH_TIMEOUT = '60'
    }

    stages {
        stage('🔨 Build JAR') {
            steps {
                sh 'chmod +x gradlew'
                sh './gradlew clean bootJar -x test'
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

        stage('📤 Push to Docker Hub') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'docker-hub-credentials',
                    usernameVariable: 'DOCKER_USER',
                    passwordVariable: 'DOCKER_PASS'
                )]) {
                    sh 'echo $DOCKER_PASS | docker login -u $DOCKER_USER --password-stdin'
                    sh "docker push ${DOCKER_IMAGE}:${DOCKER_TAG}"
                    sh "docker push ${DOCKER_IMAGE}:latest"
                    sh 'docker logout'
                }
            }
        }

        stage('🚀 Deploy to Production') {
            steps {
                script {
                    // Guardar contenedor actual para rollback
                    def oldContainerId = sh(script: "docker ps -q --filter 'name=teamsfc-app'", returnStdout: true).trim()

                    sh """
                        cd ${APP_DIR}

                        echo '🔄 Descargando nueva imagen...'
                        docker-compose pull app

                        echo '🛑 Deteniendo contenedor actual...'
                        docker-compose stop app

                        echo '🗑️ Eliminando contenedor viejo...'
                        docker-compose rm -f app

                        echo '🚀 Creando nuevo contenedor...'
                        docker-compose up -d app
                    """

                    // Health check progresivo
                    def maxRetries = (HEALTH_TIMEOUT.toInteger() / 5)
                    def healthy = false

                    for (int i = 0; i < maxRetries; i++) {
                        sleep 5
                        def httpCode = sh(script: "curl -s -o /dev/null -w '%{http_code}' ${HEALTH_URL} --connect-timeout 3", returnStdout: true).trim()

                        if (httpCode == '200' || httpCode == '302' || httpCode == '301') {
                            healthy = true
                            echo "✅ App saludable (HTTP ${httpCode}) - ${(i+1)*5}s"
                            break
                        }
                        echo "⏳ Esperando respuesta... (${(i+1)*5}/${HEALTH_TIMEOUT}s) - HTTP ${httpCode}"
                    }

                    if (!healthy) {
                        echo "❌ Health check falló"

                        if (oldContainerId) {
                            sh """
                                cd ${APP_DIR}
                                echo '🔄 Ejecutando rollback...'
                                docker-compose up -d app
                                echo '✅ Rollback completado'
                            """
                        }
                        error("Deployment failed - Health check timeout")
                    }

                    // Limpieza y verificación final
                    sh """
                        cd ${APP_DIR}
                        echo '🧹 Limpiando imágenes antiguas...'
                        docker image prune -af --filter "until=24h" || true

                        echo '📊 Estado final:'
                        docker-compose ps
                        echo '📝 Últimos logs:'
                        docker-compose logs --tail=15 app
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