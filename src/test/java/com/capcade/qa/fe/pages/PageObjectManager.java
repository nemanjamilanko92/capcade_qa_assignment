package com.capcade.qa.fe.pages;

import org.openqa.selenium.WebDriver;

/** Page objects share one browser and locate elements only when used. */
public record PageObjectManager(WebTablesPage webTables, UploadDownloadPage uploadDownload) {
    public PageObjectManager(WebDriver driver) {
        this(new WebTablesPage(driver), new UploadDownloadPage(driver));
    }
}
