package pages;

import base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import utils.ConfigReader;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Resume upload area on the profile page.
 *
 * The file input (id="attachCV") is hidden, so we wait for its PRESENCE (not
 * visibility) before sending the file path. The upload is asynchronous, so
 * success is confirmed by polling until the displayed "Uploaded on" date shows
 * today's date -- mirroring the proven Python logic.
 */
public class ResumePage extends BasePage {

    private final By fileInput = By.id("attachCV");
    private final By resumeName =
            By.xpath("//div[contains(@class,'resume-name-inline')]//div[contains(@class,'exten')]");
    private final By updateOn = By.xpath("//div[contains(@class,'updateOn')]");

    public ResumePage(WebDriver driver) {
        super(driver);
    }

    public void uploadResume(String filePath) {
        WebElement input = wait.until(ExpectedConditions.presenceOfElementLocated(fileInput));
        input.sendKeys(filePath);
    }

    /** Poll until the profile shows today's date next to the resume (configurable timeout/interval). */
    public boolean waitForUploadConfirmation() {
        String todayPadded = new SimpleDateFormat("MMM dd, yyyy", Locale.ENGLISH).format(new Date());
        String todayUnpadded = new SimpleDateFormat("MMM d, yyyy", Locale.ENGLISH).format(new Date());

        ConfigReader config = ConfigReader.getInstance();
        long timeoutMillis = config.getIntProperty("wait.upload.timeout.seconds", 90) * 1000L;
        int pollIntervalMillis = config.getIntProperty("wait.poll.interval.millis", 1000);

        long deadline = System.currentTimeMillis() + timeoutMillis;
        while (System.currentTimeMillis() < deadline) {
            try {
                String text = driver.findElement(updateOn).getText();
                if (text != null && (text.contains(todayPadded) || text.contains(todayUnpadded))) {
                    return true;
                }
            } catch (Exception ignored) {
                // element may re-render during upload
            }
            try {
                Thread.sleep(pollIntervalMillis);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        return false;
    }

    public String getUploadedFileName() {
        try {
            return getElementText(resumeName);
        } catch (Exception e) {
            return "";
        }
    }

    public boolean isUploadSuccessful() {
        return waitForUploadConfirmation();
    }
}
