# Prediction engine baselines

AIGaming currently has two transparent statistical domain baselines plus an individual-game analysis and odds-comparison layer. All are deterministic calculations over explicitly supplied inputs. Neither model is a claim of production-calibrated accuracy.

## Football: Poisson xG

The football engine accepts home and away expected-goal estimates and calculates a score probability grid. It derives home/draw/away probabilities, over 2.5 goals, both-teams-to-score and the three most likely exact scorelines.

The venue-adjusted football history pipeline can aggregate completed results from one competition and season, shrink team venue scoring rates toward league baselines, and create xG inputs. Provider ingestion, persistent historical-result storage, aliases, fixture workflow, recency weighting and calibration are not yet connected.

The Poisson model assumes independent goal counts with constant expected-goal rates. It does not account for correlated scoring, red cards, match state, lineups, injury reports or team-strength uncertainty in the score distribution.

## Player versus player: uncertainty-adjusted Elo

The generic head-to-head Elo baseline is currently routed only to Tennis, Table Tennis, Darts and Snooker. It accepts two participant names, rating snapshots, rating deviations, rated-match sample counts, data age and an optional context adjustment for participant A.

The predicted participant-A win probability is:

`P(A) = 1 / (1 + 10^(-d / s))`

where `d = ratingA + contextAdvantage - ratingB` and `s = sqrt(ratingScale^2 + deviationA^2 + deviationB^2)`. The participant-B probability is the complement.

The rating updater uses the conventional Elo expected score and a configurable K-factor. A settled win, loss or draw changes the two ratings by equal and opposite amounts.

This is a generic two-outcome baseline. It does not yet include sport-specific surface, serve/return, point, leg, frame, set, match-format, fatigue, event conditions or player-form features. The app's manual Elo scenario is not yet stored in prediction history. Ratings entered by the user are not independently verified.

## Individual-game techniques and odds comparison

`GameAnalysisPlaybook` contains a sport-specific analysis profile for every registry category. Each profile describes matchup factors, pre-match checks, relevant market distinctions, in-play context and pass/no-play conditions. The Prediction Lab displays the profile for the selected category. Global rules prioritize event verification, no-vig price comparison, stale-price checks, missing-data warnings, fixed entertainment budgets and never chasing losses.

`MarketValueAnalyzer` compares a complete mutually exclusive market with model probabilities. It removes proportional overround, reports the no-vig market probability, probability edge, model fair odds and expected return per unit stake (`p × decimalOdds − 1`). It supports two-way and three-way markets. A model marked uncalibrated remains `MODEL_NOT_CALIBRATED`; LIMITED evidence has higher priority and remains `LIMITED_EVIDENCE`. A positive expected-return figure is not a betting recommendation.

## Explicit support boundaries

- Only a model marked with an implemented baseline in `SportRegistry` can be called through `SportPredictionRouter`.
- Unsupported categories do not get fallback probabilities from an unrelated sport model.
- UEFA Champions League is a football competition category; it is not routed as an independent sport.
- Probability describes a model output. Evidence quality describes supplied sample size, rating uncertainty and freshness. Neither guarantees predictive accuracy.
- OpenAI-compatible models may explain calculated evidence, but they cannot fabricate data or change statistical probabilities.

## Evaluation requirements

Before a model can be considered production-ready, each sport needs reliable source data, sport-specific event and market settlement, time-ordered walk-forward backtests, calibration curves, Brier score/log loss, sufficient sample-size reporting, model-version tracking and comparison against an appropriate market baseline. Training and evaluation periods must remain separate.
