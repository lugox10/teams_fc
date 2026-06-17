pipeline {
    agent any

    environment {
        DOCKER_IMAGE   = 'andrexluqo/teams-fc'
        DOCKER_TAG     = "${env.BUILD_NUMBER}"
        APP_DIR        = '/opt/teams_fc'
        HEALTH_URL     = 'http://localhost:8080/health'
        HEALTH_TIMEOUT = '90'
        COMPOSE        = '/usr/local/bin/docker-compose'
        APP_SERVICE    = 'app'
    }

    stages {

        stage('🔨 Build JAR') {
            steps {
                retry(2) {                         // 🔁 Intenta esto hasta 2 veces
                    timeout(time: 10, unit: 'MINUTES') {  // ⏰ Si pasa de 15 min, cancela
                        sh 'chmod +x gradlew'
                        sh './gradlew clean bootJar -x test --no-daemon'
                    }
                }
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

                    def previousTag = ''

                    // Detectar versión actual
                    previousTag = sh(
                        script: """
                            docker inspect teamsfc-app --format '{{.Config.Image}}' 2>/dev/null \
                            | awk -F: '{print \$2}'
                        """,
                        returnStdout: true
                    ).trim()

                    echo "📦 Versión anterior: ${previousTag ?: 'ninguna'}"

                    // Deploy nueva versión
                    sh """
                        cd ${APP_DIR}
                        APP_IMAGE_TAG=${DOCKER_TAG} ${COMPOSE} up -d --no-deps --force-recreate ${APP_SERVICE}
                    """

                    // 🔥 Espera inicial (clave)
                    sleep 8

                    def maxRetries = (HEALTH_TIMEOUT.toInteger() / 5)
                    def healthy = false

                    for (int i = 0; i < maxRetries; i++) {

                        def httpCode = sh(
                            script: "curl -L -s -o /dev/null -w '%{http_code}' ${HEALTH_URL} --connect-timeout 3",
                            returnStdout: true
                        ).trim()

                        // 🔥 Validación real
                        if (httpCode == '200') {
                            echo "✅ HTTP OK"

                            // 🔥 Validación PRO: logs de Spring Boot
                            def logsOk = sh(
                                script: "docker logs teamsfc-app 2>&1 | grep 'Started' | wc -l",
                                returnStdout: true
                            ).trim()

                            if (logsOk != '0') {
                                healthy = true
                                echo "🔥 App completamente levantada"
                                break
                            }
                        }

                        echo "⏳ Intento ${(i+1)} - HTTP ${httpCode}"
                        sleep 5
                    }

                    // 🔁 Rollback real
                    if (!healthy) {
                        echo "❌ Falló deploy, iniciando rollback..."

                        if (previousTag) {
                            sh """
                                cd ${APP_DIR}
                                APP_IMAGE_TAG=${previousTag} ${COMPOSE} up -d --no-deps --force-recreate ${APP_SERVICE}
                            """

                            sleep 5

                            def rollbackCode = sh(
                                script: "curl -L -s -o /dev/null -w '%{http_code}' ${HEALTH_URL}",
                                returnStdout: true
                            ).trim()

                            if (rollbackCode != '200') {
                                error("💀 Rollback falló también (HTTP ${rollbackCode})")
                            }

                            echo "✅ Rollback exitoso"
                        } else {
                            error("❌ No hay versión previa para rollback")
                        }
                    }

                    // Limpieza
                    sh "docker image prune -af --filter 'until=24h' || true"
                }
            }
        }
    }

    post {
        always {
            cleanWs()
        }

        success {
            echo "🎉 DEPLOY OK - versión ${env.DOCKER_TAG}"
        }

        failure {
            echo "❌ DEPLOY FALLÓ - versión ${env.DOCKER_TAG}"
        }
    }
}