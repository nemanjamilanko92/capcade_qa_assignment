package com.capcade.qa.data;

import com.capcade.qa.common.utils.EmailUtils;
import com.capcade.qa.fe.pages.WebTablesPage.Employee;
import com.capcade.qa.fe.pages.WebTablesPage.RegistrationForm;
import org.testng.annotations.DataProvider;

public final class RegistrationFormData {
    private RegistrationFormData() {}

    public static Employee validEmployee(String testId) {
        return employeeWithEmail(EmailUtils.uniqueEmail(testId));
    }

    public static Employee employeeWithEmail(String email) {
        return new Employee("Ana", "Petrovic", "29", email, "4200", "Engineering");
    }

    public static Employee boundaryEmployee(
            String testId, int textLength, String age, String salary) {
        return new Employee(
                "A".repeat(textLength),
                "B".repeat(textLength),
                age,
                EmailUtils.uniqueSubdomainEmail(testId),
                salary,
                "D".repeat(textLength));
    }

    public static Employee maxLengthEmployee(String testId) {
        return new Employee(
                "A".repeat(25),
                "B".repeat(25),
                "99",
                EmailUtils.uniqueEmail(testId),
                "9999999999",
                "D".repeat(25));
    }

    public static Employee exceedingLimits(Employee maximum) {
        return new Employee(
                maximum.firstName() + "X",
                maximum.lastName() + "X",
                maximum.age() + "1",
                maximum.email(),
                maximum.salary() + "1",
                maximum.department() + "X");
    }

    @DataProvider
    public static Object[][] invalidFields() {
        return new Object[][] {
            {RegistrationForm.FIRST_NAME, ""},
            {RegistrationForm.LAST_NAME, ""},
            {RegistrationForm.DEPARTMENT, ""},
            {RegistrationForm.AGE, ""},
            {RegistrationForm.AGE, "-1"},
            {RegistrationForm.AGE, "1a"},
            {RegistrationForm.SALARY, ""},
            {RegistrationForm.SALARY, "-1"},
            {RegistrationForm.SALARY, "12.5"},
            {RegistrationForm.SALARY, "12a"}
        };
    }

    @DataProvider
    public static Object[][] invalidEmails() {
        return new Object[][] {
            {""},
            {"qa.example.com"},
            {"@example.com"},
            {"qa@@example.com"},
            {"qa@.com"},
            {"qa@example"},
            {"qa user@example.com"},
            // These are rejected by DemoQA's specific pattern.
            {"qa+tag@example.com"},
            {"qa@example.technology"}
        };
    }

    @DataProvider
    public static Object[][] validBoundaries() {
        // Age and salary are constrained by digit count, not a numeric minimum.
        return new Object[][] {
            {1, "0", "0"},
            {2, "1", "1"},
            {10, "9", "9"},
            {11, "10", "10"},
            {24, "98", "999999999"},
            {25, "99", "9999999999"}
        };
    }
}
