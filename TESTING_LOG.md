# TESTING_LOG.md — Closed-test change log for the production access form

Keep this file current: add a row when a change merges, and fill the release date when the bundle is uploaded to the closed track. Claim only what shipped. The form asks how testing went and what changed with the feedback.

## Where the input came from

- **Tester report** (Testers Community, 2 PDFs): generic template text. It reports no crash or bug. Of its four points, the onboarding one did not apply (the welcome dialog and hints already existed in 1.0.0, and a clean install shows them) and the back-confirmation one was reviewed and closed without a change (T4, 2026-12-15). The store listing points (T1, T2) are still open.
- **Own testing** on emulators (`Small_Phone` API 26 at 360×640 dp, `Pixel_7a`) and a real phone, plus a code review on 2026-12-14. Most 1.0.1 changes come from here, not from tester reports. Say so in the form.
- **Crashlytics / Play vitals** (2026-12-14): 100 % crash-free users, no vitals issue.

## 1.0.1

Status: all code merged to `develop`; version bumped to `versionCode` 2, `versionName` 1.0.1. Uploaded to the closed track on 2026-12-15 (build from `release/1.0.1`, release notes in en-US and es-ES only). Crashlytics mapping: upload failed on the build network that day; the human has since fixed the upload.

| Item | Change | Source | PR |
|---|---|---|---|
| S1 | Text fields no longer lose or reorder letters when typing fast, and a deck name typed just before toggling a card is no longer reverted | Own testing | #83 |
| S2–S4 | Routine on short screens: compact layout (play and reset beside the ring, tighter margins, Later and Done always visible), onboarding hint no longer covers Play and its buttons clear the navigation bar | Own testing | #84 |
| S7, S8 | Deck editor: timer icon in the empty state; a deck can no longer be saved with a blank name; a name typed right before leaving is saved | Own testing | #85 |
| S5 | Stats scrolls on short screens: six-week months and the Min/Max legend are fully visible | Own testing | #86 |
| F1 | Timer alert: notification with the default sound and vibration when the countdown ends in the background (screen off, any tab); short vibration while the app is open. Checked on a real phone with the screen off | Own review (the timer ended silently) | #87 |
| F2 | Notification permission is asked on the first Play, with a one-line explanation, instead of on entering Routine; shown once, with a settings fallback | Own review | #88 |
| F5 | The `settings` DataStore (active deck, timer, onboarding flags) is excluded from Android backup and device transfer, so a restore does not bring back an old timer | Own review | #89 |
| N1 | Deck and activity names hold at most 30 characters (descriptions stay at 300). Names saved earlier are kept and can be shortened | Own decision | #91 |
| T4 | Back-to-exit confirmation: considered, **not** done. Back navigation is unchanged | Tester report | — |
| T1 | Store listing texts (short description EN/ES, fr/de listings) | Tester report | Pending, no code |
| T2 | Screenshots with captions | Tester report | Optional, pending |

## 1.0.2

Not started. Candidates: S6 (deck editor buttons cover row checks), F3, F6, F7 (see `FEEDBACK_PLAN.md`, local branch `1.0.1/feedback-plan`).

| Item | Change | Source | PR |
|---|---|---|---|
| | | | |
