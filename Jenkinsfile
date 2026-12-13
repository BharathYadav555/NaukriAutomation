pipeline {
    agent any

    environment {
        MVN       = 'C:\\Users\\Bharath Yadav\\tools\\apache-maven-3.9.9\\bin\\mvn.cmd'
        USERS_DIR = 'C:\\NaukriUsers'
        // Real resume used when a user's .properties file has no 'resume=' line.
        // Lives OUTSIDE the Jenkins workspace (Resume.pdf is gitignored, so a fresh checkout never has it).
        DEFAULT_RESUME = 'C:\\Users\\Bharath Yadav\\Documents\\NaukriAutomation\\resumes\\Resume.pdf'
    }

    triggers {
        cron('0 8,12,16 * * *')
    }

    options {
        buildDiscarder(logRotator(numToKeepStr: '10'))
        timestamps()
        timeout(time: 60, unit: 'MINUTES')
    }

    stages {

        stage('Checkout') {
            steps {
                git branch: 'main',
                    url: 'https://github.com/BharathYadav555/NaukriAutomation.git'
            }
        }

        stage('Build') {
            steps {
                bat '"%MVN%" clean compile test-compile -B'
            }
        }

        stage('Upload Resumes') {
            steps {
                script {
                    // Get list of user property files
                    def userFiles = powershell(
                        script: 'Get-ChildItem "C:\\NaukriUsers\\*.properties" | Select-Object -ExpandProperty FullName',
                        returnStdout: true
                    ).trim()

                    if (!userFiles) {
                        error "No user files found in C:\\NaukriUsers\\ — add at least one .properties file"
                    }

                    userFiles.split('\r?\n').each { filePath ->
                        filePath = filePath.trim()
                        if (!filePath) return

                        def userName = filePath.tokenize('\\').last().replace('.properties', '')
                        echo "====== Processing: ${userName} ======"

                        // Setup folders
                        bat 'if not exist resumes mkdir resumes'
                        bat 'if not exist screenshots mkdir screenshots'
                        bat 'if not exist reports mkdir reports'

                        // Create config.properties from user file (credentials stay in PS, never logged)
                        powershell """
                            \$props = @{}
                            Get-Content '${filePath}' | ForEach-Object {
                                if (\$_ -match '^([^#][^=]*)=(.+)') {
                                    \$props[\$matches[1].Trim()] = \$matches[2].Trim()
                                }
                            }
                            # Pick this user's real resume: 'resume=' in their .properties, else DEFAULT_RESUME
                            \$resume = \$props['resume']
                            if (-not \$resume) { \$resume = \$env:DEFAULT_RESUME }
                            if (-not (Test-Path -LiteralPath \$resume)) {
                                throw "Resume not found for ${userName}: \$resume"
                            }
                            # Stage ONLY that file in a clean folder, so the 'newest PDF' logic
                            # can never pick CI_SAMPLE_Resume.pdf (the blank CI sample)
                            \$runDir = Join-Path \$env:WORKSPACE 'run_resume'
                            if (Test-Path \$runDir) { Remove-Item \$runDir -Recurse -Force }
                            New-Item -ItemType Directory -Path \$runDir | Out-Null
                            Copy-Item -LiteralPath \$resume -Destination \$runDir
                            Write-Host "Resume for ${userName}: \$(Split-Path \$resume -Leaf) (\$((Get-Item -LiteralPath \$resume).Length) bytes)"

                            \$ws = \$env:WORKSPACE.Replace('\\', '/')
                            \$config = "naukri.url=https://www.naukri.com`n" +
                                       "naukri.email=\$(\$props['email'])`n" +
                                       "naukri.password=\$(\$props['password'])`n" +
                                       "resume.folder=\$ws/run_resume/`n" +
                                       "screenshot.folder=\$ws/screenshots/`n" +
                                       "report.folder=\$ws/reports/`n" +
                                       "wait.explicit.seconds=30`n" +
                                       "wait.implicit.seconds=5`n" +
                                       "wait.upload.timeout.seconds=90`n" +
                                       "wait.poll.interval.millis=1000"
                            [System.IO.File]::WriteAllText(
                                "\$env:WORKSPACE\\src\\test\\resources\\config.properties",
                                \$config,
                                [System.Text.UTF8Encoding]::new(\$false)
                            )
                            Write-Host "Config created for user: ${userName}"
                        """

                        // Run the test and capture result
                        def result = bat(script: '"%MVN%" test -B', returnStatus: true)

                        // Read notify email from user file for notification
                        def notifyEmail = powershell(
                            script: """
                                \$props = @{}
                                Get-Content '${filePath}' | ForEach-Object {
                                    if (\$_ -match '^([^#][^=]*)=(.+)') {
                                        \$props[\$matches[1].Trim()] = \$matches[2].Trim()
                                    }
                                }
                                \$props['notify']
                            """,
                            returnStdout: true
                        ).trim()

                        if (result == 0) {
                            echo "SUCCESS for ${userName}"
                            try {
                                mail to: notifyEmail,
                                     subject: "✅ Naukri Resume Upload SUCCESS — ${userName} — Build #${env.BUILD_NUMBER}",
                                     body: """\
Resume uploaded successfully for ${userName}.

Build   : #${env.BUILD_NUMBER}
Status  : SUCCESS
Time    : ${new Date()}
Details : ${env.BUILD_URL}

Your resume is now refreshed and visible to recruiters.
"""
                            } catch (err) {
                                echo "WARNING: notification email not sent (${err.getMessage()}). Check Manage Jenkins > System > E-mail Notification."
                            }
                        } else {
                            echo "FAILED for ${userName}"
                            // returnStatus hides the test failure, so mark the build red explicitly
                            currentBuild.result = 'FAILURE'
                            try {
                                mail to: notifyEmail,
                                     subject: "❌ Naukri Resume Upload FAILED — ${userName} — Build #${env.BUILD_NUMBER}",
                                     body: """\
Resume upload failed for ${userName}. Manual action may be required.

Build   : #${env.BUILD_NUMBER}
Status  : FAILURE
Time    : ${new Date()}
Details : ${env.BUILD_URL}

Check the console output for error details.
"""
                            } catch (err) {
                                echo "WARNING: notification email not sent (${err.getMessage()}). Check Manage Jenkins > System > E-mail Notification."
                            }
                        }
                    }
                }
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
    }
}
