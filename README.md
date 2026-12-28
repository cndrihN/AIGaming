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
- Reusable shimmer skeleton cards appear while AI inference, model discovery and live feeds are loading.
- Automatic refresh of configured fixtures and racecards at app startup and every 15 minutes.
- API-Sports football fixtures, fixture statistics and recent team form.
- API-Sports Rugby scheduled games and recent team form, with league/union classification.
- The Racing API horse-racing free racecards, including horse IDs and runner form fields.
- SportsEdgePro rich greyhound cards with runner declarations, form/rating fields and withdrawn-runner filtering.
- Tavily search enrichment for an individual selected event.
- Jsoup extraction from Tavily result pages only on explicitly allowlisted HTTPS domains when robots.txt permits the path.
- Search-result URLs and published dates are retained as visible prediction provenance.
- AI provider configuration for OpenAI-compatible APIs:
  - Provider display name.
  - HTTPS base endpoint.
  - API key encrypted with Android Keystore.
  - Fetch available model IDs through GET /models.
  - Automatically select the first fetched model, or manually choose one from the fetched model list.
- Card elevation is explicitly capped at 1dp.

## AI prediction integration status

The provider configuration, model discovery, chat-completions inference, sports-data provider adapters and Room-backed automatic prediction cache are implemented. Event snapshots from configured live feeds or the manual form are enriched with provider statistics and (when configured) Tavily search results before being submitted to the selected model. The structured response is validated for required fields and sport-specific market compatibility before being saved and displayed.

Live provider credentials are optional and must be entered by the user in Settings. API-Sports covers football and rugby subject to plan/competition coverage; The Racing API horse search requires Standard and its full horse-results endpoint requires Pro; SportsEdgePro rich greyhound cards require Basic or above. Tavily web search is optional. Scraped pages are only fetched from user-allowlisted HTTPS domains and only when robots.txt permits the path. Site terms may impose additional restrictions; obtain permission where required.

Provider data and search results are attributed in the prediction details, but the app does not independently guarantee that an external source is accurate or complete. Credentials are encrypted with Android Keystore at rest, but API keys embedded in a client app can still be extracted from a compromised or reverse-engineered device. A private backend proxy is recommended for production.

The prediction UI keeps fictional fixtures clearly labelled as previews. No bookmaker integration or calibrated prediction engine is configured; model confidence remains an uncalibrated AI estimate, not historical accuracy.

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
