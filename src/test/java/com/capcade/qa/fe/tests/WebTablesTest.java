package com.capcade.qa.fe.tests;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;

import com.capcade.qa.fe.base.BaseTest;
import com.capcade.qa.fe.pages.WebTablesPage;
import com.capcade.qa.fe.pages.WebTablesPage.Employee;
import io.qameta.allure.Allure;
import io.qameta.allure.Feature;
import org.testng.annotations.Test;

@Feature("Web Tables")
public class WebTablesTest extends BaseTest {
    @Test(description = "Add a new employee through the Registration Form")
    public void shouldAddEmployeeThroughRegistrationForm() {
        WebTablesPage page = new WebTablesPage(driver());
        String email = "qa-" + context().id() + "@example.com";
        Employee employee = new Employee("Ana", "Petrovic", "29", email, "4200", "Engineering");

        Allure.step("Open Web Tables", page::open);
        Allure.step("Open the Registration Form", page::openForm);
        Allure.step("Fill in all six fields", () -> page.fillForm(employee));
        Allure.step("Submit the form", page::submit);
        Allure.step(
                "Verify the Registration Form closes",
                () -> {
                    page.waitForFormToClose();
                    assertFalse(page.isFormOpen(), "Registration Form is still open");
                });
        Allure.step(
                "Verify the table contains the submitted values",
                () -> {
                    Employee row = page.waitForRow(email);
                    assertEquals(row, employee, "The new row differs from the submitted data");
                });
    }
}
