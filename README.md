# AIGaming — Sports Intelligence for Android

A native Android sports research and prediction companion. AIGaming combines fixture context, odds movement, statistical baselines and configurable OpenAI-compatible models to produce transparent probability estimates—not guarantees.

## Product principles
- Evidence first: show source, timestamp, freshness and missing-data warnings.
- Probability, not certainty: never promise winnings or label a selection guaranteed.
- User control: configurable AI endpoint, API key and model; secrets protected by Android Keystore.
- Responsible data access: use licensed APIs and permitted public sources. Do not bypass bet365 authentication, access controls, geoblocking or robots restrictions.
- No wagering: the app researches and tracks predictions; it does not place bets.

## Android requirements
- Kotlin + Jetpack Compose + Material 3
- Min SDK 30, target SDK 37
- Dark and light themes with green accent
- Adaptive layouts, fixture cards, refresh, bottom navigation and prediction history

## Planned capabilities
1. Fixture dashboard, leagues, sport filters and odds comparison.
2. Prediction markets (1X2, totals, BTTS where data supports them), probability ranges and rationale.
3. OpenAI-compatible chat-completions provider profiles with custom base URL, model and API key.
4. Provider adapters for licensed sports feeds, caching, rate limits and attribution.
5. Backtesting, calibration, tracked outcomes and transparent performance metrics.

## Build
Open in Android Studio with JDK 17+ and Android SDK 37. CI uses a provisioned Gradle installation and runs the debug build and unit tests.

## Security
Never commit API keys or private credentials. User API keys are encrypted with an Android Keystore-backed AES-GCM key. Do not log authorization headers or prompts containing secrets.

See [Architecture](docs/ARCHITECTURE.md), [Provider integration](docs/PROVIDERS.md) and [Responsible predictions](docs/RESPONSIBLE_PREDICTIONS.md).
