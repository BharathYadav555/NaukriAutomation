package stepDefinitions;

import base.BaseTest;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Then;
import org.testng.Assert;
import pages.ResumePage;
import utils.ConfigReader;
import utils.DriverManager;
import utils.ExtentReportManager;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;

public class ResumeSteps extends BaseTest {

    private ResumePage resumePage;
    private String screenshotPath;

    @And("I upload the latest resume from resumes folder")
    public void i_upload_the_latest_resume_from_resumes_folder() {
        String folderPath = ConfigReader.getInstance().getProperty("resume.folder");
        File folder = new File(folderPath);
        File[] pdfs = folder.listFiles((dir, name) -> name.toLowerCase().endsWith(".pdf"));

        Assert.assertTrue(pdfs != null && pdfs.length > 0,
                "No PDF files found in resumes folder: " + folderPath);

        File newest = Arrays.stream(pdfs)
                .max(Comparator.comparingLong(File::lastModified))
                .orElseThrow(() -> new RuntimeException("Could not determine newest PDF"));

        ExtentReportManager.getTest().info("Uploading newest resume: " + newest.getName());

        resumePage = new ResumePage(DriverManager.getDriver());
        resumePage.uploadResume(newest.getAbsolutePath());
    }

    @Then("the resume should show todays date")
    public void the_resume_should_show_todays_date() {
        boolean confirmed = resumePage.isUploadSuccessful();
        Assert.assertTrue(confirmed,
                "Upload not confirmed - the profile did not show today's date within 90s. "
                        + "Your existing resume is untouched.");
        ExtentReportManager.getTest()
                .pass("Resume updated. Profile now shows: " + resumePage.getUploadedFileName());
    }

    @And("a screenshot should be saved")
    public void a_screenshot_should_be_saved() {
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        screenshotPath = resumePage.takeScreenshot("upload_success_" + timestamp);
        Assert.assertTrue(new File(screenshotPath).exists(), "Screenshot was not saved");
        ExtentReportManager.getTest().pass("Screenshot saved: " + screenshotPath);
        ExtentReportManager.getTest().addScreenCaptureFromPath(screenshotPath, "Upload Success");
    }

    @And("extent report should be generated")
    public void extent_report_should_be_generated() {
        ExtentReportManager.flush();
        String reportPath = ExtentReportManager.getReportPath();
        Assert.assertNotNull(reportPath, "Extent report path was not initialised");
        ExtentReportManager.getTest().info("Extent report generated at: " + reportPath);
    }
}
