package com.capcade.qa.fe.tests;

import com.capcade.qa.data.RegistrationFormData;
import com.capcade.qa.fe.base.BaseTest;
import com.capcade.qa.fe.pages.WebTablesPage.Employee;
import com.capcade.qa.fe.pages.WebTablesPage.RegistrationForm;
import io.qameta.allure.Feature;
import java.util.EnumSet;
import java.util.Set;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

@Feature("Web Tables")
public class WebTablesTest extends BaseTest {
    private static final String CREATES_EMPLOYEE = "createsEmployee";

    @BeforeMethod(alwaysRun = true)
    public void openRegistrationForm() {
        pages().webTables().openRegistrationForm();
    }

    @AfterMethod(alwaysRun = true, onlyForGroups = CREATES_EMPLOYEE)
    public void deleteCreatedEmployee() {
        pages().webTables().deleteCreatedEmployee();
    }

    @Test(
            description = "Add a new employee through the Registration Form",
            groups = CREATES_EMPLOYEE)
    public void shouldAddEmployeeThroughRegistrationForm() {
        Employee employee = RegistrationFormData.validEmployee(context().id());
        pages().webTables().fillForm(employee);
        pages().webTables().submitAndVerifyRow(employee);
    }

    @Test(description = "Close the Registration Form without adding an employee")
    public void shouldCloseRegistrationFormWithoutAddingEmployee() {
        pages().webTables().closeFormAndVerifyTableUnchanged();
    }

    @Test(description = "Reject an empty Registration Form and highlight all six fields")
    public void shouldRejectEmptyForm() {
        pages().webTables().verifyRejectedSubmission(EnumSet.allOf(RegistrationForm.class));
    }

    @Test(
            description = "Reject a single invalid field without adding an employee",
            dataProvider = "invalidFields",
            dataProviderClass = RegistrationFormData.class)
    public void shouldRejectInvalidField(RegistrationForm field, String input) {
        pages().webTables().fillForm(RegistrationFormData.validEmployee(context().id()));
        pages().webTables().fillField(field, input);
        pages().webTables().verifyFieldValue(field, input);
        pages().webTables().verifyRejectedSubmission(Set.of(field));
    }

    @Test(
            description = "Validate email patterns rejected by the Registration Form",
            dataProvider = "invalidEmails",
            dataProviderClass = RegistrationFormData.class)
    public void shouldRejectInvalidEmail(String email) {
        pages().webTables().fillForm(Employee.withEmail(email));
        pages().webTables().verifyFieldValue(RegistrationForm.EMAIL, email);
        pages().webTables().verifyRejectedSubmission(Set.of(RegistrationForm.EMAIL));
    }

    @Test(
            description = "Save values within the field length limits",
            groups = CREATES_EMPLOYEE,
            dataProvider = "validBoundaries",
            dataProviderClass = RegistrationFormData.class)
    public void shouldAcceptBoundaryValues(int textLength, String age, String salary) {
        Employee employee =
                RegistrationFormData.boundaryEmployee(context().id(), textLength, age, salary);
        pages().webTables().fillForm(employee);
        pages().webTables().submitAndVerifyRow(employee);
    }

    @Test(
            description = "Limit typed values to the maximum lengths before saving",
            groups = CREATES_EMPLOYEE)
    public void shouldTruncateExcessCharacters() {
        Employee expected = RegistrationFormData.maxLengthEmployee(context().id());
        pages().webTables().fillForm(RegistrationFormData.exceedingLimits(expected));
        pages().webTables().verifyFormValues(expected);
        pages().webTables().submitAndVerifyRow(expected);
    }
}
