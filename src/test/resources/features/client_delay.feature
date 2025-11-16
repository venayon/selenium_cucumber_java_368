Feature: Client delay button

  Scenario: Click the delayed button using safe click utility
    Given I open the client delay page
    When I click the delayed button via safeClick
    Then the button should have been clicked
