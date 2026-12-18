package com.capcade.qa.fe.utils;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HexFormat;
import javax.imageio.ImageIO;

public final class FileUtils {
    private FileUtils() {}

    public static byte[] readContent(Path file) throws IOException {
        return Files.readAllBytes(file);
    }

    public static byte[] decodeBase64(String dataUrl) {
        return Base64.getDecoder().decode(dataUrl.substring(dataUrl.indexOf(',') + 1));
    }

    public static String header(byte[] content, int length) {
        return HexFormat.of().formatHex(content, 0, length);
    }

    public static boolean isDecodableImage(byte[] content) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(content)) != null;
    }
}
