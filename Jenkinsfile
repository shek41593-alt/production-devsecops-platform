pipeline {
    agent any

    options {
        skipDefaultCheckout(true)
    }

    stages {

        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build and Unit Tests') {
            steps {
                dir('app/task-api') {
                    sh 'chmod +x gradlew'
                    sh './gradlew clean build'
                }
            }
        }

        stage('Publish Test Results') {
            steps {
                junit 'app/task-api/build/test-results/test/*.xml'
            }
        }

        stage('OWASP Dependency Check') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'nvd-api-key',
                        variable: 'NVD_API_KEY'
                    )
                ]) {
                    dir('app/task-api') {
                        sh './gradlew dependencyCheckAnalyze'
                    }
                }
            }
        }

        stage('Archive Build Artifacts') {
            steps {
                archiveArtifacts artifacts: 'app/task-api/build/libs/*.jar',
                                 fingerprint: true
            }
        }
    }

    post {
        always {
            archiveArtifacts(
                artifacts: 'app/task-api/build/reports/dependency-check/*',
                allowEmptyArchive: true,
                fingerprint: true
            )
        }

        success {
            echo 'CI/CD security pipeline completed successfully!'
        }

        failure {
            echo 'Pipeline failed. Check the Jenkins console output and security report.'
        }
    }
}
