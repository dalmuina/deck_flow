# DeckFlow — Spec

Defines what DeckFlow is and how it behaves: purpose, screens, MVI contracts, domain models, and the error-handling contract. For module structure, tech stack, navigation infrastructure, and the Room schema, see `ARCHITECTURE.md`.

---

## Purpose

DeckFlow is an Android **spaced repetition study** app based on flashcards.
The user creates card decks; each card has a name, a fixed 15-minute duration, and an optional description. During a study session, cards are presented one at a time with a countdown timer: swiping right marks the card as completed, swiping left postpones it. The stats screen shows a monthly heatmap with the activity history per card.

---

## Screens

### Study session — `Route.Card` → `CardRoute`

The main daily-use screen. Shows the cards of the selected deck ordered by priority. The user swipes the top card:
- **Right** → completes the card (`CompleteCardUseCase`)
- **Left** → postpones the card (`PostponeCardUseCase`)

Timer state is persisted in DataStore to survive process death (`TimerForegroundService`).

The screen follows the clock: at midnight the header date, today's done cards and today's minutes refresh without leaving the screen (`ObserveCurrentDayUseCase`).

**Layout**

1. **Header** (replaces the shared top bar on this route): localized date, "N of M done", deck name and a progress bar (`doneCount / totalCount`). Only cards completed today count; postponed cards do not.
2. **Cards**: the top card plus, when there is another one, a card behind it labelled "Next · name".
3. **Top card**: streak pill (the number of consecutive days, ending today, on which that card was completed, counted from `CardHistoryEntity`; a card not yet completed today keeps its streak through yesterday, and a missed full day resets it to "No streak"), description button (only when the card has a description), activity name, countdown text inside a **time ring**, play/pause and reset buttons, and **Later** / **Done** buttons that do the same as swiping left / right.
4. **Time ring**: the arc is `remaining / total`. At `remaining == 0` the whole ring (track and arc) disappears. The timer text keeps its behaviour (overtime counts up). The countdown shows the remaining time rounded up to the whole second, so it reads 15:00 until a full second has passed and 00:00 only when the time is up. The time text scales with the ring and never touches it. The card duration is not shown under the timer; only in overtime an "Overtime" label appears below it.
5. **Swipe feedback**: while dragging, the card border takes the action colour and a half circle appears behind the card on the screen edge opposite to the movement (Done, vivid green, on the left when dragging right; Later, warm orange, on the right when dragging left). Its opacity and scale follow the drag progress. No badges are drawn on the card.
6. **Footer**: "Swipe right when done · left to do it later".
7. **Description dialog**: "Activity" overline, name, description, Close.
8. **Time spent dialog**: title, card name, minutes field with −/+ buttons, quick chips 5/10/15/30, Cancel / Save (disabled at 0).
9. **All done** (deck has cards and none is pending): check icon, "All cards completed", number of activities and minutes spent today on the deck's cards, **See stats** button (navigates to the Stats tab).
10. **Compact layout**: when the available height is under 640dp and there is a card to show:
    - Play/pause and reset are placed beside the time ring instead of below it.
    - The ring shrinks to the space left. Margins are tighter, the activity name takes at most 2 lines, and the "Activity" overline and the footer hint are hidden.
    - Streak, name, time, play/pause, reset, **Later** and **Done** are all visible without scrolling at 360×640dp with 3-button navigation and font scale 1.0.
    - If the content still does not fit (large fonts), the session scrolls vertically. No element overlaps another.

**Timer alert**

When the countdown reaches 0:

1. **App not visible** (another app, or screen off): one notification, "Time's up: *name*", with the phone's default notification sound and vibration, on its own "Timer finished" channel. It arrives on time with the screen off and whichever tab the user left from. Tapping it opens the app.
2. **App visible**, on any screen: a short vibration, no notification or sound.
3. It fires once per countdown: not while paused, and not again when resuming or leaving in overtime. Reset arms it again. The notification disappears when the user returns to the app or completes the card.
4. Overtime keeps counting as before.

**Notification permission** (Android 13+)

It is not requested on entering Routine. The first time the user presses Play without it, the timer starts and a dialog explains: "Get a notification when your 15 minutes are up." **Not now** / **Allow**. It is shown only once (`OnboardingHint.NotificationPermission`, persisted in DataStore; **Skip** on the tutorial does not mark it). If Android no longer shows its own prompt, **Allow** opens the app's notification settings. Without permission the timer works the same, but there is no alert in the background.

**MVI**

| | Class |
|---|---|
| State | `CardState` — `loading`, `name`, `cards: List<CardUi>`, `isDeckSelected`, `doneCount`, `totalCount`, `todayMinutes` |
| Intent | `SwipeTopCard(direction, total)` |
| ViewModels | `CardViewModel`, `TimerViewModel` |
| Use cases | `GetTodayDeckStatsUseCase` (today's history of the deck's cards), `GetCardStreakUseCase` (streak of the top card), `ObserveCurrentDayUseCase` (today's date, re-emitted at midnight) |

---

### Deck selector — `Route.DeckSelector` → `DeckSelectorRoute`

Lists all available decks. The user chooses which deck is active in the study session, opens one to edit it, or deletes it by swiping (with a confirmation dialog).

**Layout**

1. **Header** (replaces the shared top bar on this route): "Your routines" overline and "Decks" title. It scrolls with the list.
2. **Deck card**: name, "N cards" and one chip per activity of the deck, in routine order. Chips wrap onto several lines.
3. **Active deck**: highlighted card (tinted background, vivid border) with an **Active** pill with a check. Exactly one deck is active. Tapping the pill does nothing.
4. **Other decks**: outlined card with a muted title and a **Start** button. Start makes that deck the active one and stays on this screen. There are no checkboxes.
5. **Edit**: an "Edit deck" link on every card; tapping anywhere else on the card also opens the editor.
6. **Delete**: swiping a card from start to end asks for confirmation.
7. **Empty state**: deck icon, "No decks yet" and "A deck holds the activities of one routine, each with its own 15-minute timer."
8. **New deck** button floating above the navigation bar. The list leaves room so the last card can scroll clear of it.

**MVI**

| | Class |
|---|---|
| State | `DeckSelectorState` — `loading`, `deckList: List<DeckUi>`, `deckPendingDelete` |
| Intent | `SelectDeck`, `RequestDeleteDeck`, `ConfirmDeleteDeck`, `DismissDeleteDialog` |

---

### Deck creator / editor — `Route.DeckCreator(mode)` → `DeckCreatorRoute`

Form to create or edit a deck. The user enters the name and manages the associated card list (add, delete, reorder with drag-and-drop). `DeckCreatorMode` is `Create` or `Edit(deckId)`. The deck is created in the background as soon as the first card is added, and every subsequent change (name, card selection, reorder) auto-persists — the same behavior in both modes. In `Create` mode there is also a **Save deck** button, so the user has a clear way to finish: it is enabled once the deck has a name and at least one card, saves the name and closes the editor.

**Layout**

1. **Header** (replaces the shared top bar on this route): back button and "Create deck" / "Update deck".
2. **Name field** with a visible "Deck name" label. A blank name is never saved: the deck keeps its last valid name. Leaving the screen right after typing still saves the new name. The name holds at most 30 characters: the field stops accepting more.
3. **Cards section**: a "Cards" overline with "Drag to reorder", then one row per card. Cards in the routine come first, in routine order. Each row shows its position in the list (starting at 1), the card name, a second line with the card description on one line with an ellipsis (nothing when it has none) or "Not in today's routine" when the card is out of the routine, and a check that adds or removes it from the routine.
4. **Rows**: a card in the routine is highlighted (tinted background, vivid border) and has a drag handle; the others have a plain background and cannot be dragged. Tapping a row edits the card; swiping it from start to end asks to delete it.
5. **Empty state** (no cards exist): "No cards yet" with a timer icon.
6. **New card** button floating above the navigation bar, with **Save deck** above it in `Create` mode. The list leaves room so the last row can scroll clear of both.

**MVI**

| | Class |
|---|---|
| State | `DeckCreatorState` — `name`, `deckCard: List<CardUi>`, `cardPendingDelete` |
| Intent | `NameChanged`, `SelectedCard`, `CardCreated`, `RequestDeleteCard`, `ConfirmDeleteCard`, `DismissDeleteDialog`, `Reorder` |

---

### Card creator / editor — `Route.CardCreator(mode)` → `CardCreatorDialogNavRoute`

Modal dialog to create or edit an individual card, shown over the deck editor. The user enters the name and an optional description. `CardCreatorMode` is `Create` or `Edit(cardId)`.

**Layout**

1. Title "New card" / "Edit card".
2. "Activity" field and "Description (optional)" field, each with a visible label. The name holds at most 30 characters and the description at most 300: the fields stop accepting more.
3. Note: "Every card gets a 15-minute timer."
4. **Cancel**, and **Add card** (`Create`) or **Save** (`Edit`), disabled while the name is empty.
5. The content scrolls if it does not fit (small screens, keyboard open).
6. Typed text survives process death (`SavedStateHandle`); in `Edit` mode restored text is kept instead of reloading the card.

**MVI**

| | Class |
|---|---|
| State | `CardCreatorState` — `name`, `description`, `processing` |
| Intent | `NameChanged`, `DescriptionChanged`, `SaveActivity`, `Cancel` |
| Event | `CloseScreen(cardId?)` |

---

### Stats — `Route.Stats` → `StatsRoute`

Shows a **monthly heatmap** (GitHub contribution graph style) with the activity history for a selected card. The user can navigate between months and filter by card. Data comes from `CardHistoryEntity`. Each card appears once in the card filter, even if it belongs to several decks, at the position of its first appearance (routine order). Its heatmap adds up the activity whichever deck it was done with.

**Small screens:** the whole screen scrolls vertically when it does not fit. Every week of the month is fully visible without overlapping another, months of six weeks included, and the Min/Max legend is always reachable above the navigation bar.

**MVI**

| | Class |
|---|---|
| State | `StatsState` — `activityOptions`, `selectedCardId`, `year`, `month`, `heatmapDays`, `hasPreviousData`, `hasNextMonth` |
| Intent | `SelectActivity(cardId)`, `PreviousMonth`, `NextMonth` |

---

### First-run onboarding — contextual hints

A welcome dialog on the first launch, then one-time hints that appear on the screen where each action happens. None of them is a route.

1. **Welcome dialog** (`NavigationRoute`), first launch only. Title and body are centred. The text is encouraging, not technical: the app lets you build a deck with your routine of activities; each task gets a 15-minute timer, but how much effort you put in is up to you. Buttons: **Skip** and **Show me around**.
2. **Hints** are persistent tooltips (`DFHintTooltip`, material3 `TooltipBox` + `RichTooltip`) with a title, a body, and **Skip** / **Got it** actions. Each is shown once, in this order of use:
   1. **Create Deck** — on the Decks tab "New deck" button, after the welcome dialog is dismissed with Show me around.
   2. **Create Card** — on the Deck creator FAB, the first time that screen is open.
   3. **Activate deck** — on the first deck of the Decks list, the first time the list is not empty (i.e. after the first deck is saved): routines are saved here; tap Start on the one you want to do. (The first deck is already auto-activated, so the hint does not say "activate your deck".)
   4. **Swipe card** — on the top card of the Routine screen, the first time a deck's cards are visible: tap play to start the timer; when finished, swipe right to complete, or left to postpone. It never covers the play button, and its buttons stay above the system navigation bar.
3. **Got it**, or tapping outside the tooltip, marks only that hint as seen. Tapping the anchored FAB also marks its hint as seen.
4. **Skip** — on the welcome dialog or on any hint — marks every hint as seen; no more hints appear.
5. Seen flags are persisted per hint in DataStore, so a hint never reappears after rotation, process death, or relaunch.
   Seen flags, the active deck and the persisted timer state live in the `settings` DataStore, which is excluded from Android backup and device transfer, so a reinstall or restore starts clean; Room data (decks, cards, history) is still backed up.
6. All texts exist in English (`values`) and Spanish (`values-es`). There is no replay entry.

Related copy change: the deck and card name placeholders read "e.g. Morning routine" / "e.g. Reading" ("Ej: Rutina matutina" / "Ej: Lectura") and are drawn in a lighter colour so they read as not yet filled in.

| | Class |
|---|---|
| Hint | `OnboardingHint` — `Welcome`, `CreateDeck`, `CreateCard`, `ActivateDeck`, `SwipeCard` |
| Use cases | `ObserveHintSeenUseCase`, `MarkHintSeenUseCase`, `SkipOnboardingUseCase` |
| DataSource | `OnboardingDataSource` (DataStore, one boolean key per hint) |
| State | `DeckSelectorState.showActivateDeckHint`, `CardState.showSwipeHint` |
| Intent | `DismissActivateDeckHint` / `DismissSwipeHint`, `SkipOnboarding` (both screens) |

---

## Localization

1. Supported languages: English (default `values/`, declared as `en-US`), Spanish (`values-es`), French (`values-fr`), German (`values-de`), in every module that ships string resources.
2. Every key in a module's `values/strings.xml` exists in each translated folder with the same format placeholders. `translatable="false"` strings are excluded.
3. Any English region (e.g. `en-US`, `en-GB`, `en-AU`) resolves to the default English strings; there is no regional English override.
4. Regional variants of the other languages (e.g. `fr-CA`, `de-AT`, `es-MX`) resolve to their base language.
5. The `LocaleConfig` is generated by AGP (`generateLocaleConfig`, `res/resources.properties` with `unqualifiedResLocale=en-US`), so the app appears in Android 13+ per-app language settings.
6. Resolution is covered by Robolectric unit tests in `:app` that load strings under each locale qualifier.

---

## Text limits

Deck and card names hold at most 30 characters (`MAX_NAME_LENGTH`); card descriptions at most 300 (`MAX_CARD_DESCRIPTION_LENGTH`). Text saved before the limit existed is kept as it is, and can be shortened but not lengthened.

---

## Key domain models

```kotlin
data class CardDomain(val id: Int, val name: String, val durationMillis: Long,
                      val completedAt: Long?, val postponedAt: Long?, val order: Int?, val description: String? = null)

data class DeckDomain(val id: Int, val name: String, val cards: List<CardDomain>)

data class DailyStatsDomain(val dayStart: Long, val totalSpentMillis: Long, val completedCount: Int)

data class PersistedTimerState(val totalMillis: Long, val remainingMillis: Long,
                               val isRunning: Boolean, val endTimeMillis: Long?)
```

---

## Error handling

`DFResult<Success, DFError>` — typed wrapper in `:domain`. `DFError` is a sealed hierarchy. Use cases always return `DFResult`. ViewModels map errors to `UiText` via helpers in `:core:presentation`.
