# Naukri Resume Automation

Automated test suite for the [Naukri.com](https://www.naukri.com) job portal. It logs in, navigates to the
profile, uploads/updates the resume, verifies the update date, and logs out — all driven through
**Selenium + Cucumber (BDD)** with rich **Extent** HTML reports and screenshots.

## Tech Stack

| Component          | Version  |
|--------------------|----------|
| Java               | 17       |
| Maven              | 3.x      |
| Selenium           | 4.18.1   |
| Cucumber           | 7.15.0   |
| TestNG             | 7.9.0    |
| Extent Reports     | 5.1.1    |
| WebDriverManager   | 5.7.0    |

The project follows the **Page Object Model (POM)** with Cucumber feature files as the test specification layer.

## Prerequisites

Before running the suite, make sure you have:

- **Java 17** (JDK) — verify with `java -version`
- **Maven 3.x** — verify with `mvn -version`
- **Google Chrome** — a recent stable version (the matching ChromeDriver is resolved automatically by WebDriverManager)
- Internet access (required to reach Naukri.com and download Maven dependencies)

## Setup

1. **Clone the repository**

   ```bash
   git clone <repository-url>
   cd NaukriAutomation
   ```

2. **Install dependencies / compile**

   ```bash
   mvn clean install
   ```

3. **Configure credentials**

   This project ships a template, `src/test/resources/config.properties.example`, with placeholder
   values. The real `config.properties` is **never committed** (it's gitignored) — each developer
   creates their own.

   1. **Copy the template** to the real config file:

      ```bash
      # Windows (PowerShell)
      Copy-Item src/test/resources/config.properties.example src/test/resources/config.properties

      # macOS / Linux
      cp src/test/resources/config.properties.example src/test/resources/config.properties
      ```

   2. **Replace the placeholder values** in `src/test/resources/config.properties` with your actual
      credentials and paths:

      ```properties
      naukri.url=https://www.naukri.com
      naukri.email=YOUR_EMAIL_HERE
      naukri.password=YOUR_PASSWORD_HERE
      resume.folder=C:\\Users\\YOUR_USERNAME\\Documents\\NaukriAutomation\\resumes\\
      screenshot.folder=C:\\Users\\YOUR_USERNAME\\Documents\\NaukriAutomation\\screenshots\\
      report.folder=C:\\Users\\YOUR_USERNAME\\Documents\\NaukriAutomation\\reports\\
      ```

   > ⚠️ **NEVER commit `config.properties` to git.** It holds live credentials and is listed in
   > `.gitignore`. Only the `.example` template — with placeholders — belongs in version control.

4. **Add your resume** — place the resume file you want uploaded inside the `resumes/` folder
   (e.g. `resumes/Resume.pdf`).

   > **Note:** `resumes/CI_SAMPLE_Resume.pdf` is committed for GitHub Actions E2E testing only —
   > it is a non-personal dummy PDF. Local developers use their own `Resume.pdf`, which is
   > gitignored. The E2E workflow copies the sample to `Resume.pdf` at runtime so the upload step
   > has a file to work with.

## Running the Tests

Run the full suite via Maven:

```bash
mvn test
```

The Surefire plugin is configured to execute the Cucumber runner at `src/test/java/runner/TestRunner.java`.

> **VS Code users:** a one-click "Run Maven Tests" task is preconfigured under
> *Terminal → Run Task* (see `.vscode/tasks.json`).

## Reports & Screenshots

After a run, artifacts are written to:

| Artifact                | Location                                              |
|-------------------------|-------------------------------------------------------|
| Extent HTML report      | `reports/NaukriResumeUpload_<timestamp>.html`         |
| Cucumber HTML report    | `reports/cucumber-html-report.html`                   |
| Cucumber JSON           | `reports/cucumber.json`                               |
| Screenshots             | `screenshots/` (e.g. `upload_success_<timestamp>.png`, `logout_success.png`) |
| TestNG/Surefire reports | `target/surefire-reports/`                            |

Open the timestamped HTML file in `reports/` for the full step-by-step run with embedded screenshots.

## Troubleshooting

| Issue | Resolution |
|-------|------------|
| `config.properties not found` | The file isn't committed — create it under `src/test/resources/` (see Setup step 3). |
| ChromeDriver / browser version mismatch | Update Chrome to the latest stable; WebDriverManager auto-resolves the matching driver. Clear `~/.cache/selenium` if it gets stuck. |
| Login fails | Verify `naukri.email` / `naukri.password` in `config.properties`; check for a CAPTCHA or OTP prompt on the live site. |
| Resume upload fails | Confirm the file exists in `resumes/` and that `resume.folder` in config points to the correct absolute path. |
| Logout verification fails | Logout is confirmed via the email field on `/nlogin/login`; transient redirects can cause flakiness — re-run the test. |
| `mvn test` runs no tests | Ensure the Surefire `<include>` still points at `runner/TestRunner.java` and the runner class is intact. |
| Build/compile errors | Run `mvn clean install` to refresh dependencies; confirm `java -version` reports Java 17. |

## Support

For questions, issues, or contributions:

- **Maintainer:** bharathyadavkpb@gmail.com
- Open an issue in the repository's issue tracker with run logs and the relevant Extent report attached.
