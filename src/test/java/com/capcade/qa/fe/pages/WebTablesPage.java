package com.capcade.qa.fe.pages;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import com.capcade.qa.config.FrameworkConfig;
import com.capcade.qa.fe.base.BasePage;
import io.qameta.allure.Allure;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.Color;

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
    private static final String INVALID_BORDER = "#dc3545";

    private List<String> rowsBeforeOpening;
    private String createdEmail;

    public record Employee(
            String firstName,
            String lastName,
            String age,
            String email,
            String salary,
            String department) {
        public static Employee withEmail(String email) {
            return new Employee("Ana", "Petrovic", "29", email, "4200", "Engineering");
        }
    }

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
        open(FrameworkConfig.uiBaseUri().resolve("/webtables").toString());
        waitForClickable(ADD);
    }

    public void openForm() {
        // Include rows without an email so an accidental empty record is also detected.
        rowsBeforeOpening = getTexts(ROWS);
        click(ADD);
        waitForVisible(FORM);
    }

    public WebTablesPage openRegistrationForm() {
        Allure.step("Open Web Tables", () -> open());
        Allure.step("Open the Registration Form", this::openForm);
        return this;
    }

    public void fillForm(Employee employee) {
        Allure.step(
                "Fill in all six fields",
                () -> {
                    setValue(RegistrationForm.FIRST_NAME, employee.firstName());
                    setValue(RegistrationForm.LAST_NAME, employee.lastName());
                    setValue(RegistrationForm.EMAIL, employee.email());
                    setValue(RegistrationForm.AGE, employee.age());
                    setValue(RegistrationForm.SALARY, employee.salary());
                    setValue(RegistrationForm.DEPARTMENT, employee.department());
                });
    }

    public void fillField(RegistrationForm field, String value) {
        Allure.step("Set " + field + " to '" + value + "'", () -> setValue(field, value));
    }

    private void setValue(RegistrationForm field, String value) {
        if (value.isEmpty()) {
            clearWithKeyboard(field.locator);
            return;
        }
        type(field.locator, value);
    }

    private void clearWithKeyboard(By locator) {
        // React can restore the previous value after WebElement.clear().
        waitForClickable(locator)
                .sendKeys(Keys.HOME, Keys.chord(Keys.SHIFT, Keys.END), Keys.BACK_SPACE);
    }

    public String fieldValue(RegistrationForm field) {
        return getValue(field.locator);
    }

    public void verifyFieldValue(RegistrationForm field, String expected) {
        assertEquals(fieldValue(field), expected, "Unexpected " + field + " before submission");
    }

    public void verifyFormValues(Employee expected) {
        Allure.step(
                "Verify the field values after entering excess characters",
                () -> {
                    verifyFieldValue(RegistrationForm.FIRST_NAME, expected.firstName());
                    verifyFieldValue(RegistrationForm.LAST_NAME, expected.lastName());
                    verifyFieldValue(RegistrationForm.AGE, expected.age());
                    verifyFieldValue(RegistrationForm.EMAIL, expected.email());
                    verifyFieldValue(RegistrationForm.SALARY, expected.salary());
                    verifyFieldValue(RegistrationForm.DEPARTMENT, expected.department());
                });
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

    public void waitForBorderColor(RegistrationForm field, String expectedHex) {
        // The border transitions through intermediate colors after submission.
        waitUntil(
                driver -> {
                    String color =
                            driver.findElement(field.locator).getCssValue("border-top-color");
                    return Color.fromString(color).asHex().equalsIgnoreCase(expectedHex);
                });
    }

    public void submit() {
        click(SUBMIT);
    }

    public void verifyRejectedSubmission(Set<RegistrationForm> expected) {
        Allure.step("Submit the form", this::submit);
        Allure.step(
                "Verify only the expected fields are invalid",
                () -> {
                    assertEquals(invalidFields(), expected);
                    assertTrue(isFormOpen(), "Invalid submission closed the form");
                });
        for (RegistrationForm field : expected) {
            Allure.step(
                    "Verify red border on " + field,
                    () -> waitForBorderColor(field, INVALID_BORDER));
        }
        closeFormAndVerifyTableUnchanged();
    }

    public void submitAndVerifyRow(Employee employee) {
        assertFalse(
                visibleRows().stream().anyMatch(row -> row.email().equals(employee.email())),
                "The table already contains " + employee.email());
        Allure.step("Submit the form", this::submit);
        Allure.step(
                "Verify the Registration Form closes",
                () -> {
                    waitForFormToClose();
                    assertFalse(isFormOpen(), "Registration Form is still open");
                });
        Allure.step(
                "Verify the table contains the submitted values",
                () -> {
                    Employee row = waitForRow(employee.email());
                    createdEmail = row.email();
                    assertEquals(row, employee, "The new row differs from the submitted data");
                });
    }

    public void deleteCreatedEmployee() {
        if (createdEmail == null) {
            return;
        }
        String email = createdEmail;
        List<Employee> remaining =
                visibleRows().stream().filter(row -> !row.email().equals(email)).toList();
        Allure.step("Filter the table by " + email, () -> search(email));
        Allure.step("Delete the row with the exact email " + email, () -> clickDelete(email));
        Allure.step(
                "Verify the employee was removed and the other rows are unchanged",
                () -> {
                    clearWithKeyboard(SEARCH);
                    waitUntil(driver -> readRows(driver).equals(remaining));
                });
        createdEmail = null;
    }

    private void clickDelete(String email) {
        WebElement delete = waitUntil(driver -> deleteButtonFor(driver, email));
        try {
            delete.click();
        } catch (ElementClickInterceptedException intercepted) {
            // Wide rows can place Delete under DemoQA's sidebar. Only bypass it during cleanup.
            Allure.step(
                    "Click the covered Delete button with JavaScript",
                    () -> clickWithJavaScript(delete));
        }
    }

    private static WebElement deleteButtonFor(WebDriver driver, String email) {
        List<WebElement> matches =
                driver.findElements(ROWS).stream()
                        .filter(WebElement::isDisplayed)
                        .filter(
                                row -> {
                                    List<WebElement> cells = row.findElements(CELLS);
                                    return cells.size() > EMAIL_COLUMN
                                            && email.equals(cells.get(EMAIL_COLUMN).getText());
                                })
                        .toList();
        if (matches.isEmpty()) {
            return null;
        }
        assertEquals(matches.size(), 1, "Cannot safely delete duplicate email " + email);
        WebElement delete = matches.get(0).findElement(DELETE);
        return delete.isDisplayed() && delete.isEnabled() ? delete : null;
    }

    public boolean isFormOpen() {
        return isDisplayed(FORM);
    }

    public String validationMessage(RegistrationForm field) {
        waitForVisible(VALIDATED_FORM);
        return getValidationMessage(field.locator);
    }

    public void closeForm() {
        click(CLOSE);
        waitForFormToClose();
    }

    public void closeFormAndVerifyTableUnchanged() {
        Allure.step("Click Close on the Registration Form", this::closeForm);
        Allure.step(
                "Verify the Registration Form is closed",
                () -> assertFalse(isFormOpen(), "Registration Form is still open"));
        Allure.step(
                "Verify the table matches its state before opening the form",
                () -> assertEquals(getTexts(ROWS), rowsBeforeOpening, "Table rows changed"));
    }

    public void waitForFormToClose() {
        waitForInvisible(FORM);
    }

    public void search(String text) {
        type(SEARCH, text);
    }

    public List<Employee> visibleRows() {
        return waitUntil(WebTablesPage::readRows);
    }

    public Employee waitForRow(String email) {
        return waitUntil(
                driver ->
                        readRows(driver).stream()
                                .filter(employee -> employee.email().equals(email))
                                .findFirst()
                                .orElse(null));
    }

    private static List<Employee> readRows(WebDriver driver) {
        return driver.findElements(ROWS).stream()
                .filter(WebElement::isDisplayed)
                .map(row -> row.findElements(CELLS))
                .filter(cells -> cells.size() >= 6 && !cells.get(EMAIL_COLUMN).getText().isBlank())
                .map(
                        cells ->
                                new Employee(
                                        cells.get(0).getText(),
                                        cells.get(1).getText(),
                                        cells.get(2).getText(),
                                        cells.get(EMAIL_COLUMN).getText(),
                                        cells.get(4).getText(),
                                        cells.get(5).getText()))
                .toList();
    }
}
