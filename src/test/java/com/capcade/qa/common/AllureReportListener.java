package com.capcade.qa.common;

import com.capcade.qa.config.FrameworkConfig;
import io.qameta.allure.util.PropertiesUtils;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.IExecutionListener;

public final class AllureReportListener implements IExecutionListener {
    private static final Logger LOG = LogManager.getLogger();

    // Run once after all TestNG workers finish, before Surefire evaluates the test outcome.
    @Override
    public void onExecutionFinish() {
        String home = System.getProperty("allure.cli.home");
        if (home == null) {
            return;
        }
        Path output = Path.of("target", "site", "allure-maven-plugin");
        Path lib = Path.of(home, "lib");
        String results =
                PropertiesUtils.loadAllureProperties().getProperty("allure.results.directory");
        Path index = output.resolve("index.html");
        Path log = output.resolveSibling("allure-generate.log");
        Process process = null;
        try {
            Files.createDirectories(log.getParent());
            ProcessBuilder generator =
                    new ProcessBuilder(
                                    Path.of(System.getProperty("java.home"), "bin", "java")
                                            .toString(),
                                    "-cp",
                                    lib + "/*" + File.pathSeparator + lib.resolve("config"),
                                    "io.qameta.allure.CommandLine",
                                    "generate",
                                    "--clean",
                                    "--single-file",
                                    "-o",
                                    output.toString(),
                                    results)
                            .redirectErrorStream(true)
                            .redirectOutput(log.toFile());
            generator.environment().put("APP_HOME", home);
            generator.environment().put("ALLURE_NO_ANALYTICS", "1");
            process = generator.start();
            if (!process.waitFor(2, TimeUnit.MINUTES)) {
                throw new IllegalStateException("Allure generation timed out. See " + log);
            }
            if (process.exitValue() != 0 || !Files.isRegularFile(index)) {
                throw new IllegalStateException("Allure generation failed. See " + log);
            }
            LOG.info("Allure report: {}", index.toUri());
            if (FrameworkConfig.autoOpenReport()) {
                openReport(index);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Allure generation interrupted", e);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot generate Allure report", e);
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }

    private static void openReport(Path index) {
        try {
            if (!Desktop.isDesktopSupported()
                    || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                LOG.warn("Desktop browsing unavailable. Open {} manually.", index.toUri());
                return;
            }
            Desktop.getDesktop().browse(index.toUri());
            LOG.info("Sent Allure report to the default browser");
        } catch (IOException | RuntimeException e) {
            LOG.warn("Could not open Allure report. Open {} manually.", index.toUri(), e);
        }
    }
}
