pipeline {
    agent any
    options {
        skipDefaultCheckout()
        disableConcurrentBuilds()
        skipStagesAfterUnstable()
        buildDiscarder(logRotator(numToKeepStr: '20', artifactNumToKeepStr: '10'))
    }
    parameters {
        string(name: 'BRANCH_NAME', defaultValue: 'develop', description: 'Git branch to build')
        choice(name: 'BUILD_TYPE', choices: ['SNAPSHOT', 'RELEASE'], description: 'Build type')
        string(name: 'RELEASE_VERSION', defaultValue: '', description: 'Release version, e.g. 1.0.0')
    }
    environment {
        JAVA_HOME = tool name: 'JDK-25', type: 'jdk'
        PATH = "${JAVA_HOME}/bin:${env.PATH}"
        PATH_TO_FX = "${env.HOME}/.sonoro/lib"
    }
    stages {
        stage('Checkout') {
            steps {
                // Use the same SSH URL and credential in the job's Pipeline SCM.
                git branch: params.BRANCH_NAME,
                    url: 'git@github.com:faocrates/sonoro.git',
                    credentialsId: 'sonoro-github-ssh'
            }
        }
        stage('Build & Test') {
            steps {
                // Remove stale reports even if the following preflight or build fails.
                sh 'rm -rf -- build/test-results/test build/reports/jacoco/test build/reports/spotbugs build/reports/pmd'
                script {
                    if (params.BUILD_TYPE == 'RELEASE' && !(params.RELEASE_VERSION ==~ /[0-9]+\.[0-9]+\.[0-9]+/)) {
                        error('RELEASE_VERSION must be a version such as 1.0.0')
                    }
                }
                sh '''
                    set -eu
                    test -s "$PATH_TO_FX/javafx.controls.jar"
                    command -v python3 >/dev/null || {
                        echo "Missing CI requirement: python3" >&2
                        exit 1
                    }
                    if [ "$BUILD_TYPE" = RELEASE ]; then
                        ./gradlew clean build jacocoTestReport spotbugsMain pmdMain prepareReleaseLibs -Pversion="$RELEASE_VERSION" --no-daemon
                    else
                        ./gradlew clean build jacocoTestReport spotbugsMain pmdMain prepareReleaseLibs --no-daemon
                    fi
                '''
            }
            post {
                always {
                    junit testResults: 'build/test-results/test/*.xml', allowEmptyResults: true
                    archiveArtifacts artifacts: 'build/test-results/test/*.xml,build/reports/jacoco/test/jacocoTestReport.xml,build/reports/jacoco/test/html/**/*,build/reports/spotbugs/main.xml,build/reports/spotbugs/main.html,build/reports/spotbugs/test.xml,build/reports/spotbugs/test.html,build/reports/pmd/main.xml,build/reports/pmd/main.html,build/reports/pmd/test.xml,build/reports/pmd/test.html',
                                     allowEmptyArchive: true
                }
            }
        }
        stage('Verify Quality Reports') {
            steps {
                sh 'python3 scripts/verify-quality-reports.py'
            }
        }
        stage('Code Coverage') {
            steps {
                recordCoverage(
                    tools: [[parser: 'JACOCO', pattern: 'build/reports/jacoco/test/jacocoTestReport.xml']],
                    sourceCodeRetention: 'EVERY_BUILD',
                    sourceDirectories: [[path: 'src/main/java']]
                )
            }
        }
        stage('Static Analysis') {
            steps {
                recordIssues(
                    tool: spotBugs(pattern: 'build/reports/spotbugs/main.xml'),
                    id: 'spotbugs',
                    name: 'SpotBugs',
                    failOnError: true
                )
                recordIssues(
                    tool: pmdParser(pattern: 'build/reports/pmd/main.xml'),
                    id: 'pmd',
                    name: 'PMD',
                    failOnError: true
                )
            }
        }
        stage('Archive Artifacts') {
            steps {
                archiveArtifacts artifacts: 'src/native/release-libs/*.jar,src/native/release-libs/SHA256SUMS', fingerprint: true
            }
        }
    }
}
