# Prediction engine v1

AIGaming currently implements an independent Poisson scoring baseline. It accepts expected-goal estimates for the home and away sides and calculates a score probability grid. From that grid it derives home/draw/away probabilities, over 2.5 goals, both-teams-to-score and the three most likely exact scorelines.

## Important input contract
Expected goals are inputs, not data gathered or verified by this engine. The engine does not infer xG from standings, recent form, lineups, injuries, venue, weather or bookmaker prices. Until those provider pipelines are built and validated, the app calls this an illustrative xG scenario and assigns LIMITED evidence quality to manually entered inputs.

## Statistical assumptions
The baseline assumes independent Poisson goal counts with constant expected-goal rates for both teams. The 20+ goals bucket captures the tiny remaining tail probability. This is a simple reference model, not a fully calibrated match forecasting model. Correlated scoring, red cards, match state, team-strength uncertainty and league-specific effects are not modelled.

## Evidence quality vs outcome probability
- Outcome probability describes the model's calculated likelihood.
- Evidence quality describes the quantity and freshness of the supplied sample metadata.
- Neither label guarantees predictive accuracy or future performance.

## Evaluation
Every generated scenario can be stored locally with its inputs and timestamp. Users can mark the final result as home win, draw or away win. The performance summary uses settled records only and reports sample count, accuracy and a multiclass Brier score. The database is local to the device; no results are uploaded.
