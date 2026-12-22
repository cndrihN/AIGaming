# Multi-sport historical results and provider contract

Historical results ingestion must map each event to a canonical sport-specific event contract. At minimum, every record must include:
- stable provider event ID, canonical sport ID and canonical competition ID;
- season identifier and sport identifier;
- home and away team IDs (names are display labels, not stable identity);
- final home and away scores, event status and kickoff/completion timestamp;
- provider/source name, source update timestamp and retrieval timestamp;
- venue designation and any correction/void status.

Only completed, non-abandoned, non-void matches may contribute to team form. Do not mix competitions or seasons without an explicit model policy. Team aliases and competition IDs must be reconciled before aggregation. Corrected results must be traceable to their source update.

A normalized history endpoint should return a matches array and source/retrieval timestamp. Provider-specific adapters must validate every row and reject malformed scores, duplicate IDs, unknown statuses and future completion timestamps. Retain the original provider ID and attribution for auditability.

## Sport-specific ingestion requirements

Do not force every sport into football's home/away goals schema. Preserve sport-specific participants, event format, scoring units, markets and settlement rules. Examples include innings and overs for cricket, sets/games for tennis, frames for snooker, rounds for combat sports, heats and traps for racing, stages for cycling, maps for esports and qualifying/race sessions for motor sports. Every adapter must document provider coverage, source attribution, update cadence and correction rules.

The `SportRegistry` currently provides the ordered category list and model-family metadata. It is a routing catalogue, not a completed adapter or prediction model for every category. UEFA Champions League uses the football sport ID with a competition identifier.

## Implemented football domain pipeline

- HistoricalFootballMatch represents a canonical completed result with provider event ID, competition, season, stable team IDs, final score, status and timestamps.
- FootballHistoryAggregator filters to completed matches in the requested competition/season and as-of time, rejects duplicate provider event IDs, then builds league home/away scoring baselines and team venue splits.
- FootballStrengthEstimator uses home-team home-venue goals for/against and away-team away-venue goals for/against, with a configurable five-match prior that shrinks small samples toward league averages.
- FootballPredictionInputFactory connects a selected fixture's canonical team IDs to those aggregates and produces the existing PredictionInput for the Poisson engine. Missing venue history is rejected, never guessed.

The above are pure domain components with unit tests. A provider history adapter, persistent historical-results store, canonical team alias resolver and UI workflow to select a fixture and sync the required competition history are not yet implemented. The estimator does not include recency weighting, injuries, lineups or probability calibration. A low sample or stale data must remain visibly limited evidence.
