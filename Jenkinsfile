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

        stage('Deploy to Production') {
            steps {
                sh '''
                    cd /teams_fc
                    docker-compose down app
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