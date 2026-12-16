package com.capcade.qa.fe.base;

import com.capcade.qa.fe.utils.NetworkUtils;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public abstract class BasePage {
    private final WebDriver driver;
    private final WebDriverWait wait;
    private final Duration timeout;

    protected BasePage(WebDriver driver) {
        this.driver = Objects.requireNonNull(driver, "driver");
        long seconds = Long.parseLong(System.getProperty("ui.waitSeconds", "10"));
        if (seconds <= 0) {
            throw new IllegalArgumentException("ui.waitSeconds must be positive");
        }
        timeout = Duration.ofSeconds(seconds);
        wait = new WebDriverWait(driver, timeout);
    }

    protected final void open(String url) {
        driver.get(url);
    }

    protected final <T> T waitUntil(ExpectedCondition<T> condition) {
        return wait.until(ExpectedConditions.refreshed(condition));
    }

    protected final WebElement waitForPresence(By locator) {
        return waitUntil(ExpectedConditions.presenceOfElementLocated(locator));
    }

    protected final WebElement waitForVisible(By locator) {
        return waitUntil(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    protected final WebElement waitForClickable(By locator) {
        return waitUntil(ExpectedConditions.elementToBeClickable(locator));
    }

    protected final void waitForInvisible(By locator) {
        waitUntil(ExpectedConditions.invisibilityOfElementLocated(locator));
    }

    protected final void waitForText(By locator, String text) {
        waitUntil(ExpectedConditions.textToBePresentInElementLocated(locator, text));
    }

    protected final void click(By locator) {
        waitForClickable(locator).click();
    }

    protected final NetworkUtils.Request clickAndWaitForRequest(
            By locator, String method, String url) {
        WebElement target = waitForClickable(locator);
        return NetworkUtils.waitForRequest(driver, method, url, timeout, target::click);
    }

    protected final NetworkUtils.Response clickAndWaitForResponse(
            By locator, String method, String url) {
        WebElement target = waitForClickable(locator);
        return NetworkUtils.waitForResponse(driver, method, url, timeout, target::click);
    }

    protected final void clear(By locator) {
        waitForClickable(locator).clear();
    }

    protected final void type(By locator, String text) {
        clear(locator);
        if (!text.isEmpty()) {
            waitForClickable(locator).sendKeys(text);
        }
    }

    protected final String getText(By locator) {
        return waitUntil(
                d -> {
                    WebElement element = d.findElement(locator);
                    return element.isDisplayed() ? element.getText() : null;
                });
    }

    protected final List<String> getTexts(By locator) {
        return waitUntil(
                d ->
                        d.findElements(locator).stream()
                                .filter(WebElement::isDisplayed)
                                .map(WebElement::getText)
                                .toList());
    }

    protected final String getAttribute(By locator, String name) {
        return waitForPresence(locator).getDomAttribute(name);
    }

    protected final String getValue(By locator) {
        return waitForPresence(locator).getDomProperty("value");
    }

    protected final String getValidationMessage(By locator) {
        return waitForPresence(locator).getDomProperty("validationMessage");
    }

    protected final boolean isEnabled(By locator) {
        return waitForVisible(locator).isEnabled();
    }

    protected final boolean isDisplayed(By locator) {
        return driver.findElements(locator).stream()
                .anyMatch(
                        element -> {
                            try {
                                return element.isDisplayed();
                            } catch (StaleElementReferenceException ignored) {
                                return false;
                            }
                        });
    }

    protected final void uploadFile(By locator, Path file) {
        Path absolute = file.toAbsolutePath().normalize();
        if (!Files.isRegularFile(absolute) || !Files.isReadable(absolute)) {
            throw new IllegalArgumentException("Expected a readable file: " + absolute);
        }
        waitForPresence(locator).sendKeys(absolute.toString());
    }
}
