# AI Sports Predictions

A dark Material Design 3 Android application for five supported sports:

- Horse Racing
- Hound (Greyhound) Racing
- Rugby League
- Rugby Union
- Football (Soccer)

## Current implementation

- Jetpack Compose and Material 3 dark UI.
- Four persistent bottom navigation destinations: Home, Stats, Strategies and Settings.
- Google Material icon set (Material Icons Extended) used for application iconography.
- Featured sports carousel, sports filters and prediction preview cards.
- Prediction details, confidence indicators, strategy panel and expandable analysis sections.
- Sport-aware market selector and filter/sort modal bottom sheets.
- Educational betting strategy library and responsible-play messaging.
- Persistent local app preferences.
- Outcome-only analytics calculation.
- OpenAI-compatible AI inference through POST /chat/completions.
- Event snapshot form for the five supported sports.
- Strict structured JSON response parsing and sport-specific market validation.
- Insufficient-data responses are rejected; no AI result is published on errors.
- Generated AI analysis cards are persisted locally and identify provider, model and data source.
- Reusable shimmer skeleton cards appear while AI inference and model discovery are loading.
- AI provider configuration for OpenAI-compatible APIs:
  - Provider display name.
  - HTTPS base endpoint.
  - API key encrypted with Android Keystore.
  - Fetch available model IDs through GET /models.
  - Automatically select the first fetched model, or manually choose one from the fetched model list.
- Card elevation is explicitly capped at 1dp.

## AI prediction integration status

The provider configuration, model discovery and chat-completions inference pipeline are implemented. Event snapshots are submitted to the configured model, the JSON response is validated (including sport-specific market compatibility), and only successful validated results are stored and displayed. Event data entered into the form is user-supplied and the app does not independently verify source accuracy. A separate live sports feed integration is still required for automatic verified fixture/stat collection.

The prediction UI must not turn sample content into real predictions. Included fixtures are fictional and visibly labelled preview data. No production sports data provider, bookmaker feed, or calibrated prediction engine is configured yet.

Stats remain empty until genuine prediction outcomes are stored. Model confidence is never counted as historical prediction accuracy.

## Build

Requirements: JDK 17 and Android SDK platform 36.

```bash
./gradlew assembleDebug assembleRelease
```

Debug APK:
`app/build/outputs/apk/debug/app-debug.apk`

Release APK:
`app/build/outputs/apk/release/app-release-unsigned.apk`

The GitHub Actions workflow builds APKs only. Unit and instrumentation tests are intentionally not run in this build workflow.

## Package

`com.cndrih.aigaming`
