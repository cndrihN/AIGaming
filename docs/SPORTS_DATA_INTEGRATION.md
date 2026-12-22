# Historical results contract (next adapter milestone)

The football estimator consumes aggregates, not arbitrary scraped pages. An adapter for completed matches must map each event to:
- stable provider event ID and canonical competition ID;
- season identifier and sport identifier;
- home and away team IDs (names are display labels, not stable identity);
- final home and away scores, event status and kickoff/completion timestamp;
- provider/source name, source update timestamp and retrieval timestamp;
- venue designation and any correction/void status.

Only completed, non-abandoned, non-void matches may contribute to team form. Do not mix competitions or seasons without an explicit model policy. Team aliases and competition IDs must be reconciled before aggregation. Corrected results must be traceable to their source update.

A normalized history endpoint should return a matches array and a source/retrieval timestamp. Provider-specific adapters must validate every row and reject malformed scores, duplicate IDs, unknown statuses and future completion timestamps. Retain the original provider ID and attribution for auditability.

## Football baseline estimator

FootballStrengthEstimator currently uses:
- home-team home-venue goals for and against;
- away-team away-venue goals for and against;
- competition home and away goals-per-match baselines;
- a configurable five-match prior to shrink small samples toward league averages.

The output is expected goals plus sample counts and an evidence-quality label. It does not currently fetch historical results, calculate team aggregates, include recency weighting, account for injuries or calibrate probabilities. Those are separate integration and validation milestones. A low sample or stale data must remain visibly limited evidence.
