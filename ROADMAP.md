# InstaActions — canonical active R0–R8 roadmap

Revision: 2026-12-09 — owner-directed native feature retirement.
Repository: `Mikeyphw/InstaActions` (public). Clean merged continuation baseline:
`083e63051041bf96fed115a277f004dd8b468ec8`, tree
`4755ddbdce442499fb62c72921d943e155bd1630` (R1B, PR #3).
PR #4 is open draft at `766db907c062f3dd7861c10c052677751236bb2c`, tree
`20631cae6f5add331846550c82e921d620dacb29`. It is retained as historical
research, not the active forward delivery base. Do not merge or replay it
unchanged. The old full roadmap is recoverable byte-for-byte from this tree
(`ROADMAP.md`, SHA-256 `1d58de34328d20ccb3f97115c8cc7ce110428be3e83953d6ef883f9a110c1119`) and its retained source bundle;
all original qualification and native receipts remain historical evidence.

## Owner-directed retirement — effective now

The owner reports that updated Instagram now provides the native Repost
button, Friends tags/labels, avatars and related features. Stop attempting to
restore, expose, unlock, force, duplicate, or investigate account-gated
availability of these native features. This is a scope decision, not proof of
universal Instagram rollout or technical acceptance of any earlier hook.

| Historical work | Active disposition |
| --- | --- |
| D07A/B/C and UX01–UX04; Reels Repost recovery, predicate/eligibility/lease overrides and diagnostics | RETIRED |
| D08A, Feed Repost renderer/eligibility work; D08 X.02ib feature-specific diagnostic | RETIRED |
| D09 Friends-tab, tag/label, friend-avatar and facepile discovery; D10 avatar/liked-by/reposted-by comparison | RETIRED |
| D09–D13 account A/B comparisons, configuration/predicate tracing and session observations specifically for the above native features | RETIRED for this purpose; independent lifecycle, privacy and screen-context work may be reused |
| RCA01/RCA02/RCA03; native UI gate, first-writer/provenance, IG455/IG459 Repost bindings and A1/B/A2 recording | RETIRED |
| Repost-specific actions, restoration settings, support UI, logs and future compatibility rebases | RETIRED; no implementation or acceptance effort |

Do not request the RCA03 physical recording, further Repost/Friends/avatars
investigation, or reruns of the retired branch merely to finish acceptance.
Preserve its exact previous device/CI/release statuses; required PR checks passed,
parallel push Android CI failed with Maven Central HTTP 429, CI24 unreviewed,
physical device and release not qualified. The native session
`cc3cc20fdd584bb7a94054df5ffbb9ed` and completed transaction
`20261209T131535Z-c7f4901c91ab` remain protected; no session retirement, rollback,
remote PR closure or host deletion is implied. No artifact is to be replayed.

**Active continuation boundary:** the currently merged main source contains
no Repost/Friends-specific experiment code. Start the next source work from
that clean baseline (reverify the current main commit first), selectively
port only independent context/media/FAB work from the retained draft, and add
negative tests that retired feature hooks, settings, UI, logs, and A/B flows
are absent from the actual deliverable. Do not simply hide or switch off
retired hooks. The existing PR/APK is historical and still contains that code;
this roadmap change does not alter already-installed software. A clean
successor is required before deploying the module for the remaining product.

## Product vision and constraints

**InstaActions** is an independent libxposed API102/Vector module for **personal, explicitly invoked, context-aware Instagram quick actions**. It should coexist with InstaEclipse rather than replacing it or duplicating its already available options. Intended targets are Home Feed posts, Reels and Stories, with precise media-identity and active-screen gating. Android user device: Android 16/API 36 on rooted Termux + KernelSU + Vector/LSPosed; `adb -s localhost:5555` is the known working target (do not use failed `emulator-5554`).

Short tap invokes a configured single action or safe macro; long press opens the contextual action panel. The companion app manages actions, macro configuration and minimal diagnostics.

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

## R1C — Independent media association and context diagnostics [ACTIVE: MID01 SOURCE IMPLEMENTED]

R1C remains the next acceptance gate, not a completed feature. CLEAN01 implements the clean upgrade and exact-build read-only viewer candidates described in `docs/R1C_CLEAN01.md`; CLEAN01-HF01 is merged at `c79c9f46` and the owner confirmed both exact-build viewer callbacks on 2026-12-09; this is not media identity acceptance. MID01 adds exact native root-media binding for organic video Reels and active Stories (see `docs/R1C_MID01.md`). Its
historical D01–D06 findings are retained, with their original exact-build scope:

- D01 — bounded candidate inventory (IG455, device discovery only); D02/HF01/HF02 — static shape proof; D03 — exact legacy Reels descriptor; D04 — read-only menu callback, 4 Media-typed samples (3 stable Reels, 1 transitional UNKNOWN). None proves visible identity on today's Instagram.
- D05/HF02/HF03/FAB01 — weak-reference continuity, bounded manual media samples, hermetic test imports and independent diagnostic chip. Preserve media A/B samples only where necessary for visible-media proof; not account availability comparisons.
- D06/HF01/VB01/DD01/SF01/HF02 — InstaEclipse-attributed menu ownership, unique visible-page candidate, pre-menu weak snapshots and pager/source correlation. Menu-owner/context direct matches and 39/39 preflight pager samples are evidence only; menu-time pager absence and independent visible identity remain unresolved.
- D08C — independent media evidence policy; D12/D13/D14 — useful Android lifecycle invalidation, stable navigation and native entry-source hints. No account identity or feature-eligibility tracking. Revalidate each selected component and retain source/license attribution; never port a feature-specific observer or a guessed signature.
- D15–D20 — independent FAB attachment, privacy, root/log telemetry, and UI-only version-policy research may be selectively reused only as necessary. Prefer ordinary minimal app diagnostics; no root collection or version override is carried automatically. No assumption that current IG459 or newer builds have validated media bindings.

Next eligible work: MID01 hosted/device acceptance, test same-item versus changed-item association, then independently prove Feed and carousel child bindings before the corresponding R2 FAB/action routes. All action hooks stay
OFF until the corresponding independent identity and action gates pass.
Keep InstaEclipse compatibility; no automatic scope changes. Native source
qualification, exact hosted CI, physical acceptance and release remain separate.

## R2 — Contextual quick-actions UI [NOT STARTED]

- Design unobtrusive context-aware button/panel with clean visual design; observe status/navigation bars, screen insets, Android 16 Material3 where appropriate. Avoid 'debug-y' UI, huge fonts or unnecessary accessibility changes.
- Display only actions genuinely available and justified for the current verified media type; grey/disable or hide when screen/media `UNKNOWN`.
- Avoid duplicating InstaEclipse Reel/post menu options; provide optional native toolbar or action sheet if useful.
- Settings: enable/disable each action, choose UI placement, coexistence behavior, debug diagnostics off by default, no PT-BR requirement for module if project uses English UI.
- UI tests: Feed, Reels, Story, overlay dismissal, navigation, rotation, split-screen, IME, theme, bars and collision with InstaEclipse. No action dispatch until R3 gate.

## R3 — User-triggered core quick actions [NOT STARTED]

- Like/unlike (explicit click, accurate current state, idempotence, rollback/confirmation), Save/unsave, Copy link/metadata (bounded and consented), native sharing when supported, playback-speed control.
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
