pipeline {
    agent any

    environment {
        // Opcional: si quieres seguir subiendo a Docker Hub, mantén estas variables
        DOCKER_CREDENTIALS_ID = 'docker-hub-credentials'
        DOCKER_IMAGE = 'lugox10/teams-fc'
        DOCKER_TAG = "${env.BUILD_NUMBER}"
    }

    stages {
        stage('Build JAR') {
            steps {
                sh 'chmod +x gradlew'
                sh './gradlew clean bootJar -x test'
            }
        }

        stage('Build Docker Image') {
            steps {
                sh "docker build -t ${DOCKER_IMAGE}:${DOCKER_TAG} ."
                sh "docker tag ${DOCKER_IMAGE}:${DOCKER_TAG} ${DOCKER_IMAGE}:latest"
            }
        }

        stage('Push to Docker Hub (opcional)') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: DOCKER_CREDENTIALS_ID,
                    usernameVariable: 'DOCKER_USER',
                    passwordVariable: 'DOCKER_PASS'
                )]) {
                    sh '''
                        echo $DOCKER_PASS | docker login -u $DOCKER_USER --password-stdin
                        docker push ${DOCKER_IMAGE}:${DOCKER_TAG}
                        docker push ${DOCKER_IMAGE}:latest
                        docker logout
                    '''
                }
            }
        }

        // ============================================
        // DESPLIEGUE EN EL DROPLET (sin cambiar el docker-compose.yml)
        // ============================================
        stage('Deploy to Production') {
            steps {
                script {
                    // Actualizar el código en el droplet y reconstruir
                    sh '''
                        cd /root/teams_fc
                        git pull origin lugox10
                        docker-compose down app
                        docker-compose up -d --build app
                    '''
                }
            }
        }
    }

    post {
        always {
            cleanWs()
        }
        success {
            echo '🎉 Pipeline exitoso. Aplicación desplegada.'
        }
        failure {
            echo '❌ Pipeline fallido. Revisa los logs.'
        }
    }
}