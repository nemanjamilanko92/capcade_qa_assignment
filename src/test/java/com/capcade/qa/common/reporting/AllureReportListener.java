package com.capcade.qa.common.reporting;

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

    private static final Path OUTPUT = Path.of("target", "site", "allure-maven-plugin");
    private static final Path INDEX = OUTPUT.resolve("index.html");
    private static final Path LOG_FILE = OUTPUT.resolveSibling("allure-generate.log");

    // Run once after all TestNG workers finish, before Surefire evaluates the test outcome.
    @Override
    public void onExecutionFinish() {
        String home = System.getProperty("allure.cli.home");
        if (home == null) {
            return;
        }
        try {
            generateReport(home);
            LOG.info("Allure report: {}", INDEX.toUri());
            if (FrameworkConfig.autoOpenReport()) {
                openReport(INDEX);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Allure generation interrupted", e);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot generate Allure report", e);
        }
    }

    private static void generateReport(String home) throws IOException, InterruptedException {
        Files.createDirectories(LOG_FILE.getParent());
        Path lib = Path.of(home, "lib");
        String classpath = lib + "/*" + File.pathSeparator + lib.resolve("config");
        String results =
                PropertiesUtils.loadAllureProperties().getProperty("allure.results.directory");
        ProcessBuilder generator =
                new ProcessBuilder(
                        Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                        "-cp",
                        classpath,
                        "io.qameta.allure.CommandLine",
                        "generate",
                        "--clean",
                        "--single-file",
                        "-o",
                        OUTPUT.toString(),
                        results);
        generator.environment().put("APP_HOME", home);
        generator.environment().put("ALLURE_NO_ANALYTICS", "1");
        Process process =
                generator.redirectErrorStream(true).redirectOutput(LOG_FILE.toFile()).start();
        try {
            if (!process.waitFor(2, TimeUnit.MINUTES)) {
                throw new IllegalStateException("Allure generation timed out. See " + LOG_FILE);
            }
            if (process.exitValue() != 0 || !Files.isRegularFile(INDEX)) {
                throw new IllegalStateException("Allure generation failed. See " + LOG_FILE);
            }
        } finally {
            if (process.isAlive()) {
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
