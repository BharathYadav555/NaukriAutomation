package pages;

import base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import utils.ConfigReader;

/**
 * Naukri profile page and its Resume section.
 */
public class ProfilePage extends BasePage {

    private static final Logger log = LoggerFactory.getLogger(ProfilePage.class);

    private final By resumeSection = By.xpath("//div[contains(@class,'attachCV')]");

    // Top-right profile/user icon in the global navbar that reveals the dropdown menu.
    private final By userMenuIcon = By.xpath(
            "//div[contains(@class,'nI-gNb-drawer__icon')] "
                    + "| //div[contains(@class,'nI-gNb-menuListIcon')] "
                    + "| //div[contains(@class,'nI-gNb-icon-img')]");

    // "Logout" entry inside the dropdown / drawer.
    private final By logoutOption = By.xpath(
            "//a[normalize-space(text())='Logout'] "
                    + "| //span[normalize-space(text())='Logout'] "
                    + "| //a[contains(@href,'logout')]");

    // The email/username field is only present on the logged-out login page (and the
    // homepage login widget), so its visibility proves the logout succeeded.
    private final By loginEmailField = By.id("usernameField");

    public ProfilePage(WebDriver driver) {
        super(driver);
    }

    public void navigateToProfile() {
        String baseUrl = ConfigReader.getInstance().getProperty("naukri.url");
        driver.get(baseUrl + "/mnjuser/profile");
        waitForPageLoad();
    }

    public void navigateToResumeSection() {
        if (isElementVisible(resumeSection)) {
            scrollToElement(resumeSection);
        }
    }

    /** Open the top-right user menu so the Logout option becomes visible. */
    public void clickLogoutMenu() {
        clickElement(userMenuIcon);
    }

    /** Click the actual Logout option inside the open menu. */
    public void clickLogoutButton() {
        clickElement(logoutOption);
    }

    /**
     * Implicit verification that the logout truly succeeded.
     *
     * Logout drops the user on the Naukri homepage, where the email field exists
     * but is tucked behind the "Login" button. So we open the login page: Naukri
     * redirects *authenticated* users away from it, meaning the email field is only
     * visible there once we are genuinely logged out. Its visibility is the proof.
     */
    public boolean verifyLogoutSuccess() {
        String baseUrl = ConfigReader.getInstance().getProperty("naukri.url");
        driver.get(baseUrl + "/nlogin/login");
        waitForPageLoad();
        return isElementVisible(loginEmailField);
    }

    /**
     * Orchestrates the full logout flow: open the user menu, click Logout, wait for
     * the login page, and verify the email field is visible. Throws if it isn't.
     */
    public void logout() {
        clickLogoutMenu();
        waitForElement(logoutOption);
        clickLogoutButton();

        // Wait for the login page to appear and confirm the email field is visible.
        waitForPageLoad();
        if (!verifyLogoutSuccess()) {
            log.error("Logout verification failed - email field not visible on the login page");
            throw new RuntimeException("Logout failed");
        }
        log.debug("Logout verified via login-page email field");
    }
}
