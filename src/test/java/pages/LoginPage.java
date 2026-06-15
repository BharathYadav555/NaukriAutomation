package pages;

import base.BasePage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

/**
 * Naukri login page (https://www.naukri.com/nlogin/login).
 */
public class LoginPage extends BasePage {

    private final By emailField = By.id("usernameField");
    private final By passwordField = By.id("passwordField");
    private final By loginButton = By.xpath("//button[@type='submit']");

    public LoginPage(WebDriver driver) {
        super(driver);
    }

    public void enterEmail(String email) {
        enterText(emailField, email);
    }

    public void enterPassword(String password) {
        enterText(passwordField, password);
    }

    public void clickLogin() {
        clickElement(loginButton);
    }

    /**
     * Login succeeds when Naukri redirects away from the /nlogin/login page.
     */
    public boolean isLoginSuccessful() {
        try {
            return wait.until(d -> {
                String url = d.getCurrentUrl();
                return url != null && url.contains("naukri.com") && !url.contains("nlogin");
            });
        } catch (Exception e) {
            return false;
        }
    }
}
