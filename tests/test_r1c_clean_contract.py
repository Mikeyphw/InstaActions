import importlib.util
import tempfile
import unittest
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'app/src/main/java/com/mikeyphw/instaactions'
SPEC = importlib.util.spec_from_file_location('clean_apk', ROOT / 'tools/verify_r1c_clean_apk.py')
assert SPEC and SPEC.loader
VERIFIER = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(VERIFIER)


class CleanContract(unittest.TestCase):
    def test_exact_build(self):
        source = (JAVA / 'R1CCleanBuild.java').read_text()
        for marker in ('459.0.0.0.54', '386505943L', '258786583L',
                       '373badf9a5c4c21968778a233ba590c5e2d240389c97c56de0ae563bc9c44846',
                       'SHA256.contentEquals(hex)'):
            self.assertIn(marker, source)

    def test_entry_and_lifecycle(self):
        source = (JAVA / 'InstaActionsEntry.java').read_text()
        for marker in ('R1CCleanViewerObserver.resumed', 'R1CCleanViewerObserver.paused',
                       'R1CCleanViewerObserver.beforePage', 'R1CCleanViewerObserver.afterPage',
                       'R1CCleanViewerObserver.beforeStory', 'R1CCleanViewerObserver.afterStory'):
            self.assertIn(marker, source)
        self.assertIn('if (!instagram || !mainProcess)', source)

    def test_exact_signatures_and_independent_registration(self):
        source = (JAVA / 'R1CCleanViewerObserver.java').read_text()
        for marker in ('"X.09Tw"', '"Dz0", int.class', '"A0H"', '"A00"',
                       '"FOC", item, context', '"X.0aA7"', 'R1CCleanBuild.attest(apk)',
                       'installer.reels', 'installer.stories', 'getGlobalVisibleRect',
                       'getRootView()', 'descendant(view, sample.pager)', 'WeakReference<Activity>'):
            self.assertIn(marker, source)
        self.assertLess(source.index('R1CCleanBuild.attest(apk)'), source.index('installer.reels'))

    def test_reflection_receiver_is_not_a_constant_dex_type(self):
        source = (JAVA / 'R1CCleanViewerObserver.java').read_text()
        resolver = (JAVA / 'R1CCleanReflection.java').read_text()
        self.assertNotIn('.getDeclaredMethod(', source)
        self.assertNotIn('.getDeclaredField(', source)
        for call in ('method(owner, "Dz0", int.class)',
                     'method(owner, "FOC", item, context)',
                     'field(owner, "A0H")', 'field(pagerClass, "A00")'):
            self.assertIn('R1CCleanReflection.' + call, source)
        self.assertIn('return owner.getDeclaredMethod(name, parameters);', resolver)
        self.assertIn('return owner.getDeclaredField(name);', resolver)
        self.assertNotIn('Class.forName', resolver)
        self.assertNotIn('SuppressLint', source + resolver)

    def test_source_contains_no_retired_implementation(self):
        source = '\n'.join(p.read_text() for p in JAVA.glob('*.java'))
        for marker in ('R1CRCA', 'R1CD07', 'R1CD09', 'R1CD10', 'repost_recovery',
                       'friends_tab', 'facepile', 'A1/B/A2', 'INA_RCA01'):
            self.assertNotIn(marker, source)

    def test_observer_does_not_dispatch_actions(self):
        source = (JAVA / 'R1CCleanViewerObserver.java').read_text()
        for marker in ('performClick(', 'setOnClickListener(', 'getText(', 'getContentDescription(',
                       'HttpURLConnection', 'getAccounts(', 'getCookie(', '.setInt(', 'setCurrentItem('):
            self.assertNotIn(marker, source)
        self.assertIn('ACTION_HOOKS_ENABLED = false', (JAVA / 'ModuleConstants.java').read_text())

    def test_apk_verifier_negative_controls(self):
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / 'fixture.apk'
            payload = b'\0'.join(VERIFIER.REQUIRED)

            def make(data, scope=b'com.instagram.android'):
                with zipfile.ZipFile(path, 'w') as archive:
                    archive.writestr('classes.dex', data)
                    archive.writestr('META-INF/xposed/scope.list', scope)

            make(payload)
            VERIFIER.verify(path)
            for token in VERIFIER.FORBIDDEN:
                with self.subTest(token=token):
                    make(payload + b'\0' + token)
                    with self.assertRaises(ValueError):
                        VERIFIER.verify(path)
            for token in VERIFIER.REQUIRED:
                with self.subTest(missing=token):
                    make(payload.replace(token, b''))
                    with self.assertRaises(ValueError):
                        VERIFIER.verify(path)
            make(payload, b'com.other.app')
            with self.assertRaises(ValueError):
                VERIFIER.verify(path)

    def test_hosted_workflow_checks_clean_apk(self):
        source = (ROOT / '.github/workflows/android-r0.yml').read_text()
        self.assertIn('python3 tools/verify_r1c_clean_apk.py', source)
        self.assertIn('InstaActions-r1c-clean-debug.apk', source)


if __name__ == '__main__':
    unittest.main()
