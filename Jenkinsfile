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

        // 3. Publish JUnit test results
        stage('Publish Test Results') {
            steps {
                junit 'app/task-api/build/test-results/test/*.xml'
            }
        }

        // 4. OWASP Dependency-Check and NVD API diagnostics
        stage('OWASP Dependency Check') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'nvd-api-key',
                        variable: 'NVD_API_KEY'
                    )
                ]) {
                    dir('app/task-api') {

                        // Test NVD API pagination
                        sh '''
                            echo "Testing NVD first page (2000 records)..."

                            curl --silent --show-error \
                              --output /dev/null \
                              --write-out 'First page: HTTP %{http_code}, downloaded %{size_download} bytes, time %{time_total}s\\n' \
                              --header "apiKey: $NVD_API_KEY" \
                              'https://services.nvd.nist.gov/rest/json/cves/2.0?resultsPerPage=2000'

                            echo "Testing NVD second page (2000 records)..."

                            curl --silent --show-error \
                              --output /dev/null \
                              --write-out 'Second page: HTTP %{http_code}, downloaded %{size_download} bytes, time %{time_total}s\\n' \
                              --header "apiKey: $NVD_API_KEY" \
                              'https://services.nvd.nist.gov/rest/json/cves/2.0?resultsPerPage=2000&startIndex=2000'
                        '''

                        // Execute OWASP Dependency-Check
                        sh './gradlew dependencyCheckAnalyze --no-daemon --info'
                    }
                }
            }
        }

        // 5. Archive application JAR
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
            echo 'Pipeline failed. Check Jenkins console output and security reports.'
        }
    }
}
