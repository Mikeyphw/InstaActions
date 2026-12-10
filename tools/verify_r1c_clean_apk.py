"""Hosted check of packaged clean viewer observers and retired-code exclusion."""
import argparse
import zipfile
from pathlib import Path

REQUIRED = (
    b"Lcom/mikeyphw/instaactions/R1CCleanBuild;",
    b"Lcom/mikeyphw/instaactions/R1CCleanViewerObserver;",
    b"Lcom/mikeyphw/instaactions/R1CCleanViewerPolicy;",
    b"INA_R1C_CLEAN_GATE", b"INA_R1C_CLEAN_VIEWER",
    b"reels_visible_page_candidate", b"story_active_binding_candidate",
    b"media_id=unavailable actions=off",
    b"Lcom/mikeyphw/instaactions/R1CMediaBindings;",
    b"Lcom/mikeyphw/instaactions/R1CMediaContext;",
    b"INA_R1C_MEDIA", b"reels_media_binding", b"stories_media_binding",
    b"root_model=bound actions=off",
)
FORBIDDEN = (
    b"Lcom/mikeyphw/instaactions/R1CD07", b"Lcom/mikeyphw/instaactions/R1CD08",
    b"Lcom/mikeyphw/instaactions/R1CD09", b"Lcom/mikeyphw/instaactions/R1CD10",
    b"Lcom/mikeyphw/instaactions/R1CRCA", b"R1CD05FabPanel", b"R1CD20FabVersionSwitch",
    b"INA_RCA01", b"INA_RCA02", b"INA_RCA03", b"INA_D07_REPOST",
    b"repost_recovery", b"friends_tab", b"facepile", b"A1/B/A2",
)


def verify(apk: Path) -> None:
    with zipfile.ZipFile(apk) as archive:
        names = [name for name in archive.namelist() if name.endswith('.dex')]
        if not names or len(set(names)) != len(names) or archive.testzip() is not None:
            raise ValueError("invalid APK DEX inventory")
        payload = b''.join(archive.read(name) for name in names)
        for token in REQUIRED:
            if token not in payload:
                raise ValueError("missing clean marker: " + token.decode())
        for token in FORBIDDEN:
            if token in payload:
                raise ValueError("retired marker present: " + token.decode())
        if archive.read('META-INF/xposed/scope.list').strip() != b'com.instagram.android':
            raise ValueError("scope mismatch")
    print("INA_R1C_CLEAN_PACKAGING_PASS (device acceptance NOT_RUN)")


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--apk', required=True, type=Path)
    verify(parser.parse_args().apk)
