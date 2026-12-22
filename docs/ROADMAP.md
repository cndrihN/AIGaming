# AIGaming development roadmap

This roadmap covers the complete 36-category catalogue supplied for the project. A catalogue entry is not counted as a completed prediction engine until it has reliable input data, sport-specific settlement, tests, walk-forward validation and documented calibration.

## Current implementation checkpoint

- Native Android / Jetpack Compose Material 3 foundation, dark/light theme, green accent, min SDK 30 and target SDK 37.
- Ordered 36-category SportRegistry with UEFA Champions League treated as a football competition.
- Football Poisson/xG baseline and venue-adjusted completed-results aggregation components.
- Dedicated Prediction Lab input forms and deterministic baseline routes for all 35 non-Virtual-Sports catalogue entries: Football/UCL, specialist team-score models, combat, volleyball, esports, individual format and full-field racing/tournament model families.
- Virtual Sports remains unavailable pending independently verified vendor rules, RNG/simulation versioning and audited outcomes.
- Team/player discovery, current squad/profile research, player-detail bottom sheets and source-linked recent-news/image lookup through OpenAI-compatible function calling and Brave Search.
- AI public-odds research, per-sport strategy/settlement cards, head-to-head price comparison where provider coverage exists, and full-field entrant probabilities kept separate from two-runner odds feeds.
- Single, accumulator and equal-stake each-way hypothetical payout arithmetic; these tools do not place bets.
- Individual-game analysis playbook for each category.
- No-vig market comparison and expected-return calculation, gated by evidence quality and an explicit model-calibration status. Current app inputs are not independently verified, and the model is not calibration-approved.
- Configurable OpenAI-compatible API settings and encrypted local API-key storage.
- Initial The Odds API v4 H2H adapter, sport-key discovery, encrypted odds-feed credential storage, exact event matching, response-driven bookmaker cards and hypothetical payout calculation.
- Direct Dashboard synchronization from the configured The Odds API sport key into the local timestamped fixture/price cache; imported event cards now open the Prediction Lab and prefill participant names without fabricating model statistics. Current feed coverage and PNG operator availability are not the same thing.
- Added an HTTPS licensed-history gateway client with explicit historical-results and app-display entitlement checks; upstream Sportradar/SportsDataIO credentials remain server-side.
- Added named OpenAI-compatible profiles with independent encrypted credential slots, active-profile selection, profile deletion and migration of the previous single-provider settings.
- Added explicit JSON alias mapping input, licensed history sync controls, canonical event/result ingestion, a local verified football-history cache and a Prediction Lab route that derives venue-adjusted xG through FootballPredictionInputFactory when both teams resolve. Manual xG remains the fallback and unresolved identities are never guessed.
- Added deterministic participant/competition alias resolution using provider IDs and normalized exact aliases; ambiguous and unknown identities are excluded from model identity.
- Added verified finished-event ingestion, canonical event/result persistence and a football mapper that emits only fully resolved scorelines into the existing Poisson history input contract.
- Added a persistent, exact-alias-resolved multi-sport history cache retaining participant roles, numeric provider metrics, competition/season identity, source-update and retrieval timestamps.
- Added a Rugby Union feature adapter using provider-supplied 22-entry attack/defence/entries metrics; it rejects score-only inputs and excludes data that was not available before the selected event kickoff.
- Applied zero elevation to app cards and introduced reusable animated shimmer skeleton states for provider feeds, historical sync, team/player research, odds, currency and AI explanation loading.
- Replaced dedicated third-party FX conversion API dependencies with AI-researched reference quotes, source/effective-date display, local deterministic conversion arithmetic and stale-quote warnings.
- Added editable HTTPS endpoint configuration for The Odds API, plus a Settings section for the AIGaming licensed-history gateway URL and encrypted gateway token. Upstream data-vendor secrets remain server-side.

## Milestones

### M0 — Build and quality gate
- Fix all compile and unit-test regressions, including sparse/zero-scoring football samples.
- Run the complete test suite and publish a debug APK artifact only after all checks pass.
- Add Compose UI tests for the sport selector, playbook expansion, model-ready/pending states, market calculator, provider profile switching and dark/light mode.
- Keep implementation commits directly on `main` as requested; do not describe a build as verified or release-ready until its build and unit-test jobs have passed.

### M1 — Canonical multi-sport event data
- Define canonical event, participant, team, competitor, venue, competition, season, format, market and settlement models.
- Keep sport-specific scoring units and event states; do not force racing, cricket, combat sports or esports into a home/away goal schema.
- Preserve provider IDs, attribution, timestamps, corrections, voids, suspensions and source coverage.
- Add persistent result and odds snapshots plus deduplication and participant/competition alias mapping.

### M2 — Permitted data provider adapters
- Add provider-specific adapters for fixtures, historical results, odds, lineups, injuries, starters, scratches, weather and event conditions where licensed.
- Add adapter contract tests, retry/rate-limit policy, cache freshness and offline states.
- Add provider health and coverage displays. No login bypass, protected-page scraping or access-control evasion.

### M3 — Connect real event selection to the Prediction Lab
- Select an individual event, load matching competition/season history and feature snapshots, and run only a model that supports that event.
- Football historical xG can use its verified competition/season cache. Rugby Union now has a separate adapter for provider-supplied 22-entry metrics; other sports still require their own feature adapters.
- Display source attribution, data freshness, sample sizes, missing inputs, model version and calculation timestamp.
- Persist immutable prediction snapshots and later settle them from verified outcomes.

### M4 — Sport model families, refinement and validation
Baseline model families and input forms are now exposed for all non-Virtual-Sports categories. Their next stage is data-driven refinement, not a claim that they are already professionally trained:
1. Reconcile each team-score model against the sport's actual rules, scoring units, competition format and settlement period; expand Ice Hockey overtime/shootout treatment only when supported by a separate market definition.
2. Split the cricket format baseline into independently evaluated Test, ODI and T20 feature/calibration reports.
3. Validate the Tennis/Table Tennis/Darts/Snooker serve, point, game, leg, frame and format transformations on sport-specific match histories.
4. Refine Boxing/MMA opponent-adjusted striking, grappling, round, weight-class, finish and decision features.
5. Validate field-wide probabilities and paid-place treatment for Cycling, Formula 1, Greyhounds, Horse Racing, Speedway, Trotting, Motor Sports, Winter Sports, Golf and Sailing against actual field sizes and event formats.
6. Calibrate Volleyball set/series and Esports game/patch/map/series estimates separately.
7. Keep Virtual Sports blocked until vendor simulation rules, versioning and independently verifiable outcome history exist.

### M5 — Individual-game techniques and market intelligence
- Extend the current 36-sport playbook with event-specific feature checklists and sport-specific settlement/market rules.
- Compare model probabilities to no-vig market probabilities and compute fair odds, probability edge and expected return per unit stake.
- Only allow a model to become calibration-approved after time-ordered backtests, calibration and sufficient independent samples.
- Add stale-price detection, odds movement history and multi-provider price comparison.
- Do not describe a positive model edge as a recommendation while the model is uncalibrated or evidence is limited.

### M6 — Backtesting, calibration and audit
- Build time-ordered walk-forward backtests with strict separation of training and test periods.
- Report sample count, accuracy where meaningful, Brier score, log loss, calibration curves, drawdown/variance and baseline comparisons.
- Benchmark against no-vig market prices without double-counting odds as independent model evidence.
- Version models, feature pipelines and data snapshots so each historical prediction is reproducible.

### M7 — AI provider and insight layer
- Support multiple named OpenAI-compatible profiles, per-profile API keys/endpoints/models and encrypted credential slots.
- OpenAI-compatible model profiles and read-only background web, recent-news and image-search function calls are implemented for team/player research, currency quotes and public odds research.
- Keep model probabilities and payout arithmetic deterministic; AI must not invent missing data, silently overwrite statistical outputs or manufacture source quotes.
- Add timeouts, failure recovery, prompt/data-injection isolation, source-field provenance and optional provider failover.

### M8 — Release readiness
- Complete Android 30+ device compatibility, accessibility, performance, offline and security testing.
- Raise compile SDK when API 37 is available in the SDK repository; target SDK remains 37.
- Add signed APK/AAB release workflows, provenance/checksums, install tests and upgrade tests.
- Keep the application unreleased until independent review and release gates pass; implementation commits continue directly on `main` as requested.

## Responsible individual-game analysis

The application should evaluate each event and market independently. It should prefer a pass over a weak or unverifiable signal, make price and model uncertainty visible, and never promise winning outcomes. Users should set an entertainment budget and loss limit in advance, never borrow or chase losses, and be free to make no selection. AIGaming does not place bets or calculate a stake instruction.
