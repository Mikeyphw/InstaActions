"""IG459 exact-version, independent readiness and generation-bound ABA regression."""
import json
import subprocess
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
J = ROOT / 'app/src/main/java/com/mikeyphw/instaactions'

class RCA03Contract(unittest.TestCase):
    def test_jvm_flow(self):
        with tempfile.TemporaryDirectory() as td:
            files = [str(J / f'R1CRCA03{x}.java') for x in ('Capture', 'Bindings', 'Runtime')]
            files.append(str(ROOT / 'tests/java/com/mikeyphw/instaactions/R1CRCA03FlowSmoke.java'))
            p = subprocess.run(['javac', '--release', '17', '-encoding', 'UTF-8', '-d', td, *files], capture_output=True, text=True, timeout=40, check=False)
            self.assertEqual(p.returncode, 0, p.stdout + p.stderr)
            p = subprocess.run(['java', '-cp', td, 'com.mikeyphw.instaactions.R1CRCA03FlowSmoke'], capture_output=True, text=True, timeout=40, check=False)
            self.assertEqual(p.returncode, 0, p.stdout + p.stderr)
            self.assertIn('INA_RCA03_FLOW_PASS=', p.stdout)

    def test_exact_runtime_route(self):
        entry = (J / 'InstaActionsEntry.java').read_text()
        section = entry.split('static void requestRca03(', 1)[1].split('static void requestD07(', 1)[0]
        self.assertNotIn('R1CD04PassiveProbe', section)
        self.assertEqual(section.count('chain.proceed()'), 1)
        self.assertIn('finally', section)
        self.assertNotIn('setResult(', section)
        fab = (J / 'R1CRCA01Fab.java').read_text()
        self.assertIn('if(ig459){create459Panel(a,body);', fab)
        self.assertIn('if(ig459)InstaActionsEntry.requestRca03(currentActivity,false);', fab)
        self.assertIn('first||panel.getVisibility()!=View.VISIBLE', fab)

    def test_static_inventory_and_fail_closed_policy(self):
        src = (J / 'R1CRCA03Bindings.java').read_text()
        self.assertIn('373badf9a5c4c21968778a233ba590c5e2d240389c97c56de0ae563bc9c44846', src)
        inv = json.loads((ROOT / 'config/rca03-ig459-inventory.json').read_text())
        self.assertIn('373badf9a5c4c21968778a233ba590c5e2d240389c97c56de0ae563bc9c44846', json.dumps(inv))
        flags = json.loads((ROOT / 'project.json').read_text())
        self.assertFalse(flags['rca03_actions_enabled'])
        self.assertFalse(flags['rca03_server_origin_verified'])
        self.assertEqual(flags['rca03_device_acceptance'], 'NOT_RUN')

if __name__ == '__main__':
    unittest.main()
