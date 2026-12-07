# HANDOFF.md — Fixing the findings left open after the redesign

Replaces `KNOWN_ISSUES.md` (deleted). Everything that file listed is here, grouped into phases. Work one phase at a time through the loop in `AGENTS.md` (SPEC → PLAN → CODE → REVIEW → COMMIT): Haiku for code, Reviewer Sonnet, real build verified before every commit, rows in `PROMPT_LOG.md` / `EFFICIENCY.md`, one Conventional Commit per phase. Section refs (§) point to the old KNOWN_ISSUES numbering.

Redesign source: mock "DeckFlow redesign" (artifact `bc98e5ce-777e-4bc7-85b0-7f345d3785a2`, boards under `project/`) and theme files in `deckflow-screenshots\temas\`.

## Status

| Phase | Scope | State |
|---|---|---|
| A | Card editor data/navigation bugs | **Done** — commit `1c96117` on branch `1.0.0/fix-card-editor-bugs`, PR #63 merged into `develop`. Reviewer PASS |
| B | Accessibility | **Done** — commits `20f9b67` (items 1–3) and the §2.10 commit on branch `1.0.0/accessibility-fixes`, PR #64 merged into `develop`. Minutes-field label not restored (`stateDescription` already announces the value). TalkBack not verified on a device |
| C | Gestures and layout | **Done** — branch `1.0.0/gestures-layout`, PR #65 merged into `develop`. Not verified on a device (short phone scroll, landscape + keyboard, font scale 2.0). Item 6 only covered borders (`Stroke.s`) and card corner (`Corner.m`); other private dp constants left as named values |
| D | Texts and unused strings | **Done** — branch `1.0.0/texts-cleanup`, PR #66 merged into `develop`. `update_deck` is now "Actualizar mazo" / "Mettre à jour le deck" / "Deck aktualisieren". Item 4 (Activa/Active gender) left as is |
| E | Routine behaviour (needs a product decision) | **Done** — branch `1.0.0/routine-behaviour`, PR #67 merged |
| F | Device verification and housekeeping | **Partly done** — branch `1.0.0/device-verification-housekeeping`, PR #68 merged into `develop`. Items 3 and 4 closed (ktlint green via `.editorconfig`; A and B branches already in `develop`). Items 1 and 2 still need a human on a device (TalkBack, 360×640, font scale) |
| — | Redesign block 3 (Stats, welcome/hints, `DFTopBar`) | Out of scope here, needs its own SPEC |

Recommended order: B → C → D → E → F. Start each phase on a branch from `develop` (or from the phase A branch if it is not merged yet).

---

## Phase A — DONE (commit `1c96117`)

- §2.2 Editing a card re-added it to the deck: `CardCreatorDialogRoute` calls `onCardSaved` only in `CardCreatorMode.Create`; `DeckCreatorViewModel.onCardCreated` ignores ids already selected. Test added.
- §2.3 Double pop: in `NavigationRoute`, the `Route.CardCreator` entry acts on `onCardSaved` / `onDismiss` only while `navigationState.currentRoute == backStackEntry`.
- §2.4 Double tap while saving: `CardCreatorViewModel` sets `processing = true` before launching and ignores `SaveActivity` / `Cancel` while processing; Cancel and Add are disabled while processing. Test added.
- **Still open from §2.4:** outside tap or system back while saving pops the entry through `DialogSceneStrategy`, clears the ViewModel before `CloseScreen`, and the created card can show as "Not in today's routine". Fix would need to block dismiss while `processing` (check `DialogProperties` / the strategy with Context7) or save outside `viewModelScope`.
- Reviewer note: no test covers Edit mode skipping `onCardSaved` (it lives in a composable).

---

## Phase B — Accessibility (high)

1. **§2.1 TalkBack hides what the user typed.** `core/design-system/.../input/DFTextFieldOutlined.kt` (~l.111) sets `semantics { contentDescription = label }` on the editable field; the content description wins over the editable text, so the typed value is not read and cannot be reviewed by character or word. The visible label is also read twice. Fix: remove the modifier and render the label inside the field's `decorationBox` (as Material3 text fields do); move background, border, min height and padding into that inner box. Put the 16dp horizontal padding inside the box too, so the side strips are tappable. Check on a device with TalkBack.
2. **§2.7** "Save deck" pill (`feature-deck/.../deckCreator/DeckCreatorRoute.kt`) has no `Role.Button`.
3. **§4 dialog accessibility** (Routine dialogs): remove the no-op `clickable` on the dialog `Surface`s, label the scrim, restore the accessible label on the minutes field of the time-spent dialog.
4. **§2.10 (larger, optional, can be its own task):** drag reorder and swipe-to-delete have no TalkBack alternative (custom accessibility actions).

## Phase C — Gestures and layout (medium)

1. **§4 Vertical drag over the card does not scroll the screen on short phones.** In `feature-card/.../component/SwipeCard.kt` (import l.6, use l.42) replace `detectDragGestures` with `detectHorizontalDragGestures`; make sure the swipe feedback uses only the X axis. This edit was denied twice by the permission classifier in an earlier session: it needs explicit approval.
2. **§4** Long card names and the "Next · name" label have no `maxLines` (add ellipsis).
3. **§4** "All done" does not scroll on very short or landscape screens.
4. **§2.9** Deck editor header, name field and section header do not scroll: a very long deck name or the keyboard in landscape can squeeze the list or clip the empty state. Move them into the scrolling content.
5. **§2.8** Card dialog insets: with `decorFitsSystemWindows = false` only `imePadding()` is applied; in landscape or at font scale 2.0 it can draw under the system bars. Consider `safeDrawingPadding()`; test landscape with the keyboard open.
6. **§4** Literal dp values in several Routine components instead of design tokens.

## Phase D — Texts (low, mechanical)

1. **§2.5** `values-fr`: "Description (facultatif)" → "Description (facultative)"; "ex. …" is inconsistent with the other French hints ("Ex : …").
2. **§2.6** `update_deck` is "Update deck" in English but "Edit" in es/fr/de. Align the wording in all four languages.
3. **§3** Delete unused feature-deck strings that predate the redesign: `energy_deck`, `energy_low`, `energy_medium`, `energy_high`, `default_deck_default` (all four languages; grep first to confirm no references).
4. **§3** es/fr "Activa" / "Active" are feminine (agree with "rutina" / "routine") while the card is a "mazo" / "deck". Kept on purpose; revisit only if it reads wrong.

## Phase E — Routine behaviour (medium, product decision first)

1. **§4 `streakDays` is never wired from `CardRoute`** (param in `feature-card/.../component/Cards.kt` l.107), so the pill always says "No streak" (pre-existing). Needs a rule in `SPEC.md` for how a streak is computed (new use case over `CardHistoryEntity`) before coding.
2. **§4** The Routine date and today's minutes do not roll over at midnight (recompute using the `Clock` in `:core:domain`).
3. **§2.10** Text typed in the card dialog does not survive process death (no `SavedStateHandle`).
4. **§3** `StatsViewModel` lists a card once per deck that contains it (existing behaviour); its activity order now follows routine order. Decide if that is acceptable.

## Phase F — Device verification and housekeeping

1. **§3 / §4 not verified on a device:** TalkBack announcement of the Active / Start pills (Start is exposed as a radio button, "not selected"); the activate-deck tooltip (already marked seen on the test emulator, clear app data to see it); the time-spent dialog with the keyboard open. The Active pill shows no keyboard focus highlight on purpose.
2. **§5 Final pass on small phones:** 360×640 and large font scale on every redesigned screen — Routine, Decks, deck editor, card dialog, and Stats once it is redone.
3. **§6 ktlint:** `./gradlew ktlintCheck` fails on pre-existing violations (composable function naming, package names with underscores, a few file/property names). CI runs `lintDebug`, not ktlint. Suggest relaxing those rules in `.editorconfig` rather than renaming.
4. **§6** Branch `1.0.0/design-v2` was merged into `develop` (PR #62); the phase A branch `1.0.0/fix-card-editor-bugs` is not pushed.

---

## Not a fix: redesign block 3 (own SPEC and plan)

Never started. Boards `Stats` / `Stats-dark` in the mock.

- **Stats:** own header, activity selector, two new summaries ("Active days", "Time this month"), new calendar and legend, vertical scroll on small screens, keep the day-tap detail. `SPEC.md` "Stats" is not updated for it.
- **Welcome dialog and hint tooltips:** restyle with the app icon (option D); texts "New deck" / "New card" already updated. `SPEC.md` says the welcome title and body are centred: update it if the restyle changes that.
- **Top bar leftovers:** once Stats has its own header, `DFTopBar` has no users. Remove it, the `DeckCreator` / `CardCreator` branches of `Route.titleRes()` and the `nav_title_*` strings in all four languages (already unreachable today).

## Verification checklist (every phase)

- `./gradlew test`, `./gradlew assembleDebug`, `./gradlew lintDebug` — all must succeed in the session before commit.
- Manual on the emulator for the screens touched; TalkBack for Phase B.
