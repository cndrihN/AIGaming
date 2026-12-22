# AIGaming development roadmap

This roadmap covers the complete 36-category catalogue supplied for the project. A catalogue entry is not counted as a completed prediction engine until it has reliable input data, sport-specific settlement, tests, walk-forward validation and documented calibration.

## Current implementation checkpoint

- Native Android / Jetpack Compose Material 3 foundation, dark/light theme, green accent, min SDK 30 and target SDK 37.
- Ordered 36-category SportRegistry with UEFA Champions League treated as a football competition.
- Football Poisson/xG baseline and venue-adjusted completed-results aggregation components.
- Generic uncertainty-adjusted Elo head-to-head baseline routed to Tennis, Table Tennis, Darts and Snooker. Sport-specific form, surface, serve/return and format features are still outstanding.
- Prediction Lab exposes model readiness rather than generating arbitrary probabilities for unavailable sports.
- Individual-game analysis playbook for each category.
- No-vig market comparison and expected-return calculation, gated by evidence quality and an explicit model-calibration status. Current app inputs are not independently verified, and the model is not calibration-approved.
- Configurable OpenAI-compatible API settings and encrypted local API-key storage.
- Initial The Odds API v4 H2H adapter, sport-key discovery, encrypted odds-feed credential storage, exact event matching, response-driven bookmaker cards and hypothetical payout calculation. Current feed coverage and PNG operator availability are not the same thing.
- Added an HTTPS licensed-history gateway client with explicit historical-results and app-display entitlement checks; upstream Sportradar/SportsDataIO credentials remain server-side.
- Added named OpenAI-compatible profiles with independent encrypted credential slots, active-profile selection, profile deletion and migration of the previous single-provider settings.
- Added explicit JSON alias mapping input, licensed history sync controls, canonical event/result ingestion, a local verified football-history cache and a Prediction Lab route that derives venue-adjusted xG through FootballPredictionInputFactory when both teams resolve. Manual xG remains the fallback and unresolved identities are never guessed.
- Added deterministic participant/competition alias resolution using provider IDs and normalized exact aliases; ambiguous and unknown identities are excluded from model identity.
- Added verified finished-event ingestion, canonical event/result persistence and a football mapper that emits only fully resolved scorelines into the existing Poisson history input contract.
- Added optional currencyapi.com integration and Settings controls for a configurable HTTPS endpoint, hourly/15-minute/60-second plan cadence, encrypted API-key storage and daily ExchangeRate-API fallback. A paid subscription is not assumed.
- Added editable HTTPS endpoint configuration for The Odds API, plus a Settings section for the AIGaming licensed-history gateway URL and encrypted gateway token. Upstream data-vendor secrets remain server-side.

## Milestones

### M0 — Build and quality gate
- Fix all compile and unit-test regressions, including sparse/zero-scoring football samples.
- Run the complete test suite and publish a debug APK artifact only after all checks pass.
- Add Compose UI tests for the sport selector, playbook expansion, model-ready/pending states, market calculator, provider profile switching and dark/light mode.
- Do not merge the feature PR while CI or artifact verification is failing.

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
- Display source attribution, data freshness, sample sizes, missing inputs, model version and calculation timestamp.
- Persist immutable prediction snapshots and later settle them from verified outcomes.

### M4 — Sport model families, independently validated
Build and evaluate each family separately:
1. Team scoring sports: American Football, Australian Rules, Bandy, Basketball, Floorball, Football, Futsal, Gaelic Sports, Handball, Hockey, Ice Hockey, Lacrosse, Rugby Union, Volleyball and Water Polo. Baseball needs a pitcher/run-environment model; it must not reuse a generic goals model.
2. Cricket: distinct Test, ODI and T20 models, with innings, wickets, overs, toss and resource/condition context.
3. Player contests: Tennis, Table Tennis, Darts and Snooker; add surface, serve/return, point/game/set/frame/leg and format-specific features to the Elo baseline.
4. Combat sports: Boxing and MMA; model opponent-adjusted striking, grappling, style, rounds and finish/decision separately.
5. Racing and motorsports: Cycling, Formula 1, Greyhounds, Horse Racing, Speedway, Trotting, Motor Sports and Winter Sports; model discipline, field size, qualifying/draw/trap, course/track and conditions.
6. Tournament/environmental sports: Golf and Sailing; model field size, course/boat/crew, weather and event format.
7. Esports and Virtual Sports: game/title/patch/map/roster-specific models. Virtual Sports require documented vendor rules, version and independently verified outcome history; do not infer predictable streaks from random outcomes.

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
- Use AI for explanations, source-grounded matchup summaries and natural-language questions only.
- Keep probability generation deterministic and testable; AI must not invent missing data or silently overwrite model outputs.
- Add timeouts, failure recovery, prompt/data-injection isolation and optional provider failover.

### M8 — Release readiness
- Complete Android 30+ device compatibility, accessibility, performance, offline and security testing.
- Raise compile SDK when API 37 is available in the SDK repository; target SDK remains 37.
- Add signed APK/AAB release workflows, provenance/checksums, install tests and upgrade tests.
- Keep the PR separate from main until independent review and release gates pass.

## Responsible individual-game analysis

The application should evaluate each event and market independently. It should prefer a pass over a weak or unverifiable signal, make price and model uncertainty visible, and never promise winning outcomes. Users should set an entertainment budget and loss limit in advance, never borrow or chase losses, and be free to make no selection. AIGaming does not place bets or calculate a stake instruction.
