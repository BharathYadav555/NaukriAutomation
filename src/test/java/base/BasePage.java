package base;

import org.apache.commons.io.FileUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import utils.ConfigReader;

import java.io.File;
import java.time.Duration;

/**
 * Reusable Selenium helpers inherited by every page object.
 */
public class BasePage {

    private static final Logger log = LoggerFactory.getLogger(BasePage.class);

    protected final WebDriver driver;
    protected final WebDriverWait wait;

    public BasePage(WebDriver driver) {
        this.driver = driver;
        int explicitWaitSeconds = ConfigReader.getInstance()
                .getIntProperty("wait.explicit.seconds", 30);
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(explicitWaitSeconds));
    }

    /** Explicit wait (configurable via wait.explicit.seconds) for an element to be visible. */
    public WebElement waitForElement(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    /** Wait for clickability, then click. */
    public void clickElement(By locator) {
        wait.until(ExpectedConditions.elementToBeClickable(locator)).click();
    }

    /** Wait, clear, then type. */
    public void enterText(By locator, String text) {
        WebElement element = waitForElement(locator);
        element.clear();
        element.sendKeys(text);
    }

    /** True if the element becomes visible within the wait window, else false. */
    public boolean isElementVisible(By locator) {
        try {
            return waitForElement(locator).isDisplayed();
        } catch (Exception e) {
            log.debug("Element not visible within wait window: {}", locator);
            return false;
        }
    }

    /** Save a PNG screenshot to the configured screenshots folder; returns the full path. */
    public String takeScreenshot(String fileName) {
        try {
            String folder = ConfigReader.getInstance().getProperty("screenshot.folder");
            new File(folder).mkdirs();
            File source = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
            String path = folder + fileName + ".png";
            FileUtils.copyFile(source, new File(path));
            return path;
        } catch (Exception e) {
            throw new RuntimeException("Failed to take screenshot '" + fileName + "': " + e.getMessage(), e);
        }
    }

    /** Wait until document.readyState == 'complete'. */
    public void waitForPageLoad() {
        wait.until(d -> "complete".equals(
                ((JavascriptExecutor) d).executeScript("return document.readyState")));
    }

    /** Scroll an element into the centre of the viewport. */
    public void scrollToElement(By locator) {
        WebElement element = waitForElement(locator);
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].scrollIntoView({block:'center'});", element);
    }

    /** Return the visible text of an element. */
    public String getElementText(By locator) {
        return waitForElement(locator).getText();
    }
}
