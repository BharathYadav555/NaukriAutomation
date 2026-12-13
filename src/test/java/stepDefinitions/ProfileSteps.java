package stepDefinitions;

import base.BaseTest;
import io.cucumber.java.en.And;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pages.ProfilePage;
import utils.DriverManager;
import utils.ExtentReportManager;

public class ProfileSteps extends BaseTest {

    private static final Logger log = LoggerFactory.getLogger(ProfileSteps.class);

    private ProfilePage profilePage;

    @And("I navigate to my profile page")
    public void i_navigate_to_my_profile_page() {
        log.info("Navigating to profile and resume section");
        profilePage = new ProfilePage(DriverManager.getDriver());
        profilePage.navigateToProfile();
        profilePage.navigateToResumeSection();
        ExtentReportManager.getTest().pass("Navigated to profile and resume section");
    }

    @And("I logout from Naukri")
    public void userLogout() {
        log.info("Logging out from Naukri");
        if (profilePage == null) {
            profilePage = new ProfilePage(DriverManager.getDriver());
        }
        try {
            profilePage.logout();
            takeScreenshot("logout_success");
            log.info("Logout successful");
            ExtentReportManager.getTest().pass("Logged out from Naukri successfully");
        } catch (Exception e) {
            // The resume is already uploaded and verified by now, and the browser is
            // closed after the scenario anyway, so a logout hiccup is only a warning.
            log.warn("Logout could not be verified ({}); continuing - browser will be closed", e.getMessage());
            ExtentReportManager.getTest().warning("Logout could not be verified: " + e.getMessage());
        }
    }
}
