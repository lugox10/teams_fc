//nuevo jenkinsfile con docker hub
pipeline {
    agent any

    environment {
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

        // 🆕 Nueva etapa: Subir la imagen a Docker Hub
        stage('Push to Docker Hub') {
            steps {
                withCredentials([usernamePassword(credentialsId: 'docker-hub-credentials', usernameVariable: 'DOCKER_USER', passwordVariable: 'DOCKER_PASS')]) {
                    sh 'echo $DOCKER_PASS | docker login -u $DOCKER_USER --password-stdin'
                    sh "docker push ${DOCKER_IMAGE}:${DOCKER_TAG}"
                    sh "docker push ${DOCKER_IMAGE}:latest"
                }
            }
        }

        // Modificar etapa de despliegue: usar docker pull y ruta corregida
        stage('Deploy to Production') {
            steps {
                sh '''
                    cd /opt/teams_fc
                    docker-compose down app
                    docker pull lugox10/teams-fc:latest
                    docker-compose up -d app
                '''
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