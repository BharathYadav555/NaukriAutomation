package stepDefinitions;

import base.BaseTest;
import io.cucumber.java.en.And;
import pages.ProfilePage;
import utils.DriverManager;
import utils.ExtentReportManager;

public class ProfileSteps extends BaseTest {

    private ProfilePage profilePage;

    @And("I navigate to my profile page")
    public void i_navigate_to_my_profile_page() {
        profilePage = new ProfilePage(DriverManager.getDriver());
        profilePage.navigateToProfile();
        profilePage.navigateToResumeSection();
        ExtentReportManager.getTest().pass("Navigated to profile and resume section");
    }

    @And("I logout from Naukri")
    public void userLogout() {
        if (profilePage == null) {
            profilePage = new ProfilePage(DriverManager.getDriver());
        }
        profilePage.logout();
        takeScreenshot("logout_success");
        ExtentReportManager.getTest().pass("Logged out from Naukri successfully");
    }
}
