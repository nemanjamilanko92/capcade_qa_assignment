package com.capcade.qa.fe.utils;

import com.capcade.qa.config.FrameworkConfig;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Predicate;
import org.openqa.selenium.support.ui.FluentWait;

/** A fresh download directory owned by one browser session. */
public final class DownloadDirectory implements AutoCloseable {
    private final Path path;

    public DownloadDirectory(Path root) throws IOException {
        path = Files.createTempDirectory(Files.createDirectories(root.toAbsolutePath()), "ui-");
    }

    public Path path() {
        return path;
    }

    public Path waitForFile(Predicate<Path> matches, long expectedSize) {
        return new FluentWait<>(path)
                .withTimeout(FrameworkConfig.explicitWait())
                .withMessage("No completed download of " + expectedSize + " bytes in " + path)
                .until(
                        directory -> {
                            try (var files = Files.list(directory)) {
                                return files.filter(matches)
                                        .filter(Files::isRegularFile)
                                        .filter(file -> file.toFile().length() == expectedSize)
                                        .findFirst()
                                        .orElse(null);
                            } catch (IOException e) {
                                throw new UncheckedIOException(e);
                            }
                        });
    }

    @Override
    public void close() {
        try {
            try (var files = Files.newDirectoryStream(path)) {
                for (Path file : files) {
                    Files.deleteIfExists(file);
                }
            }
            Files.delete(path);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot clean up " + path, e);
        }
    }
}
