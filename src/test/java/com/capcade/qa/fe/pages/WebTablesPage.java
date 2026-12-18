package com.capcade.qa.fe.pages;

import com.capcade.qa.config.FrameworkConfig;
import com.capcade.qa.fe.base.BasePage;
import io.qameta.allure.Allure;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.Color;
import org.openqa.selenium.support.ui.Quotes;

public final class WebTablesPage extends BasePage {
    private static final By ADD = By.id("addNewRecordButton");
    private static final By SEARCH = By.id("searchBox");
    private static final By ROWS = By.cssSelector("table tbody tr");
    private static final By CELLS = By.tagName("td");
    private static final By DELETE = By.cssSelector("[title='Delete']");
    private static final int EMAIL_COLUMN = 3;
    private static final By FORM = By.id("userForm");
    private static final By VALIDATED_FORM = By.cssSelector("#userForm.was-validated");
    private static final By SUBMIT = By.id("submit");
    private static final By CLOSE = By.cssSelector("button[aria-label='Close']");

    public record Employee(
            String firstName,
            String lastName,
            String age,
            String email,
            String salary,
            String department) {}

    public enum RegistrationForm {
        FIRST_NAME("firstName"),
        LAST_NAME("lastName"),
        AGE("age"),
        EMAIL("userEmail"),
        SALARY("salary"),
        DEPARTMENT("department");

        private final By locator;
        private final By invalidLocator;

        RegistrationForm(String id) {
            locator = By.id(id);
            invalidLocator = By.cssSelector("#" + id + ":invalid");
        }
    }

    public WebTablesPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        Allure.step(
                "Open Web Tables",
                () -> {
                    open(FrameworkConfig.uiBaseUri().resolve("/webtables").toString());
                    waitForClickable(ADD);
                });
    }

    public void openForm() {
        Allure.step(
                "Open the Registration Form",
                () -> {
                    click(ADD);
                    waitForVisible(FORM);
                });
    }

    public void fillForm(Employee employee) {
        Allure.step(
                "Fill in all six fields",
                () -> {
                    type(RegistrationForm.FIRST_NAME.locator, employee.firstName());
                    type(RegistrationForm.LAST_NAME.locator, employee.lastName());
                    type(RegistrationForm.EMAIL.locator, employee.email());
                    type(RegistrationForm.AGE.locator, employee.age());
                    type(RegistrationForm.SALARY.locator, employee.salary());
                    type(RegistrationForm.DEPARTMENT.locator, employee.department());
                });
    }

    public void fillField(RegistrationForm field, String value) {
        Allure.step("Set " + field + " to '" + value + "'", () -> type(field.locator, value));
    }

    public String fieldValue(RegistrationForm field) {
        return getValue(field.locator);
    }

    public Employee formValues() {
        return new Employee(
                fieldValue(RegistrationForm.FIRST_NAME),
                fieldValue(RegistrationForm.LAST_NAME),
                fieldValue(RegistrationForm.AGE),
                fieldValue(RegistrationForm.EMAIL),
                fieldValue(RegistrationForm.SALARY),
                fieldValue(RegistrationForm.DEPARTMENT));
    }

    public Set<RegistrationForm> invalidFields() {
        waitForVisible(VALIDATED_FORM);
        Set<RegistrationForm> invalid = EnumSet.noneOf(RegistrationForm.class);
        for (RegistrationForm field : RegistrationForm.values()) {
            if (isDisplayed(field.invalidLocator)) {
                invalid.add(field);
            }
        }
        return invalid;
    }

    public String borderColor(RegistrationForm field) {
        // Read the final color after the form's CSS transition has finished.
        return waitUntil(
                driver -> {
                    WebElement input = driver.findElement(field.locator);
                    Object transitioning =
                            ((JavascriptExecutor) driver)
                                    .executeScript(
                                            "return arguments[0].getAnimations().some(a => a.playState === 'running')",
                                            input);
                    if (Boolean.TRUE.equals(transitioning)) {
                        return null;
                    }
                    return Color.fromString(input.getCssValue("border-top-color")).asHex();
                });
    }

    public void submit() {
        Allure.step("Submit the form", () -> click(SUBMIT));
    }

    public void clickDelete(String email) {
        WebElement delete =
                waitUntil(
                        driver -> {
                            WebElement row = rowByEmail(driver, email);
                            if (row == null) {
                                return null;
                            }
                            WebElement button = row.findElement(DELETE);
                            return button.isDisplayed() && button.isEnabled() ? button : null;
                        });
        try {
            delete.click();
        } catch (ElementClickInterceptedException intercepted) {
            // Wide rows can place Delete under DemoQA's sidebar. Only bypass it during
            // cleanup.
            Allure.step(
                    "Click the covered Delete button with JavaScript",
                    () -> clickWithJavaScript(delete));
        }
    }

    public boolean isFormOpen() {
        return isDisplayed(FORM);
    }

    public void closeForm() {
        Allure.step("Click Close on the Registration Form", () -> click(CLOSE));
        waitForFormToClose();
    }

    public void waitForFormToClose() {
        waitForInvisible(FORM);
    }

    public void search(String text) {
        type(SEARCH, text);
    }

    public void clearSearch() {
        type(SEARCH, "");
    }

    public List<String> rowTexts() {
        return getTexts(ROWS);
    }

    public List<Employee> waitForRowCount(int count) {
        return waitUntil(
                driver -> {
                    List<Employee> rows = readRows(driver);
                    return rows.size() == count ? rows : null;
                });
    }

    public List<Employee> visibleRows() {
        return waitUntil(WebTablesPage::readRows);
    }

    public Employee waitForRow(String email) {
        return waitUntil(
                driver -> {
                    WebElement row = rowByEmail(driver, email);
                    return row == null ? null : readEmployee(row);
                });
    }

    private static WebElement rowByEmail(WebDriver driver, String email) {
        By locator =
                By.xpath(
                        "//table/tbody/tr[td["
                                + (EMAIL_COLUMN + 1)
                                + "]="
                                + Quotes.escape(email)
                                + "]");
        List<WebElement> matches =
                driver.findElements(locator).stream().filter(WebElement::isDisplayed).toList();
        if (matches.size() > 1) {
            throw new IllegalStateException("Multiple rows for " + email);
        }
        return matches.isEmpty() ? null : matches.get(0);
    }

    private static List<Employee> readRows(WebDriver driver) {
        return driver.findElements(ROWS).stream()
                .filter(WebElement::isDisplayed)
                .map(WebTablesPage::readEmployee)
                .filter(Objects::nonNull)
                .toList();
    }

    private static Employee readEmployee(WebElement row) {
        List<WebElement> cells = row.findElements(CELLS);
        if (cells.size() < 6) {
            return null;
        }
        String email = cells.get(EMAIL_COLUMN).getText();
        if (email.isBlank()) {
            return null;
        }
        return new Employee(
                cells.get(0).getText(),
                cells.get(1).getText(),
                cells.get(2).getText(),
                email,
                cells.get(4).getText(),
                cells.get(5).getText());
    }
}
