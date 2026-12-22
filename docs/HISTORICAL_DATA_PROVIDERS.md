# Licensed historical sports data integration

## Provider selection

AIGaming uses a provider-neutral Android contract backed by an AIGaming server gateway. Do not place Sportradar or SportsDataIO production credentials in the Android APK.

- **Sportradar** is the preferred evaluation candidate for broad coverage: its public product material describes 80+ sports and 500+ leagues. General Sport APIs cover soccer, tennis, cricket, handball, global basketball and more; coverage varies by competition and must be checked in its Coverage Matrix. It offers a 30-day trial for eligible self-service products. Production pricing and data-display rights are contract-specific; request a quote and confirm each sport/competition and historical depth.
- **SportsDataIO** is a second candidate for US league depth. Its developer material describes 10+ years of historical data via its Vault, with historical access requiring sales-enabled access. Its trial uses scrambled data; production keys are supplied after evaluation.
- These are provider candidates, not active subscriptions. No production API key or licence is assumed.

Official references:
- Sportradar product overview: https://sportradar.com/media-tech/data-content/sports-data-api/
- Sportradar API architecture and B2B proxy requirement: https://developer.sportradar.com/getting-started/docs/how-our-apis-work
- Sportradar sport/league coverage model: https://developer.sportradar.com/getting-started/docs/league-specific-vs-general-sport
- SportsDataIO historical Vault: https://sportsdata.io/developers
- SportsDataIO API access and trials: https://sportsdata.io/developers/apis

## Gateway contract

Android calls an HTTPS AIGaming-owned gateway:

`GET /v1/historical-results?sportId=football&competitionId=...&seasonId=...&from=...&to=...`

Authentication is a gateway bearer token stored in Android Keystore-backed `SecureApiKeyStore`. The gateway, not the APK, holds vendor credentials and enforces upstream entitlements, quotas, attribution, retention and display rights.

Required response shape:

```json
{
  "providerId": "sportradar",
  "retrievedAtEpochMs": 1790000000000,
  "license": {
    "reference": "contract-or-entitlement-reference",
    "historicalResults": true,
    "appDisplay": true
  },
  "coverage": {
    "active": true,
    "sportId": "football",
    "competitionIds": ["competition-id"],
    "fromEpochMs": 1780000000000,
    "toEpochMs": 1800000000000,
    "historicalResults": true,
    "appDisplay": true
  },
  "events": [{
    "event": {
      "eventId": "canonical-event-id",
      "providerEventId": "upstream-event-id",
      "sportId": "football",
      "competitionId": "competition-id",
      "seasonId": "season-id",
      "eventName": "Home v Away",
      "startsAtEpochMs": 1790000000000,
      "status": "FINISHED",
      "sourceUpdatedAtEpochMs": 1790000000000,
      "participants": [{
        "participantId": "canonical-participant-id",
        "name": "Home",
        "role": "home",
        "providerIds": {"sportradar": "sr:competitor:123"}
      }, {
        "participantId": "canonical-away-id",
        "name": "Away",
        "role": "away",
        "providerIds": {"sportradar": "sr:competitor:456"}
      }]
    },
    "result": {
      "resultId": "result-version-id",
      "status": "FINISHED",
      "observedAtEpochMs": 1790000000000,
      "participants": [{
        "participantId": "canonical-participant-id",
        "score": "28",
        "isWinner": true,
        "metrics": {
          "attack_points_per_22_entry": 4.8,
          "defence_points_allowed_per_22_entry": 3.1,
          "entries_per_match": 10.2,
          "set_piece_points_adjustment": 1.0,
          "discipline_points_adjustment": -0.5,
          "roster_points_adjustment": 0.8
        }
      }, {
        "participantId": "canonical-away-id",
        "score": "21",
        "isWinner": false,
        "metrics": {
          "attack_points_per_22_entry": 4.2,
          "defence_points_allowed_per_22_entry": 4.8,
          "entries_per_match": 9.6
        }
      }]
    }
  }]
}
```

Only finished events and finished results are admitted to the historical snapshot. Result participants must belong to the event. Event participant roles must identify home/away sides for team-sport adapters; roles are never inferred from array order. Each result participant may include a `metrics` object containing finite numeric values. Metric keys and units must be defined by the provider adapter and preserved without unit conversion or guesswork. Invalid or incomplete records are rejected. The gateway must only assert licence flags when the active contract actually grants those rights. The Android client also requires an active coverage object that explicitly includes the requested sport, competition and complete requested date range, with both historical-results and in-app-display rights. Missing or partial coverage fails closed. For Rugby Union model input, the gateway must supply the per-participant 22-entry metrics documented below and must set event participant roles to `home` and `away`; scoreline-only history can be stored but cannot populate Rugby Union feature fields.

## Alias matching

Participant and competition aliases are exact after Unicode/diacritic, case and punctuation normalization. Provider IDs take precedence. Ambiguous names are not auto-merged and unmatched names remain unresolved for review. No fuzzy matching is used for model identity because a false merge contaminates historical features.

## Prediction pipeline

1. Gateway fetches licensed historical results and records provider IDs, licence reference, retrieval timestamp and upstream update timestamp.
2. Normalize provider participants and competition IDs through the alias registry.
3. Reject unresolved or ambiguous identities from model feature aggregation.
4. Persist source-attributed event/result snapshots.
5. Preserve provider-verified events/results in the canonical event store. Exact participant and competition alias resolution creates freshness-stamped multi-sport records retaining participant role, provider metrics, competition/season identity and source provenance.
6. Feed only verified, finished football matches into the existing competition/season/venue-aware Poisson history aggregator.
7. Rugby Union can build model inputs only when the gateway supplies `attack_points_per_22_entry`, `defence_points_allowed_per_22_entry` and `entries_per_match` for role-matched participants. Optional set-piece, discipline and roster adjustments are accepted. Missing values are not inferred from final scores, and history unavailable before the selected fixture kickoff is excluded.
8. Other sport families now have canonical required-metric profiles and a generic validated feature-snapshot adapter. These profiles are contracts for gateway normalization, not proof that a named provider publishes those exact metrics. Every adapter requires all declared fields for both participants. They still need provider-by-provider mapping/unit verification, settlement logic and connection to each specialist prediction engine; a generic feature snapshot is not itself a calibrated model.
9. Save the exact event IDs and source snapshot used by each prediction for reproducibility.

## Sport metric normalization contract

The Android feature adapter currently requires these normalized numeric keys for a complete event. The gateway is responsible for documenting each source field, denominator, period, unit, sign convention, participant role and conversion. A metric must be omitted when the licensed source does not publish a defensible equivalent. Do not substitute a similarly named statistic without a reviewed mapping.

| Sport ID | Required normalized metric keys |
|---|---|
| american-football | `offensive_epa_per_play`, `defensive_epa_allowed_per_play`, `plays_per_game`, `turnovers_per_game` |
| australian-rules | `scoring_shots_per_game`, `inside_50s_per_game`, `clearances_per_game`, `contested_possessions_per_game` |
| bandy | `goals_for_per_game`, `goals_against_per_game`, `shots_on_goal_per_game` |
| baseball | `runs_created_per_game`, `starting_pitcher_era`, `bullpen_era`, `on_base_plus_slugging` |
| basketball | `offensive_rating`, `defensive_rating`, `possessions_per_game` |
| boxing | `significant_strikes_landed_per_minute`, `significant_strike_accuracy`, `takedown_defence`, `finish_rate` |
| cricket | `batting_runs_per_innings`, `batting_strike_rate`, `bowling_economy`, `wickets_per_innings` |
| cycling | `normalized_power_wkg`, `climbing_power_wkg`, `fatigue_index` |
| darts | `three_dart_average`, `checkout_percentage`, `first_nine_average` |
| esports | `map_win_rate`, `round_differential_per_map`, `side_adjusted_win_rate`, `roster_continuity` |
| floorball | `goals_for_per_game`, `goals_against_per_game`, `shots_on_goal_per_game`, `power_play_conversion` |
| formula-1 | `qualifying_gap_seconds`, `long_run_pace_seconds`, `tyre_degradation_per_lap`, `pit_stop_seconds` |
| futsal | `goals_for_per_game`, `goals_against_per_game`, `shot_conversion_rate`, `turnovers_per_game` |
| gaelic-sports | `goals_per_game`, `points_per_game`, `possessions_per_game`, `turnovers_per_game` |
| golf | `strokes_gained_tee_to_green`, `strokes_gained_putting`, `scoring_average`, `driving_accuracy` |
| greyhounds | `sectional_time_seconds`, `early_speed_rating`, `trap_adjusted_win_rate`, `track_time_seconds` |
| handball | `attack_efficiency`, `defence_efficiency_allowed`, `goalkeeper_save_rate`, `turnovers_per_game` |
| hockey | `shots_on_goal_per_game`, `penalty_corner_conversion`, `goals_for_per_game`, `goalkeeper_save_percentage` |
| horse-racing | `speed_rating`, `class_rating`, `pace_rating`, `draw_adjusted_win_rate` |
| ice-hockey | `expected_goals_for_per60`, `expected_goals_against_per60`, `save_percentage`, `special_teams_rate` |
| lacrosse | `offensive_efficiency`, `faceoff_win_rate`, `shots_on_goal_per_game`, `goalkeeper_save_percentage` |
| mma | `significant_strikes_landed_per_minute`, `takedown_accuracy`, `takedown_defence`, `submission_attempts_per_15` |
| motor-sports | `qualifying_gap_seconds`, `race_pace_seconds`, `reliability_rate`, `pit_stop_seconds` |
| rugby-union | `attack_points_per_22_entry`, `defence_points_allowed_per_22_entry`, `entries_per_match` |
| sailing | `boat_speed_upwind`, `boat_speed_downwind`, `start_efficiency`, `penalty_rate` |
| snooker | `breaks_over_50_per_frame`, `pot_success_rate`, `safety_success_rate`, `long_pot_success_rate` |
| speedway | `heat_points_per_ride`, `gate_position_advantage`, `track_adjusted_win_rate`, `start_reaction_seconds` |
| table-tennis | `points_won_on_serve`, `points_won_on_return`, `unforced_errors_per_game`, `first_attack_win_rate` |
| tennis | `service_points_won`, `return_points_won`, `break_points_saved_rate`, `surface_adjusted_elo` |
| trotting | `sectional_time_seconds`, `gait_fault_rate`, `start_method_rating`, `driver_win_rate` |
| volleyball | `sideout_efficiency`, `serve_ace_rate`, `block_points_per_set`, `opponent_attack_efficiency` |
| water-polo | `goals_per_possession`, `exclusion_conversion_rate`, `goalkeeper_save_rate`, `shots_per_game` |
| winter-sports | `discipline_adjusted_time_seconds`, `course_fit_rating`, `weather_adjustment_index`, `equipment_rating` |

Football remains on its dedicated xG feature pipeline. Virtual Sports remains blocked. These 33 profiles are metric contracts only: they do not assert that any selected provider supplies the metrics, and do not certify a model as trained or calibrated.

The generic walk-forward evaluation interface evaluates one sport at a time, excludes equal-kickoff and future events from prior training, and reports accuracy, multiclass Brier score, log loss and top-prediction reliability bins/ECE. Temperature scaling is fit through a separate calibration-observation API with a minimum sample count. The runner must be supplied a sport-specific probability-model implementation; no real sport's production backtest or calibration is claimed complete merely because the utility exists.

## Operational controls

- Check per-competition coverage and historical depth before enabling a sport.
- Respect provider cache headers, polling quotas, backfill limits and attribution terms.
- Do not infer missing scores, participant identities, lineups, or historical stats.
- Do not scrape behind authentication or bypass bot/geographic restrictions.
- No provider is marked active until production credentials and display/retention rights are verified.
