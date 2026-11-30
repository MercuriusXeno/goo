"""Proofs that tools/gate.ps1 answers the switches FleetView reads off it: run with
`python -m unittest tools.test_gate_switches` from the repo root.

Each test starts the real gate under pwsh with FLEET pointed at an empty temp folder, so the gate finds no reporter
and no run reaches the FleetView daemon. A gate without [CmdletBinding()] hands an unknown switch to $args and runs
every leg, this suite's own leg included, so each test reads the guard FleetView reads before it starts the gate."""

import os
import subprocess
import tempfile
import unittest
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
GATE = REPO / "tools" / "gate.ps1"
GATE_SECONDS = 120


def gate_declares(switch):
    """FleetView runs the gate for a switch only where its text holds [CmdletBinding( and names that switch."""
    text = GATE.read_text(encoding="utf-8")
    return "[cmdletbinding(" in text.lower() and ("$" + switch).lower() in text.lower()


def run_gate(*arguments):
    with tempfile.TemporaryDirectory() as fleet:
        environment = dict(os.environ, FLEET=fleet)
        return subprocess.run(
            ["pwsh", "-NoProfile", "-File", str(GATE), *arguments],
            cwd=REPO, env=environment, capture_output=True, text=True, timeout=GATE_SECONDS)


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


if __name__ == "__main__":
    unittest.main()
