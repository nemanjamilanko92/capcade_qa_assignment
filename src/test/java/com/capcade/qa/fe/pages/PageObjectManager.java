package com.capcade.qa.fe.pages;

import java.util.Objects;
import org.openqa.selenium.WebDriver;

/** Owns the page objects for one WebDriver session. */
public final class PageObjectManager {
    private final WebDriver driver;
    private WebTablesPage webTables;

    public PageObjectManager(WebDriver driver) {
        this.driver = Objects.requireNonNull(driver, "driver");
    }

    public WebTablesPage webTables() {
        if (webTables == null) {
            webTables = new WebTablesPage(driver);
        }
        return webTables;
    }
}
