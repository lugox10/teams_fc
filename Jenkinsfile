pipeline {
    agent any

    options {
        disableConcurrentBuilds()
        timeout(time: 60, unit: 'MINUTES')
    }

    environment {
        DOCKER_IMAGE   = 'andrexluqo/teams-fc'
        DOCKER_TAG     = "${env.BUILD_NUMBER}"
        APP_DIR        = '/opt/teams_fc'
        HEALTH_URL     = 'http://localhost:8080/health'
        HEALTH_TIMEOUT = '240'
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

        stage('🧪 E2E Smoke') {
            steps {
                script {
                    def e2eSuffix = (env.BUILD_TAG ?: "build-${env.BUILD_NUMBER}").toLowerCase().replaceAll('[^a-z0-9_.-]', '-')
                    def e2eNetwork = "teamsfc-e2e-net-${e2eSuffix}"
                    def e2eDb = "teamsfc-e2e-db-${e2eSuffix}"
                    def e2eApp = "teamsfc-e2e-app-${e2eSuffix}"
                    def e2ePlaywright = "teamsfc-e2e-playwright-${e2eSuffix}"
                    def e2eEnvFile = "${env.APP_DIR}/.env"
                    def requiredEnv = [
                        'MYSQL_ROOT_PASSWORD',
                        'JWT_SECRET',
                        'APP_BASE_URL',
                        'EPAYCO_PUBLIC_KEY',
                        'EPAYCO_PRIVATE_KEY',
                        'EPAYCO_API_URL',
                        'SPRING_MAIL_HOST',
                        'SPRING_MAIL_PORT',
                        'SPRING_MAIL_USERNAME',
                        'SPRING_MAIL_PASSWORD'
                    ]
                    def envSourceArgs
                    def dbEnvArgs
                    def e2eDbEnvFile = "${env.WORKSPACE}/.e2e-db.env"
                    def e2eFailed = false

                    try {
                        def hasEnvFile = sh(
                            script: "test -f '${e2eEnvFile}' && echo yes || echo no",
                            returnStdout: true
                        ).trim() == 'yes'

                        if (hasEnvFile) {
                            sh """
                                umask 077
                                rm -f '${e2eDbEnvFile}'
                                grep -m1 '^MYSQL_ROOT_PASSWORD=' '${e2eEnvFile}' > '${e2eDbEnvFile}'
                                test -s '${e2eDbEnvFile}'
                            """
                            envSourceArgs = "--env-file '${e2eEnvFile}'"
                            dbEnvArgs = "--env-file '${e2eDbEnvFile}'"
                        } else {
                            def missingEnv = requiredEnv.findAll { !env[it] }
                            if (!missingEnv.isEmpty()) {
                                error("No existe ${e2eEnvFile} y faltan variables de entorno para E2E: ${missingEnv.join(', ')}")
                            }
                            envSourceArgs = requiredEnv.collect { "-e ${it}" }.join(' ')
                            dbEnvArgs = "-e MYSQL_ROOT_PASSWORD"
                        }

                        sh "docker network create '${e2eNetwork}'"

                        sh """docker run -d \
                            --name '${e2eDb}' \
                            --network '${e2eNetwork}' \
                            --network-alias mariadb \
                            ${dbEnvArgs} \
                            -e MYSQL_DATABASE=teams_fc2 \
                            mariadb:10.11"""

                        timeout(time: 120, unit: 'SECONDS') {
                            sh """until docker exec '${e2eDb}' mariadb-admin ping --silent >/dev/null 2>&1; do
                                sleep 3
                            done"""
                        }

                        sh """docker run -d \
                            --name '${e2eApp}' \
                            --network '${e2eNetwork}' \
                            -p 127.0.0.1::8080 \
                            ${envSourceArgs} \
                            -e SPRING_PROFILES_ACTIVE=prod \
                            -e SPRING_DATASOURCE_URL='jdbc:mariadb://mariadb:3306/teams_fc2' \
                            -e SPRING_DATASOURCE_USERNAME=root \
                            -e APP_BASE_URL='http://${e2eApp}:8080' \
                            --entrypoint /bin/sh \
                            '${env.DOCKER_IMAGE}:${env.DOCKER_TAG}' \
                            -c 'export SPRING_DATASOURCE_PASSWORD="\$MYSQL_ROOT_PASSWORD"; exec /entrypoint.sh'"""

                        timeout(time: 240, unit: 'SECONDS') {
                            sh """until docker exec '${e2eApp}' wget -q -O- http://localhost:8080/health >/dev/null 2>&1; do
                                sleep 5
                            done"""
                        }

                        def e2ePort = sh(
                            script: "docker port '${e2eApp}' 8080/tcp | head -n1 | cut -d: -f2",
                            returnStdout: true
                        ).trim()

                        if (!(e2ePort ==~ /\d+/)) {
                            error("No se pudo obtener un puerto host válido para E2E: '${e2ePort}'")
                        }

                        timeout(time: 15, unit: 'MINUTES') {
                            // SecurityInterceptor solo permite Host localhost/127.0.0.1:
                            // Playwright comparte la red del host y usa el puerto loopback publicado.
                            sh """docker create --name '${e2ePlaywright}' \
                                --network host \
                                -w /e2e \
                                -e E2E_SLOW='true' \
                                -e BASE_URL='http://127.0.0.1:${e2ePort}' \
                                mcr.microsoft.com/playwright:v1.66.1-noble \
                                bash -lc 'npm ci && npm run test:smoke'
                            docker cp '${env.WORKSPACE}/e2e/.' '${e2ePlaywright}:/e2e'
                            docker start -a '${e2ePlaywright}'
                            docker inspect --format '{{.State.ExitCode}}' '${e2ePlaywright}' | grep -qx '0'"""
                        }
                    } catch (Throwable err) {
                        e2eFailed = true
                        throw err
                    } finally {
                        if (e2eFailed) {
                            sh """
                                echo '--- E2E app logs (tail 100) ---'
                                docker logs '${e2eApp}' --tail 100 || true
                                echo '--- E2E DB logs (tail 100) ---'
                                docker logs '${e2eDb}' --tail 100 || true
                            """
                        }
                        sh """
                            docker cp '${e2ePlaywright}:/e2e/test-results' '${env.WORKSPACE}/e2e/' >/dev/null 2>&1 || true
                            docker cp '${e2ePlaywright}:/e2e/playwright-report' '${env.WORKSPACE}/e2e/' >/dev/null 2>&1 || true
                        """
                        archiveArtifacts artifacts: 'e2e/playwright-report/**,e2e/test-results/**', allowEmptyArchive: true
                        sh """
                            docker rm -f '${e2ePlaywright}' >/dev/null 2>&1 || true
                            docker rm -f '${e2eApp}' >/dev/null 2>&1 || true
                            docker rm -f '${e2eDb}' >/dev/null 2>&1 || true
                            docker network rm '${e2eNetwork}' >/dev/null 2>&1 || true
                            rm -f '${e2eDbEnvFile}' || true
                        """
                    }
                }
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
                        def healthBody = sh(
                                script: "docker exec teamsfc-app wget -T 5 -q -O- http://localhost:8080/health 2>/dev/null || true",
                            returnStdout: true
                        ).trim()

                        // /health devuelve 200 + body OK; no dependemos del idioma de los logs.
                        if (healthBody == 'OK') {
                            healthy = true
                            echo "🔥 App completamente levantada (health=OK)"
                            break
                        }

                        echo "⏳ Intento ${(i+1)} - health: ${healthBody ?: 'sin respuesta'}"
                        sleep 5
                    }

                    if (healthy) {
                        def runningImage = sh(
                            script: "docker inspect teamsfc-app --format '{{.Config.Image}}'",
                            returnStdout: true
                        ).trim()

                        if (runningImage != "${DOCKER_IMAGE}:${DOCKER_TAG}") {
                            error("❌ La imagen en ejecución no coincide con la desplegada: ${runningImage} (esperada ${DOCKER_IMAGE}:${DOCKER_TAG})")
                        }
                    }

                    // 🔁 Rollback real
                    if (!healthy) {
                        echo "❌ Falló deploy, iniciando rollback..."

                        if (!previousTag) {
                            error("❌ No hay versión previa para rollback")
                        }

                        sh """
                            cd ${APP_DIR}
                            APP_IMAGE_TAG=${previousTag} ${COMPOSE} up -d --no-deps --force-recreate ${APP_SERVICE}
                        """

                        sleep 5

                        def rollbackHealth = sh(
                            script: "docker exec teamsfc-app wget -T 5 -q -O- http://localhost:8080/health 2>/dev/null || true",
                            returnStdout: true
                        ).trim()

                        if (rollbackHealth != 'OK') {
                            error("💀 Rollback falló también (health: '${rollbackHealth ?: 'sin respuesta'}')")
                        }

                        echo "✅ Rollback exitoso"
                        error("❌ Deploy de versión ${DOCKER_TAG} falló; se restauró la versión ${previousTag}")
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
