pipeline {
    agent any
    stages {
        stage('Build JAR') {
            steps {
                sh 'chmod +x gradlew'
                sh './gradlew clean bootJar -x test'
            }
        }
        stage('Build Docker Image') {
            steps {
                sh 'docker build -t lugox10/teams-fc:latest .'
            }
        }
        stage('Push to Docker Hub') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: 'docker-hub-credentials',
                    usernameVariable: 'DOCKER_USER',
                    passwordVariable: 'DOCKER_PASS'
                )]) {
                    sh '''
                        echo $DOCKER_PASS | docker login -u $DOCKER_USER --password-stdin
                        docker push lugox10/teams-fc:latest
                        docker logout
                    '''
                }
            }
        }
    }
    post {
        always {
            cleanWs()
        }
    }
}