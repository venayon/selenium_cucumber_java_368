package com.example.uitest.steps;

import com.example.uitest.pages.ClientDelayPage;
import com.example.uitest.utils.WebElementUtils;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.junit.Assert;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public class ClientDelaySteps {
    private WebDriver driver;
    private ClientDelayPage page;

    @Before
    public void setUp() {
        ChromeOptions opts = new ChromeOptions();
        // uncomment to run headless if desired:
        // opts.addArguments("--headless=new");
        driver = new ChromeDriver(opts);
    }

    @After
    public void tearDown() {
        if (driver != null) driver.quit();
    }

    @Given("I open the client delay page")
    public void openPage() {
        page = new ClientDelayPage(driver);
        driver.get(page.getUrl());
    }

    @When("I click the delayed button via safeClick")
    public void clickDelayedButton() {
        // The button appears after a client-side delay; safeClick handles opacity=0 scenario
        WebElementUtils.click(driver, page.getDelayedButton());
    }

    @Then("the button should have been clicked")
    public void verifyClicked() {
        // After click, the page displays text "Clicked"
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        boolean clicked = wait.until(d -> d.findElements(By.xpath("//p[text()='Clicked']")).size() > 0);
        Assert.assertTrue("Expected 'Clicked' message after clicking button", clicked);
    }
}
