pipeline {
    agent any

    options {
        buildDiscarder(logRotator(numToKeepStr: '10'))
        timestamps()
        timeout(time: 20, unit: 'MINUTES')
    }

    stages {

        stage('Checkout') {
            steps {
                git branch: 'main',
                    url: 'https://github.com/BharathYadav555/NaukriAutomation.git'
            }
        }

        stage('Setup') {
            steps {
                // Ensure runtime folders exist
                bat 'if not exist resumes mkdir resumes'
                bat 'if not exist screenshots mkdir screenshots'
                bat 'if not exist reports mkdir reports'

                // Copy CI sample resume into resumes folder so the test has a file to upload
                bat 'copy /Y resumes\\CI_SAMPLE_Resume.pdf resumes\\Resume.pdf || echo Sample resume already in place'

                // Inject credentials from Jenkins into config.properties
                // This overwrites the email and password lines so hardcoded values are never used
                withCredentials([
                    string(credentialsId: 'NAUKRI_EMAIL',    variable: 'NAUKRI_EMAIL'),
                    string(credentialsId: 'NAUKRI_PASSWORD', variable: 'NAUKRI_PASSWORD')
                ]) {
                    powershell '''
                        $file = "src\\test\\resources\\config.properties"
                        $content = Get-Content $file
                        $content = $content -replace "^naukri\\.email=.*", ("naukri.email=" + $env:NAUKRI_EMAIL)
                        $content = $content -replace "^naukri\\.password=.*", ("naukri.password=" + $env:NAUKRI_PASSWORD)
                        $content | Set-Content $file
                        Write-Host "Credentials injected into config.properties"
                    '''
                }
            }
        }

        stage('Build') {
            steps {
                bat 'mvn clean compile test-compile -B'
            }
        }

        stage('Test') {
            steps {
                bat 'mvn test -B'
            }
            post {
                // Always collect results even if tests fail
                always {
                    junit testResults: 'target/surefire-reports/junitreports/*.xml',
                          allowEmptyResults: true
                }
            }
        }

        stage('Report') {
            steps {
                // Publish Extent HTML reports from the reports/ folder
                publishHTML(target: [
                    allowMissing         : true,
                    alwaysLinkToLastBuild: true,
                    keepAll              : true,
                    reportDir            : 'reports',
                    reportFiles          : '*.html',
                    reportName           : 'Extent Report'
                ])
            }
        }

        stage('Archive Artifacts') {
            steps {
                archiveArtifacts artifacts: 'reports/**,screenshots/**,target/surefire-reports/**',
                                 allowEmptyArchive: true,
                                 fingerprint: true
            }
        }
    }

    post {
        always {
            echo "Build finished — status: ${currentBuild.currentResult}"
        }
        success {
            echo "All tests passed. Extent report and screenshots are archived."
        }
        failure {
            echo "Tests failed. Check the Extent Report and screenshots for details."
        }
    }
}
