# Individual-game analysis and betting techniques

AIGaming includes a sport-specific research playbook for every entry in the supplied 36-category list. It is designed to improve the quality of individual event analysis, not to promise winnings or output automatic bets.

## Standard method for one event

1. Confirm the exact event, competition, format, rules, participants and settlement conditions.
2. Use sport-specific statistics and compare opponents at the right level: competition, surface, venue, discipline, game patch, race distance or event format as applicable.
3. Verify material context such as lineups, injuries, starting pitchers/goalkeepers, scratches, weather, travel, rest, roster changes and event conditions.
4. Produce a model probability from an independently tested statistical model. Keep evidence quality separate from probability.
5. Compare the model with the offered decimal price after removing the bookmaker overround. The calculator reports fair market probabilities, model fair odds, probability edge and expected return per unit stake.
6. Pass when data are stale, a key input is missing, the sample is weak, settlement is unclear or the model has not been calibrated.

## Market comparison

For decimal odds (o_i), raw implied probability is (q_i=1/o_i). The overround is (sum_i q_i-1). The proportional no-vig market probability is (q_i/sum_j q_j).

Given a model probability (p_i), the model fair price is (1/p_i) when (p_i>0). Expected return per unit stake is (p_i o_i - 1), before any additional fees or market-specific deductions. This is a comparison metric, not a staking recommendation or proof that the model is correct.

AIGaming currently marks its model inputs as uncalibrated. A positive expected-return number is therefore labelled research-only. Limited evidence takes precedence over any apparent edge.

## Sport-specific analysis methods

The app's `GameAnalysisPlaybook` contains individual checklists for all 36 sport and competition categories. Examples:

- Football: competition/season-adjusted xG, lineups, pressing, set pieces and separate 1X2, totals and BTTS evaluation.
- Basketball: pace and points per possession, rotation/minutes, rest and player availability.
- Baseball: confirmed starting pitcher, bullpen workload, batting order, handedness and park/weather factors.
- Cricket: separate Test/ODI/T20 methods, innings state, wickets, overs, pitch, toss and weather.
- Tennis: surface-adjusted ratings, hold/break rates, serve/return performance, format and fatigue.
- Darts and snooker: opponent-adjusted scoring, checkout/break performance, format length and frame/leg-specific results.
- Boxing and MMA: opponent-adjusted striking, defence, grappling, round format, weight class and replacement/layoff context.
- Horse racing, greyhounds and trotting: track, distance, draw/trap, pace, class, going, start method, scratches and field size.
- Formula 1 and other motorsports: qualifying, long-run pace, circuit fit, tyre/strategy, reliability, penalties and weather.
- Esports: exact game, patch, roster, map pool, draft and LAN/online context.
- Virtual Sports: independently documented provider rules, simulation/version integrity and settlement. Do not treat random short-run streaks as predictive patterns.

## Risk discipline

- Evaluate individual games and markets; do not hide weak legs in accumulators.
- Do not chase losses, increase stakes to recover losses or borrow for betting.
- Set a fixed entertainment budget and loss limit before an event.
- Do not treat a model probability as certainty.
- A no-bet decision is a valid outcome.
- AIGaming does not place bets, promise returns or issue stake instructions.

## Current limitations

The playbook is available for every category, but most sports still need their own connected data providers and validated statistical model. Football and the generic Elo model are initial baselines only. Model calibration approval remains disabled in the app until walk-forward validation and sample thresholds are implemented.
