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
    }

    stages {

        stage('Checkout') {
            steps {
                checkout scm
            }
        }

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

        stage('Publish Test Results') {
            steps {
                junit(
                    testResults: "${APP_DIR}/build/test-results/test/*.xml",
                    allowEmptyResults: false
                )
            }
        }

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

                        echo "Checking NVD API first page..."

                        curl --silent --show-error --fail \
                            --max-time 60 \
                            --output /dev/null \
                            --write-out 'First page: HTTP %{http_code}, downloaded %{size_download} bytes, time %{time_total}s\\n' \
                            --header "apiKey: $NVD_API_KEY" \
                            'https://services.nvd.nist.gov/rest/json/cves/2.0?resultsPerPage=2000'

                        echo "Checking NVD API second page..."

                        curl --silent --show-error --fail \
                            --max-time 60 \
                            --output /dev/null \
                            --write-out 'Second page: HTTP %{http_code}, downloaded %{size_download} bytes, time %{time_total}s\\n' \
                            --header "apiKey: $NVD_API_KEY" \
                            'https://services.nvd.nist.gov/rest/json/cves/2.0?resultsPerPage=2000&startIndex=2000'

                        echo "Checking NVD API third page..."

                        curl --silent --show-error --fail \
                            --max-time 60 \
                            --output /dev/null \
                            --write-out 'Third page: HTTP %{http_code}, downloaded %{size_download} bytes, time %{time_total}s\\n' \
                            --header "apiKey: $NVD_API_KEY" \
                            'https://services.nvd.nist.gov/rest/json/cves/2.0?resultsPerPage=2000&startIndex=4000'

                        echo "All authenticated NVD connectivity tests completed."
                    '''
                }
            }
        }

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

                            ./gradlew dependencyCheckAnalyze \
                                --no-daemon
                        '''
                    }
                }
            }
        }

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

        stage('Docker Image Build') {
            steps {
                sh '''
                    docker build \
                        -t abhishekdockerdevops/task-api:${BUILD_NUMBER} \
                        -t abhishekdockerdevops/task-api:latest \
                        app/task-api
                '''
            }
        }

        stage('Trivy Container Security Scan') {
            steps {
                dir("${APP_DIR}") {
                    sh '''
                        echo "Scanning Docker image for HIGH and CRITICAL vulnerabilities..."

                        trivy image \
                            --timeout 20m \
                            --scanners vuln \
                            --severity HIGH,CRITICAL \
                            --exit-code 1 \
                            abhishekdockerdevops/task-api:${BUILD_NUMBER}

                        echo "Generating Trivy JSON report..."

                        trivy image \
                            --timeout 20m \
                            --scanners vuln \
                            --format json \
                            --output trivy-report.json \
                            abhishekdockerdevops/task-api:${BUILD_NUMBER}
                    '''
                }
            }
        }  
        stage('Archive Build Artifacts') {
    steps {
        // Archive application JAR files
        archiveArtifacts(
            artifacts: "${APP_DIR}/build/libs/*.jar",
            allowEmptyArchive: false
        )

        // Archive Trivy security scan report
        archiveArtifacts(
            artifacts: "${APP_DIR}/trivy-report.json",
            allowEmptyArchive: false
        )
    }
}
    }

    post {
        always {
            archiveArtifacts(
                artifacts: "${APP_DIR}/build/reports/dependency-check/**",
                allowEmptyArchive: true
            )

            echo 'CI pipeline execution completed.'
        }

        success {
            echo 'SUCCESS: Build, tests, and security scan completed.'
        }

        failure {
            echo 'FAILURE: Check the failed stage and console output.'
        }

        unstable {
            echo 'UNSTABLE: Review test results and security reports.'
        }
    }
}

