# HANDOFF.md — Release 1.0.0 is cut; work left for the closed-testing period

Start here in a new session. Work every item through the loop in `AGENTS.md` (SPEC → PLAN → CODE → REVIEW → COMMIT): Haiku for code, Reviewer Sonnet, real build verified before every commit, rows in `PROMPT_LOG.md` / `EFFICIENCY.md`, one Conventional Commit per change, one branch per task from `develop`.

## Resume here: 1.0.1 in progress (2026-12-14)

Full plan: `FEEDBACK_PLAN.md`, **only on the local branch `1.0.1/feedback-plan`** (3 docs commits, not pushed, not in `develop`). Read it with `git show 1.0.1/feedback-plan:FEEDBACK_PLAN.md`. The human has been asked twice whether to push it and open a PR, with no answer yet.

| Item | State |
|---|---|
| S1 lost letters | Merged (#83) |
| S2–S4 compact Routine and hint on short screens | Merged (#84) |
| S7 timer icon, S8 blank deck name, name lost on quick exit | Merged (#85) |
| S5 Stats scroll | Merged (#86) |
| **F1 timer alert** | Merged (#87). Real-phone run (screen off, leaving from Stats) passed 2026-12-15 |
| **F2 notification permission** | Merged (#88); text is in `SPEC.md`. Checked by the human on a real phone 2026-12-15 |
| T4 "press back again to exit" on the start tab | Closed 2026-12-15 by the human: no change to back navigation |
| T1 store texts (short description EN/ES, fr/de listings) | Pending, no code. T2 optional |
| S6 deck editor buttons cover row checks | 1.0.2 |
| N1 name limit (30 characters) | Merged (#91) |
| Release | Version bumped to `versionCode` 2 / `versionName` 1.0.1 (2026-12-15); branch `release/1.0.1` pushed; AAB uploaded to the closed track 2026-12-15 (notes in en-US and es-ES; fr/de/es-419 listings left for later, texts in the untracked `play-store-listing/`); the mapping upload works again for the human, per "How to ship each tester update" below |

**F5** (in progress on `1.0.1/exclude-settings-backup`): exclude the `settings` DataStore from Android backup? Recommended: yes. It stops an old timer from coming back after a reinstall; in exchange the tutorial shows again and the active deck has to be chosen again.

### F1 / F2: approved SPEC text (both are in `SPEC.md`)

Already decided by the human: in the background the alert uses vibration and the phone's default sound.

> **Timer alert (F1).** When the countdown reaches 0:
> - **App not visible** (another app, or screen off): one notification, "Time's up: *name*", with the phone's default notification sound and vibration, on its own "Timer finished" channel. It arrives on time with the screen off and whichever tab the user left from. Tapping it opens the app.
> - **App visible:** a short vibration, no notification or sound.
> - It fires once per countdown: not while paused, and not again when resuming or leaving in overtime. Reset arms it again. It disappears when the user returns to the app or completes the card.
> - Overtime keeps counting as before.
>
> **Notification permission (F2, Android 13+).** It is no longer requested on entering Routine. The first time the user presses Play without it, the timer starts and a dialog explains: "Get a notification when your 15 minutes are up." **Not now** / **Allow**. It is shown only once. If Android no longer shows its own prompt, **Allow** opens the app's notification settings. Without permission the timer works the same, but there is no alert in the background.

How F1 works: `TimerVisibilityObserver` (on the `MainActivity` lifecycle) starts and stops `TimerForegroundService` and vibrates while the app is visible; the service posts the alert and holds a wake lock only until the countdown ends. Both take the injected `java.time.Clock`.

For F2: the permission is requested in `CardRoute` by a `LaunchedEffect(Unit)` on entry. Version 1.0.0 asks every time, so existing testers may already have denied it for good: hence the settings fallback. Own branch from `develop`, texts in en, es, fr and de, check on `Small_Phone` (API 26) and `Pixel_7a`.

Timer tests: Robolectric does not move `System.currentTimeMillis()` with the looper. Use `LooperClock` (feature-card tests), never real waits. To test short countdowns on an emulator, change `cards.duration` in the debug database; saving the card in the app sets it back to 15 minutes.

Known limits, not fixed: no alert if Android kills the process in the background; `startForegroundService` in `onStop` does not catch `ForegroundServiceStartNotAllowedException` (it was already so before F1).

Emulators: start them with `-no-window -no-snapshot-save -no-boot-anim -no-audio -gpu swiftshader_indirect`; `Pixel_7a` also needs `-read-only -no-snapshot-load` (it crashes with a window here). Robolectric misses popup, inset and font-scaling defects: the emulator check decides.

## Where we are (2026-12-07)

| Item | State |
|---|---|
| `develop` | All post-redesign phases A–F merged (PRs #63–#68), timer fixes (#74), release polish + privacy policy (#75) |
| `main` | Up to date with `develop` (PR #76, merge `ca447fc`) |
| `release/1.0.0` | **Cut from `develop`** at `04fff74`, pushed. `versionCode 1`, `versionName 1.0.0`. This is the build for the first Play upload |
| Signing | `keystore.properties` → `OneDrive/keys/deckflow/deckflow.jks`, alias `dalmuina`. Confirmed by the human as the right key; the first upload makes it the Play upload key |
| Privacy policy | Live: https://dalmuina.github.io/deck_flow/privacy-policy (ES: `/privacy-policy-es`), GitHub Pages from `main` `/docs` |
| Store listing | Untracked `play-store-listing/`: EN/ES texts, icon 512, feature graphics, 8 real screenshots per language, FGS justification, notes for Data safety (Crashlytics only) and content rating |

Build the bundle from `release/1.0.0` and upload its R8 mapping to Crashlytics in the same run:

```
./gradlew :app:bundleRelease :app:uploadCrashlyticsMappingFileRelease
```

Upload to Play the AAB from that same run. Each R8 run generates a new mapping file ID, so a mapping uploaded from a different build does not match the bundle and Crashlytics cannot de-obfuscate its crashes. The automatic upload worked on 2026-12-08; it fails on this network because of TLS interception (`PKIX path building failed`), and the failure marks the whole bundle build as failed. On such a network build with `./gradlew :app:bundleRelease -x :app:uploadCrashlyticsMappingFileRelease`: the bundle builds and the upload is skipped. Then run `./gradlew :app:uploadCrashlyticsMappingFileRelease` without changing code in between, or from a network without interception. The Firebase console has no button for the mapping file; the other way is the Firebase CLI (`crashlytics:mappingfile:upload`).

## Plan: closed testing, 14 days

The Play account is personal, so production access needs a closed test with **at least 12 testers opted in for 14 continuous days**, and the production access form asks how testing went and what changed with the feedback. A test with no activity is the usual reason for a rejection.

So the backlog below is **deliberately held back for the testing period**: ship it as small tester updates (1.0.1, 1.0.2…, each with a higher `versionCode`) spread over the 14 days, mixed with whatever testers report. That keeps the test active and gives real "changes from feedback" to describe in the form.

How to ship each tester update:

1. Branch from `develop`, fix, PR to `develop` (normal loop).
2. When a group of fixes is ready: bump `versionCode` / `versionName` in `app/build.gradle.kts`, bring the changes into a branch `release/<version>` cut from `develop` (e.g. `release/1.0.1`; `release/1.0.0` stays as the 1.0.0 cut), build the bundle from there and upload it to the closed-testing track.
3. Write down in the release notes and here what each update changed and which tester feedback it answers. Keep a short log for the production access form.

Do not start the redesign block 3 (Stats redesign, welcome/hints restyle) during the test unless testers ask for it: it is a larger change with its own SPEC.

## Backlog for the testing period (priority order)

### 1. Short screens (found while taking the store screenshots)

Routine (#84) and Stats (#86) are done; the deck editor item is S6, planned for 1.0.2.

At 1080×1920 / 420 dpi (731 dp tall) the app gets cramped. `SPEC.md` asks for scroll under 640 dp only, so these are visible on common 16:9 phones:

- **Routine:** the card shrinks so "Next · name" and the footer hint disappear, and the streak pill almost touches the "ACTIVITY" label (`feature-card/.../component/Cards.kt`).
- **Stats does not scroll:** the Min/Max legend ends under the navigation bar (`feature-stats/.../StatsRoute.kt`, `HeatmapCalendar.kt`).
- **Deck editor:** the "New card" FAB covers the last row until the list scrolls; check the bottom padding leaves room for the FAB (and "Save deck" in Create mode).

Verify at 1080×1920 and 360×640 (`adb shell wm size`, reset with `wm size reset`) and at font scale 1.3 / 2.0.

### 2. Device verification still owed (old phase F)

- TalkBack: Active / Start pills (Start is exposed as a radio button, "not selected"), typed text in `DFTextFieldOutlined`, the time-spent dialog.
- The activate-deck tooltip (clear app data to see it), the time-spent dialog with the keyboard open.
- 360×640 and large font scale on Routine, Decks, deck editor, card dialog and Stats.
- Landscape with the keyboard open in the card dialog (`decorFitsSystemWindows = false`, only `imePadding()`).

### 3. Known small bugs

- **Card dialog dismissed while saving** (old §2.4): an outside tap or system back while `processing` pops the entry through `DialogSceneStrategy`, clears the ViewModel before `CloseScreen`, and the new card can show as "Not in today's routine". Fix: block dismiss while processing (check `DialogProperties` / the strategy with Context7) or save outside `viewModelScope`.
- **Edit mode skips `onCardSaved`** has no test (it lives in a composable).

### 4. Housekeeping (low)

- `DataError.Network.*` in `:domain` and its mapping in `core/presentation/.../errorMappers.kt` have no producer since Ktor was removed. Remove or keep for a future network feature.
- `.claude/skills/android-data-layer`, `android-error-handling`, `android-module-structure`, `android-di-koin` still describe Ktor and `safeNetworkCall`. Generic skills; update only if they mislead future agents.
- Literal dp values in some Routine components instead of design tokens (old phase C item 6).
- es/fr "Activa" / "Active" are feminine while the card is a "mazo" / "deck". Kept on purpose; revisit if testers find it odd.

## Not for the testing period: redesign block 3 (own SPEC and plan)

Boards `Stats` / `Stats-dark` in the mock "DeckFlow redesign" (artifact `bc98e5ce-777e-4bc7-85b0-7f345d3785a2`).

- **Stats:** own header, activity selector, "Active days" and "Time this month" summaries, new calendar and legend, vertical scroll, keep the day-tap detail. Update `SPEC.md` "Stats" first.
- **Welcome dialog and hint tooltips:** restyle with the app icon. `SPEC.md` says the welcome title and body are centred: update it if the restyle changes that.
- **Top bar leftovers:** once Stats has its own header, remove `DFTopBar`, the `DeckCreator` / `CardCreator` branches of `Route.titleRes()` and the `nav_title_*` strings in all four languages.

## Verification checklist (every change)

- `./gradlew assembleDebug testDebugUnitTest lintDebug ktlintCheck` must succeed in the session before commit. On low memory run them separately.
- Manual check on the emulator for the screens touched; for tester builds, install the signed release (`:app:assembleRelease`) and smoke-test it.
