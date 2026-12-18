package com.capcade.qa.fe.tests;

import static com.capcade.qa.data.UploadDownloadData.DOWNLOAD_NAME;
import static com.capcade.qa.data.UploadDownloadData.SECOND_FILE;
import static com.capcade.qa.data.UploadDownloadData.UPLOAD_FILE;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertThrows;
import static org.testng.Assert.assertTrue;

import com.capcade.qa.fe.base.BaseTest;
import com.capcade.qa.fe.pages.UploadDownloadPage;
import com.capcade.qa.fe.pages.UploadDownloadPage.DownloadLink;
import com.capcade.qa.fe.utils.FileUtils;
import io.qameta.allure.Allure;
import io.qameta.allure.Feature;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.openqa.selenium.InvalidArgumentException;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

@Feature("Upload and Download")
public class UploadDownloadTest extends BaseTest {
    @BeforeMethod(alwaysRun = true)
    public void openUploadDownloadPage() {
        pages().uploadDownload().open();
    }

    @Test(description = "Upload a text file and verify the displayed path")
    public void shouldUploadTextFile() {
        UploadDownloadPage page = pages().uploadDownload();
        page.upload(UPLOAD_FILE);
        assertUploadConfirmed(page, UPLOAD_FILE);
    }

    @Test(description = "Remove the upload confirmation when the selection is cleared")
    public void shouldClearUploadConfirmation() {
        UploadDownloadPage page = pages().uploadDownload();
        page.upload(SECOND_FILE);
        assertUploadConfirmed(page, SECOND_FILE);
        page.clearSelection();
        assertNoUpload(page);
    }

    @Test(description = "Reject a missing file without showing an upload confirmation")
    public void shouldRejectMissingFile() {
        UploadDownloadPage page = pages().uploadDownload();
        Path missing = downloads().resolve("missing.txt");
        assertTrue(Files.notExists(missing), "Expected a missing file");
        Allure.step(
                "Verify the browser rejects a missing file",
                () ->
                        assertThrows(
                                InvalidArgumentException.class, () -> page.selectFiles(missing)));
        assertNoUpload(page);
    }

    @Test(description = "Reject multiple files in the single-file upload field")
    public void shouldRejectMultipleFiles() {
        UploadDownloadPage page = pages().uploadDownload();
        assertTrue(
                Files.isRegularFile(UPLOAD_FILE) && Files.isRegularFile(SECOND_FILE),
                "Missing upload fixtures");
        assertFalse(page.acceptsMultipleFiles(), "Input allows multiple files");
        Allure.step(
                "Verify the single-file input rejects two files",
                () ->
                        assertThrows(
                                InvalidArgumentException.class,
                                () -> page.selectFiles(UPLOAD_FILE, SECOND_FILE)));
        assertNoUpload(page);
    }

    @Test(description = "Download the sample JPEG and verify its name and contents")
    public void shouldDownloadSampleImage() throws IOException {
        UploadDownloadPage page = pages().uploadDownload();
        assertTrue(Files.notExists(downloads().resolve(DOWNLOAD_NAME)), "File already exists");
        byte[] expected = expectedImage(page.downloadLink());
        page.clickDownload();
        Path saved = downloads().waitForDownload(DOWNLOAD_NAME, expected.length);
        assertEquals(saved.getFileName().toString(), DOWNLOAD_NAME);
        assertImageContent(saved, expected);
    }

    @Test(description = "Download the sample image without overwriting an existing file")
    public void shouldPreserveExistingFile() throws IOException {
        UploadDownloadPage page = pages().uploadDownload();
        byte[] original = FileUtils.readContent(UPLOAD_FILE);
        Path existing = downloads().placeExistingFile(UPLOAD_FILE, DOWNLOAD_NAME);
        byte[] expected = expectedImage(page.downloadLink());
        page.clickDownload();
        Path copy = downloads().waitForAdditionalDownload(DOWNLOAD_NAME, expected.length);
        assertNotEquals(copy.getFileName().toString(), DOWNLOAD_NAME);
        assertImageContent(copy, expected);
        Allure.step(
                "Verify the original file was not overwritten",
                () -> assertEquals(FileUtils.readContent(existing), original));
    }

    private void assertUploadConfirmed(UploadDownloadPage page, Path file) {
        Allure.step(
                "Verify the selected filename and upload confirmation",
                () -> {
                    assertEquals(page.selectedFileName(), file.getFileName().toString());
                    assertEquals(page.uploadConfirmation(), page.selectedPath());
                });
    }

    private void assertNoUpload(UploadDownloadPage page) {
        Allure.step(
                "Verify the input is empty and no confirmation is displayed",
                () -> {
                    assertEquals(page.selectedPath(), "");
                    assertFalse(page.isConfirmationVisible(), "An upload confirmation is visible");
                });
    }

    private byte[] expectedImage(DownloadLink link) {
        return Allure.step(
                "Check the download name and JPEG link",
                () -> {
                    assertEquals(link.filename(), DOWNLOAD_NAME);
                    assertNotNull(link.href(), "Missing download link");
                    assertTrue(
                            link.href().startsWith("data:image/jpeg;base64,"),
                            "Expected a JPEG data URL");
                    byte[] bytes = FileUtils.decodeBase64(link.href());
                    assertTrue(bytes.length > 2, "Empty or truncated download link");
                    return bytes;
                });
    }

    private void assertImageContent(Path file, byte[] expected) {
        Allure.step(
                "Verify downloaded bytes, JPEG header and image decoding",
                () -> {
                    byte[] content = FileUtils.readContent(file);
                    assertEquals(content, expected, "Downloaded content differs from the link");
                    assertEquals(FileUtils.header(content, 2), "ffd8", "Missing JPEG header");
                    assertTrue(
                            FileUtils.isDecodableImage(content),
                            "Downloaded image cannot be decoded");
                });
    }
}
