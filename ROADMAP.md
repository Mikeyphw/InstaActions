# InstaActions — canonical R0–R8 roadmap and current source status

Last source baseline: `Mikeyphw/InstaActions` R1C D04 commit
`b246b0f38b38623bdb77987d9fb11318f5c95709`.
R1B PR #3 is merged. R1C is unmerged. **D05 HF02 is a candidate
source change; it must pass exact-new-SHA GitHub Actions and on-device
manual InstaEclipse ON/OFF acceptance before being qualified.**
Repository visibility is public as checked on 2026-11-10; private personal
use and a possible private APK release are separate from repository visibility.

Important status: D04 runtime proof confirms Media *type* during the Reel
menu only. D05 weak-reference continuity is NOT visual Reel identity, and
D06 remains mandatory. No action dispatch has been enabled.

---

# Full InstaActions roadmap — from foundation to release

## Product vision and constraints

**InstaActions** is an independent libxposed API102/Vector module for **personal, explicitly invoked, context-aware Instagram quick actions**. It should coexist with InstaEclipse rather than replacing it or duplicating its already available options. Intended targets are Home Feed posts, Reels and Stories, with precise media-identity and active-screen gating. Android user device: Android 16/API 36 on rooted Termux + KernelSU + Vector/LSPosed; `adb -s localhost:5555` is the known working target (do not use failed `emulator-5554`).

No mass automation, no autonomous engagement, no background comment spam, no account content in diagnostic logs, no unrestricted/guess-based Instagram-internal hooks, no auto-merge before acceptance. Source docs and tests must stay aligned with implementation.

## R0 — Foundation [MERGED, COMPLETED]

- Android application/module skeleton; `com.mikeyphw.instaactions` package; Instagram scope `com.instagram.android`; libxposed API 102; Vector 2.2+.
- Hosted GitHub Actions Android build, artifact SHA-256, metadata and APK contract checks, baseline instrumentation.
- Debug install/reinstall workflow handles signing changes. R0 PR #1 merged.

## R1A — Read-only hook discovery [MERGED, COMPLETED]

- Version-gated DexKit marker inventory and lifecycle hooks; original allowlist IG 451/453 remains independent of R1B/R1C.
- Hook discovery and Vector logging diagnostics, no mutation. PR #2 merged.

## R1B — Screen and viewer detection [MERGED, DEVICE-ACCEPTED]

- R1B HF01–HF03: stable Vector diagnostics, detach/attach evidence, passive scan decoupled from strict R1A DexKit allowlist for read-only screen hints.
- HF04: source-backed Feed row ID checks; diagnostic evidence showed Feed `UNKNOWN` while Reels/Stories were detected; Instagram uses Litho.
- HF05: separate stable navigation (`HOME_FEED`, `REELS`, `STORY`, `UNKNOWN`) from actual media/viewer inference (`REELS`, `STORY`, `POST`, `UNKNOWN`). Explicit selected Feed tab, main Feed bar, two samples >=1000ms; fail closed on contradictory/truncated signal, invalidate on Activity pause/destroy.
- Device test successfully observed Feed → Reels → Story → Feed; CI green; PR #3 merged. **Screen recognition is not media ID verification**.

## R1C — Source-backed Media model and runtime association [IN PROGRESS, UNMERGED]

### D01 — Candidate inventory [DEVICE DISCOVERY PASS]
- IG455 version-only, read-only class metadata + 3 DexKit markers; 3 of 5 model classes found; Story and Feed markers each unique, Reels marker raw 32; no failures. No live binding.

### D02 HF01/HF02 — APK-aware static shape qualification [DEVICE SHAPE PASS]
- Static APK says Story target has 202 methods; fixed incorrect bounded-incomplete interpretation.
- Story unique strong signature; Feed menu unique strong signature; raw Reels marker 32 across 12 owner classes, one weak candidate, no modern-list candidate by that route.
- Packaging repaired HF02: executable Python ZIP must contain **separate nested canonical Devtool ZIP**, never be passed directly to Devtool.

### D03 — Exact modern Reels descriptor [DEVICE STATIC PASS]
- `LX/07EF;->A05(LX/03jS;Lcom/instagram/feed/media/Media;)Ljava/util/ArrayList;`; exact=1, raw=1. This method is **PRIVATE FINAL INSTANCE** (DEX flags `0x12`), not static.
- No Media ID/binding claims.

### D04 — Passive runtime callback [DEVICE ACCEPTANCE PASS FOR TYPE/SCREEN ONLY]
- Installed APK SHA `fb6ca8...` and size 238346353 gated before installing libxposed observer.
- One read-only interceptor on method `X.07EF.A05(X.03jS, Media)`; `proceed()` once, preserve return/exception, observe parameter type and stable R1B screen, bounded <=64 events per process.
- Actual device during Reels overflow: **4 callbacks, all Media-typed; 3 on stable REELS, 1 on transitional UNKNOWN**. No reported crash indicators. No callbacks in Feed/Story test stages. D04 exact-SHA Android+repository CI passed.
- **No current visible media verification**.

### D05 — Weak-reference continuity [SOURCE PACKAGE PREPARED, NOT APPLIED]
- Add `WeakReference`-only previous Media object comparison while stable REELS; outcomes `BASELINE`, `BASELINE_COLLECTED` (GC), `SAME_REFERENCE`, `DIFFERENT_REFERENCE`, `SKIPPED_UNSTABLE`, `SKIPPED_WRONG_TYPE`.
- No IDs/fields/hashCodes/toString; no strong retention; invalidation on Activity pause/destroy or non-Reels; existing <=64-event bound.
- Test Reel A menu twice, then genuinely different Reel B menu twice in one uninterrupted foreground window (actual probe uses 110 seconds; old doc says 90 seconds and should be corrected as stale).
- **NEW PRIORITY:** controlled InstaEclipse-enabled vs InstaEclipse-disabled comparison, with Instagram restarted, scope checked and InstaEclipse restored. See `06_INSTAECLIPSE_COEXISTENCE.md`.
- Hosted CI, phone acceptance and proof of on-screen identity pending. DO NOT merge R1C.

### D06 (or follow-on) — True active view-to-Media association [NOT STARTED]
- Identify per-surface current binding method with source-backed signatures, e.g. Story `ReelViewerFragment.onCurrentActiveItemBound`, Feed actual row-bind and Reels modern builder/context.
- Differentiate menu-reference continuity from **currently displayed** media. A/B test with actual swipe/change, timing and independent visible state, and content-neutral diagnostics.
- Promote identity only when separate independent evidence binds an exact Media object to the foreground surface and changes/invalidation are correct. Do not log plaintext IDs; consider short-lived opaque per-process tokens only if necessary and reviewed for leakage (avoid persistence).
- Gate on exact APK/version/method shape; zero ambiguous candidates; avoid interfering with InstaEclipse's hooks; test with coexistence modes and multiple entry paths (tab, feed→Reel, story tray).
- Verify lifecycle invalidation, rapid navigation, rotation/process restart, menu close/reopen, GC, performance and crash-free operation.
- R1C PR only after explicit runtime acceptance for each claimed surface (or limited scoped capability claims). No auto-merge.

## R2 — Contextual quick-actions UI [NOT STARTED]

- Design unobtrusive context-aware button/panel with clean visual design; observe status/navigation bars, screen insets, Android 16 Material3 where appropriate. Avoid 'debug-y' UI, huge fonts or unnecessary accessibility changes.
- Display only actions genuinely available and justified for the current verified media type; grey/disable or hide when screen/media `UNKNOWN`.
- Avoid duplicating InstaEclipse Reel/post menu options; provide optional native toolbar or action sheet if useful.
- Settings: enable/disable each action, choose UI placement, coexistence behavior, debug diagnostics off by default, no PT-BR requirement for module if project uses English UI.
- UI tests: Feed, Reels, Story, overlay dismissal, navigation, rotation, split-screen, IME, theme, bars and collision with InstaEclipse. No action dispatch until R3 gate.

## R3 — User-triggered core quick actions [NOT STARTED]

- Like/unlike (explicit click, accurate current state, idempotence, rollback/confirmation), Save/unsave, Copy link/metadata (bounded and consented), Repost/share when supported, playback-speed control.
- Each action: verified Media identity, single explicit user intent, exact signature, version/ABI and UX safety gate; report unsupported as unavailable.
- Never duplicate Instagram/InstaEclipse native entries unnecessarily; prefer existing stable official intents/options when possible.
- Test actual post/Reel/Story variants, carousel slide identity, video vs photo, inaccessible/private content, transient errors, network offline, retries.

## R4 — Sharing to contacts/groups [NOT STARTED]

- Human-selected recipients and explicit confirmation; use Android/Instagram native sharing/intent or safe integration where feasible.
- Avoid harvesting contacts, private messages, group membership or arbitrary follower lists; show recipient scope clearly.
- Support one media share at a time; guard stale media context, confirm destinations and avoid accidental sends.

## R5 — Explicit single-comment workflow [NOT STARTED]

- A **single human-triggered**, contextual reply/comment from a small user-authored or user-approved candidate set, optionally randomly selected, with preview and confirm before posting.
- No automatic posting, mass engagement, hidden background scheduling, spamming or evasion of Instagram controls; block duplicate/replay.
- Never read comment threads/user messages unnecessarily; conservative error handling and accurate completion receipts.

## R6 — Safe macros / idempotence [NOT STARTED]

- User-defined sequences of supported individually qualified actions, each with clear preview, granularity, confirmation and cancellation.
- Single-target atomicity/idempotence, duplicate prevention, no unbounded loops, rate limits, temporal expiry and on-screen context validation before each operation.
- Resumable receipts without sensitive content, fail-closed on navigation or identity change, undo where semantics permit.

## R7 — Full device and CI acceptance [NOT STARTED]

- Hosted CI on exact SHA; source/test/doc staleness audit; APK provenance and signature; emulator/physical device behavior at Android 16/API 36; Vector/API102 compatibility.
- Regression matrix for Feed/Reels/Stories, Instagram version change, startup/detach, performance/memory, blacklisted apps, InstaEclipse enabled/disabled, crash-free logs and UI functional acceptance.
- App privacy/security and installation/upgrade/cold-start/reboot handling. Separate device acceptance for specific hooks from broad app/release qualification.

## R8 — Release / maintenance [NOT STARTED]

- Versioned signed APK with hashes, reproducible CI workflow, changelog, tested capabilities matrix and known Instagram build compatibility.
- Clear experimental flags and fail-closed unsupported-version path. Build/installation instructions, rollback, diagnostics privacy, no automatic unsafe update to unsupported Instagram.
- Release only after required runtime evidence and explicit user decision; no auto-merge or automatic full-gate run just because targeted CI passes.

## Success gate for any new capability

`static source candidate` → `exact-build proof` → `runtime callback observation` → `independent active view-to-media correlation` → `lifecycle invalidation/coexistence` → `UI acceptance` → `human-triggered action validation` → `release qualification`. Never skip gates or conflate them.

## D05 HF02 — pre-application replacement and fail-closed qualification

HF02 replaces the never-applied D05 HF01. The ZIP delivery is **not** deployed
by its generation; it must be explicitly invoked at D04. Its Python/Rich
launcher checks exact D04, source hashes, a clean repository, and expected
branch before applying Devtool. After Devtool it verifies the direct-parent
commit, exact file delta and SHA-256 of every committed file before pushing.
No force push, no local Gradle, no automatic merge.

The device probe first verifies the new direct-child commit's exact canonical
contents and BOTH hosted CI workflows (not the old D04 runs). It checks the
CI artifact checksums and requires manual Vector ON / OFF / restored scope
attestations. Each condition uses a separate 110-second A1/A2/B1/B2 timestamped
window; only exact allowlisted markers leave the device. InstaEclipse-only
menu rows must be observed distinctly ON, OFF and restored after relaunch.
No media IDs, usernames, captions, full logcat, or content URLs are exported.
All UI/state observations remain *manually attested*, and no hook overlap or
actual visible Media identity is claimed. D06 cannot be skipped.


### D05 HF03 — Hermetic test-import recovery (2026-11-10)

HF02 validation failed on Termux because `tests/test_r1c_d05_evidence_policy.py`
imported an unrelated Hermes `tools` package. Devtool verified rollback to D04.
HF03 replaces unapplied HF02, imports the repository policy by exact file path,
and adds a subprocess regression with `sys.modules["tools"]` shadowed.
No D05 runtime hook behavior changes; no CI/device qualification is implied.

### R1C D05 FAB01 — Instagram in-app diagnostics (source prepared 2026-11-11)

Adapt the independent, activity-local floating chip pattern from
Mikeyphw/InstaTaskManager to an InstaActions-only diagnostic panel.
Maintain InstaEclipse enabled for all tests; no mandatory Vector scope flips.
Four explicit user-controlled A1/A2/B1/B2 windows, safe live counters,
clipboard/share report and activity-lifecycle invalidation; no action or
media-identity qualification. Pending hosted CI and physical device acceptance.


## R1C D06 — InstaEclipse source-derived native menu ownership (new source stage)

- Source parent: FAB01 commit `196d2de7a9b38bc26a40ee29a89c4321911b9e1f`.
- Adapt `SelectedMediaAdapter.uniqueDirectTypedField`/`ownedDirectMedia` (GPL-3.0-only, attributed in `third_party/InstaEclipse/NOTICE.md`) for native Instagram menu builder *receiver* and explicit context argument, rejecting ambiguity, mismatch and reflection failures. No reuse of InstaEclipse's installed runtime or switching its Vector scope.
- Preserve Android API102, installed Instagram 455 SHA-256 pin, exactly one `chain.proceed()`, D04/D05 64-event cap, A/B FAB, content-free report. New status: `MENU_OWNER=UNVERIFIED` until device evidence, and **visible Media still unverified**.
- Fix D05 FAB first event by atomically invalidating its old weak-reference baseline at capture start.
- Run hosted CI on the exact next commit, physical A1/A2/B1/B2 with InstaEclipse ON, and verify NO crashes, ANRs or disappearing menu buttons; none of those gates can be preclaimed.
- A confirmed native menu owner is a *necessary*, not sufficient, condition for active Reel-to-Media binding. Actual visible item source must be independently bound before enabling R2/R3 actions.
- Keep all Gradle work in GitHub Actions, no automatic merge, no background actions, no extra module scope.

### D06 HF01 — bounded owner-layout diagnosis (2026-11-11)

PORT01 exact-SHA hosted CI passed on `22a7a11b859e7709852628654ab0ce540265e9ee`,
but user-supplied FAB evidence showed **5/5 BUDGET_EXCEEDED** ownership checks.
D05 reference continuity was healthy; independent visible-media binding remains unverified.
HF01 preserves all passive action guards and InstaEclipse ON, differentiates
owner vs context and field/depth/Media-candidate budgets, and requires every
callback in a capture window to be owner-verified before reporting a positive
four-window menu-ownership result. Device/CI qualification of HF01 is pending.


### D06 VB01 — independent visible-page candidate (2026-11-11)

- New diagnostic-only vertical ViewPager2/current-item candidate based on InstaEclipse
  `ReelsControlsHook` pager source and `ReelDownloadHook` unique-view selection.
- Menu-owned Media must match a unique exact typed field on *the currently visible
  page's view tree*, or the result is a typed, content-free refusal.
- Retain D05 four-stage FAB and D06 HF01 4/4 user-reported context-owner evidence.
- No automatic InstaEclipse toggles, additional Instagram method hooks,
  action dispatch, media field getters, IDs, URLs or stored Media objects.
- Candidate-match results are explicitly **not qualified visible-media identity**.
  CI and physical device negative cases (rapid swipes, adjacent/preloaded pages,
  return to Reel A, ambiguous pager) must be collected before promoting D06.


## D06 DD01 — single-capture deep failure localization (unqualified)

- Derived from VB01 source at exact HF01 head `28490e7558c4b0ccd15607d8268f9d3e12cd8d32`.
- The IA FAB takes up to **12 bounded content-free pager preflight snapshots per stage**, from the Android main thread. They are independent of menu callback threading and never carry a Media object, identifier, view class name, view text or URL.
- Each A/B window exports `INA_D06_STRUCTURAL_PREFLIGHT_REPORT_V1` with sample counts, reasons, maxima for visible-view/pager/recycler/page counts, and scan latency. This helps separate "no vertical pager exists" from "callback thread off main" and "Media not held on page views".
- VB01 synchronous media-match probe now distinguishes scan time, view count, class depth, declared fields and Media-field candidate budget failures. It still refuses ambiguous selection and does not use deferred media objects.
- **No proof of visible Media** from structural snapshots. All action hooks remain OFF and InstaEclipse remains enabled.
- Expected device workflow: ONEPASS build/install, force-stop/restart Instagram once, IA A1/A2/B1/B2, copy entire report. No Termux switching during the capture.
- Negative controls to perform after first report: rapid swipe A→B, scroll past preloaded neighboring Reel, back to A, Instagram orientation change if supported. The report must not confuse ambiguous or stale page evidence with identity.

## D06 SF01 — upstream source conformance (pending CI/device)

One-pass source-gated IG455 conformance using the exact `ReelDownloadHook` PLAYBACK_CONTROLS/UNSAVE list-builder fingerprint and `ReelsControlsHook` ClipsViewPagerImpl_getViewAtIndex marker, beside DD01. D05/D06 menu ownership qualified only within their original scope; no more repeat four-window test for source-shape confirmation. See `docs/R1C_D06_SOURCE_FIRST_FINDINGS.md`.


### D06 HF02 — callback-overlay / pre-menu reconciliation

Resolved ambiguity from SF01: the UI pager is found in 39/39 preflight
samples but absent in 4/4 menu-time view scans. Add weak stage-bound pre-menu
pager+page evidence and exact AndroidX adapter-position consistency, with
separate bounded direct-Media corroboration, all actions disabled. No new
Instagram hooks. No new upstream discovery. Physical qualification pending.


---

## R1C D07A + D07B — Native Repost evidence port from InstaTaskManager [SOURCE IMPLEMENTED, HOSTED + PHYSICAL PENDING]

- **D07A:** Transfer exact IG455 `X.0Ie0` selector-4 + `X.0F2B` 11/12 read-only counters, actual `X.0ApG.D3r(0xdf82522e)` receiver discovery, read-only factory/config/session diagnostics, original return and exception preservation. Reuse existing D04 APK attestation without another full hash. Keep D06 HF02 identity **NOT VERIFIED**.
- **D07B:** Manual A/B labels, explicit Reels-tab assertion, explicit ITM Repost recovery-OFF acknowledgment, fresh A/strict optional B gating, default-OFF 90 s/64 changed-check lease, one true/false eligibility change ONLY inside original selector-4. Native Android Repost action remains controlled by Instagram and user's tap. All other actions OFF. No auto-account identity or tab-origin proof; same-Activity account switch needs manual OFF.
- **D07C:** exact-new-commit Android16/Vector API102 hosted CI + physical-device coexistence/rollback/Feed negative-control acceptance REQUIRED before claiming working or merging.
- **D08:** ordinary posts and Reel-as-post parity separately, not extrapolated from dedicated Reels tab.
- **D09:** Friends tab and avatar/facepile real data and UI investigation, entirely read-only until device-qualified.
- **R2–R8:** ALL existing screen-local action, confirmation, privacy, automation restrictions, release gates, and InstaEclipse coexistence requirements retained unchanged.

### D07 UX01 — readable UI and guided Repost workflow (source overlay; NOT device qualified)

- Redesign IA panel with high-contrast status, adaptive scrolling, distinct safety/primary actions and collapsed D05/D06 tools; rewrite companion MainActivity's stale R1B-only onboarding for D07.
- Add an Android-independent guidance state model and regression tests. No native Repost method hooks, eligibility or activity-lifecycle changes.
- Keep the exact IG455 / Reels TAB / manual account and ITM OFF guard. **A must remain actively recording when recovery is armed**. B remains optional read-only comparison.
- Status: source overlay prepared. **No new exact-commit hosted CI or Android physical UI acceptance yet**. No D07C qualification, D06 media identity, posts parity or account isolation promoted.
- Next: run exact-head hosted Android/API102 build; verify portrait/landscape scrolling, contrast, status transitions, D05/D06 expand/collapse and native Repost workflow; then D07C physical acceptance.


### D07 UX02 — unambiguous ordered Repost instructions (source prepared; physical NOT RUN)

- Replace UX01's conflicting four-panel order with one five-step sequence in the floating panel **and** companion app: 1 Prepare, 2 Start A, 3 Browse/reopen, 4 Confirm ITM OFF **after** Start A then Enable, 5 Test original native button, OFF, Export.
- Fix the UX01 contradiction: Start A clears ITM-off acknowledgment, so confirmation must occur *after* Start A and fresh A evidence, never before.
- Put optional B/Stop A/B comparison and separate D05/D06 diagnostics under one collapsed Advanced area, after the five normal steps.
- Show a dynamic `STEP n OF 5` next-action prompt and readiness checklist; grey out Enable until existing original guards qualify. Emergency Recovery OFF stays at top regardless of screen scroll.
- Repost hooks, native result mutation/lease caps, activity/lifecycle safety, exact IG455 SHA checks, D06 media identity and account/tab origin constraints are unchanged; the tab remains a USER assertion, not a verified identity.
- No Android build or physical acceptance is claimed here. Require exact-new-SHA CI, visual inspection and D07C physical qualification before claiming success. No local Gradle.

### D07 UX02 HF01 — preserve legacy guidance contract

- Repair `InstaEclipse stays ON` wording in Step 1 after the UX02 reorder.
- Preserve five-step sequence; A/B advanced diagnostics and exact IG455 gates unchanged.
- Run inherited D05/D06 regression tests, not only new UX02 checks.
- Source overlay only; device and D07C physical acceptance remain NOT RUN.


## D07 UX03 — visible A/B capture handoff and D08 research audit (unqualified)

- Preserve the original personal/explicit R0–R8 quick-action product objective (Feed/Reels/Stories), not a Repost-only scope. R2–R8 features remain planned under independent media-identity/action gates.
- Recovery path retains Start A recording until after the 90-second native Reels-tab user action. Independent visible A/B flow now offers Stop A (retain counts) → manual account switch → Start B → Stop B (retain counts) → copy combined report. No automatic account identity/selection detection. Reset A/B now actually clears both native-aggregate buckets.
- User separately confirmed a native Repost button shown for the 90-second interval and a successful original-button Repost within the dedicated Reels tab. Formal D07C acceptance still NOT RUN, and Feed/normal posts/embedded Reels unqualified.
- `docs/R1C_D08_FEED_REPOST_FRIEND_AVATAR_AUDIT.md` records candidate Feed-specific repost backend/UI path and three avatar/facepile subsystems. These remain source-only targets: no new hook, fake avatar, automatic repost, media identity promotion or extra network calls.


## D08A + D08C + X.02ib — read-only source implementation (UNQUALIFIED)

- Preserve the original R0–R8 product vision: user-initiated contextual Feed/Reels/Stories actions, independent InstaEclipse coexistence, exact visible-media binding, native confirmation and no automated engagement. D07 Reels-tab native Repost recovery remains unchanged.
- **D08A Feed Repost**: optional manual-only UI snapshot buttons for ordinary Feed posts, Feed-opened Reels, and the dedicated Reels-tab reference. Scan up to 512 visible Views or 30ms, compare fixed Repost words only, export count and screen-hint metadata. This cannot establish eligibility or enable Feed Repost.
- **D08C identity**: enum-only ledger of existing D06 menu ownership, visible-page and weak pre-menu continuity outcomes; explicitly `D08_MEDIA_IDENTITY=NOT_VERIFIED`. Do not turn a pre-menu weak reference into a verified current Media.
- **X.02ib diagnostic**: within verified IG455 selector-4 and exact D3r key, record A/B original Boolean buckets by ordinal, outer singleton/payload state, receiver code class and coverage. Other keys counted only; never export keys/values. Intervention frames excluded. No causality assumption.
- Next: exact Feed renderer/eligibility signature with media identity, genuine source lists for Friends avatars, D06 unique active-page independent proof, and physical D08 acceptance on Android 16. No Feed/avatars actions enabled. Source and hosted CI are distinct from device acceptance.


## D08 HF01 / UX04 · one diagnostic at a time and session-bound Repost [SOURCE ONLY]

- Preserve original R0–R8 scope. Reels-tab Repost is user-confirmed 90-second success; formal D07C remains pending.
- Foreground-session Repost opt-in uses original exact D3r false-only guard, no 90-second expiry, bounded 4096 changes, manual OFF, mandatory activity/tab auto OFF, no account persistence or auto-click. A native eligibility change or observed UserSession reference transition disarms; undetected switches are possible.
- Diagnostic dropdown: Reels trial, A/B, Feed, D05/D06 visible-media, account-change. Begin/Finish/Abort session boundary; refuse switching active diagnostics. Separate reports by mode.
- Feed Repost snapshots have separate manual affected/unaffected cohorts and session counts. No Feed hook or actual media identity gate.
- D08C enum-only reason matrix displays owner/visible/pre-menu inconclusiveness; still not verified.
- Exact D3r runtime receiver and method declaring-class categories separately counted; never infer X.02ib cause.
- Exact known UserSession callback may not run on every account change; weak reference changes indicate possible transitions but do not establish identity. Do not export usernames, IDs, keys or contents.
- Gradle/build only hosted GitHub Actions. No auto-merge, no device qualification from CI alone, manual physical acceptance required.


## D10 HF02 — universal A/B diagnostics, passive overview, process export (SOURCE-ONLY)

- **Original R0–R8 objective unchanged:** contextual, explicitly invoked Feed/Reels/Stories quick actions (like/save/share/repost/download/comments), separate media-identity qualification, coexistence with InstaEclipse and safety by default.
- Each **active diagnostic** (Reels recovery research, native A/B, Feed snapshots, Friends/liked-by/reposted-by avatar renderer hints, D05/D06 media identity and account-change callback coverage) follows Begin → Start manual affected A → Stop A → manual switch/OFF acknowledgement → Start manual unaffected B → Stop B → Finish. Do not mix active diagnostic modes. Old D05 A1/A2/B1/B2 are four *media samples within each account*, not user accounts.
- **Passive overview** runs automatically using existing hooks and navigational hints, not a fresh hook or polling of private Instagram fields. Passivity means counters and coarse events, never actual media or account identity.
- **Copy ALL / Export ALL** gather session-ending and session-abort summaries, current mode and capped passive counters since the current Instagram process opened; they are *not Android logcat* and do not survive process death. Export uses Android text sharing, not file-provider access or uploading.
- **Avatar mode** counts ImageView shape candidates and exact generic label hints under a 512-view/30-ms scan initiated by the user; cannot prove faces, sources, names or friend-avatar feature eligibility. Nothing is drawn, generated or overridden.
- **No new native action hooks**, Feed Repost remains OFF, D06 identity remains NOT_VERIFIED, `X.02ib` original returns remain unmodified, native 90-s/64 and foreground max-4096 Reels Repost safety limits unchanged.
- Hosted Android compile and actual device acceptance are separate gates, NOT_RUN until demonstrated.

## D11 HF03 — harden diagnostic evidence quality (SOURCE-ONLY; device NOT RUN)

- P0: distinguish generic callback counts from true feature-specific, manual A/B evidence. `FEATURE_EVIDENCE` and `FEATURE_COVERAGE` report per-surface completeness; a finished zero-snapshot Feed investigation is explicitly incomplete, never inferred eligible. Keep last completion quality for Copy Selected.
- P0: mark avatar counts as whole-Activity shape candidates, not independently identified Friends, liked-by or reposted-by renderers; no owner/content identity claim.
- P1: explicitly mark Feed label scan's whole-decor provenance, mismatch/truncation and missing A/B snapshots; Feed actions remain OFF.
- P1: bounded ordinal-only `UserSession` reference transition timeline before/after the manual switch marker; no account ID/username or unobserved switch claims.
- P1: `Copy ALL`/`Export ALL` now declares incomplete archival capture whenever record count/char limits evict or truncate entries. Still no raw logcat or disk persistence.
- The **original R0–R8 context-aware quick-actions product remains the objective**; exact media identity and friend-avatar source binding are independent future gates. D07 proven Reels recovery logic and safety guards unchanged.
- GitHub-hosted Android compile and actual physical acceptance are pending; CI and offline tests alone do not qualify these diagnostics.


## D12 — Independent Android lifecycle / account-switch correlation (SOURCE ONLY)

This consolidated overlay includes D11 hardening and D12. Uses Android
Application.ActivityLifecycleCallbacks and *Instrumentation.callActivityOnNewIntent*
2-argument (API 1) and 3-argument (API 35) overloads. Observes only dispatch,
not Intent details. The original UserSession reference is preserved as an
independent native callback signal. A bounded process timeline records manual
A/B marker and before/after counts, with no identifiers. New-Intent while Repost
is enabled forces OFF, never auto-on. Android lifecycle events and new-intent
delivery are NOT proof of account switching; same-Activity switches might not
produce either event. No source-verified Instagram active-account provider was
identified in the available IG455 source, so none is guessed.

D12 hosted CI and physical acceptance remain pending; complete R0–R8 objectives
are unchanged. InstaEclipse must stay ON.


## D13 — passive automatic surface discovery (source implementation, NOT device qualified)

D11 HF03 hardened diagnostics and D12 HF04 Android lifecycle/account correlation are
folded directly into this single D10-parent overlay. A new read-only D13 sampler uses
existing R1B stable-screen observations (HOME_FEED, REELS, STORY) and Instagram-owned
visible navigation-tab selection hints (feed_tab/clips_tab). The sampler records bounded
transitions automatically, including when no A/B diagnostic is running. Users can select
AUTO in the dropdown to repeat a controlled A→B navigation comparison without tapping
feature-specific snapshots. It does not hook guessed Instagram methods or auto-repost.

A Feed-opened Reel is only a candidate if the Feed tab remains selected. A recent
Home→Reels transition with hidden tabs is origin-unresolved, **never verified**.
Account switching is inferred only as an *opaque session-reference signal* together
with Android lifecycle and manually marked A→B boundaries; it is not verified account
identity and never enables Repost. D06 exact media binding, Feed Repost and avatar owners
remain NOT QUALIFIED. D13 physical acceptance and hosted CI are NOT RUN at source stage.


### D14 HF06 — InstaEclipse 0.8.2 / IG455 exact-APK native source correlation

- Both APKs examined: InstaEclipse 0.8.2 SHA256 `b1308bdf4edc2956671fe5a0ec04972ba77a25edd51e144072b9b157755d2dc5` built from `ee1c81cadfbcd9fbbee4d01568ee5ca4b2653fbc`, and IG455 SHA256 `fb6ca8c21d909d95892e67339746b8fe43f409a9dea11f87d9ab0cee8e97c5b6`.
- IG455 `X.07EF.A05(X.03jS,Media):ArrayList` in `classes5.dex` references both `PLAYBACK_CONTROLS` and `UNSAVE`, matching InstaEclipse modern options-builder selection predicates; this establishes matching field-use **for this method**, not unique DexKit result ordering across all classes.
- The method reads `X.07EF.A08:ClipsViewerConfig` and `ClipsViewerConfig.A00:ClipsViewerSource`; D14 passively classifies enum *code categories* in the original D04 observer, with no second hook or option-list writes.
- `CLIPS_TAB`, `FEED_TIMELINE`, `REEL_FEED_TIMELINE` categories are native source *hints observed when the menu builder fires*, not a continuous screen detector or verified entry route. Account identity and selected visible Media remain unverified.
- Preserve D11 HF03 + D12 HF04 + D13 automatic view hints, original 90s/64 and foreground/4096 Repost safeguards, and ALL R0–R8 objectives. See `docs/R1C_D14_HF06_INSTAECLIPSE_IG455_AUDIT.md`.

### RCA03 — IG459 exact-APK rebase and independent A1/B/A2 flow

Source stage replaces the active RCA02 diagnostic route for Instagram 459.0.0.0.54 only. The old exact IG455 route remains historical. RCA03 independently attests the installed base, observes original Reels UI selector 1 and the separately scoped eligibility/configuration/model paths, and admits a new pass without requiring the old D04 menu or old D07 hooks. Three generation-bound banks, explicit switch confirmation, empty-pass refusal and pass-local discard prevent A1/A2 mixing. All native actions remain OFF. See `docs/RCA03_IG459_ABA_REBASE.md`. Hosted CI and device acceptance are NOT RUN; no R2+ action milestone or identity proof is implied.
