// Lab 15 - Jenkins CI/CD pipeline for regression testing. Variant 10:
//   nightly full regression every day 02:00-02:59, timeout 30 min,
//   keep 20 builds, rerun failing tests 2 times (pom.xml: rerun.count),
//   prioritisation criterion: fault-detection history.

// Runs Maven on both Windows (bat) and Linux (sh) agents.
def mvn(String args) {
    String cmd = "mvn -B -ntp ${args}"
    if (isUnix()) {
        sh cmd
    } else {
        bat cmd
    }
}

pipeline {
    agent any

    tools {
        jdk 'jdk21'
        maven 'maven-3.9'
    }

    parameters {
        choice(name: 'SUITE', choices: ['regression', 'smoke', 'full'],
               description: 'smoke - only Smoke; regression - Smoke + Regression + Quality; full - everything incl. Nightly')
        booleanParam(name: 'FORCE_UI', defaultValue: false,
                     description: 'Run the Nightly stage (UI tests + PIT) now, without waiting for the night')
    }

    triggers {
        pollSCM('H/2 * * * *')   // Jenkins is local, GitHub cannot reach it -> poll the repository
        cron('50 9 * * *')       // TEMPORARY for the schedule check (stage 5); variant 10 value: 'H 2 * * *'
    }

    options {
        timeout(time: 30, unit: 'MINUTES')               // variant 10
        buildDiscarder(logRotator(numToKeepStr: '20'))   // variant 10
        timestamps()
        disableConcurrentBuilds()
    }

    environment {
        SELENIUM_GRID_URL = 'http://localhost:4444'      // selenium-server standalone (instead of a container)
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
                script {
                    def causes = currentBuild.getBuildCauses().collect { it.shortDescription }
                    echo "Build cause: ${causes.join('; ')} | SUITE=${params.SUITE} FORCE_UI=${params.FORCE_UI}"
                }
            }
        }

        stage('Build') {
            steps {
                mvn 'clean test-compile'
            }
        }

        stage('Smoke') {
            steps {
                // here a failed test must stop the pipeline, so failures are NOT ignored
                mvn '-Psmoke test -Djacoco.skip=true -Dmaven.test.failure.ignore=false -Dsurefire.reports=target/smoke-reports'
            }
            post {
                always {
                    junit testResults: 'target/smoke-reports/*.xml', allowEmptyResults: true
                }
            }
        }

        stage('Regression') {
            when { expression { params.SUITE != 'smoke' } }
            steps {
                // unit (Surefire) + integration (Failsafe) tests with JaCoCo;
                // failed tests do not fail Maven -> junit marks the build UNSTABLE
                mvn '-Pregression verify'
            }
            post {
                always {
                    // recorded inside the stage -> Stage View shows which stage caught the regression
                    junit testResults: 'target/surefire-reports/*.xml, target/failsafe-reports/*.xml', allowEmptyResults: true
                }
            }
        }

        stage('Quality') {
            when { expression { params.SUITE != 'smoke' } }
            steps {
                withSonarQubeEnv('sonarqube') {
                    mvn 'sonar:sonar -Dsonar.projectKey=bank-account'
                }
                timeout(time: 5, unit: 'MINUTES') {
                    // the SonarQube webhook /sonarqube-webhook/ reports the result; Failed gate -> pipeline stops
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Nightly') {
            when {
                anyOf {
                    triggeredBy 'TimerTrigger'
                    expression { params.FORCE_UI }
                    expression { params.SUITE == 'full' }
                }
            }
            parallel {
                stage('UI tests') {
                    steps {
                        mvn '-Pui surefire:test -Djacoco.skip=true -Dsurefire.reports=target/ui-reports'
                    }
                    post {
                        always {
                            junit testResults: 'target/ui-reports/*.xml', allowEmptyResults: true
                        }
                    }
                }
                stage('Mutation (PIT)') {
                    steps {
                        mvn 'org.pitest:pitest-maven:mutationCoverage'
                    }
                }
            }
        }
    }

    post {
        always {
            // test results are recorded inside the Smoke / Regression / UI stages
            recordCoverage(tools: [[parser: 'JACOCO',
                                    pattern: 'target/site/jacoco/jacoco.xml, target/site/jacoco-it/jacoco.xml']],
                           id: 'jacoco', name: 'JaCoCo coverage',
                           sourceCodeRetention: 'EVERY_BUILD',
                           qualityGates: [[threshold: 70.0, metric: 'LINE', baseline: 'PROJECT', criticality: 'UNSTABLE']])
            allure results: [[path: 'target/allure-results']]
            archiveArtifacts artifacts: 'target/pit-reports/**', allowEmptyArchive: true
        }
        regression {
            script {
                def prev = currentBuild.previousBuild?.result ?: 'none'
                currentBuild.description = "REGRESSION appeared: ${prev} -> ${currentBuild.currentResult}"
            }
        }
        fixed {
            script {
                def prev = currentBuild.previousBuild?.result ?: 'none'
                currentBuild.description = "FIXED: ${prev} -> SUCCESS"
            }
        }
        cleanup {
            cleanWs()
        }
    }
}
