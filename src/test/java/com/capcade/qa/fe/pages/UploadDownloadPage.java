package com.capcade.qa.fe.pages;

import com.capcade.qa.config.FrameworkConfig;
import com.capcade.qa.fe.base.BasePage;
import com.capcade.qa.fe.utils.DownloadDirectory;
import io.qameta.allure.Allure;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public final class UploadDownloadPage extends BasePage {
    private static final By UPLOAD = By.id("uploadFile");
    private static final By CONFIRMATION = By.id("uploadedFilePath");
    private static final By DOWNLOAD = By.id("downloadButton");

    private final DownloadDirectory downloads;

    public UploadDownloadPage(WebDriver driver, DownloadDirectory downloads) {
        super(driver);
        this.downloads = downloads;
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
        waitForVisible(CONFIRMATION);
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

    public Path downloadPath(String filename) {
        return downloads.path().resolve(filename);
    }

    public byte[] placeExistingFile(Path original, String filename) throws IOException {
        return Allure.step(
                "Place an existing file named " + filename,
                () -> {
                    Files.copy(original, downloadPath(filename));
                    return fileContent(filename);
                });
    }

    public byte[] fileContent(String filename) throws IOException {
        return Files.readAllBytes(downloadPath(filename));
    }

    public DownloadedFile waitForDownload(String filename, long size) throws IOException {
        Path expected = downloadPath(filename);
        return DownloadedFile.read(downloads.waitForFile(expected::equals, size));
    }

    public DownloadedFile waitForAdditionalDownload(String filename, long size) throws IOException {
        Path existing = downloadPath(filename);
        String extension = filename.substring(filename.lastIndexOf('.'));
        return DownloadedFile.read(
                downloads.waitForFile(
                        file -> !file.equals(existing) && file.toString().endsWith(extension),
                        size));
    }

    public record DownloadLink(String filename, String href) {
        public byte[] content() {
            return Base64.getDecoder().decode(href.substring(href.indexOf(',') + 1));
        }
    }

    public record DownloadedFile(String filename, byte[] content) {
        private static DownloadedFile read(Path file) throws IOException {
            return new DownloadedFile(file.getFileName().toString(), Files.readAllBytes(file));
        }

        public String header(int length) {
            return HexFormat.of().formatHex(content, 0, length);
        }

        public boolean isDecodableImage() throws IOException {
            return ImageIO.read(new ByteArrayInputStream(content)) != null;
        }
    }
}
