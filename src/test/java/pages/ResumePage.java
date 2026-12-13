package pages;

import base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

    private static final Logger log = LoggerFactory.getLogger(ResumePage.class);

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

    /**
     * Poll until the profile shows today's date AND the file we just uploaded.
     * Checking the date alone gave false passes: after an earlier run the same day,
     * the date already read "today" before the new upload finished.
     */
    public boolean waitForUploadConfirmation(String expectedFileName) {
        String expectedBase = expectedFileName.replaceAll("(?i)\\.pdf$", "").toLowerCase(Locale.ENGLISH);
        String todayPadded = new SimpleDateFormat("MMM dd, yyyy", Locale.ENGLISH).format(new Date());
        String todayUnpadded = new SimpleDateFormat("MMM d, yyyy", Locale.ENGLISH).format(new Date());

        ConfigReader config = ConfigReader.getInstance();
        long timeoutSeconds = config.getIntProperty("wait.upload.timeout.seconds", 90);
        long timeoutMillis = timeoutSeconds * 1000L;
        int pollIntervalMillis = config.getIntProperty("wait.poll.interval.millis", 1000);

        log.info("Polling up to {}s for the resume update date to show today", timeoutSeconds);
        long deadline = System.currentTimeMillis() + timeoutMillis;
        while (System.currentTimeMillis() < deadline) {
            try {
                String text = driver.findElement(updateOn).getText();
                String shownName = driver.findElement(resumeName).getText();
                boolean dateOk = text != null && (text.contains(todayPadded) || text.contains(todayUnpadded));
                boolean nameOk = shownName != null
                        && shownName.toLowerCase(Locale.ENGLISH).contains(expectedBase);
                if (dateOk && nameOk) {
                    log.debug("Upload confirmed; profile shows '{}' updated '{}'", shownName, text);
                    return true;
                }
            } catch (Exception e) {
                log.trace("Update-date element not ready yet (re-rendering): {}", e.getMessage());
            }
            try {
                Thread.sleep(pollIntervalMillis);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return false;
            }
        }
        log.warn("Upload confirmation timed out after {}s", timeoutSeconds);
        return false;
    }

    public String getUploadedFileName() {
        try {
            return getElementText(resumeName);
        } catch (Exception e) {
            return "";
        }
    }

    /** The "Uploaded on ..." text Naukri shows next to the resume (date only, no time). */
    public String getUpdateDateText() {
        try {
            return getElementText(updateOn).trim();
        } catch (Exception e) {
            return "";
        }
    }

    public boolean isUploadSuccessful(String expectedFileName) {
        return waitForUploadConfirmation(expectedFileName);
    }
}
