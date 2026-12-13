package stepDefinitions;

import com.aventstack.extentreports.ExtentTest;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import utils.DriverManager;
import utils.ExtentReportManager;
import utils.RunLog;

import java.util.Base64;

/**
 * The single place that holds the per-scenario Cucumber lifecycle. This class is
 * never extended, so its hooks register exactly once and run once per scenario.
 *
 * Equivalent to the @BeforeMethod/@AfterMethod the prompt described for BaseTest,
 * relocated here because Cucumber does not allow step classes to inherit hooks.
 */
public class Hooks {

    private static final Logger log = LoggerFactory.getLogger(Hooks.class);

    @Before
    public void setUp(Scenario scenario) {
        log.info("===== Starting scenario: {} =====", scenario.getName());
        RunLog.banner();
        RunLog.begin(1, "Opening Chrome browser");
        DriverManager.createDriver();
        RunLog.ok(1, "Chrome browser opened");
        ExtentTest test = ExtentReportManager.createTest(scenario.getName());
        test.info("Browser launched for scenario: " + scenario.getName());
    }

    @After
    public void tearDown(Scenario scenario) {
        WebDriver driver = DriverManager.getDriver();
        ExtentTest test = ExtentReportManager.getTest();

        if (driver != null) {
            if (scenario.isFailed()) {
                log.error("Scenario FAILED: {}", scenario.getName());
                RunLog.failCurrentStep();
                try {
                    byte[] shot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
                    scenario.attach(shot, "image/png", "failure-screenshot");
                    saveEmailScreenshot(shot);
                    if (test != null) {
                        test.fail("Scenario FAILED: " + scenario.getName());
                        test.addScreenCaptureFromBase64String(
                                Base64.getEncoder().encodeToString(shot), "Failure Screenshot");
                    }
                } catch (Exception e) {
                    log.warn("Could not capture failure screenshot: {}", e.getMessage());
                }
            } else {
                log.info("Scenario PASSED: {}", scenario.getName());
                if (test != null) {
                    test.pass("Scenario PASSED: " + scenario.getName());
                }
            }
        }

        ExtentReportManager.flush();
        if (scenario.isFailed() && driver == null) {
            RunLog.failCurrentStep();
        }
        if (driver != null) {
            DriverManager.quitDriver();
            RunLog.ok(8, "Browser closed");
        }
        RunLog.finish(!scenario.isFailed());
    }

    /** Keep a copy of the failure screenshot for the notification email. */
    private void saveEmailScreenshot(byte[] png) {
        try {
            java.io.File folder = new java.io.File(
                    utils.ConfigReader.getInstance().getProperty("screenshot.folder", "screenshots/"));
            folder.mkdirs();
            java.nio.file.Files.write(new java.io.File(folder, "email_screenshot.png").toPath(), png);
        } catch (Exception e) {
            log.warn("Could not save the screenshot for the email: {}", e.getMessage());
        }
    }
}
