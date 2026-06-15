package utils;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.Collections;

/**
 * Owns the single Chrome WebDriver instance for the run.
 *
 * Stored in a ThreadLocal so every page object and step definition can share
 * the exact same browser via {@link #getDriver()} without passing it around.
 *
 * HEADLESS is intentionally OFF: Naukri does not serve its login form to
 * headless Chrome, so a visible window is required.
 */
public final class DriverManager {

    private static final Logger log = LoggerFactory.getLogger(DriverManager.class);
    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    private DriverManager() {
        // utility class
    }

    public static WebDriver createDriver() {
        log.info("Setting up ChromeDriver and launching browser");
        WebDriverManager.chromedriver().setup();

        ChromeOptions options = new ChromeOptions();
        // HEADLESS = false (Naukri blocks headless) -- do NOT add --headless.
        options.addArguments("--start-maximized");
        options.addArguments("--remote-allow-origins=*");
        options.addArguments("--disable-notifications");
        options.setExperimentalOption("excludeSwitches", Collections.singletonList("enable-automation"));

        WebDriver driver = new ChromeDriver(options);
        int implicitWaitSeconds = ConfigReader.getInstance()
                .getIntProperty("wait.implicit.seconds", 5);
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(implicitWaitSeconds));
        DRIVER.set(driver);
        log.info("ChromeDriver ready (implicit wait {}s)", implicitWaitSeconds);
        return driver;
    }

    public static WebDriver getDriver() {
        return DRIVER.get();
    }

    public static void quitDriver() {
        WebDriver driver = DRIVER.get();
        if (driver != null) {
            log.info("Quitting browser and releasing driver");
            driver.quit();
            DRIVER.remove();
        }
    }
}
