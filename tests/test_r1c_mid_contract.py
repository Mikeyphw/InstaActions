import json
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'app/src/main/java/com/mikeyphw/instaactions'
sys.path.insert(0, str(ROOT / 'tools'))
import verify_r1c_mid_dex as dex


class MidContract(unittest.TestCase):
    def test_exact_inventory(self):
        inventory = json.loads((ROOT / 'config/r1c-mid-ig459.json').read_text())
        self.assertEqual(inventory['apk_sha256'], dex.PIN)
        self.assertEqual({tuple(f) for f in inventory['fields']}, dex.FIELDS)
        self.assertEqual({tuple(m['signature']) for m in inventory['methods']}, set(dex.SHAPES))
        for m in inventory['methods']:
            self.assertRegex(m['code_sha256'], r'^[a-f0-9]{64}$')

    def test_actual_reels_binding_checks(self):
        source = (JAVA / 'R1CMediaBindings.java').read_text()
        for marker in ('holderView.get(holder) != page', 'holderRecycler.get(holder) != recycler',
                       'page.getTag() != holder', 'componentModel.get(component) != model',
                       'R1CMediaContext.validHolder', 'visibleDescendant', 'rootMedia.get(model)',
                       '"ORGANIC"', '"VIDEO"', 'directModelType.isInstance'):
            self.assertIn(marker, source)

    def test_natural_story_getter_and_invalidation(self):
        observer = (JAVA / 'R1CCleanViewerObserver.java').read_text()
        entry = (JAVA / 'InstaActionsEntry.java').read_text()
        for marker in ('"BbJ"', 'sample.activeItem.matches()', 'STORY_BIND.remove()',
                       'MEDIA.paused()', 'MEDIA.navigation(surface)', 'MEDIA.invalidate()'):
            self.assertIn(marker, observer)
        self.assertIn('R1CCleanViewerObserver.storyActive', entry)
        self.assertNotIn('.invoke(', observer)
        self.assertNotIn('.invoke(', (JAVA / 'R1CMediaBindings.java').read_text())

    def test_privacy_and_action_boundary(self):
        source = '\n'.join((JAVA / n).read_text() for n in ('R1CMediaContext.java',
                            'R1CMediaBindings.java', 'R1CCleanViewerObserver.java'))
        for marker in ('performClick(', 'setCurrentItem(', 'getText(', 'getContentDescription(',
                       '.setInt(', '.invoke(', 'identityHashCode(', 'SuppressLint', 'HttpURLConnection'):
            self.assertNotIn(marker, source)
        self.assertIn('association_seq=', source)
        self.assertIn('ACTION_HOOKS_ENABLED = false', (JAVA / 'ModuleConstants.java').read_text())

    def test_scope_explicitly_excludes_unverified_surfaces(self):
        source = (JAVA / 'R1CMediaContext.java').read_text()
        self.assertIn('enum Surface { UNKNOWN, REELS, STORY }', source)
        self.assertIn('surface != navigation', source)
        self.assertIn('MAX_PER_SURFACE', source)
