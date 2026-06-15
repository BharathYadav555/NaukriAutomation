Feature: Naukri Resume Upload

  Scenario: Upload latest resume successfully
    Given I open Naukri login page
    When I login with valid credentials
    And I navigate to my profile page
    And I upload the latest resume from resumes folder
    Then the resume should show todays date
    And I logout from Naukri
