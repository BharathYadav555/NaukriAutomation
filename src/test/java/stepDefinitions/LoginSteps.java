package stepDefinitions;

import base.BaseTest;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;
import pages.LoginPage;
import utils.ConfigReader;
import utils.DriverManager;
import utils.ExtentReportManager;
import utils.RunLog;

public class LoginSteps extends BaseTest {

    private static final Logger log = LoggerFactory.getLogger(LoginSteps.class);

    private LoginPage loginPage;

    @Given("I open Naukri login page")
    public void i_open_naukri_login_page() {
        String baseUrl = ConfigReader.getInstance().getProperty("naukri.url");
        RunLog.begin(2, "Opening the Naukri login page");
        log.info("Opening Naukri login page: {}/nlogin/login", baseUrl);
        DriverManager.getDriver().get(baseUrl + "/nlogin/login");
        loginPage = new LoginPage(DriverManager.getDriver());
        ExtentReportManager.getTest().info("Opened Naukri login page");
        RunLog.ok(2, "Naukri login page opened");
    }

    @When("I login with valid credentials")
    public void i_login_with_valid_credentials() {
        String email = ConfigReader.getInstance().getProperty("naukri.email");
        String password = ConfigReader.getInstance().getProperty("naukri.password");

        RunLog.begin(3, "Logging in to Naukri as " + email);
        log.info("Logging in as {}", email);
        loginPage.enterEmail(email);
        loginPage.enterPassword(password);
        loginPage.clickLogin();

        boolean success = loginPage.isLoginSuccessful();
        if (!success) {
            log.error("Login failed for {} - possible bad credentials or captcha/OTP", email);
            RunLog.reason("Still on the Naukri login page after waiting - wrong password, or Naukri asked for an OTP/captcha");
        }
        Assert.assertTrue(success,
                "Login failed. Check credentials in config.properties, or Naukri showed a captcha/OTP.");
        log.info("Login successful");
        RunLog.ok(3, "Logged in as " + email);
        ExtentReportManager.getTest().pass("Logged in successfully");
    }
}
