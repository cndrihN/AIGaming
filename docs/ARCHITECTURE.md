# Architecture

## Layers
- **Compose presentation:** dashboard, fixture details, predictions, insights and settings.
- **Domain:** sport, competition, fixture, bookmaker quote, market probability and prediction records.
- **Data:** repository interfaces, cache, provider adapters and source metadata.
- **AI integration:** OpenAI-compatible chat-completions client; AI output is an explanation/feature, not the sole source of probabilities.
- **Security:** Android Keystore-backed encryption for API credentials; no secrets in logs, analytics or source control.

## Prediction pipeline
1. Ingest permitted fixture, team, form, injury and odds data.
2. Validate identity, timestamps, coverage and source provenance.
3. Normalize bookmaker odds and remove overround before comparing implied probabilities.
4. Generate a statistical baseline from available historical features.
5. Optionally ask a configured model to explain factors or produce a structured assessment constrained by supplied evidence.
6. Calibrate probabilities against held-out historical results and expose uncertainty.
7. Store a timestamped snapshot and evaluate it when the event settles.

## Non-goals
- No automated bet placement, bankroll execution or bookmaker account access.
- No bypassing access restrictions or scraping behind login.
- No guaranteed-win claims.
