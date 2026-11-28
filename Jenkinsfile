pipeline {
    agent any

    options {
        skipDefaultCheckout(true)
    }

    stages {

        // 1. Checkout source code from GitHub
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        // 2. Build application and execute unit tests
        stage('Build and Unit Tests') {
            steps {
                dir('app/task-api') {
                    sh 'chmod +x gradlew'
                    sh './gradlew clean build'
                }
            }
        }

        // 3. Publish JUnit test results in Jenkins
        stage('Publish Test Results') {
            steps {
                junit 'app/task-api/build/test-results/test/*.xml'
            }
        }

        // 4. OWASP Dependency-Check with NVD API diagnostic
        stage('OWASP Dependency Check') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'nvd-api-key',
                        variable: 'NVD_API_KEY'
                    )
                ]) {
                    dir('app/task-api') {
                        // Check whether Jenkins can access the NVD API
                        sh '''
                            curl --silent --show-error \
                              --output /dev/null \
                              --write-out 'NVD HTTP status: %{http_code}\\n' \
                              --header "apiKey: $NVD_API_KEY" \
                              'https://services.nvd.nist.gov/rest/json/cves/2.0?resultsPerPage=1'
                        '''

                        // Run the vulnerability scan without reusing a Gradle daemon
                        sh './gradlew dependencyCheckAnalyze --no-daemon --info'
                    }
                }
            }
        }

        // 5. Archive generated application JAR
        stage('Archive Build Artifacts') {
            steps {
                archiveArtifacts(
                    artifacts: 'app/task-api/build/libs/*.jar',
                    fingerprint: true
                )
            }
        }
    }

    post {

        // Archive Dependency-Check reports even if the pipeline fails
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
