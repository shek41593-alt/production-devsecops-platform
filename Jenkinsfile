pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
        buildDiscarder(logRotator(
            numToKeepStr: '10',
            artifactNumToKeepStr: '5'
        ))
    }

    environment {
        APP_DIR = 'app/task-api'
        DOCKER_IMAGE = 'abhishekdockerdevops/task-api'
    }

    stages {

        // ==========================================
        // 1. CHECKOUT SOURCE CODE
        // ==========================================
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        // ==========================================
        // 2. BUILD AND UNIT TESTS
        // ==========================================
        stage('Build and Unit Tests') {
            steps {
                dir("${APP_DIR}") {
                    sh '''
                        chmod +x gradlew
                        ./gradlew clean test build --no-daemon
                    '''
                }
            }
        }

        // ==========================================
        // 3. PUBLISH JUNIT TEST RESULTS
        // ==========================================
        stage('Publish Test Results') {
            steps {
                junit(
                    testResults: "${APP_DIR}/build/test-results/test/*.xml",
                    allowEmptyResults: false
                )
            }
        }

        // ==========================================
        // 4. NVD API CONNECTIVITY CHECK
        // ==========================================
        stage('OWASP Dependency Check - NVD Connectivity') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'nvd-api-key',
                        variable: 'NVD_API_KEY'
                    )
                ]) {
                    sh '''
                        set +x

                        if [ -z "$NVD_API_KEY" ]; then
                            echo "ERROR: NVD API key is empty."
                            echo "Check Jenkins credential ID: nvd-api-key"
                            exit 1
                        fi

                        echo "NVD API credential successfully injected."

                        echo "Checking NVD API first page..."

                        curl --silent --show-error --fail \
                            --max-time 60 \
                            --output /dev/null \
                            --write-out 'First page: HTTP %{http_code}, time %{time_total}s\\n' \
                            --header "apiKey: $NVD_API_KEY" \
                            'https://services.nvd.nist.gov/rest/json/cves/2.0?resultsPerPage=2000'

                        echo "Checking NVD API second page..."

                        curl --silent --show-error --fail \
                            --max-time 60 \
                            --output /dev/null \
                            --write-out 'Second page: HTTP %{http_code}, time %{time_total}s\\n' \
                            --header "apiKey: $NVD_API_KEY" \
                            'https://services.nvd.nist.gov/rest/json/cves/2.0?resultsPerPage=2000&startIndex=2000'

                        echo "Checking NVD API third page..."

                        curl --silent --show-error --fail \
                            --max-time 60 \
                            --output /dev/null \
                            --write-out 'Third page: HTTP %{http_code}, time %{time_total}s\\n' \
                            --header "apiKey: $NVD_API_KEY" \
                            'https://services.nvd.nist.gov/rest/json/cves/2.0?resultsPerPage=2000&startIndex=4000'

                        echo "NVD connectivity checks completed successfully."
                    '''
                }
            }
        }

        // ==========================================
        // 5. OWASP DEPENDENCY-CHECK SECURITY SCAN
        // ==========================================
        stage('OWASP Dependency Check - Security Scan') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'nvd-api-key',
                        variable: 'NVD_API_KEY'
                    )
                ]) {
                    dir("${APP_DIR}") {
                        sh '''
                            set +x

                            if [ -z "$NVD_API_KEY" ]; then
                                echo "ERROR: NVD API key is not available."
                                exit 1
                            fi

                            echo "Starting OWASP Dependency-Check..."

                            ./gradlew dependencyCheckAnalyze \
    --no-daemon \
    --info \
    --stacktrace
                        '''
                    }
                }
            }
        }

        // ==========================================
        // 6. SONARQUBE STATIC CODE ANALYSIS
        // ==========================================
        stage('SonarQube Code Analysis') {
            steps {
                script {
                    def scannerHome = tool 'SonarScanner'

                    withSonarQubeEnv('SonarQube') {
                        dir("${APP_DIR}") {
                            sh """
                                ${scannerHome}/bin/sonar-scanner \
                                    -Dsonar.projectKey=devsecops-task-api \
                                    -Dsonar.projectName='DevSecOps Task API' \
                                    -Dsonar.sources=src/main/java \
                                    -Dsonar.tests=src/test/java \
                                    -Dsonar.java.binaries=build/classes/java/main \
                                    -Dsonar.java.test.binaries=build/classes/java/test \
                                    -Dsonar.coverage.jacoco.xmlReportPaths=build/reports/jacoco/test/jacocoTestReport.xml \
                                    -Dsonar.junit.reportPaths=build/test-results/test \
                                    -Dsonar.java.source=21 \
                                    -Dsonar.sourceEncoding=UTF-8
                            """
                        }
                    }
                }
            }
        }

        // ==========================================
        // 7. DOCKER IMAGE BUILD
        // ==========================================
        stage('Docker Image Build') {
            steps {
                sh '''
                    echo "Building Docker image..."

                    docker build \
                        -t ${DOCKER_IMAGE}:${BUILD_NUMBER} \
                        -t ${DOCKER_IMAGE}:latest \
                        ${APP_DIR}

                    echo "Docker image build completed."
                '''
            }
        }

        // ==========================================
        // 8. TRIVY CONTAINER SECURITY SCAN
        // ==========================================
        stage('Trivy Container Security Scan') {
            steps {
                sh '''
                    echo "Generating Trivy JSON security report..."

                    trivy image \
                        --timeout 20m \
                        --scanners vuln \
                        --format json \
                        --output ${APP_DIR}/trivy-report.json \
                        ${DOCKER_IMAGE}:${BUILD_NUMBER}

                    echo "Trivy report generated."

                    echo "Checking for HIGH and CRITICAL vulnerabilities..."

                    trivy image \
                        --timeout 20m \
                        --scanners vuln \
                        --severity HIGH,CRITICAL \
                        --exit-code 1 \
                        ${DOCKER_IMAGE}:${BUILD_NUMBER}

                    echo "Trivy security gate passed."
                '''
            }
        }

        // ==========================================
        // 9. ARCHIVE APPLICATION ARTIFACTS
        // ==========================================
        stage('Archive Build Artifacts') {
            steps {
                archiveArtifacts(
                    artifacts: "${APP_DIR}/build/libs/*.jar",
                    allowEmptyArchive: false
                )
            }
        }
    }

    // ==========================================
    // POST-BUILD ACTIONS
    // ==========================================
    post {

        always {
            echo 'CI pipeline execution completed.'

            // Dependency-Check reports
            archiveArtifacts(
                artifacts: "${APP_DIR}/build/reports/dependency-check/**",
                allowEmptyArchive: true
            )

            // Trivy JSON security report
            archiveArtifacts(
                artifacts: "${APP_DIR}/trivy-report.json",
                allowEmptyArchive: true
            )

            // JaCoCo coverage reports
            archiveArtifacts(
                artifacts: "${APP_DIR}/build/reports/jacoco/test/**",
                allowEmptyArchive: true
            )
        }

        success {
            echo 'SUCCESS: Build, tests, dependency analysis, SonarQube, Docker build and Trivy scan completed.'
        }

        failure {
            echo 'FAILURE: Check the failed stage and Jenkins console output.'
        }

        unstable {
            echo 'UNSTABLE: Review test results and security reports.'
        }
    }
}

