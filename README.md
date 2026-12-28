# AI Sports Predictions

A dark Material Design 3 Android application for five supported sports:

- Horse Racing
- Hound (Greyhound) Racing
- Rugby League
- Rugby Union
- Football (Soccer)

## Current implementation

The initial app foundation includes:
- Jetpack Compose and Material 3 dark UI.
- Four persistent bottom navigation destinations: Home, Stats, Strategies and Settings.
- Featured sports carousel, sports filters and prediction preview cards.
- Prediction details, confidence indicators, strategy panel and expandable analysis sections.
- Sport-specific market selector modal bottom sheet.
- Filter/sort bottom sheet and confirmation/notification dialogs.
- Educational betting strategy library and responsible-play messaging.
- Persistent local app preferences.
- Outcome-only analytics calculation with unit tests.
- Android UI tests and GitHub Actions APK build workflow.

## Preview data and provider status

The included event cards are fictional UI fixtures. They are visibly marked as sample/preview content and must not be treated as live fixtures, verified predictions, current odds or betting advice. No production sports data provider, bookmaker feed, or calibrated AI model is configured yet.

The Stats screen deliberately shows empty/awaiting states until real prediction outcomes are stored. Confidence values are never used as historical accuracy.

## Build

Requirements: JDK 17 and Android SDK platform 36.

```bash
./gradlew testDebugUnitTest assembleDebug
```

Debug APK output:
`app/build/outputs/apk/debug/app-debug.apk`

## CI

Pushes and pull requests to `main` run unit tests and create a debug APK artifact. An Android emulator job runs the Compose instrumentation tests.

## Package

`com.cndrih.aigaming`
