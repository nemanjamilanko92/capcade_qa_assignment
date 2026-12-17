package com.capcade.qa.data;

import java.nio.file.Path;

public final class UploadDownloadData {
    private static final Path FILES = Path.of("src/test/resources/files");
    public static final Path UPLOAD_FILE = FILES.resolve("upload.txt");
    public static final Path SECOND_FILE = FILES.resolve("second upload.txt");
    public static final String DOWNLOAD_NAME = "sampleFile.jpeg";

    private UploadDownloadData() {}
}
