pipeline {
    agent any

    environment {
        MVN = 'C:\\Users\\Bharath Yadav\\tools\\apache-maven-3.9.9\\bin\\mvn.cmd'
    }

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
                bat 'if not exist resumes mkdir resumes'
                bat 'if not exist screenshots mkdir screenshots'
                bat 'if not exist reports mkdir reports'

                bat 'copy /Y resumes\\CI_SAMPLE_Resume.pdf resumes\\Resume.pdf || echo Sample resume already in place'

                withCredentials([
                    string(credentialsId: 'NAUKRI_EMAIL',    variable: 'NAUKRI_EMAIL'),
                    string(credentialsId: 'NAUKRI_PASSWORD', variable: 'NAUKRI_PASSWORD')
                ]) {
                    powershell """
                        \$file = "\$env:WORKSPACE\\src\\test\\resources\\config.properties"
                        \$content = Get-Content \$file
                        \$content = \$content -replace "^naukri\\.email=.*", ("naukri.email=" + \$env:NAUKRI_EMAIL)
                        \$content = \$content -replace "^naukri\\.password=.*", ("naukri.password=" + \$env:NAUKRI_PASSWORD)
                        \$content | Set-Content \$file
                        Write-Host "Credentials injected into config.properties"
                    """
                }
            }
        }

        stage('Build') {
            steps {
                bat '"%MVN%" clean compile test-compile -B'
            }
        }

        stage('Test') {
            steps {
                bat '"%MVN%" test -B'
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/junitreports/*.xml',
                          allowEmptyResults: true
                }
            }
        }

        stage('Report') {
            steps {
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
