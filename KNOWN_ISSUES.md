# KNOWN_ISSUES.md — Findings left open after the redesign

Collected during the redesign (branch `1.0.0/design-v2`, commits `b17c0df`, `c384838` and the deck editor commit). Nothing here was fixed on purpose: the human closed the redesign with these open. Pick them up in a future task, in the order of the sections.

Source of the redesign: mock "DeckFlow redesign" (artifact `bc98e5ce-777e-4bc7-85b0-7f345d3785a2`, boards under `project/`) and the theme files in `deckflow-screenshots\temas\`.

---

## 1. Not built: redesign block 3

The plan had a third block that was **not started**:

- **Stats** — own header, activity selector, two new summaries ("Active days", "Time this month"), new calendar and legend, vertical scroll on small screens, keep the day-tap detail. Boards `Stats` / `Stats-dark` in the mock. `SPEC.md` "Stats" has not been updated for it.
- **Welcome dialog and hint tooltips** — restyle with the app icon (option D), texts "New deck" / "New card" already updated. `SPEC.md` says the welcome title and body are centred; update it if the restyle changes that.
- **Top bar leftovers** — once Stats has its own header, `DFTopBar` has no users: remove it, the `DeckCreator` / `CardCreator` branches of `Route.titleRes()` and the `nav_title_*` strings in all four languages (already unreachable today).

## 2. Open issues in the deck editor and card dialog (review of block 2: FAIL, accepted by the human)

**Blocking in the review, left open**

1. **TalkBack hides what the user typed** — `core/design-system/.../input/DFTextFieldOutlined.kt` sets `contentDescription = label` on the editable field. In Compose, a content description takes priority over the editable text for accessibility traversal, so the typed value is not read and cannot be reviewed by character or word. The visible label is also read twice. Fix: remove the modifier and render the label inside the field's `decorationBox` (as Material3 text fields do), moving background, border, min height and padding to that inner box. Put the 16dp horizontal padding inside the box too, so the side strips are tappable.

**Bugs**

2. **Editing a card re-adds it to the deck** (existed before the redesign) — `CardCreatorViewModel` emits `CloseScreen(cardId)` in both modes, `NavigationRoute` stores it in `createdCardId`, and `DeckCreatorViewModel.onCardCreated` appends it without checking. Editing a card that is not in the routine adds it; editing one that is in the routine duplicates it in `selectedCards` (UI takes the last position, Room keeps the first). In Create mode with no deck yet, editing a card creates the deck. Fix: call `onCardSaved` only in `CardCreatorMode.Create`, or ignore ids already selected; add a `DeckCreatorViewModelTest` case.
3. **Narrow double pop** (new with `DialogSceneStrategy`) — outside tap and system back call `navigator.goBack` from the strategy, bypassing the `closing` guard. If a save finishes while the dialog is leaving, `CloseScreen` pops again and removes the editor; `createdCardId` can stay set for the next editor. Fix: in the `Route.CardCreator` entry, act on `CloseScreen` only if the current route is still that entry.
4. **Dismissing during processing loses the card** — outside tap or back while saving clears the ViewModel before `CloseScreen`, so a created card can show as "Not in today's routine". Add and Cancel also stay clickable while `processing`, so a quick double tap can insert two cards.

**Minor**

5. `values-fr`: "Description (facultatif)" should be "Description (facultative)"; "ex. …" is inconsistent with the other French hints ("Ex : …").
6. `update_deck` is "Update deck" in English but "Edit" in es/fr/de. Align the wording.
7. "Save deck" pill (`DeckCreatorRoute.kt`) has no `Role.Button`.
8. Card dialog insets: with `decorFitsSystemWindows = false` only `imePadding()` is applied; in landscape or at font scale 2.0 it can draw under the system bars. Consider `safeDrawingPadding()` and test landscape with the keyboard open.
9. Editor header, name field and section header do not scroll: a very long deck name or the keyboard in landscape can squeeze the list or clip the empty state.
10. Pre-existing: drag reorder and swipe-to-delete have no TalkBack alternative (custom actions); text typed in the card dialog does not survive process death (no `SavedStateHandle`).

## 3. Open issues in the Decks screen (review passed on the second round)

- Not verified on a device: TalkBack announcement of the Active / Start pills (Start is exposed as a radio button, "not selected"), and the activate-deck tooltip (already marked as seen on the test emulator; clear app data to see it).
- The Active pill shows no focus highlight with a keyboard (no indication on purpose).
- es/fr "Activa" / "Active" are feminine (agree with "rutina" / "routine") while the card is a "mazo" / "deck". Kept on purpose; revisit if it reads wrong.
- Unused feature-deck strings that predate the redesign: `energy_deck`, `energy_low`, `energy_medium`, `energy_high`, `default_deck_default`.
- `StatsViewModel` lists a card once per deck that contains it (existing behaviour); its activity order now follows routine order.

## 4. Open issues in the Routine screen (phase 1, review accepted as WARNING)

- **Vertical drag over the card does not scroll the screen on short phones.** The fix is `detectHorizontalDragGestures` in `feature-card/.../component/SwipeCard.kt` instead of `detectDragGestures`. The edit was denied twice by the automatic permission classifier during the session, so it was not applied; apply it by hand or approve it explicitly.
- Time-spent dialog with the keyboard open is unchecked on a device.
- Long card names and the "Next · name" label have no `maxLines`.
- "All done" does not scroll on very short or landscape screens.
- The date and today's minutes do not roll over at midnight.
- Dialog accessibility: no-op `clickable` on the dialog `Surface`s, unlabeled scrim, the minutes field lost its accessible label.
- Literal dp values in several components instead of design tokens.
- `streakDays` is never wired from `CardRoute`, so the pill always says "No streak" (pre-existing).

## 5. Final pass still owed: small phones

A review on 360×640 (and large font scale) of every redesigned screen: Routine, Decks, deck editor, card dialog, and Stats once it is redone.

## 6. Housekeeping

- `./gradlew ktlintCheck` fails on pre-existing violations (function naming for composables, package names with underscores, a few file and property names). CI runs `lintDebug`, not ktlint.
- The branch `1.0.0/design-v2` has not been pushed.
