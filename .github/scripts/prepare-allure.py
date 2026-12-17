"""Prepare Allure 2 input for the combined GitHub Pages report."""

import json
import os
import shutil
from pathlib import Path


def merge_results(artifact, output, browser=None):
    source = Path("target") / artifact / "allure-results"
    count = sum(path.is_file() for path in source.glob("*-result.json"))
    if not count:
        print(f"::warning::No Allure test results in {artifact}. Skipping this job.")
        return 0

    # Keep the original UUIDs so fixture and screenshot references remain valid.
    for path in source.iterdir():
        if not path.is_file():
            continue
        destination = output / path.name
        if destination.exists():
            raise SystemExit(f"Duplicate Allure file: {path.name}")
        if browser is None or not path.name.endswith("-result.json"):
            shutil.copyfile(path, destination)
            continue

        result = json.loads(path.read_text(encoding="utf-8"))
        # Allure otherwise treats two browsers running the same test as retries.
        if result.get("historyId"):
            result["historyId"] = f"{browser}-{result['historyId']}"
        result.setdefault("parameters", []).append(
            {"name": "Browser", "value": browser.title()}
        )
        for label in result["labels"]:
            if label["name"] == "suite":
                label["value"] = browser.title()
        destination.write_text(json.dumps(result), encoding="utf-8")
    print(f"{artifact}: {count} test results")
    return count


def write_summary(title, counts):
    path = os.environ.get("GITHUB_STEP_SUMMARY")
    if not path:
        return
    with open(path, "a", encoding="utf-8") as summary:
        print(f"### {title}\n", file=summary)
        print("| Suite | Test results |\n| --- | --- |", file=summary)
        for name, count in counts.items():
            print(f"| {name} | {count or '**No results**'} |", file=summary)


def main():
    output = Path("target/allure-results")
    output.mkdir(parents=True)
    counts = {"API": merge_results("api-results", output)}
    for browser in ("chrome", "firefox"):
        counts[browser.title()] = merge_results(f"ui-results-{browser}", output, browser)

    if not any(counts.values()):
        message = "No Allure test results from any job. Skipping publication."
        write_summary(message, counts)
        raise SystemExit(message)

    number = int(os.environ["GITHUB_RUN_NUMBER"])
    title = f"DemoQA API and UI tests #{number}"
    missing = [name for name, count in counts.items() if not count]
    if missing:
        title = f"Partial report - missing {', '.join(missing)} - {title}"
    write_summary(title, counts)

    previous = Path("target/allure-site/history")
    if previous.is_dir():
        shutil.copytree(previous, output / "history")

    repo = f"{os.environ['GITHUB_SERVER_URL']}/{os.environ['GITHUB_REPOSITORY']}"
    executor = {
        "name": "GitHub Actions",
        "type": "github",
        "buildOrder": number,
        "buildName": f"API and UI tests #{number}",
        "buildUrl": f"{repo}/actions/runs/{os.environ['GITHUB_RUN_ID']}",
        "reportName": title,
    }
    (output / "executor.json").write_text(json.dumps(executor), encoding="utf-8")


if __name__ == "__main__":
    main()
