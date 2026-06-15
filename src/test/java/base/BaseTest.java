package base;

import org.apache.commons.io.FileUtils;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import utils.ConfigReader;
import utils.DriverManager;
import utils.ExtentReportManager;

import java.io.File;

/**
 * Shared base for every step-definition class.
 *
 * IMPORTANT: this class must NOT define Cucumber hooks or step definitions.
 * Cucumber forbids a glue class (step definitions) from extending another class
 * that declares hooks/steps (throws InvalidMethodException at load time). The
 * per-scenario lifecycle (driver init/quit, Extent test, screenshot on failure)
 * therefore lives in {@link stepDefinitions.Hooks} instead.
 *
 * Step definitions extend this to access the one shared browser via
 * {@link #getDriver()} (backed by {@link DriverManager}'s ThreadLocal) and the
 * {@link #takeScreenshot(String)} helper.
 */
public class BaseTest {

    /** The single shared browser used by all step definitions. */
    protected WebDriver getDriver() {
        return DriverManager.getDriver();
    }

    /**
     * Capture a PNG into the configured screenshots folder and embed it in the
     * current Extent test. Returns the full path of the saved file.
     */
    protected String takeScreenshot(String fileName) {
        try {
            String folder = ConfigReader.getInstance().getProperty("screenshot.folder");
            new File(folder).mkdirs();
            File source = ((TakesScreenshot) getDriver()).getScreenshotAs(OutputType.FILE);
            String path = folder + fileName + ".png";
            FileUtils.copyFile(source, new File(path));
            if (ExtentReportManager.getTest() != null) {
                ExtentReportManager.getTest().pass("Screenshot saved: " + path);
                ExtentReportManager.getTest().addScreenCaptureFromPath(path, fileName);
            }
            return path;
        } catch (Exception e) {
            throw new RuntimeException("Failed to take screenshot '" + fileName + "': " + e.getMessage(), e);
        }
    }
}
