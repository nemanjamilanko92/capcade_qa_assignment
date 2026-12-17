"""Prepare Allure 2 input for the combined GitHub Pages report."""

import json
import os
import shutil
from pathlib import Path


def merge_results(artifact, output, browser=None):
    source = Path("target") / artifact / "allure-results"
    results = list(source.glob("*-result.json"))
    if not results:
        raise SystemExit(f"No test results found in {source}")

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
    print(f"{artifact}: {len(results)} test results")


def main():
    output = Path("target/allure-results")
    output.mkdir(parents=True)
    merge_results("api-results", output)
    for browser in ("chrome", "firefox"):
        merge_results(f"ui-results-{browser}", output, browser)

    previous = Path("target/allure-site/history")
    if previous.is_dir():
        shutil.copytree(previous, output / "history")

    repo = f"{os.environ['GITHUB_SERVER_URL']}/{os.environ['GITHUB_REPOSITORY']}"
    number = int(os.environ["GITHUB_RUN_NUMBER"])
    executor = {
        "name": "GitHub Actions",
        "type": "github",
        "buildOrder": number,
        "buildName": f"API and UI tests #{number}",
        "buildUrl": f"{repo}/actions/runs/{os.environ['GITHUB_RUN_ID']}",
        "reportName": f"DemoQA API and UI tests #{number}",
    }
    (output / "executor.json").write_text(json.dumps(executor), encoding="utf-8")


if __name__ == "__main__":
    main()
