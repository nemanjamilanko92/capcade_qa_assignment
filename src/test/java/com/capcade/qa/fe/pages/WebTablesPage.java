package com.capcade.qa.fe.pages;

import com.capcade.qa.config.FrameworkConfig;
import com.capcade.qa.fe.base.BasePage;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

public final class WebTablesPage extends BasePage {
    private static final By ADD = By.id("addNewRecordButton");
    private static final By SEARCH = By.id("searchBox");
    private static final By ROWS = By.cssSelector("table tbody tr");
    private static final By CELLS = By.tagName("td");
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

        RegistrationForm(String id) {
            locator = By.id(id);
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
        click(ADD);
        waitForVisible(FORM);
    }

    public void fillForm(Employee employee) {
        type(RegistrationForm.FIRST_NAME.locator, employee.firstName());
        type(RegistrationForm.LAST_NAME.locator, employee.lastName());
        type(RegistrationForm.EMAIL.locator, employee.email());
        type(RegistrationForm.AGE.locator, employee.age());
        type(RegistrationForm.SALARY.locator, employee.salary());
        type(RegistrationForm.DEPARTMENT.locator, employee.department());
    }

    public void submit() {
        click(SUBMIT);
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
                .filter(cells -> cells.size() >= 6 && !cells.get(3).getText().isBlank())
                .map(
                        cells ->
                                new Employee(
                                        cells.get(0).getText(),
                                        cells.get(1).getText(),
                                        cells.get(2).getText(),
                                        cells.get(3).getText(),
                                        cells.get(4).getText(),
                                        cells.get(5).getText()))
                .toList();
    }
}
