# Hook discovery ledger

Do not record private conversations, cookies or Instagram credentials.

| ID | Screen | Action | IG version | DexKit signature / description | Probe type | Confidence | Hook clash? | Result |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| media-context-01 | Reels | Read visible media identity | TBD | TBD | Read-only | UNVERIFIED | TBD | NOT_RUN |
| ui-action-01 | Reels | Attach quick button | TBD | TBD | UI | UNVERIFIED | TBD | NOT_RUN |
| native-send-01 | Share | Locate verified native dispatcher | TBD | TBD | Read-only | UNVERIFIED | TBD | NOT_RUN |

Record a separate row per Instagram build and a short redacted failure diagnostic when lookup is ambiguous.

## R1 discovery candidate inventory (not yet device-verified)

The five markers below originate from InstaEclipse upstream; they identify likely
methods/classes but do **not** establish safe action dispatchers or media identity.
No network calls, sharing, posting, UI injection or Instagram method hooks are installed.

| Probe ID | Version qualification | Marker | Kind | Status |
| --- | --- | --- | --- | --- |
| reel_options | 451/453 | ClipsOrganicMediaItemViewMoreOptionsController | method | NOT_RUN |
| story_item_bound | 451/453 | ReelViewerFragment.onCurrentActiveItemBound | method | NOT_RUN |
| story_menu | 451/453 | [INTERNAL] Pause Playback | method | NOT_RUN |
| feed_video_player | 451/453 | IgFeedVideoPlayer: Persistent Visible Cover Image | class | NOT_RUN |
| playback_started | 451/453 | Playback started | method | NOT_RUN |

A UNIQUE DexKit result alone does not prove runtime functionality.
The hook inventory must be populated from actual device logs, and collisions
assessed with InstaEclipse enabled before R2.

## R1B UI-surface evidence (read-only, not DexKit-bound)

| probe | source | cap | risk | evidence |
| --- | --- | --- | --- | --- |
| visible-resource-IDs | Activity decor `ViewTreeObserver` | 384 visible nodes / 18 levels / ≥800ms | LOW; in-process UI-thread scan | NOT_RUN |
| reel/story/post surface | conservative resource-name markers | unknown on tie/truncation | MEDIUM false negatives | NOT_RUN |
| media identity | no hook installed | none | no collection | UNAVAILABLE |

Classifiers emit only enum/score logs; no resource IDs, content or media identifiers are logged. Verify on real device before elevating candidate labels to trusted context.

## IG459 RCA03 source-bound observers
See `RCA03_IG459_ABA_REBASE.md` and `../config/rca03-ig459-inventory.json` for exact descriptors, per-method hashes and static evidence. Only exact APK attestation admits the IG459 runtime; Reels core is independent of old menu and optional observers. Device callbacks NOT RUN. All action hooks OFF.
