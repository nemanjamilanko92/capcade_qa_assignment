package com.capcade.qa.fe.pages;

import com.capcade.qa.config.FrameworkConfig;
import com.capcade.qa.fe.base.BasePage;
import io.qameta.allure.Allure;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public final class UploadDownloadPage extends BasePage {
    private static final By UPLOAD = By.id("uploadFile");
    private static final By CONFIRMATION = By.id("uploadedFilePath");
    private static final By DOWNLOAD = By.id("downloadButton");

    public record DownloadLink(String filename, String href) {}

    public UploadDownloadPage(WebDriver driver) {
        super(driver);
    }

    public void open() {
        Allure.step(
                "Open Upload and Download",
                () -> {
                    open(FrameworkConfig.uiBaseUri().resolve("/upload-download").toString());
                    waitForVisible(UPLOAD);
                    waitForClickable(DOWNLOAD);
                });
    }

    public void upload(Path file) {
        Allure.step("Select " + file.getFileName(), () -> uploadFile(UPLOAD, file));
    }

    // Let the browser validate the selection without BasePage's local file check.
    public void selectFiles(Path... files) {
        String paths =
                Arrays.stream(files)
                        .map(Path::toAbsolutePath)
                        .map(Path::toString)
                        .collect(Collectors.joining("\n"));
        waitForPresence(UPLOAD).sendKeys(paths);
    }

    public boolean acceptsMultipleFiles() {
        return getAttribute(UPLOAD, "multiple") != null;
    }

    public void clearSelection() {
        Allure.step("Clear the file selection", () -> clear(UPLOAD));
        waitForInvisible(CONFIRMATION);
    }

    public String selectedPath() {
        return getValue(UPLOAD);
    }

    public String selectedFileName() {
        String normalized = selectedPath().replace('\\', '/');
        return normalized.substring(normalized.lastIndexOf('/') + 1);
    }

    public String uploadConfirmation() {
        return getText(CONFIRMATION);
    }

    public boolean isConfirmationVisible() {
        return isDisplayed(CONFIRMATION);
    }

    public DownloadLink downloadLink() {
        return new DownloadLink(getAttribute(DOWNLOAD, "download"), getAttribute(DOWNLOAD, "href"));
    }

    public void clickDownload() {
        Allure.step("Click Download", () -> click(DOWNLOAD));
    }
}
