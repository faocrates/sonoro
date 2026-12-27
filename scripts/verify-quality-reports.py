#!/usr/bin/env python3
"""Verify fresh Sonoro CI report completeness; findings remain advisory."""
from collections import Counter
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

REQUIRED_SUITES = (
    "uk.co.connectina.sonoro.SnrEngineTest",
    "uk.co.connectina.sonoro.PreferUtilsTest",
    "uk.co.connectina.sonoro.I18NUtilsTest",
    "uk.co.connectina.sonoro.UiResourcesTest",
)


def require(condition, message):
    if not condition:
        raise ValueError(message)


def read_xml(path):
    require(path.is_file() and path.stat().st_size > 0, f"missing or empty report: {path}")
    try:
        return ET.parse(path).getroot()
    except ET.ParseError as error:
        raise ValueError(f"invalid XML: {path}: {error}") from error


def count_attribute(node, name):
    value = node.get(name, "")
    require(value.isdecimal(), f"invalid or missing {name} count in {node.tag}")
    return int(value)


def local_name(node):
    return node.tag.rsplit("}", 1)[-1]


def verify(build_dir):
    test_dir = build_dir / "test-results/test"
    reports = build_dir / "reports"
    suites = sorted(test_dir.glob("TEST-*.xml"))
    required_files = {f"TEST-{name}.xml" for name in REQUIRED_SUITES}
    require(required_files <= {path.name for path in suites},
            "one or more required JUnit suites did not produce reports")

    totals = Counter()
    for path in suites:
        root = read_xml(path)
        require(root.tag == "testsuite", f"unexpected JUnit report root: {path}")
        counts = {key: count_attribute(root, key)
                  for key in ("tests", "skipped", "failures", "errors")}
        require(len(root.findall("testcase")) == counts["tests"],
                f"incomplete JUnit results: {path}")
        require(counts["failures"] == counts["errors"] == 0 and
                not root.findall("testcase/failure") and not root.findall("testcase/error"),
                f"JUnit failures or errors: {path}")
        if path.name in required_files:
            require(counts["tests"] > 0 and counts["skipped"] == 0 and
                    not root.findall("testcase/skipped"),
                    f"required JUnit suite was empty or skipped: {path}")
        totals.update(counts)
    require(totals["tests"] > totals["skipped"], "no JUnit tests executed")
    print(f"JUnit: {totals['tests']} tests, {totals['tests'] - totals['skipped']} passed, "
          f"{totals['skipped']} skipped, no failures/errors")

    coverage = read_xml(reports / "jacoco/test/jacocoTestReport.xml")
    require(coverage.tag == "report", "invalid JaCoCo report root")
    counters = {child.get("type"): child for child in coverage.findall("counter")}
    for kind in ("INSTRUCTION", "BRANCH", "LINE"):
        require(kind in counters, f"missing JaCoCo {kind} counter")
        covered = count_attribute(counters[kind], "covered")
        missed = count_attribute(counters[kind], "missed")
        total = covered + missed
        require(total > 0, f"empty JaCoCo {kind} report")
        print(f"JaCoCo {kind}: {100 * covered / total:.2f}%")

    spotbugs = read_xml(reports / "spotbugs/main.xml")
    require(spotbugs.tag == "BugCollection", "invalid SpotBugs report root")
    errors = spotbugs.find("Errors")
    require(errors is not None, "missing SpotBugs analyzer status")
    require(count_attribute(errors, "errors") == 0 and
            count_attribute(errors, "missingClasses") == 0 and
            not errors.findall("AnalysisError") and not errors.findall("MissingClass") and
            not errors.findall("Error"),
            "SpotBugs analyzer errors or missing classes")
    priorities = Counter(bug.get("priority", "?") for bug in spotbugs.findall("BugInstance"))
    print(f"SpotBugs: {sum(priorities.values())} advisory findings; priorities {dict(sorted(priorities.items()))}")

    pmd = read_xml(reports / "pmd/main.xml")
    require(local_name(pmd) == "pmd", "invalid PMD report root")
    require(not any(local_name(node) in {"error", "configerror"} for node in pmd.iter()),
            "PMD analysis or configuration errors")
    priorities = Counter(node.get("priority", "?") for node in pmd.iter()
                         if local_name(node) == "violation")
    print(f"PMD: {sum(priorities.values())} advisory findings; priorities {dict(sorted(priorities.items()))}")

    for path in (reports / "spotbugs/main.html", reports / "pmd/main.html"):
        require(path.is_file() and path.stat().st_size > 0, f"missing or empty HTML report: {path}")
    print("Quality report verification: PASS")


if __name__ == "__main__":
    build_dir = Path(sys.argv[1]) if len(sys.argv) == 2 else Path(__file__).resolve().parents[1] / "build"
    if len(sys.argv) > 2:
        raise SystemExit("Usage: verify-quality-reports.py [build-directory]")
    try:
        verify(build_dir)
    except (ValueError, OSError) as error:
        raise SystemExit(f"Quality report verification: FAIL: {error}") from error
