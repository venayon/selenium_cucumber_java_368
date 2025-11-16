package com.example.uitest.utils;

import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.Duration;

/**
 * Smart WebElement utilities with built-in waits and retry logic.
 * No need to call wait methods separately.
 *
 * Usage:
 * WebElementUtils.click(driver, By.id("button"));
 * WebElement el = WebElementUtils.find(driver, By.id("input"));
 */
public final class WebElementUtils {

    private static final Logger log = LoggerFactory.getLogger(WebElementUtils.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(30);
    private static final int RETRY = 3;

    private WebElementUtils() {}

    // ============================================================
    // CLICK - with built-in waits & retry
    // ============================================================

    public static void click(WebDriver driver, By locator) {
        long start = System.currentTimeMillis();

        for (int i = 1; i <= RETRY; i++) {
            try {
                waitPageReady(driver);
                WebElement el = waitPresence(driver, locator);
                waitInteractable(driver, el);
                scroll(driver, el);
                sleep(200);

                if (tryClick(el) || tryActionsClick(driver, el) || tryJsClick(driver, el)) {
                    log.info("Click OK in {}ms (attempt {}): {}", ms(start), i, locator);
                    return;
                }

            } catch (StaleElementReferenceException e) {
                log.warn("Stale element, retry {}/{}: {}", i, RETRY, locator);
                if (i == RETRY) throw new RuntimeException("Element stale after retries: " + locator, e);
                sleep(500);

            } catch (TimeoutException e) {
                log.error("Timeout attempt {}/{} ({}ms): {}", i, RETRY, ms(start), locator);
                if (i == RETRY) throw new RuntimeException("Click timeout: " + locator, e);
                sleep(1000);
            }
        }
        throw new RuntimeException("Click failed after retries: " + locator);
    }

    public static void click(WebDriver driver, WebElement el) {
        try {
            waitPageReady(driver);
            waitInteractable(driver, el);
            scroll(driver, el);
            sleep(200);

            if (!tryClick(el) && !tryActionsClick(driver, el) && !tryJsClick(driver, el)) {
                throw new RuntimeException("All click methods failed");
            }
        } catch (Exception e) {
            throw new RuntimeException("Click failed: " + e.getMessage(), e);
        }
    }

    // ============================================================
    // FIND - with built-in waits & retry
    // ============================================================

    public static WebElement find(WebDriver driver, By locator) {
        for (int i = 1; i <= RETRY; i++) {
            try {
                waitPageReady(driver);
                return waitPresence(driver, locator);
            } catch (StaleElementReferenceException e) {
                if (i == RETRY) throw new NoSuchElementException("Element stale: " + locator, e);
                sleep(300);
            } catch (TimeoutException e) {
                throw new NoSuchElementException("Element not found: " + locator, e);
            }
        }
        throw new NoSuchElementException("Element not found after retries: " + locator);
    }

    public static WebElement findClickable(WebDriver driver, By locator) {
        try {
            waitPageReady(driver);
            return wait(driver, TIMEOUT).until(ExpectedConditions.elementToBeClickable(locator));
        } catch (TimeoutException e) {
            log.warn("Not clickable, returning anyway: {}", locator);
            return find(driver, locator);
        }
    }

    // ============================================================
    // UTILITIES
    // ============================================================

    public static void sendKeys(WebDriver driver, By locator, String text) {
        WebElement el = find(driver, locator);
        waitInteractable(driver, el);
        el.clear();
        el.sendKeys(text);
    }

    public static String getText(WebDriver driver, By locator) {
        return find(driver, locator).getText();
    }

    public static boolean isPresent(WebDriver driver, By locator) {
        try {
            driver.findElement(locator);
            return true;
        } catch (NoSuchElementException e) {
            return false;
        }
    }

    public static boolean isVisible(WebDriver driver, By locator) {
        try {
            return waitPresence(driver, locator).isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    public static void waitDisappear(WebDriver driver, By locator) {
        try {
            wait(driver, TIMEOUT).until(ExpectedConditions.invisibilityOfElementLocated(locator));
        } catch (TimeoutException e) {
            log.warn("Element still visible: {}", locator);
        }
    }

    /**
     * Wait for text to be present in element.
     */
    public static void waitForText(WebDriver driver, By locator, String text) {
        try {
            wait(driver, TIMEOUT).until(ExpectedConditions.textToBePresentInElementLocated(locator, text));
            log.debug("Text '{}' found in: {}", text, locator);
        } catch (TimeoutException e) {
            throw new RuntimeException("Text '" + text + "' not found in: " + locator, e);
        }
    }

    /**
     * Wait for element to be visible.
     */
    public static void waitForVisible(WebDriver driver, By locator) {
        try {
            wait(driver, TIMEOUT).until(ExpectedConditions.visibilityOfElementLocated(locator));
            log.debug("Element became visible: {}", locator);
        } catch (TimeoutException e) {
            throw new RuntimeException("Element not visible: " + locator, e);
        }
    }

    /**
     * Wait for custom condition with description.
     */
    public static void waitForCondition(WebDriver driver, java.util.function.Function<WebDriver, Boolean> condition, String description) {
        try {
            wait(driver, TIMEOUT).until(condition);
            log.debug("Condition met: {}", description);
        } catch (TimeoutException e) {
            throw new RuntimeException("Condition not met: " + description, e);
        }
    }

    // ============================================================
    // INTERNAL WAITS
    // ============================================================

    private static void waitPageReady(WebDriver driver) {
        try {
            wait(driver, Duration.ofSeconds(10)).until(d -> {
                JavascriptExecutor js = (JavascriptExecutor) d;
                boolean ready = "complete".equals(js.executeScript("return document.readyState"));
                boolean jquery = (Boolean) js.executeScript("return (typeof jQuery!=='undefined')?jQuery.active===0:true");
                boolean noSpinner = (Boolean) js.executeScript("return document.querySelectorAll('.loading,.spinner').length===0");
                return ready && jquery && noSpinner;
            });
        } catch (TimeoutException e) {
            log.warn("Page readiness timeout, continuing");
        }
    }

    private static WebElement waitPresence(WebDriver driver, By locator) {
        return wait(driver, TIMEOUT).until(ExpectedConditions.presenceOfElementLocated(locator));
    }

    private static void waitInteractable(WebDriver driver, WebElement el) {
        try {
            wait(driver, TIMEOUT).until(d -> {
                try {
                    return el.isEnabled() && el.getTagName() != null &&
                            el.getLocation().getX() >= 0 && el.getLocation().getY() >= 0;
                } catch (StaleElementReferenceException e) {
                    return false;
                }
            });
        } catch (TimeoutException e) {
            log.warn("Element not fully interactable, will try JS click");
        }
    }

    private static void scroll(WebDriver driver, WebElement el) {
        try {
            ((JavascriptExecutor) driver).executeScript(
                    "arguments[0].scrollIntoView({block:'center',behavior:'instant'});window.scrollBy(0,-100);", el);
        } catch (Exception e) {
            log.warn("Scroll failed: {}", e.getMessage());
        }
    }

    private static Wait<WebDriver> wait(WebDriver driver, Duration timeout) {
        return new FluentWait<>(driver)
                .withTimeout(timeout)
                .pollingEvery(Duration.ofMillis(500))
                .ignoring(NoSuchElementException.class)
                .ignoring(StaleElementReferenceException.class)
                .ignoring(ElementNotInteractableException.class);
    }

    // ============================================================
    // CLICK STRATEGIES
    // ============================================================

    private static boolean tryClick(WebElement el) {
        try {
            el.click();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean tryActionsClick(WebDriver driver, WebElement el) {
        try {
            new Actions(driver).moveToElement(el).pause(Duration.ofMillis(100)).click().perform();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean tryJsClick(WebDriver driver, WebElement el) {
        try {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
            return true;
        } catch (Exception e1) {
            try {
                ((JavascriptExecutor) driver).executeScript(
                        "var e=new MouseEvent('click',{bubbles:true,cancelable:true,view:window});arguments[0].dispatchEvent(e);", el);
                return true;
            } catch (Exception e2) {
                return false;
            }
        }
    }

    // ============================================================
    // HELPERS
    // ============================================================

    private static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private static long ms(long start) {
        return System.currentTimeMillis() - start;
    }
}