package stepDefinitions;

import base.BaseTest;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import pages.ResumePage;
import utils.ConfigReader;
import utils.DriverManager;
import utils.ExtentReportManager;
import utils.RunLog;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;

public class ResumeSteps extends BaseTest {

    private static final Logger log = LoggerFactory.getLogger(ResumeSteps.class);

    private ResumePage resumePage;
    private String screenshotPath;
    private String uploadedFileName;

    @And("I upload the latest resume from resumes folder")
    public void i_upload_the_latest_resume_from_resumes_folder() {
        RunLog.begin(5, "Uploading the new resume");
        String folderPath = ConfigReader.getInstance().getProperty("resume.folder");
        File folder = new File(folderPath);
        File[] pdfs = folder.listFiles((dir, name) -> name.toLowerCase().endsWith(".pdf"));

        if (pdfs == null || pdfs.length == 0) {
            RunLog.reason("No PDF resume found in " + folderPath);
        }
        Assert.assertTrue(pdfs != null && pdfs.length > 0,
                "No PDF files found in resumes folder: " + folderPath);

        File newest = Arrays.stream(pdfs)
                .max(Comparator.comparingLong(File::lastModified))
                .orElseThrow(() -> new RuntimeException("Could not determine newest PDF"));

        log.info("Uploading newest resume '{}' from {}", newest.getName(), folderPath);
        ExtentReportManager.getTest().info("Uploading newest resume: " + newest.getName());

        resumePage = new ResumePage(DriverManager.getDriver());
        uploadedFileName = newest.getName();
        RunLog.resumeSize(newest.length() / 1024);
        RunLog.reason("Naukri did not accept the file (the upload box was not found or did not respond)");
        resumePage.uploadResume(newest.getAbsolutePath());
        RunLog.reason(null);
        RunLog.ok(5, "New resume sent to Naukri at " + RunLog.time(RunLog.now()) + ": "
                + newest.getName() + " (" + (newest.length() / 1024) + " KB)");
        RunLog.detail("Naukri replaces the old resume automatically - no separate delete step");
    }

    @Then("the resume should show todays date")
    public void the_resume_should_show_todays_date() {
        RunLog.begin(6, "Waiting for Naukri to show the new resume with today's date (up to 90s)");
        boolean confirmed = resumePage.isUploadSuccessful(uploadedFileName);
        if (!confirmed) {
            log.error("Upload not confirmed - profile did not show today's date within the timeout");
            RunLog.reason("Naukri did not show " + uploadedFileName
                    + " with today's date within 90 seconds - the upload may not have gone through");
        }
        Assert.assertTrue(confirmed,
                "Upload not confirmed - the profile did not show '" + uploadedFileName
                        + "' with today's date within the timeout. "
                        + "Your existing resume is untouched.");
        log.info("Resume upload confirmed: profile shows '{}'", resumePage.getUploadedFileName());
        java.time.ZonedDateTime confirmedAt = RunLog.now();
        RunLog.markUploaded(uploadedFileName, confirmedAt);
        String shownName = resumePage.getUploadedFileName();
        String shownDate = resumePage.getUpdateDateText();
        RunLog.naukriShowsAfter(shownName + (shownDate.isEmpty() ? "" : " - " + shownDate));
        RunLog.ok(6, "Upload confirmed at " + RunLog.time(confirmedAt) + " - profile now shows "
                + shownName + " (" + shownDate + ")");
        try {
            resumePage.takeScreenshot("email_screenshot");
            RunLog.detail("Screenshot of your Naukri profile saved for the email");
        } catch (Exception e) {
            log.warn("Could not take the success screenshot: {}", e.getMessage());
        }
        ExtentReportManager.getTest()
                .pass("Resume updated. Profile now shows: " + resumePage.getUploadedFileName());
    }

    @And("a screenshot should be saved")
    public void a_screenshot_should_be_saved() {
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        screenshotPath = resumePage.takeScreenshot("upload_success_" + timestamp);
        Assert.assertTrue(new File(screenshotPath).exists(), "Screenshot was not saved");
        log.info("Screenshot saved: {}", screenshotPath);
        ExtentReportManager.getTest().pass("Screenshot saved: " + screenshotPath);
        ExtentReportManager.getTest().addScreenCaptureFromPath(screenshotPath, "Upload Success");
    }

    @And("extent report should be generated")
    public void extent_report_should_be_generated() {
        ExtentReportManager.flush();
        String reportPath = ExtentReportManager.getReportPath();
        Assert.assertNotNull(reportPath, "Extent report path was not initialised");
        log.info("Extent report generated at: {}", reportPath);
        ExtentReportManager.getTest().info("Extent report generated at: " + reportPath);
    }
}
