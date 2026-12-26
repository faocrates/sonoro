pipeline {
    agent any
    options {
        skipDefaultCheckout()
        disableConcurrentBuilds()
        buildDiscarder(logRotator(numToKeepStr: '20', artifactNumToKeepStr: '10'))
    }
    parameters {
        string(name: 'BRANCH_NAME', defaultValue: 'main', description: 'Git branch to build')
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
                script {
                    if (params.BUILD_TYPE == 'RELEASE' && !(params.RELEASE_VERSION ==~ /[0-9]+\.[0-9]+\.[0-9]+/)) {
                        error('RELEASE_VERSION must be a version such as 1.0.0')
                    }
                }
                sh '''
                    test -s "$PATH_TO_FX/javafx.controls.jar"
                    if [ "$BUILD_TYPE" = RELEASE ]; then
                        ./gradlew clean build jacocoTestReport prepareReleaseLibs -Pversion="$RELEASE_VERSION" --no-daemon
                    else
                        ./gradlew clean build jacocoTestReport prepareReleaseLibs --no-daemon
                    fi
                '''
            }
        }
        stage('Archive Artifacts') {
            steps {
                archiveArtifacts artifacts: 'src/native/release-libs/*.jar,src/native/release-libs/SHA256SUMS', fingerprint: true
            }
        }
    }
    post {
        always {
            junit testResults: 'build/test-results/test/*.xml', allowEmptyResults: true
            script {
                if (fileExists('build/reports/jacoco/test/jacocoTestReport.xml')) {
                    recordCoverage(tools: [[parser: 'JACOCO', pattern: 'build/reports/jacoco/test/jacocoTestReport.xml']], sourceCodeRetention: 'EVERY_BUILD', sourceDirectories: [[path: 'src/main/java']])
                }
            }
        }
    }
}
