package com.capcade.qa.fe.base;

import com.capcade.qa.config.FrameworkConfig;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public abstract class BasePage {
    private final WebDriver driver;
    private final WebDriverWait wait;

    protected BasePage(WebDriver driver) {
        this.driver = Objects.requireNonNull(driver, "driver");
        wait = new WebDriverWait(driver, FrameworkConfig.explicitWait());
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

    protected final void click(By locator) {
        waitForClickable(locator).click();
    }

    protected final void clickWithJavaScript(WebElement element) {
        ((JavascriptExecutor) driver).executeScript("arguments[0].click()", element);
    }

    protected final void clear(By locator) {
        waitForClickable(locator).clear();
    }

    protected final void type(By locator, String text) {
        WebElement input = waitForClickable(locator);
        if (text.isEmpty()) {
            // React inputs need a keyboard event when the last character is removed.
            input.sendKeys(Keys.HOME, Keys.chord(Keys.SHIFT, Keys.END), Keys.BACK_SPACE);
            return;
        }
        input.clear();
        input.sendKeys(text);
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
