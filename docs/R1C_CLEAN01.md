# R1C-CLEAN01 — independent viewer observation

The clean successor starts at merged R1B (`083e63051041bf96fed115a277f004dd8b468ec8`). Historical draft PR #4 is not a dependency. Its superseded account-feature experiments, controls and recording flows are not compiled into this successor. The new module keeps the package ID, targets API 36 and uses version code 22 (`0.6.0-r1c-clean01`). An upgrade requires matching signing identity; do not silently uninstall a differently signed module.

## Exact-build gate

Instagram 459.0.0.0.54, version code 386505943, base APK 258786583 bytes, SHA-256 `373badf9a5c4c21968778a233ba590c5e2d240389c97c56de0ae563bc9c44846`. Hashing runs off the UI thread. No internal hook is resolved before exact verification. Unknown or different APKs retain R1B only. The historical R1A DexKit allowlist is unchanged. Scope is the Instagram main process, not other apps or secondary processes.

- Reels: `X.09Tw.Dz0(int): View`, field `X.09Tw.A0H` of type `ViewPager2`, whose `A00:int` is the current position. The requested index must equal the current position both before and after the original call. The returned view must be visible, attached and a descendant of the same pager in the focused resumed activity. This is a page candidate, not a media identity.
- Stories: `instagram.features.stories.fragment.ReelViewerFragment.FOC(ReelItem, X.0aA7): void`; the original callback must return successfully, with both arguments present while the same foreground generation is active. This is an active-binding candidate, not proof of visibility or media identity.
- Both sites call the original once and preserve the return or exception. The observers are independent; either can refuse while the other remains eligible. No model fields, identities, labels, account data, payloads or URLs are logged or retained. Bounded per-process telemetry (64 events, 750ms per site) cannot trigger any action. Pausing or switching the resumed activity invalidates old observations.

## Physical acceptance (pending)

1. Install the hosted clean debug APK signed compatibly with the previous module. Enable only Instagram in Vector; keep InstaEclipse enabled. Force-stop Instagram, then launch.
2. Use `adb -s localhost:5555 logcat -d -s INA_R1C_CLEAN:I INA_R1B:I '*:S'`. Confirm exact-build `PASS` and both hook results (or explicit refusals). Navigate Feed, Reels, Stories, back to Feed, and switch apps. No action UI or feature restoration should appear.
3. Check Reels candidates only when a current visible page is returned and Story candidates only on an active binding. Absence is inconclusive; never force a hook on another APK. Confirm original Instagram and InstaEclipse UI remain unchanged, without crashes.
4. Do not mark R1C media identity or release accepted until independently observed actual model-to-visible-view association is proven on the device. Feed still uses R1B hints. R2 is not started.

Hosted build is mandatory: Gradle runs only in GitHub Actions, including tests, APK metadata and clean packaging rejection controls. Source/JVM/DEX checks are separate from hosted and device acceptance.
