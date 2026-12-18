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
| Run API tests and explicitly enable Allure auto-open | `mvn clean test -Pbe "-Dheadless=false" "-Dallure.autoOpen=true"` |
| Run one API test with the default report settings | `mvn clean test -Pbe "-Dtest=BookStoreTest#shouldManageBookCollection"` |
| Run API tests and save the report without opening it | `mvn clean test -Pbe "-Dallure.autoOpen=false"` |
| Run UI tests in headless Firefox | `mvn clean test -Pfe "-Dbrowser=firefox" "-Dheadless=true"` |
| Run one test class | `mvn test "-Dtest=WebTablesTest"` |
| Run tests sequentially | `mvn test "-Dtest.threads=1"` |
| Check formatting and lint without running tests | `mvn validate` |

The UI suite covers [Web Tables](https://demoqa.com/webtables) and
[Upload & Download](https://demoqa.com/upload-download).
The [Book Store API](https://demoqa.com/swagger/) suite creates temporary accounts
for each test, checks collection changes and error responses, then deletes the accounts.
Run it against a test environment that allows account creation and deletion.

## Configuration

[framework.properties](src/test/resources/framework.properties) defines the base URLs,
browser, timeouts and thread count. Override any setting for one run with a quoted
`"-Dkey=value"` argument. TestNG runs test methods on two threads by default.

```powershell
mvn test -Pfe "-Dbrowser=edge" "-Dheadless=true" "-Dtest.threads=4"
```

## GitHub Actions

[View the combined Allure report](https://nemanjamilanko92.github.io/capcade_qa_assignment/)
or [run the workflow on main](https://github.com/nemanjamilanko92/capcade_qa_assignment/actions/workflows/api-and-ui-tests.yml).

Every push to `main` runs the API suite first on two TestNG threads. Once the API job
finishes, Chrome and Firefox run in parallel with four TestNG threads each.
UI tests still run if API tests fail. Cancelling the workflow stops the remaining jobs.

The [workflow](.github/workflows/api-and-ui-tests.yml) combines the API, Chrome and Firefox
results into one public Allure report on GitHub Pages, including failed tests.
If a job produces no results, the report title and workflow summary identify the
missing suite. If all results are missing, publication stops and the previous
report stays online.
Trend charts use cached Allure history. Keep sensitive data out of test reports and screenshots.

Download `api-results`, `ui-results-chrome` or `ui-results-firefox` from the workflow
run for individual Allure reports, Surefire results and logs.

## Architecture

The Java packages live under [src/test/java/com/capcade/qa](src/test/java/com/capcade/qa).

| Package | Responsibility |
| --- | --- |
| `fe` | Each UI test has its own browser, Page Objects and download directory. Page Objects handle browser interactions. File helpers read and decode downloads. |
| `be` | API tests, models and reusable Account and Book Store clients. `ApiSpecs` builds a fresh REST Assured specification for each request and response. |
| `common` | Shared TestNG lifecycle, per-test context and cleanup. Allure listeners live in `common.reporting`. |
| `config` | `FrameworkConfig` reads and validates UI and API settings. `ParallelSuite` sets the TestNG thread count. |
| `data` | Test data factories and TestNG data providers. |
| `utils` | Helpers for generating unique test email addresses. |

Maven Surefire discovers classes ending in `Test` under `fe.tests` and `be.tests`.
Spotless and Checkstyle run before the tests.

## Reports and logs

Allure generates an HTML report after the suite finishes, including when tests fail.
With the defaults (`headless=false` and `allure.autoOpen=true`), `mvn clean test -Pbe`
opens the report in your default browser after the API tests finish. API tests do
not start Selenium. Auto-open requires a desktop browser and the `CI` environment
variable to be unset. The `clean` goal removes previous results from `target/`.

| Output | Location |
| --- | --- |
| Allure HTML report | `target/site/allure-maven-plugin/index.html` |
| Maven Surefire results | `target/surefire-reports/` |
| UI failure screenshots | `target/screenshots/` |
| Log4j 2 log | `target/logs/tests.log` |

## TODO

- [ ] **Pre-commit hook** — Run `mvn validate` on staged changes and block the commit if Spotless or Checkstyle fails.
- [ ] **Allure video attachments** — Record UI test runs and attach the relevant video to each failed test alongside its screenshot.
- [ ] **WebDriver BiDi** — Add reusable network event helpers and use them in a UI test to wait for a specific response after a click.
- [ ] **Visual regression testing** — Compare screenshots against approved browser-specific baselines and attach visual differences to the Allure report.
