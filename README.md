# Capcade QA Automation

A Java and TestNG framework for [DemoQA](https://demoqa.com) with separate UI
(Selenium WebDriver) and API (REST Assured) layers in one Maven project.

## Prerequisites

- A JDK and Apache Maven on your `PATH`. The project targets Java 17 and was tested with JDK 25 and Maven 3.10.3.
- Chrome, Firefox or Edge for UI tests. Chrome is the default.
- Network access to DemoQA. On the first run, Maven downloads dependencies and the Allure CLI from Maven Central. Selenium Manager downloads the browser driver if needed.

## Run tests

From the directory containing [pom.xml](pom.xml), check the Java version Maven uses
and run the UI suite in headless Chrome.

```powershell
mvn -version
mvn clean test -Pfe "-Dheadless=true"
```

| Goal | Command |
| --- | --- |
| Run all available tests | `mvn clean test` |
| Run UI tests in a visible Chrome window | `mvn clean test -Pfe` |
| Run API tests only | `mvn clean test -Pbe` |
| Run UI tests in headless Firefox | `mvn clean test -Pfe "-Dbrowser=firefox" "-Dheadless=true"` |
| Run one test class | `mvn test "-Dtest=WebTablesTest"` |
| Run tests sequentially | `mvn test "-Dtest.threads=1"` |
| Check formatting and lint without running tests | `mvn validate` |

**Current coverage.** The UI suite covers [Web Tables](https://demoqa.com/webtables).
Upload & Download and Book Store API scenarios are pending. The `be` profile currently
fails with `No tests were executed` because Maven Surefire requires at least one test.

## Configuration

[framework.properties](src/test/resources/framework.properties) defines the base URLs,
browser, timeouts and thread count. Override any setting for one run with a quoted
`"-Dkey=value"` argument. TestNG runs test methods on two threads by default.

```powershell
mvn test -Pfe "-Dbrowser=edge" "-Dheadless=true" "-Dtest.threads=4"
```

## GitHub Actions

Every push to `main` runs the [UI workflow](.github/workflows/ui-tests.yml) in two
parallel jobs. Headless Chrome and Firefox each use four TestNG threads. In the
Actions tab, open the run and download `ui-results-chrome` or `ui-results-firefox`
for the Allure report, Surefire results, logs and any failure screenshots.

## Architecture

The Java packages live under [src/test/java/com/capcade/qa](src/test/java/com/capcade/qa).

| Package | Responsibility |
| --- | --- |
| `fe` | UI tests, Selenium helpers and Page Objects. Each test invocation gets its own WebDriver session and `PageObjectManager`. |
| `be` | REST Assured base classes and reusable request and response specifications. API clients can also prepare data for UI tests. |
| `common` | Shared TestNG lifecycle, per-test context, cleanup and Allure reporting. |
| `config` | UI and API settings and TestNG parallel execution. |
| `data` | Test data factories and TestNG data providers. |

Maven Surefire discovers classes ending in `Test` under `fe.tests` and `be.tests`.
Spotless and Checkstyle run before the tests.

## Reports and logs

Allure generates an HTML report after the suite finishes, including when tests fail.
It opens automatically for local runs with a visible browser. Use `"-Dallure.autoOpen=false"`
to disable this. The `clean` goal removes previous results from `target/`.

| Output | Location |
| --- | --- |
| Allure HTML report | `target/site/allure-maven-plugin/index.html` |
| Maven Surefire results | `target/surefire-reports/` |
| UI failure screenshots | `target/screenshots/` |
| Log4j 2 log | `target/logs/tests.log` |
