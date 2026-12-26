"""Self-contained regression tests for the Sonoro CI quality-report verifier."""
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

SCRIPT = Path(__file__).with_name("verify-quality-reports.py")
SUITES = ("SnrEngineTest", "PreferUtilsTest", "I18NUtilsTest", "UiResourcesTest")
JUNIT = '<testsuite tests="1" skipped="0" failures="0" errors="0"><testcase name="example"/></testsuite>'
COVERAGE = '<report>' + ''.join(f'<counter type="{kind}" missed="1" covered="1"/>'
                              for kind in ("INSTRUCTION", "BRANCH", "LINE")) + '</report>'
SPOTBUGS = '<BugCollection><BugInstance priority="1"/><Errors errors="0" missingClasses="0"/></BugCollection>'
PMD = '<pmd xmlns="http://pmd.sourceforge.net/report/2.0.0"><file><violation priority="2"/></file></pmd>'


class QualityReportsTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.build = Path(self.temp.name)
        for suite in SUITES:
            self.write(f"test-results/test/TEST-uk.co.connectina.sonoro.{suite}.xml", JUNIT)
        self.write("reports/jacoco/test/jacocoTestReport.xml", COVERAGE)
        self.write("reports/spotbugs/main.xml", SPOTBUGS)
        self.write("reports/pmd/main.xml", PMD)
        for path in ("reports/spotbugs/main.html", "reports/pmd/main.html"):
            self.write(path, "<html><body>Report</body></html>")

    def write(self, name, text):
        path = self.build / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text, encoding="utf-8")

    def check_result(self, expected, needle):
        result = subprocess.run([sys.executable, str(SCRIPT), str(self.build)],
                                capture_output=True, text=True)
        self.assertEqual(expected, result.returncode, result.stdout + result.stderr)
        self.assertIn(needle, result.stdout + result.stderr)

    def test_advisory_findings_and_low_coverage_pass(self):
        self.check_result(0, "Quality report verification: PASS")

    def test_no_findings_pass(self):
        self.write("reports/spotbugs/main.xml", SPOTBUGS.replace('<BugInstance priority="1"/>', ''))
        self.write("reports/pmd/main.xml", '<pmd xmlns="http://pmd.sourceforge.net/report/2.0.0"/>')
        self.check_result(0, "PMD: 0 advisory findings")

    def test_missing_suite_fails(self):
        (self.build / "test-results/test/TEST-uk.co.connectina.sonoro.SnrEngineTest.xml").unlink()
        self.check_result(1, "required JUnit suites")

    def test_skipped_required_suite_fails(self):
        self.write("test-results/test/TEST-uk.co.connectina.sonoro.UiResourcesTest.xml",
                   JUNIT.replace('skipped="0"', 'skipped="1"').replace('<testcase name="example"/>',
                                                                       '<testcase name="example"><skipped/></testcase>'))
        self.check_result(1, "empty or skipped")

    def test_failed_suite_fails(self):
        self.write("test-results/test/TEST-uk.co.connectina.sonoro.SnrEngineTest.xml",
                   JUNIT.replace('failures="0"', 'failures="1"'))
        self.check_result(1, "JUnit failures")

    def test_missing_coverage_fails(self):
        (self.build / "reports/jacoco/test/jacocoTestReport.xml").unlink()
        self.check_result(1, "missing or empty report")

    def test_empty_coverage_fails(self):
        self.write("reports/jacoco/test/jacocoTestReport.xml",
                   COVERAGE.replace('missed="1" covered="1"', 'missed="0" covered="0"'))
        self.check_result(1, "empty JaCoCo")

    def test_missing_spotbugs_classes_fail(self):
        self.write("reports/spotbugs/main.xml", SPOTBUGS.replace('missingClasses="0"', 'missingClasses="1"'))
        self.check_result(1, "SpotBugs analyzer errors")

    def test_spotbugs_analysis_error_fails(self):
        self.write("reports/spotbugs/main.xml", SPOTBUGS.replace('errors="0"', 'errors="1"'))
        self.check_result(1, "SpotBugs analyzer errors")

    def test_pmd_configuration_error_fails(self):
        self.write("reports/pmd/main.xml", '<pmd><configerror rule="invalid"/></pmd>')
        self.check_result(1, "PMD analysis or configuration errors")

    def test_malformed_xml_fails(self):
        self.write("reports/pmd/main.xml", "<pmd>")
        self.check_result(1, "invalid XML")

    def test_missing_html_fails(self):
        (self.build / "reports/spotbugs/main.html").unlink()
        self.check_result(1, "missing or empty HTML report")


if __name__ == "__main__":
    unittest.main(verbosity=2)
