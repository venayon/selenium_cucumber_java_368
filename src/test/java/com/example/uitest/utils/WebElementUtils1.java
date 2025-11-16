package com.example.uitest.utils;


import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;

/**
 * Enterprise-grade WebElement utility class.
 * Centralized safe click and wait handling for:
 * - delayed elements
 * - opacity=0
 * - animations / overlapping elements
 * - browser quirks
 *
 * Usage:
 * WebElement btn = WebElementUtils.waitForElement(driver, By.id("ajaxButton"), Duration.ofSeconds(15));
 * WebElementUtils.safeClick(driver, btn);
 */
public final class WebElementUtils1 {

    private static final Logger log = LoggerFactory.getLogger(WebElementUtils.class);
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(15);

    private WebElementUtils1() { /* Utility class */ }

    // ============================================================
    // CENTRAL SAFE CLICK
    // ============================================================
    public static void safeClick(WebDriver driver, WebElement element) {
        log.debug("Attempting safe click on element: {}", describe(element));

        waitForDomToBeStable(driver);
        waitForElementToBeClickable(driver, element);
        scrollIntoView(driver, element);

        if (tryWebDriverClick(element)) {
            log.info("Clicked using WebElement.click()");
            return;
        }
        if (tryActionsClick(driver, element)) {
            log.info("Clicked using Actions API");
            return;
        }
        if (tryJsClick(driver, element)) {
            log.info("Clicked using JavaScript click()");
            return;
        }

        throw new RuntimeException("❌ Failed to click element even after all fallback methods: " + describe(element));
    }

    // ============================================================
    // WAIT FOR ELEMENT (handles delayed/async elements)
    // ============================================================
    public static WebElement waitForElement(WebDriver driver, By locator, Duration timeout) {
        WebDriverWait wait = new WebDriverWait(driver, timeout);
        try {
            WebElement el = wait.ignoring(StaleElementReferenceException.class)
                    .until(ExpectedConditions.presenceOfElementLocated(locator));
            log.debug("Element located: {}", locator);
            return el;
        } catch (TimeoutException e) {
            throw new RuntimeException("Element not found within timeout: " + locator);
        }
    }

    public static WebElement waitForElement(WebDriver driver, By locator) {
        return waitForElement(driver, locator, DEFAULT_TIMEOUT);
    }

    // ============================================================
    // WAIT HELPERS
    // ============================================================

    /** Wait until JS reports page is stable */
    private static void waitForDomToBeStable(WebDriver driver) {
        WebDriverWait wait = new WebDriverWait(driver, DEFAULT_TIMEOUT);

        try {
            wait.until(d -> {
                JavascriptExecutor js = (JavascriptExecutor) d;
                boolean ready = "complete".equals(js.executeScript("return document.readyState"));
                boolean idle = Boolean.TRUE.equals(js.executeScript(
                        "return (typeof jQuery !== 'undefined') ? jQuery.active === 0 : true"));
                return ready && idle;
            });
            log.debug("DOM is stable before clicking");
        } catch (Exception e) {
            log.warn("DOM did not fully stabilize, proceeding anyway");
        }
    }

    /** Wait for element to be clickable (visible + enabled) */
    private static void waitForElementToBeClickable(WebDriver driver, WebElement element) {
        WebDriverWait wait = new WebDriverWait(driver, DEFAULT_TIMEOUT);

        try {
            wait.ignoring(StaleElementReferenceException.class)
                    .until(ExpectedConditions.elementToBeClickable(element));
            log.debug("Element is clickable: {}", describe(element));
        } catch (TimeoutException te) {
            log.warn("Element not clickable, will attempt fallback click methods: {}", describe(element));
        }
    }

    /** Scroll element into a stable center position */
    private static void scrollIntoView(WebDriver driver, WebElement element) {
        try {
            ((JavascriptExecutor) driver)
                    .executeScript("arguments[0].scrollIntoView({block:'center', inline:'center'});", element);
            log.debug("Scrolled element into view: {}", describe(element));
        } catch (Exception e) {
            log.warn("Scroll into view failed for element: {}", describe(element));
        }
    }

    // ============================================================
    // CLICK STRATEGIES
    // ============================================================

    /** Strategy 1: Native click */
    private static boolean tryWebDriverClick(WebElement element) {
        try {
            element.click();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Strategy 2: Actions API click (handles overlays, Safari oddities) */
    private static boolean tryActionsClick(WebDriver driver, WebElement element) {
        try {
            new Actions(driver)
                    .moveToElement(element)
                    .pause(Duration.ofMillis(80))
                    .click()
                    .perform();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Strategy 3: JS click (last resort) */
    private static boolean tryJsClick(WebDriver driver, WebElement element) {
        try {
            ((JavascriptExecutor) driver)
                    .executeScript("arguments[0].dispatchEvent(new MouseEvent('click', {bubbles:true}))", element);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ============================================================
    // UTILS
    // ============================================================

    /** Describe element for logs */
    private static String describe(WebElement element) {
        try {
            return element.toString();
        } catch (Exception e) {
            return "<detached element>";
        }
    }
}
