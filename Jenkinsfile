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
        // 4. OWASP DEPENDENCY-CHECK SECURITY SCAN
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
        // 5. START SONARQUBE
        // ==========================================
        stage('Start SonarQube') {
            steps {
                sh '''
                    echo "Starting SonarQube if it is stopped..."

                    if [ "$(docker inspect -f '{{.State.Running}}' sonarqube)" != "true" ]; then
                        docker start sonarqube
                    fi

                    echo "Waiting for SonarQube to become ready..."

                    for i in $(seq 1 60); do
                        if curl -fsS http://localhost:9000/api/system/status \
                            | grep -q '"status":"UP"'; then

                            echo "SonarQube is ready."
                            exit 0
                        fi

                        echo "SonarQube is still starting. Attempt $i/60"
                        sleep 10
                    done

                    echo "ERROR: SonarQube did not become ready within 10 minutes."
                    exit 1
                '''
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

            post {
                always {
                    sh '''
                        echo "Stopping SonarQube to conserve system resources..."
                        docker stop sonarqube || true
                    '''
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
                    set -e

                    IMAGE="${DOCKER_IMAGE}:${BUILD_NUMBER}"
                    TRIVY_CACHE="/var/lib/jenkins/.cache/trivy"

                    echo "=========================================="
                    echo "TRIVY CONTAINER SECURITY SCAN"
                    echo "Image: ${IMAGE}"
                    echo "Cache: ${TRIVY_CACHE}"
                    echo "=========================================="

                    echo "Step 1: Generate complete vulnerability report..."

                    trivy image \
                        --cache-dir "${TRIVY_CACHE}" \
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
        // 4. OWASP DEPENDENCY-CHECK SECURITY SCAN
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
        // 5. START SONARQUBE
        // ==========================================
        stage('Start SonarQube') {
            steps {
                sh '''
                    echo "Starting SonarQube if it is stopped..."

                    if [ "$(docker inspect -f '{{.State.Running}}' sonarqube)" != "true" ]; then
                        docker start sonarqube
                    fi

                    echo "Waiting for SonarQube to become ready..."

                    for i in $(seq 1 60); do
                        if curl -fsS http://localhost:9000/api/system/status \
                            | grep -q '"status":"UP"'; then

                            echo "SonarQube is ready."
                            exit 0
                        fi

                        echo "SonarQube is still starting. Attempt $i/60"
                        sleep 10
                    done

                    echo "ERROR: SonarQube did not become ready within 10 minutes."
                    exit 1
                '''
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

            post {
                always {
                    sh '''
                        echo "Stopping SonarQube to conserve system resources..."
                        docker stop sonarqube || true
                    '''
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
                    set -e

                    IMAGE="${DOCKER_IMAGE}:${BUILD_NUMBER}"
                    TRIVY_CACHE="/var/lib/jenkins/.cache/trivy"

                    echo "=========================================="
                    echo "TRIVY CONTAINER SECURITY SCAN"
                    echo "Image: ${IMAGE}"
                    echo "Cache: ${TRIVY_CACHE}"
                    echo "=========================================="

                    echo "Step 1: Generate complete vulnerability report..."

                    trivy image \
                        --cache-dir "${TRIVY_CACHE}" \
                        --timeout 20m \
                        --scanners vuln \
                        --format json \
                        --output "${APP_DIR}/trivy-report.json" \
                        "${IMAGE}"

                    echo "Full Trivy report generated."

                    echo "Step 2: Enforce HIGH and CRITICAL vulnerability gate..."

                    trivy image \
                        --cache-dir "${TRIVY_CACHE}" \
                        --timeout 20m \
                        --scanners vuln \
                        --severity HIGH,CRITICAL \
                        --exit-code 1 \
                        "${IMAGE}"

                    echo "SUCCESS: Trivy security gate passed."
                '''
            }
        }

        // ==========================================
        // 9. DOCKER HUB IMAGE PUBLISH
        // ==========================================
        stage('Docker Hub Image Publish') {
            steps {
                withCredentials([
                    usernamePassword(
                        credentialsId: 'dockerhub-credentials',
                        usernameVariable: 'DOCKERHUB_USERNAME',
                        passwordVariable: 'DOCKERHUB_TOKEN'
                    )
                ]) {
                    sh '''
                        set -e
                        set +x

                        IMAGE="${DOCKER_IMAGE}:${BUILD_NUMBER}"
                        LATEST_IMAGE="${DOCKER_IMAGE}:latest"

                        echo "=========================================="
                        echo "DOCKER HUB IMAGE PUBLISH"
                        echo "Repository: ${DOCKER_IMAGE}"
                        echo "=========================================="

                        echo "Authenticating with Docker Hub..."

                        echo "$DOCKERHUB_TOKEN" | docker login \
                            --username "$DOCKERHUB_USERNAME" \
                            --password-stdin

                        trap 'docker logout || true' EXIT

                        echo "Pushing versioned image: ${IMAGE}"

                        docker push "${IMAGE}"

                        echo "Pushing latest image: ${LATEST_IMAGE}"

                        docker push "${LATEST_IMAGE}"

                        echo "SUCCESS: Docker images published to Docker Hub."
                    '''
                }
            }
        }

        // ==========================================
        // 10. ARCHIVE APPLICATION ARTIFACTS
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

            // Ensure SonarQube is stopped after pipeline execution
            sh '''
                docker stop sonarqube || true
            '''
        }

        success {
            echo 'SUCCESS: CI pipeline, security scans and Docker Hub publishing completed.'
        }

        failure {
            echo 'FAILURE: Check the failed stage and Jenkins console output.'
        }

        unstable {
            echo 'UNSTABLE: Review test results and security reports.'
        }
    }
}
