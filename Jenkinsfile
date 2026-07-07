pipeline {
    agent any

    environment {
        MVN = 'C:\\Users\\Bharath Yadav\\tools\\apache-maven-3.9.9\\bin\\mvn.cmd'
    }

    triggers {
        cron('0 8,12,16 * * *')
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
                    powershell '''
                        $file = "$env:WORKSPACE\\src\\test\\resources\\config.properties"
                        $ws = $env:WORKSPACE.Replace('\\', '/')
                        $content = @"
naukri.url=https://www.naukri.com
naukri.email=$env:NAUKRI_EMAIL
naukri.password=$env:NAUKRI_PASSWORD
resume.folder=$ws/resumes/
screenshot.folder=$ws/screenshots/
report.folder=$ws/reports/
wait.explicit.seconds=30
wait.implicit.seconds=5
wait.upload.timeout.seconds=90
wait.poll.interval.millis=1000
"@
                        [System.IO.File]::WriteAllText($file, $content, [System.Text.UTF8Encoding]::new($false))
                        Write-Host "config.properties created with injected credentials"
                    '''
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
            mail to: 'bharathyadav55555@gmail.com',
                 subject: "✅ Naukri Resume Upload SUCCESS — Build #${env.BUILD_NUMBER}",
                 body: """\
Resume uploaded successfully on Naukri.

Build   : #${env.BUILD_NUMBER}
Status  : ${currentBuild.currentResult}
Time    : ${new Date()}
Details : ${env.BUILD_URL}

Your resume is now refreshed and visible to recruiters.
"""
        }
        failure {
            echo "Tests failed. Check the Extent Report and screenshots for details."
            mail to: 'bharathyadav55555@gmail.com',
                 subject: "❌ Naukri Resume Upload FAILED — Build #${env.BUILD_NUMBER}",
                 body: """\
Resume upload failed on Naukri. Manual action may be required.

Build   : #${env.BUILD_NUMBER}
Status  : ${currentBuild.currentResult}
Time    : ${new Date()}
Details : ${env.BUILD_URL}

Check the console output for the error details.
"""
        }
    }
}
