pipeline {
    agent any

    tools {
        jdk 'JDK-25'
        maven 'Maven-3.10'
    }

    parameters {
        choice(
            name: 'APP_ENV',
            choices: ['dev', 'test'],
            description: 'Выберите окружение приложения'
        )
    }

    stages {
        stage('Checkout') {
            steps {
                echo 'Source code is checked out by Jenkins.'
            }
        }

        stage('Build') {
            steps {
                echo 'Compiling delivery service.'
                bat 'echo JAVA_HOME=%JAVA_HOME%'
                bat 'where java'
                bat 'where javac'
                bat 'java -version'
                bat 'javac -version'
                bat 'mvn -version'
                bat 'mvn -B clean compile'
            }
        }

        stage('Static Analysis') {
            steps {
                echo 'Running Checkstyle static analysis.'
                bat 'mvn -B checkstyle:check'
            }
        }

        stage('Test') {
            steps {
                bat 'mvn -B test'
            }
        }

        stage('Package') {
            steps {
                bat 'mvn -B package -DskipTests'
                bat 'mvn -B dependency:copy-dependencies -DincludeScope=runtime'
            }
        }

        stage('Configuration Check') {
            steps {
                script {
                    if (!(params.APP_ENV in ['dev', 'test'])) {
                        error('Unsupported application environment')
                    }

                    echo "Selected environment: ${params.APP_ENV}"

                    withEnv([
                        "APP_CONFIG=config/${params.APP_ENV}.properties"
                    ]) {
                        withCredentials([
                            string(
                                credentialsId: 'delivery-admin-token',
                                variable: 'DELIVERY_ADMIN_TOKEN'
                            )
                        ]) {
                            bat '''
                                @echo off
                                chcp 65001 > nul
                                java -Dapp.requireSecret=true -cp "target/lr2-1.0-SNAPSHOT.jar;target/dependency/*" ConfigurationDemo
                            '''
                        }
                    }
                }
            }
        }
    }

    post {
        success {
            echo 'Pipeline completed successfully.'
        }

        failure {
            echo 'Pipeline failed.'
        }

        always {
            echo 'Pipeline execution finished.'

            junit allowEmptyResults: true,
                  testResults: 'target/surefire-reports/*.xml'
        }
    }
}