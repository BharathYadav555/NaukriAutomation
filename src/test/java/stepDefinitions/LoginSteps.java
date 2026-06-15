package stepDefinitions;

import base.BaseTest;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import org.testng.Assert;
import pages.LoginPage;
import utils.ConfigReader;
import utils.DriverManager;
import utils.ExtentReportManager;

public class LoginSteps extends BaseTest {

    private LoginPage loginPage;

    @Given("I open Naukri login page")
    public void i_open_naukri_login_page() {
        String baseUrl = ConfigReader.getInstance().getProperty("naukri.url");
        DriverManager.getDriver().get(baseUrl + "/nlogin/login");
        loginPage = new LoginPage(DriverManager.getDriver());
        ExtentReportManager.getTest().info("Opened Naukri login page");
    }

    @When("I login with valid credentials")
    public void i_login_with_valid_credentials() {
        String email = ConfigReader.getInstance().getProperty("naukri.email");
        String password = ConfigReader.getInstance().getProperty("naukri.password");

        loginPage.enterEmail(email);
        loginPage.enterPassword(password);
        loginPage.clickLogin();

        boolean success = loginPage.isLoginSuccessful();
        Assert.assertTrue(success,
                "Login failed. Check credentials in config.properties, or Naukri showed a captcha/OTP.");
        ExtentReportManager.getTest().pass("Logged in successfully");
    }
}
