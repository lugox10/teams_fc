pipeline {
    agent any

    environment {
        DOCKER_CREDENTIALS_ID = 'docker-hub-credentials'
        DOCKER_IMAGE = 'lugox10/teams-fc'
        DOCKER_TAG = 'latest'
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
                sh 'docker build -t teams-fc-app:latest .'
            }
        }

        stage('Push to Docker Hub') {
            steps {
                withCredentials([usernamePassword(
                    credentialsId: DOCKER_CREDENTIALS_ID,
                    usernameVariable: 'DOCKER_USER',
                    passwordVariable: 'DOCKER_PASS'
                )]) {
                    sh '''
                        echo $DOCKER_PASS | docker login -u $DOCKER_USER --password-stdin
                        docker tag teams-fc-app:latest $DOCKER_IMAGE:$DOCKER_TAG
                        docker push $DOCKER_IMAGE:$DOCKER_TAG
                        docker logout
                    '''
                }
            }
        }

        stage('Deploy with Docker Compose') {
            steps {
                withCredentials([
                    string(credentialsId: 'mysql-root-password', variable: 'MYSQL_ROOT_PASSWORD'),
                    string(credentialsId: 'jwt-secret', variable: 'JWT_SECRET'),
                    string(credentialsId: 'gmail-user', variable: 'GMAIL_USER'),
                    string(credentialsId: 'gmail-app-password', variable: 'GMAIL_APP_PASSWORD'),
                    string(credentialsId: 'epayco-public-key', variable: 'EPAYCO_PUBLIC_KEY'),
                    string(credentialsId: 'epayco-private-key', variable: 'EPAYCO_PRIVATE_KEY')
                ]) {
                    sh '''
                        cat > .env <<EOF
MYSQL_ROOT_PASSWORD=$MYSQL_ROOT_PASSWORD
JWT_SECRET=$JWT_SECRET
GMAIL_USER=$GMAIL_USER
GMAIL_APP_PASSWORD=$GMAIL_APP_PASSWORD
EPAYCO_PUBLIC_KEY=$EPAYCO_PUBLIC_KEY
EPAYCO_PRIVATE_KEY=$EPAYCO_PRIVATE_KEY
EOF
                        docker-compose down
                        docker-compose up -d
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