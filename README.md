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
- Flat Material 3 cards with zero elevation and reusable animated shimmer skeleton placeholders for provider-backed loading states.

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
- **Tennis, Table Tennis, Darts and Snooker:** distinct sport-aware point, serve/return, scoring/checkout or break-building/potting/safety feature maps, with best-of set/game/leg/frame outcomes.
- **Boxing and MMA:** fighter matchup models. Boxing uses opponent-adjusted punch volume, accuracy/defence, reach and knockdowns; MMA adds takedown, grappling control and submission features. Outputs include win/draw, stoppage/decision splits and expected finish-round estimates.
- **Volleyball:** set-level serve/receive, side-out, attack efficiency, blocks and reception errors; best-of-three/five match, straight-sets, deciding-set and expected-set probabilities.
- **Esports:** game/patch, map-pool, side, roster continuity and recent-form inputs; map, best-of series, sweep, deciding-map and expected-map probabilities.
- **Cycling, Formula 1, Golf, Greyhounds, Horse Racing, Motor Sports, Sailing, Speedway, Trotting and Winter Sports:** full-field Plackett–Luce ranking family with discipline-specific feature weights and entrant-level win/top-place probabilities. Supports fields of 2–40 entrants.
- **Gaelic Sports:** separate Gaelic football/hurling inputs for goals and points per possession, possessions, opponent suppression and set-piece effects; score-point projections and three-way outcomes.
- **Bandy, Handball, Ice Hockey, Floorball, Futsal, Lacrosse and Water Polo:** shared team-sport rate family with scoring opportunities, conversion, opponent suppression, goalkeeper and special-teams inputs. Ice Hockey output is regulation-time only; overtime and shootout settlement are not modelled.

UEFA Champions League uses the Football prediction route. Virtual Sports intentionally remains disabled until its vendor rules, RNG/simulation version and audited historical outcomes can be verified.

Every active sport has a sport-specific input form and prediction output rather than being silently routed through a generic pairwise fallback. Some categories share mathematical model families and hand-designed feature weights; these are **not** 36 independently trained or independently validated professional models. Current model probabilities are uncalibrated research baselines. Model evidence labels describe sample quantity and freshness, not predictive reliability. Successful specialist runs are saved locally with the form inputs, calculated output and timestamp so prior scenarios can be revisited.

The prediction forms do not silently infer missing statistics from AI-generated prose. Use current, comparable, verified data in the form. AI web research is provided alongside the model forms to discover teams, squads, players, recent statistics and public source material; users should verify extracted statistics before using them as model inputs.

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
- Exact-alias-resolved multi-sport history mapping, a local SQLite cache retaining participant roles, numeric provider metrics, freshness and source attribution, and a football-specific history pipeline.
- A Rugby Union history-to-feature adapter consumes licensed 22-entry attack/defence/entries metrics and optional set-piece/discipline/roster adjustments. It does not infer these statistics from scorelines and excludes history that was not available before the selected fixture kickoff.
- Additional sport metric profiles and a strict history-to-feature snapshot adapter are implemented for 33 non-Football, non-Virtual Sports categories. Providers must explicitly normalize the declared keys, units and definitions; missing metrics are rejected, not guessed.
- Local prediction history and verified provider results now have bounded SQLite page queries, with page-size-20 load-more controls in Insights.
- Football history aggregation and feature construction can derive venue-aware expected-goals inputs from eligible completed matches.

**Integration status:** the client, ingestion, mapping and storage foundations are implemented, but live licensed provider access is not activated by default. Actual historical coverage depends on a provider account, valid credentials, contractual display rights and configured competition coverage. Do not assume every fixture is already enriched with provider history.

### Odds and market analysis

- The Odds API v4 integration supports sport-key discovery, current head-to-head odds retrieval and direct Dashboard fixture synchronization.
- The Odds API adapter maps supported event/sport keys, bookmaker markets and timestamped decimal-price observations into the local fixture cache.
- Imported fixture cards can be opened directly in the Prediction Lab; source, retrieval time, competition and participants are retained and displayed.
- Event selection pre-fills participant names only. It does not invent xG, ratings, lineups or other model features; those still require verified historical data or independently checked inputs.
- Event matching is exact; bookmaker quotes are associated with the selected event/market.
- Quote timestamps and stale-data warnings are retained for display.
- No-vig implied probabilities, overround, fair prices, probability edge and expected return per unit stake can be calculated.
- A separate AI public-odds research card searches accessible public pages for match, player, race and tournament quotes. A decimal quote is displayed only when the named selection and price can be matched within retrieved source text; the source page and retrieval time are shown. It is a web-research aid, not a guaranteed live bookmaker feed, and the price must be reconfirmed.
- Full-field events are not reduced to a two-runner head-to-head market. Entrant-level win/top-place probabilities are modelled separately; prices appear only when a public result explicitly contains the matching runner/selection and decimal quote.
- Payout arithmetic supports single, accumulator and equal-stake each-way examples. Dead heats, deductions, voids, taxes, non-runner rules and operator-specific place settlement are not universally modelled.
- Hypothetical gross-return and net-profit calculations are informational only. The app does not place bets.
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
- Football prediction history and settled-outcome evaluation foundations; specialist prediction runs are also stored locally with their form inputs and model outputs.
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

GitHub Actions workflow: [Android CI](.github/workflows/android.yml). It builds the debug APK, runs unit tests, runs Compose navigation and SQLite pagination instrumentation tests on API 30 and API 35 emulators and uploads the APK as a workflow artifact. CI is configured to run for pull requests, pushes to `main` and manual dispatch. [Signed release workflow](.github/workflows/release.yml) is triggered by `v*` tags and requires Android signing secrets; see [release readiness](docs/RELEASE_READINESS.md).

## Current engineering status and next work

Implemented foundations should not be confused with complete production integrations. Remaining work includes:

1. Activate licensed historical providers and verify real competition/date coverage, attribution and app-display permissions.
2. Expand historical feature adapters beyond the initial Football and Rugby Union paths so verified results feed each corresponding engine input.
3. Complete sport-specific history-to-feature adapters so licensed verified results populate each model field rather than relying on manual entry.
4. Build chronological walk-forward backtests per model family and sport; report Brier score, log loss, accuracy, reliability and benchmark comparisons before making performance claims.
5. Validate and improve hand-designed feature weights on representative histories; current baselines are not trained or calibrated.
6. Add provider-backed lineup, injury, team-news and richer live-event integrations where licensed; continue to verify public odds extraction against operator pages.
7. Expand persistence, Compose UI, accessibility, security and device-compatibility tests.
8. Complete physical-device verification. The signed APK/AAB workflow is defined but still requires keystore secrets and a version tag before it can produce a signed release.

## Security and responsible use

- Never commit API keys, gateway tokens or private credentials.
- Keep credentials encrypted at rest and avoid logging authorization headers or secret-bearing prompts.
- Do not embed paid upstream provider keys in a publicly distributed APK when the provider requires server-side protection.
- Respect data-provider licensing, rate limits, attribution and display restrictions.
- Treat all output as informational analysis, not financial advice or a guarantee of a sporting outcome.

See `docs/ROADMAP.md` for planned work and `docs/BETTING_TECHNIQUES.md` for the analysis playbook and market-price methodology.
