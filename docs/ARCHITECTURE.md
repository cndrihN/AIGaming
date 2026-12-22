# Architecture

## Product architecture
AIGaming is a native Android sports intelligence application. The Android client owns presentation, local history, provider configuration and user privacy. Licensed data providers supply sports facts. Statistical domain models calculate probabilities. OpenAI-compatible models explain supplied evidence; they do not invent data or override statistical probabilities.

## Sport catalogue and model routing
- The dashboard catalogue follows the complete 36-entry category list supplied for bet365, in its supplied order.
- Every category has a stable ID, provider sport code, model family, model approach and primary market metadata in `SportRegistry`.
- UEFA Champions League is represented as a football competition category, not a standalone sport. The current generic fixture-feed contract does not yet support competition filters, so the UI does not pretend that a football feed is UEFA-only.
- Football has a transparent Poisson/xG domain baseline. Tennis, table tennis, darts and snooker have a generic uncertainty-adjusted Elo head-to-head baseline. These are initial model baselines, not calibrated production predictions; they do not yet include sport-specific inputs such as court surface, serve/return, map/leg/frame/round formats, player form or event-level features. Other entries remain model-routing specifications. Each family requires its own feature pipeline, sport-specific settlement rules, provider data, backtesting and calibration before a production readiness claim.

## Layers
- **Presentation:** Jetpack Compose + Material 3 screens for dashboard, fixture details, prediction lab, insights and settings; dark/light themes, green accent, individual-game playbook and odds-comparison UI.
- **Domain:** normalized sports entities, venue-aware football strengths, xG estimates, sport-specific models, game-analysis playbooks, no-vig price comparisons, expected-return calculations, evidence quality and prediction records.
- **Data:** provider profiles, HTTPS clients/adapters, SQLite cache/history, timestamped odds and source provenance.
- **AI integration:** configurable OpenAI-compatible Chat Completions endpoints, model IDs and credential profiles. AI output is an explanation layer, not the source of truth for probabilities.
- **Security:** Android Keystore-backed encryption for credentials; redact authorization headers and never commit keys.
- **Quality:** deterministic unit tests, adapter contract tests, UI/instrumentation tests, historical walk-forward backtests and release signing.

## Prediction pipeline
1. **Ingest:** fetch fixtures, completed results, competition baselines, odds and (where licensed) lineups, injuries and player statistics.
2. **Normalize:** map provider-specific schemas to canonical IDs, competition/season identifiers, UTC timestamps, event status and units.
3. **Validate:** reject duplicate IDs, impossible scores, invalid odds, stale snapshots and mismatched competitions; retain source, retrieval time and original event IDs.
4. **Build features:** compute venue-specific attack/defence rates, recency-weighted form and player availability only when the source supports those fields.
5. **Estimate sport-specific skill:** player-rating categories may use the uncertainty-adjusted Elo head-to-head baseline; it accepts rating uncertainty, sample size and data age. The rating updater is zero-sum and supports draws for rating updates. This baseline does not yet model surface, sets, maps, rounds or sport-specific scoring.\n5a. **Estimate xG:** use competition home/away scoring baselines and shrinkage-adjusted team strengths. Current FootballStrengthEstimator is a transparent baseline, not a trained or calibrated model.
7. **Calculate probabilities:** feed xG into the Poisson scoreline engine. Add separate models for other sports rather than reusing football assumptions.
8. **Benchmark:** remove bookmaker overround before comparing market probabilities. MarketValueAnalyzer calculates fair prices, probability edge and expected return per unit stake. A positive edge remains research-only unless the model has verified walk-forward calibration and evidence is not LIMITED. Never treat odds as independent evidence if the model already consumes the same market data.
9. **Explain:** send only relevant, non-secret, source-labelled evidence and already-calculated probabilities to the configured AI model. Constrain it to explain, not fabricate or alter results.
10. **Record:** persist a timestamped immutable prediction snapshot with model version, feature window, provider provenance and eventual settled outcome.
11. **Evaluate:** use time-ordered walk-forward backtesting, calibration, Brier score, log loss and market baselines. Keep training and evaluation periods separate.

## AI provider contract
- Support OpenAI-compatible /chat/completions endpoints with configurable base URL, model ID, API key, authorization header and prefix.
- Support multiple named profiles, independent encrypted credential slots, connection tests, selection and safe removal.
- Never log credentials, authorization headers or unredacted request bodies.
- Treat model output as untrusted text; do not execute returned content.
- A provider timeout or malformed response must not change statistical probabilities or corrupt prediction history.

## Sports data contract
- Prefer official/licensed APIs and feeds with permission for automated use.
- Provider-specific adapters must map real schemas to canonical models; the normalized demo contract is not a claim of universal API compatibility.
- Preserve provider attribution, IDs, rate limits, source timestamps, retrieval timestamps and coverage limitations.
- Do not bypass bookmaker authentication, bot protections, geographic restrictions or terms. No automated wager placement.

## Release quality gates
- Min SDK 30; requested target SDK 37. Compile SDK remains pinned to the latest SDK package available to CI until API 37 is available from the Android SDK repository.
- Debug build and all unit tests must pass on every PR.
- Add integration/UI tests for persistence, encrypted credentials, provider failures, offline/stale states, refresh and theme behavior.
- Run dependency/security checks; verify no API keys or signing secrets in repository history.
- Produce and install-test a signed release APK and AAB before public release.
- Keep main protected from unreviewed feature work.

## Non-goals
- No guaranteed-win claims or promises of profit.
- No automated bet placement, bankroll execution or bookmaker account access.
- No bypassing access restrictions or scraping behind login.
- No fabricated fixtures, odds, injuries, lineups or historical results.
