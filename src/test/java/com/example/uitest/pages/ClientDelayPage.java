package com.example.uitest.pages;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;

/**
 * Page object for http://www.uitestingplayground.com/clientdelay
 */
public class ClientDelayPage {
    private final WebDriver driver;

    @FindBy(id = "ajaxButton")
    private WebElement delayedButton;

    public ClientDelayPage(WebDriver driver) {
        this.driver = driver;
        PageFactory.initElements(driver, this);
    }

    public WebElement getDelayedButton() {
        return delayedButton;
    }

    public String getUrl() {
        return "http://www.uitestingplayground.com/clientdelay";
    }
}
