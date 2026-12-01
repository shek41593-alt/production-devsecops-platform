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
        TRIVY_CACHE = '/var/lib/jenkins/.cache/trivy'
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
                    set -e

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
                    REPORT="${APP_DIR}/trivy-report.json"
                    TRIVY_LOG="${APP_DIR}/trivy-scan.log"

                    echo "=========================================="
                    echo "TRIVY CONTAINER SECURITY SCAN"
                    echo "Image: ${IMAGE}"
                    echo "Cache: ${TRIVY_CACHE}"
                    echo "=========================================="

                    IMAGE="${DOCKER_IMAGE}:${BUILD_NUMBER}"
REPORT="${APP_DIR}/trivy-report.json"
TRIVY_LOG="${APP_DIR}/trivy-scan.log"

echo "=========================================="
echo "TRIVY CONTAINER SECURITY SCAN"
echo "Image: ${IMAGE}"
echo "Cache: ${TRIVY_CACHE}"
echo "=========================================="

mkdir -p "${TRIVY_CACHE}"

echo "Running one scan and generating the complete JSON report."
echo "A heartbeat message will be printed every 60 seconds."

trivy image \
    --cache-dir "${TRIVY_CACHE}" \
    --skip-db-update \
    --timeout 30m \
    --scanners vuln \
    --format json \
    --output "${REPORT}" \
    "${IMAGE}" > "${TRIVY_LOG}" 2>&1 &

TRIVY_PID=$!

while kill -0 "${TRIVY_PID}" 2>/dev/null; do
    echo "Trivy scan is still running..."
    sleep 60
done

                    set +e
                    wait "${TRIVY_PID}"
                    TRIVY_STATUS=$?
                    set -e

                    cat "${TRIVY_LOG}"

                    if [ "${TRIVY_STATUS}" -ne 0 ]; then
                        echo "ERROR: Trivy scan failed with exit code ${TRIVY_STATUS}."
                        exit "${TRIVY_STATUS}"
                    fi

                    if [ ! -s "${REPORT}" ]; then
                        echo "ERROR: Trivy did not generate a JSON report."
                        exit 1
                    fi

                    echo "Trivy JSON report generated."
                    echo "Checking the report for HIGH and CRITICAL vulnerabilities..."

                    python3 - "${REPORT}" <<'PYTHON'
import json
import sys

with open(sys.argv[1], encoding="utf-8") as report_file:
    report = json.load(report_file)

findings = []

for result in report.get("Results") or []:
    for vulnerability in result.get("Vulnerabilities") or []:
        severity = (vulnerability.get("Severity") or "").upper()
        if severity in ("HIGH", "CRITICAL"):
            findings.append(vulnerability)

print(f"HIGH/CRITICAL vulnerabilities found: {len(findings)}")

for item in findings:
    print(
        f"{item.get('Severity')} | "
        f"{item.get('VulnerabilityID')} | "
        f"{item.get('PkgName')}"
    )

if findings:
    print("FAILURE: HIGH or CRITICAL vulnerabilities detected.")
    sys.exit(1)

print("SUCCESS: No HIGH or CRITICAL vulnerabilities found.")
PYTHON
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
                        echo "Build tag: ${IMAGE}"
                        echo "Latest tag: ${LATEST_IMAGE}"
                        echo "=========================================="

                        echo "$DOCKERHUB_TOKEN" | docker login \
                            --username "$DOCKERHUB_USERNAME" \
                            --password-stdin

                        trap 'docker logout || true' EXIT

                        echo "Publishing versioned image..."
                        docker push "${IMAGE}"

                        echo "Publishing latest image..."
                        docker push "${LATEST_IMAGE}"

                        echo "SUCCESS: Both images published to Docker Hub."
                    '''
                }
            }
        }
                 // ==========================================
        // 10. GITOPS REPOSITORY UPDATE
        // ==========================================
        stage('GitOps Repository Update') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'github-token',
                        variable: 'GITHUB_TOKEN'
                    )
                ]) {
                    sh '''
                        set -e
                        set +x

                        GITOPS_REPO="https://github.com/shek41593-alt/production-devsecops-gitops.git"
                        GITOPS_DIR="$(mktemp -d)"

                        export GIT_ASKPASS="$GITOPS_DIR/askpass.sh"
                        export GIT_TERMINAL_PROMPT=0

                        trap 'rm -rf "$GITOPS_DIR"' EXIT

                        cat > "$GIT_ASKPASS" <<'EOF'
#!/bin/sh
case "$1" in
    *Username*) echo "x-access-token" ;;
    *Password*) echo "$GITHUB_TOKEN" ;;
    *) exit 1 ;;
esac
EOF

                        chmod 700 "$GIT_ASKPASS"

                        echo "Cloning GitOps repository..."

                        git clone --branch main "$GITOPS_REPO" "$GITOPS_DIR/repo"

                        cd "$GITOPS_DIR/repo"

                        git config user.name "Jenkins CI"
                        git config user.email "jenkins@localhost"

                        MANIFEST="apps/task-api/deployment.yaml"

                        echo "Updating Kubernetes image tag..."

                        sed -i -E \
                            "s|(image: abhishekkdockerdevops/task-api:).*|\\1${BUILD_NUMBER}|" \
                            "$MANIFEST"

                        echo "Updated image:"
                        grep "image:" "$MANIFEST"

                        if git diff --quiet; then
                            echo "No GitOps changes detected."
                        else
                            git add "$MANIFEST"

                            git commit -m "Deploy task-api build ${BUILD_NUMBER}"

                            git push origin main

                            echo "SUCCESS: GitOps repository updated."
                        fi
                    '''
                }
            }
        }

        // ==========================================
        // 11. ARCHIVE APPLICATION ARTIFACTS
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
