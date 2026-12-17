package com.capcade.qa.fe.pages;

import com.capcade.qa.fe.utils.DownloadDirectory;
import java.util.Objects;
import org.openqa.selenium.WebDriver;

/** Owns the page objects for one WebDriver session. */
public final class PageObjectManager {
    private final WebDriver driver;
    private final DownloadDirectory downloads;
    private WebTablesPage webTables;
    private UploadDownloadPage uploadDownload;

    public PageObjectManager(WebDriver driver, DownloadDirectory downloads) {
        this.driver = Objects.requireNonNull(driver, "driver");
        this.downloads = Objects.requireNonNull(downloads, "downloads");
    }

    public WebTablesPage webTables() {
        if (webTables == null) {
            webTables = new WebTablesPage(driver);
        }
        return webTables;
    }

    public UploadDownloadPage uploadDownload() {
        if (uploadDownload == null) {
            uploadDownload = new UploadDownloadPage(driver, downloads);
        }
        return uploadDownload;
    }
}
