package stepDefinitions;

import com.aventstack.extentreports.ExtentTest;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import utils.DriverManager;
import utils.ExtentReportManager;

import java.util.Base64;

/**
 * The single place that holds the per-scenario Cucumber lifecycle. This class is
 * never extended, so its hooks register exactly once and run once per scenario.
 *
 * Equivalent to the @BeforeMethod/@AfterMethod the prompt described for BaseTest,
 * relocated here because Cucumber does not allow step classes to inherit hooks.
 */
public class Hooks {

    @Before
    public void setUp(Scenario scenario) {
        DriverManager.createDriver();
        ExtentTest test = ExtentReportManager.createTest(scenario.getName());
        test.info("Browser launched for scenario: " + scenario.getName());
    }

    @After
    public void tearDown(Scenario scenario) {
        WebDriver driver = DriverManager.getDriver();
        ExtentTest test = ExtentReportManager.getTest();

        if (driver != null) {
            if (scenario.isFailed()) {
                try {
                    byte[] shot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
                    scenario.attach(shot, "image/png", "failure-screenshot");
                    if (test != null) {
                        test.fail("Scenario FAILED: " + scenario.getName());
                        test.addScreenCaptureFromBase64String(
                                Base64.getEncoder().encodeToString(shot), "Failure Screenshot");
                    }
                } catch (Exception ignored) {
                    // screenshot is best-effort
                }
            } else if (test != null) {
                test.pass("Scenario PASSED: " + scenario.getName());
            }
        }

        ExtentReportManager.flush();
        DriverManager.quitDriver();
    }
}
