# AIGaming — Sports Intelligence for Android

A native Android multi-sport research and prediction companion covering the complete 36-category bet365 list supplied for this project. AIGaming combines permitted sports-data feeds, transparent statistical baselines, odds context and configurable OpenAI-compatible models to produce probability estimates—not guarantees.

## Product principles
- Evidence first: display source, timestamps, freshness, sample sizes and missing-data warnings.
- Probability, not certainty: never promise winnings or label a selection guaranteed.
- Statistical integrity: calculate probabilities in deterministic domain models; AI explains supplied evidence and cannot change the underlying probabilities.
- User control: configurable AI endpoints, model IDs and API keys; credentials protected with Android Keystore-backed encryption.
- Responsible data access: use licensed APIs and permitted public sources. Do not bypass bet365 authentication, access controls, geoblocking or robots restrictions.
- No wagering: the app researches and tracks predictions; it does not place bets.

## Android requirements
- Kotlin, Jetpack Compose and Material 3.
- Min SDK 30; target SDK 37.
- Dark and light themes with green accent.
- Adaptive layouts, fixture cards, auto carousel, refresh, bottom navigation, prediction history and provider settings.

## Implemented foundation
- Fixture dashboard with clearly labelled demo fixtures and configurable normalized sports-feed profiles.
- Local fixture/odds cache and prediction history.
- Ordered 36-category SportRegistry with sport-specific model-family routing, market metadata and explicit implementation readiness. UEFA Champions League is a football competition filter.
- Poisson football scoreline baseline for 1X2, totals, BTTS and likely scorelines.
- Uncertainty-adjusted Elo head-to-head baseline and zero-sum Elo rating updater, routed to tennis, table tennis, darts and snooker.
- HistoricalFootballMatch, FootballHistoryAggregator, FootballStrengthEstimator and FootballPredictionInputFactory: a pure, tested domain pipeline from completed results to venue-specific xG and Poisson input.
- OpenAI-compatible Chat Completions client and encrypted API-key storage.
- Settled-outcome accuracy and Brier score reporting.
- Sport-specific individual-game analysis playbooks covering all 36 categories, including pre-match checks, market approaches, live-game context and no-play conditions.
- No-vig market comparison with fair prices, probability edge and expected return per unit stake; uncalibrated/limited-evidence models are explicitly restricted to research-only analysis.
- The Odds API v4 adapter for active sport keys and current H2H prices, encrypted API-key settings, exact event matching, bookmaker site icons/homepage links, and per-platform hypothetical gross-return/net-profit calculations.
- Bookmaker quote cards only show operators returned for the exact selected event and market; quote timestamps and stale warnings are displayed. PNG operator access/authorization remains unverified and the app never places a wager.

Historical results ingestion from providers, persistence, team alias mapping, fixture-to-Prediction-Lab UI wiring, recency weighting and backtesting remain integration milestones. The app must not imply historical data are already connected to the dashboard.

## Remaining major milestones
1. Fix and keep CI green; add persistence, provider and Compose UI integration tests.
2. Licensed historical results adapters, persistent match store, canonical team aliases and competition/season mapping.
3. Fixture selection workflow that syncs relevant history and automatically generates xG from the tested domain pipeline.
4. Walk-forward backtesting, calibration, log loss and bookmaker-implied benchmarks.
5. Provider-specific licensed adapters for fixtures, results, odds, lineups and injuries.
6. Implement independently validated sport-specific models for all registry categories. The current registry describes model families and feature approaches; football and a generic two-outcome Elo baseline (for tennis, table tennis, darts and snooker) are implemented as domain baselines. Neither means provider data, sport-specific features or production calibration are complete.
7. Odds movement, cross-bookmaker comparison and market-value analysis.
8. Multiple named AI provider profiles, selection, connection testing and failover.
9. Live match centre, event updates and user-configurable notifications.
10. Advanced analytics, favourites, watchlists and competition/team filters.
11. Security, accessibility, performance, device compatibility and release-signing validation.

## Build
Open in Android Studio with JDK 17+ and Android SDK. CI currently compiles against SDK 36 while targeting API 37; compile SDK should be raised when API 37 is available in the SDK repository.

## Security
Never commit API keys or private credentials. User API keys are encrypted with an Android Keystore-backed AES-GCM key. Do not log authorization headers or prompts containing secrets.

See `docs/ROADMAP.md` for milestones and `docs/BETTING_TECHNIQUES.md` for the individual-game analysis playbook and price-evaluation method, alongside Architecture, Sports Data Integration, Providers and Responsible Predictions.
