package com.capcade.qa.fe.tests;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

import com.capcade.qa.data.RegistrationFormData;
import com.capcade.qa.fe.base.BaseTest;
import com.capcade.qa.fe.pages.WebTablesPage;
import com.capcade.qa.fe.pages.WebTablesPage.Employee;
import com.capcade.qa.fe.pages.WebTablesPage.RegistrationForm;
import io.qameta.allure.Allure;
import io.qameta.allure.Feature;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.testng.ITestResult;
import org.testng.Reporter;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

@Feature("Web Tables")
public class WebTablesTest extends BaseTest {
    private static final String CREATES_EMPLOYEE = "createsEmployee";
    private static final String CREATED_EMAIL = "createdEmployeeEmail";
    private static final String INVALID_BORDER = "#dc3545";

    @BeforeMethod(alwaysRun = true)
    public void openWebTables() {
        pages().webTables().open();
    }

    @AfterMethod(alwaysRun = true, onlyForGroups = CREATES_EMPLOYEE)
    public void deleteCreatedEmployee(ITestResult result) {
        String email = (String) result.getAttribute(CREATED_EMAIL);
        if (email == null) {
            return;
        }
        WebTablesPage page = pages().webTables();
        List<Employee> rows = page.visibleRows();
        List<Employee> remaining = rows.stream().filter(row -> !row.email().equals(email)).toList();
        assertEquals(
                rows.size() - remaining.size(), 1, "Expected one employee with email " + email);
        Allure.step("Filter the table by " + email, () -> page.search(email));
        Allure.step("Delete the row with the exact email " + email, () -> page.clickDelete(email));
        page.clearSearch();
        Allure.step(
                "Verify only the created employee was removed",
                () -> assertEquals(page.waitForRowCount(remaining.size()), remaining));
    }

    @Test(
            description = "Add a new employee through the Registration Form",
            groups = CREATES_EMPLOYEE)
    public void shouldAddEmployeeThroughRegistrationForm() {
        Employee employee = RegistrationFormData.validEmployee(context().id());
        WebTablesPage page = pages().webTables();
        assertEmailAvailable(page, employee.email());
        page.openForm();
        page.fillForm(employee);
        page.submit();
        assertEmployeeAdded(page, employee);
    }

    @Test(description = "Close the Registration Form without adding an employee")
    public void shouldCloseRegistrationFormWithoutAddingEmployee() {
        WebTablesPage page = pages().webTables();
        List<String> before = page.rowTexts();
        page.openForm();
        page.closeForm();
        assertClosedAndUnchanged(page, before);
    }

    @Test(description = "Reject an empty Registration Form and highlight all six fields")
    public void shouldRejectEmptyForm() {
        WebTablesPage page = pages().webTables();
        List<String> before = page.rowTexts();
        page.openForm();
        page.submit();
        assertRejected(page, EnumSet.allOf(RegistrationForm.class));
        page.closeForm();
        assertClosedAndUnchanged(page, before);
    }

    @Test(
            description = "Reject a single invalid field without adding an employee",
            dataProvider = "invalidFields",
            dataProviderClass = RegistrationFormData.class)
    public void shouldRejectInvalidField(RegistrationForm field, String input) {
        WebTablesPage page = pages().webTables();
        List<String> before = page.rowTexts();
        page.openForm();
        page.fillForm(RegistrationFormData.validEmployee(context().id()));
        page.fillField(field, input);
        assertEquals(page.fieldValue(field), input, "Unexpected " + field + " before submission");
        page.submit();
        assertRejected(page, Set.of(field));
        page.closeForm();
        assertClosedAndUnchanged(page, before);
    }

    @Test(
            description = "Validate email patterns rejected by the Registration Form",
            dataProvider = "invalidEmails",
            dataProviderClass = RegistrationFormData.class)
    public void shouldRejectInvalidEmail(String email) {
        WebTablesPage page = pages().webTables();
        List<String> before = page.rowTexts();
        page.openForm();
        page.fillForm(RegistrationFormData.employeeWithEmail(email));
        assertEquals(
                page.fieldValue(RegistrationForm.EMAIL),
                email,
                "Unexpected email before submission");
        page.submit();
        assertRejected(page, Set.of(RegistrationForm.EMAIL));
        page.closeForm();
        assertClosedAndUnchanged(page, before);
    }

    @Test(
            description = "Save values within the field length limits",
            groups = CREATES_EMPLOYEE,
            dataProvider = "validBoundaries",
            dataProviderClass = RegistrationFormData.class)
    public void shouldAcceptBoundaryValues(int textLength, String age, String salary) {
        Employee employee =
                RegistrationFormData.boundaryEmployee(context().id(), textLength, age, salary);
        WebTablesPage page = pages().webTables();
        assertEmailAvailable(page, employee.email());
        page.openForm();
        page.fillForm(employee);
        page.submit();
        assertEmployeeAdded(page, employee);
    }

    @Test(
            description = "Limit typed values to the maximum lengths before saving",
            groups = CREATES_EMPLOYEE)
    public void shouldTruncateExcessCharacters() {
        Employee expected = RegistrationFormData.maxLengthEmployee(context().id());
        WebTablesPage page = pages().webTables();
        assertEmailAvailable(page, expected.email());
        page.openForm();
        page.fillForm(RegistrationFormData.exceedingLimits(expected));
        Allure.step(
                "Verify the input length limits", () -> assertEquals(page.formValues(), expected));
        page.submit();
        assertEmployeeAdded(page, expected);
    }

    private void assertEmailAvailable(WebTablesPage page, String email) {
        assertFalse(
                page.visibleRows().stream().anyMatch(row -> row.email().equals(email)),
                "The table already contains " + email);
    }

    private void assertEmployeeAdded(WebTablesPage page, Employee expected) {
        page.waitForFormToClose();
        assertFalse(page.isFormOpen(), "Registration Form is still open");
        Employee row = page.waitForRow(expected.email());
        // Register cleanup before comparing the other fields, even if the assertion fails.
        Reporter.getCurrentTestResult().setAttribute(CREATED_EMAIL, row.email());
        Allure.step(
                "Verify all six columns of the new employee",
                () -> assertEquals(row, expected, "The new row differs from the submitted data"));
    }

    private void assertRejected(WebTablesPage page, Set<RegistrationForm> expected) {
        Allure.step(
                "Verify only the expected fields are invalid",
                () -> {
                    assertTrue(page.isFormOpen(), "Invalid submission closed the form");
                    assertEquals(page.invalidFields(), expected);
                });
        for (RegistrationForm field : expected) {
            Allure.step(
                    "Verify red border on " + field,
                    () ->
                            assertEquals(
                                    page.borderColor(field),
                                    INVALID_BORDER,
                                    "Unexpected border for " + field));
        }
    }

    private void assertClosedAndUnchanged(WebTablesPage page, List<String> before) {
        Allure.step(
                "Verify the form is closed and the table is unchanged",
                () -> {
                    assertFalse(page.isFormOpen(), "Registration Form is still open");
                    assertEquals(page.rowTexts(), before, "Table rows changed");
                });
    }
}
