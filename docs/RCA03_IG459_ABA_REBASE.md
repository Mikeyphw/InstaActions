# RCA03 — IG459 exact-build diagnostics

Base: PR #4 head `70a5d45bb88926b868019cb002b3f7ce0e5141d5`.
Instagram `459.0.0.0.54` / `386505943`, 258786583 bytes,
SHA-256 `373badf9a5c4c21968778a233ba590c5e2d240389c97c56de0ae563bc9c44846`.
32 DEX files. Reproduce method inventory with `python3 tools/verify_rca03_ig459_dex.py --base-apk PATH`.
`config/rca03-ig459-inventory.json` contains 37 exact method body digests and five statically observed cache write sites.

## Original-value observers

- Reels `X.0SR3.invoke()` selector 1; singleton `X.0COP`, payload `X.0DWP`. Input A03 -> `X.06t5.A01` backing; A02 -> `X.0AK4.A0w` state. `CmZ(0xdf82522e)` only on matching backing identity within this scope. `BDO(0x81086b00452faeL)` and `X.0DvZ.A02(UserSession)` are separate observations.
- Feed UFI `X.01EA.A02`, count `X.0JNk.invoke()` selector 2, separately labeled. No cross-surface causal inference.
- `X.06za.Bwj(int)` and `X.06za.A08(X.06za,int[])` for exact field key, cache `X.06zk.A3U`. Bounded weak identity correlates only within a pass. Other four static write sites are not claimed as hooked. No server provenance proof.
- Options `X.0A5C.A07(X.04eU,X.0MGz)` and pager `X.09Tw.Dz0(int)` are optional source hints, not visible-media identity proof.
- All hooks observe original calls; no return, argument, option list, account, media, or network mutation. No IDs, usernames, media text, tokens or raw object identities retained.

## A1 → B → A2

Keep InstaEclipse enabled, old Repost recovery OFF. Open RCA03; inspect preparation status and per-hook coverage. Start A1, browse the same public Reel, stop after observations; switch to B manually and confirm, start/stop B, return to A manually and confirm, start/stop A2. Copy report before restarting Instagram. An empty pass cannot advance; discard only the active pass to retry. Reset clears all three after confirmation. Preparation failures before registration can be retried; ambiguous registration requires restart. Optional failures do not invalidate an installed core. Old exact IG455 logic is retained, not requalified here. All captures are volatile. Account selection and same-Reel selection are manual, not verified. Accidental account changes during a pass are not independently detected. A repeated false/true/false association is not server causality. Zero samples means not observed. Physical callback delivery, actual recording, performance and coexistence remain device gates.
