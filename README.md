# AIGaming — Multi-Sport Intelligence for Android

AIGaming is a native Android application for sports data exploration, statistical match predictions and odds research across the 36-category sports catalogue defined for this project. It combines deterministic probability models, configurable data-provider connections, bookmaker-price context and optional OpenAI-compatible model assistance.

**Predictions are estimates, not guarantees.** The app is an analysis and tracking tool; it does not place bets or promise winnings.

## Product principles

- **Evidence-led:** retain provider attribution, event/result timestamps, sample counts, data freshness and validation status where supplied.
- **Probability, not certainty:** show probabilities and uncertainty rather than guaranteed outcomes.
- **Deterministic core:** statistical engines calculate the probabilities. AI models can help interpret supplied context but are not allowed to silently replace the engine's output.
- **Configurable integrations:** user-managed endpoints, model IDs and credentials for compatible AI and supported sports-data services.
- **Responsible data access:** use licensed APIs and permitted public sources. Do not bypass bet365 authentication, access controls, geoblocking or robots restrictions.
- **No wagering automation:** no bet placement or bookmaker account automation.

## Android platform

- Kotlin, Jetpack Compose and Material 3.
- Minimum Android SDK: **30**.
- Target Android SDK: **37**.
- CI compile SDK: **36** (targeting API 37 does not require compiling against API 37).
- Java/Kotlin bytecode target: **17**.
- Dark and light appearance with a green accent.
- Dashboard, fixture cards/carousel, refresh interaction, prediction workspace, settings and provider configuration.

## Implemented application capabilities

### Sports catalogue and prediction engines

The ordered registry contains all 36 requested categories:

American Football, Australian Rules, Bandy, Baseball, Basketball, Boxing, Cricket, Cycling, Darts, Esports, Floorball, Football, Formula 1, Futsal, Gaelic Sports, Golf, Greyhounds, Handball, Hockey, Horse Racing, Ice Hockey, Lacrosse, MMA, Motor Sports, Rugby Union, Sailing, Snooker, Speedway, Table Tennis, Tennis, Trotting, UEFA Champions League, Virtual Sports, Volleyball, Water Polo and Winter Sports.

UEFA Champions League is represented as a football competition/category filter rather than a separate sport engine.

Dedicated statistical baselines currently implemented:

- **Football:** Poisson scoreline model with 1X2, totals, both-teams-to-score and likely-scoreline outputs; historical-strength and venue-adjusted expected-goals input pipeline.
- **Basketball:** possession/pace and offensive/defensive efficiency model with projected points, margin and win probability.
- **Baseball:** run-expectancy model with lineup, pitcher, bullpen and park adjustments; score distributions and totals.
- **American Football:** drive-efficiency scoring model with turnovers, special teams, roster and home-field adjustments.
- **Rugby Union:** expected scoring from attacking entries, defensive resistance, set-piece, discipline and home advantage; win/draw/loss and totals.
- **Australian Rules:** scoring-entry, scoring-shot conversion and territory/possession inputs; projected goals, behinds, points and margin.
- **Cricket:** shared format-aware engine for Test, ODI and T20 inputs, including run rates, wickets, toss and weather/overs adjustments.
- **Field Hockey:** shot conversion, goalkeeper, penalty-corner and special-teams inputs with score distributions.
- **Tennis, Table Tennis, Darts and Snooker:** uncertainty-adjusted Elo head-to-head baseline and zero-sum rating update.
- **Bandy, Handball, Ice Hockey, Floorball, Futsal, Lacrosse and Water Polo:** shared configurable team-sport rate baseline with scoring opportunities, conversion, opponent suppression, goalkeeper and special-teams inputs. Ice Hockey output is explicitly regulation-time only; overtime and shootout settlement are not modelled.

These implementations are a mixture of dedicated sport engines and shared model families. They are **not** 36 independently trained or independently validated models. Several catalogue categories currently have analysis playbooks or registry metadata rather than a dedicated statistical engine.

The Prediction Lab now exposes a pairwise scenario workflow for every catalogue entry. Where a dedicated sport engine is not yet connected to the Prediction Lab, the UI uses a clearly labelled shared scenario baseline with sport-specific feature descriptions and configurable rating, recent-form, matchup, condition, sample-size and freshness inputs. This workflow produces **pairwise scenario estimates only**; it does not claim outright race/tournament probabilities, score/set/round projections or production calibration. Virtual Sports intentionally fails closed until audited simulation rules, versioning and sufficient verified history are available.

### Teams, players and background AI web research

- The Teams & Players hub is available for the currently selected sport. It does not require separately configured team or player endpoint paths.
- The active OpenAI-compatible model receives read-only functions for web search, recent-news search and image search. AIGaming executes those calls on background I/O dispatchers and feeds source-linked results back to the model.
- Team results are displayed as cards. Selecting a team can launch a second AI research request for its current squad. Player avatar cards open a Material bottom sheet containing sourced biography details, current/recent statistics, career or season history, availability when explicitly reported, and source-page links.
- The model is instructed to prefer official leagues, clubs and governing bodies, distinguish publication dates from event dates, call out stale or conflicting information, and leave unverified fields blank. AI-extracted profiles are research summaries, not official player registers.
- A Brave Search API key is stored encrypted with Android Keystore and is used only by AIGaming's read-only web and image retrieval functions. The active model key remains separate. The selected model endpoint must support OpenAI Chat Completions tool/function calling.
- Search coverage and portrait availability depend on the web-search plan and indexed sources. The app does not bypass authentication, paywalls, robots restrictions or provider display rights.

### Historical sports data

- Canonical multi-sport event and result data structures.
- Provider-aware local event/result persistence.
- Licensed historical-results gateway client with HTTPS endpoint and bearer-token configuration.
- Coverage checks require an active provider, historical-results and app-display permissions, exact sport/competition coverage and requested date-range coverage.
- Canonical result validation and exact participant/competition alias matching; unresolved names are not silently fuzzy-joined.
- Verified multi-sport history mapping and a football-specific history pipeline.
- Football history aggregation and feature construction can derive venue-aware expected-goals inputs from eligible completed matches.

**Integration status:** the client, ingestion, mapping and storage foundations are implemented, but live licensed provider access is not activated by default. Actual historical coverage depends on a provider account, valid credentials, contractual display rights and configured competition coverage. Do not assume every fixture is already enriched with provider history.

### Odds and market analysis

- The Odds API v4 integration supports sport-key discovery and current head-to-head odds retrieval.
- Event matching is exact; bookmaker quotes are associated with the selected event/market.
- Quote timestamps and stale-data warnings are retained for display.
- No-vig implied probabilities, overround, fair prices, probability edge and expected return per unit stake can be calculated.
- Hypothetical gross-return and net-profit calculations are informational only.
- Bookmaker availability and the user's legal/contractual right to access each operator must be checked independently. PNG operator access is not represented as verified.

### AI and provider configuration

- OpenAI-compatible Chat Completions client.
- Multiple named AI provider profiles with configurable endpoint, model ID, API key, custom API-key header/prefix and active-profile selection.
- Team and player lookup with AI web/news/image-search tool calls and source-linked profiles.
- AI currency quote research with deterministic on-device conversion arithmetic; no currency conversion API integration.
- Connection testing, profile selection and deletion.
- API credentials are encrypted using Android Keystore-backed AES-GCM storage.
- Configurable sports-feed provider profiles and licensed-history gateway settings.
- The Odds API credential settings.
- AI-assisted currency research via the same read-only web-search functions. The AI extracts a sourced reference quote; AIGaming validates the pair/rate and performs the amount calculation locally. No dedicated third-party FX conversion API or FX API key is used.

Upstream paid sports-provider credentials should be managed according to each provider's terms. For production deployments, use a licensed server-side gateway where provider keys must not be distributed in the Android package.

### Analysis, evaluation and currency

- Individual-game analysis playbooks for all 36 catalogue categories, with pre-match checks, relevant factors, market context and no-play conditions.
- Prediction history and settled-outcome evaluation foundations.
- Accuracy and Brier-score reporting.
- Multi-class calibration diagnostics for the shared team-sport baseline, including Brier score, log loss, accuracy and reliability bins.
- Currency converter with web-researched reference rates, source links, retrieved/rate dates, locally calculated results and stale-rate warnings.

Model evaluation utilities do not by themselves establish production accuracy. No claim of professional-grade predictive performance is made: representative licensed datasets, chronological backtests, calibration studies and prospective monitoring are still required.

## Build and test

Requirements: Android Studio or command-line Gradle, JDK 17 and Android SDK platform 36.

Local commands:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

GitHub Actions workflow: [Android CI](.github/workflows/android.yml). It builds the debug APK, runs unit tests and uploads the APK as a workflow artifact. CI is configured to run for pull requests, pushes to `main` and manual dispatch.

## Current engineering status and next work

Implemented foundations should not be confused with complete production integrations. Remaining work includes:

1. Activate licensed historical providers and verify real competition/date coverage, attribution and app-display permissions.
2. Complete sport-specific historical feature adapters so verified results feed the corresponding engine inputs.
3. Add independently designed models for Volleyball, Gaelic Sports, Boxing, MMA, racing disciplines, esports and other currently playbook/registry-only categories.
4. Build chronological walk-forward backtests per sport; report Brier score, log loss, accuracy, calibration and benchmark comparisons.
5. Add provider-backed lineup, injury, team-news and richer live-event integrations where licensed.
6. Complete odds movement and cross-bookmaker comparison workflows.
7. Expand persistence, provider integration, Compose UI, accessibility, security and device-compatibility tests.
8. Complete physical-device verification, release signing and a production release build.

## Security and responsible use

- Never commit API keys, gateway tokens or private credentials.
- Keep credentials encrypted at rest and avoid logging authorization headers or secret-bearing prompts.
- Do not embed paid upstream provider keys in a publicly distributed APK when the provider requires server-side protection.
- Respect data-provider licensing, rate limits, attribution and display restrictions.
- Treat all output as informational analysis, not financial advice or a guarantee of a sporting outcome.

See `docs/ROADMAP.md` for planned work and `docs/BETTING_TECHNIQUES.md` for the analysis playbook and market-price methodology.
