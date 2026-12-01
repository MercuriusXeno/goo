"""Proofs that tools/gate.ps1 answers the switches FleetView reads off it: run with
`python -m unittest tools.test_gate_switches` from the repo root.

Each test starts the real gate under pwsh with FLEET pointed at an empty temp folder, so the gate finds no reporter
and no run reaches the FleetView daemon. A gate without [CmdletBinding()] hands an unknown switch to $args and runs
every leg, this suite's own leg included, so each test reads the guard FleetView reads before it starts the gate."""

import os
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
GATE = REPO / "tools" / "gate.ps1"
GATE_SECONDS = 120

ONE_DIGEST_TEST = "test_parse_tests_reports_a_failure_under_a_nested_suite"
NO_TEST_PATTERN = "no_test_in_goo_carries_this_name"
GRADLE_FILTER = "*SculkerEchoTimingTest"

# Writes the arguments Gradle would have received beside itself, so a test reads the command the gate composed.
RECORDING_GRADLEW = '@>"%~dp0gradle-args.txt" echo %*\r\n'

# Gives the probe build's python leg one test to run, since a leg that ran nothing reads red.
PASSING_PROBE_TEST = """import unittest


class ProbeShould(unittest.TestCase):

    def test_probe_passes(self):
        pass
"""


def gate_declares(switch):
    """FleetView runs the gate for a switch only where its text holds [CmdletBinding( and names that switch."""
    text = GATE.read_text(encoding="utf-8")
    return "[cmdletbinding(" in text.lower() and ("$" + switch).lower() in text.lower()


def run_gate(*arguments, gate=GATE):
    with tempfile.TemporaryDirectory() as fleet:
        environment = dict(os.environ, FLEET=fleet)
        return subprocess.run(
            ["pwsh", "-NoProfile", "-File", str(gate), *arguments],
            cwd=gate.parent.parent, env=environment, capture_output=True, text=True, timeout=GATE_SECONDS)


def stdout_lines(ran):
    return [line.strip() for line in ran.stdout.splitlines() if line.strip()]


class GateListSwitchesShould(unittest.TestCase):

    def assert_switch_prints(self, switch, expected):
        self.assertTrue(gate_declares(switch), f"FleetView would not run tools/gate.ps1 for -{switch}")
        ran = run_gate("-" + switch)
        self.assertEqual(0, ran.returncode, ran.stdout + ran.stderr)
        self.assertEqual(expected, stdout_lines(ran))

    # Decision gate-binds-its-params-and-lists-its-legs
    def test_list_legs_prints_each_leg_name_and_runs_no_leg(self):
        self.assert_switch_prints("ListLegs", ["python tests", "gradle check"])

    # Decision gate-lists-gradlew-slotted-in-four-slots
    def test_slot_count_prints_four_and_runs_no_leg(self):
        self.assert_switch_prints("SlotCount", ["4"])

    # Decision gate-lists-gradlew-slotted-in-four-slots
    def test_list_slotted_prints_gradlew_and_runs_no_leg(self):
        self.assert_switch_prints("ListSlotted", ["gradlew"])

    # Decision gate-binds-its-params-and-lists-its-legs
    def test_unknown_switch_fails_on_the_parameter_and_runs_no_leg(self):
        self.assertTrue(gate_declares("ListLegs"), "tools/gate.ps1 holds no [CmdletBinding()] to refuse the switch")
        ran = run_gate("-NoSuchSwitch")
        self.assertNotEqual(0, ran.returncode)
        self.assertIn("NoSuchSwitch", ran.stdout + ran.stderr)
        self.assertNotIn("gate:", ran.stdout + ran.stderr)


class GateFilterShould(unittest.TestCase):

    # Decision gate-hands-its-filter-to-gradle-tests
    def test_python_filter_naming_one_test_runs_it_green(self):
        ran = run_gate("-Legs", "python tests", "-Filter", ONE_DIGEST_TEST)
        self.assertEqual(0, ran.returncode, ran.stdout + ran.stderr)
        self.assertRegex(ran.stdout, r"(?m)^gate: python tests PASS ")

    # Decision gate-hands-its-filter-to-gradle-tests
    def test_python_filter_matching_no_test_reads_red(self):
        ran = run_gate("-Legs", "python tests", "-Filter", NO_TEST_PATTERN)
        self.assertEqual(1, ran.returncode, ran.stdout + ran.stderr)
        self.assertRegex(ran.stdout, r"(?m)^gate: python tests FAIL ")
        self.assertIn("Ran 0 tests", ran.stdout)

    # Decision gate-hands-its-filter-to-gradle-tests
    def test_filter_without_legs_reads_red_naming_the_cause_and_runs_no_leg(self):
        ran = run_gate("-Filter", NO_TEST_PATTERN)
        self.assertEqual(1, ran.returncode, ran.stdout + ran.stderr)
        self.assertIn("gate: FAILED, -Filter needs -Legs naming the leg it narrows", ran.stdout)
        self.assertNotRegex(ran.stdout, r"(?m)^gate: .* (PASS|FAIL) ")


@unittest.skipUnless(sys.platform == "win32", "the gate starts gradlew.bat through cmd.exe")
class ProbeBuildTestCase(unittest.TestCase):
    """Copies the gate into a temp build whose gradlew.bat records its arguments, so no real Gradle starts."""

    def setUp(self):
        self.build = Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, self.build, True)
        (self.build / "tools").mkdir()
        self.gate = self.build / "tools" / "gate.ps1"
        shutil.copy(GATE, self.gate)
        (self.build / "gradlew.bat").write_text(RECORDING_GRADLEW, encoding="ascii", newline="")


class GateGradleFilterShould(ProbeBuildTestCase):

    def gradle_arguments(self, *arguments):
        ran = run_gate("-Legs", "gradle check", *arguments, gate=self.gate)
        self.assertEqual(0, ran.returncode, ran.stdout + ran.stderr)
        return (self.build / "gradle-args.txt").read_text(encoding="ascii").strip()

    # Decision gate-hands-its-filter-to-gradle-tests
    def test_gradle_filter_runs_the_matching_tests_alone(self):
        self.assertEqual(f'test --tests "{GRADLE_FILTER}" --console=plain',
                         self.gradle_arguments("-Filter", GRADLE_FILTER))

    def test_unfiltered_gradle_leg_runs_check_and_sca(self):
        self.assertEqual("check sca --console=plain", self.gradle_arguments())


class GateChangedScopeShould(ProbeBuildTestCase):
    """Commits the probe build, so the one file each test edits is the change the gate's changed scope reads."""

    def setUp(self):
        super().setUp()
        (self.build / "tools" / "test_probe.py").write_text(PASSING_PROBE_TEST, encoding="utf-8")
        self.git("init", "-q")
        self.git("add", "-A")
        self.git("commit", "-q", "-m", "probe build")

    def git(self, *arguments):
        subprocess.run(["git", "-c", "user.name=probe", "-c", "user.email=probe@localhost", "-c", "core.autocrlf=false",
                        *arguments], cwd=self.build, check=True, capture_output=True)

    def leg_lines_after_editing(self, path):
        with (self.build / path).open("a", encoding="ascii", newline="") as edited:
            edited.write("\r\n@rem probe edit\r\n" if path.endswith(".bat") else "\n# probe edit\n")
        ran = run_gate("-Scope", "ChangedFixtures", gate=self.gate)
        self.assertEqual(0, ran.returncode, ran.stdout + ran.stderr)
        return [line for line in ran.stdout.splitlines() if " PASS " in line or " FAIL " in line]

    # Decision gradle-wrappers-reserve-no-build-slot
    def test_wrapper_edit_feeds_the_gradle_leg_alone(self):
        legs = self.leg_lines_after_editing("gradlew.bat")
        self.assertEqual(["gradle check"], [line.split(" PASS ")[0].removeprefix("gate: ") for line in legs])

    def test_gate_edit_feeds_the_python_leg(self):
        legs = self.leg_lines_after_editing("tools/gate.ps1")
        self.assertEqual(["python tests"], [line.split(" PASS ")[0].removeprefix("gate: ") for line in legs])


if __name__ == "__main__":
    unittest.main()
