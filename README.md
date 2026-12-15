# Just 15 minutes (DeckFlow)

An Android app for spaced-repetition study built around flashcards. You build decks of activities; each card gets a fixed 15-minute countdown. In a study session the cards come one at a time: swipe right to complete one, swipe left to do it later. A monthly heatmap shows your activity per card.

When the timer ends with the app in the background, the phone vibrates and a notification arrives with the default sound.

Privacy policy: [English](https://dalmuina.github.io/deck_flow/privacy-policy) · [Español](https://dalmuina.github.io/deck_flow/privacy-policy-es)

## Features

- **Routine:** cards ordered by priority, a countdown ring, play/pause and reset, swipe or tap Later / Done, and a streak per card.
- **Decks:** create, edit, reorder by drag and drop, delete by swiping. One deck is active at a time.
- **Stats:** monthly heatmap per card, with month navigation.
- **Onboarding:** a welcome dialog and one-time hints.
- **Languages:** English, Spanish, French and German.

## Stack

Kotlin, Jetpack Compose, Navigation3, Koin, Room, DataStore, Firebase Crashlytics. `minSdk` 26, `targetSdk` 37.

The project is modular (`:app`, `:feature-card`, `:feature-deck`, `:feature-stats`, `:domain`, `:data`, `:di`, `:core:*`) and uses MVI in the presentation layer.

## Build

```
./gradlew assembleDebug       # debug build
./gradlew test                # unit tests
./gradlew ktlintCheck         # lint
```

A release build needs a `keystore.properties` (git-ignored); copy `keystore.properties.template` and fill it in.

## Documentation

| File | Content |
|---|---|
| [`SPEC.md`](SPEC.md) | What the app does: screens, MVI contracts, domain models, error handling |
| [`ARCHITECTURE.md`](ARCHITECTURE.md) | Modules, dependency rules, tech stack, navigation, Room schema |
| [`AGENTS.md`](AGENTS.md) | The AI-assisted workflow: SPEC → PLAN → CODE → REVIEW → COMMIT |
| [`CLAUDE.md`](CLAUDE.md) | Conventions for Claude Code |
| [`HANDOFF.md`](HANDOFF.md) | Current status and open work |
| [`TESTING_LOG.md`](TESTING_LOG.md) | Changes shipped during the closed test |
