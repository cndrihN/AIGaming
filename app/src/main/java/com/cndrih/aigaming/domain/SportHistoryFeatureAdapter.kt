package com.cndrih.aigaming.domain

/** Canonical metric contract. Provider-specific mappings and units must be normalized by the licensed gateway. */
data class SportMetricProfile(val sportId: String, val requiredMetricKeys: Set<String>, val description: String) {
    init {
        require(sportId.isNotBlank() && requiredMetricKeys.isNotEmpty())
        require(requiredMetricKeys.all { it.matches(Regex("[a-z][a-z0-9_]{1,63}")) })
    }
}

data class SportHistoryFeatureSample(
    val eventId: String,
    val sportId: String,
    val startsAtEpochMs: Long,
    val participantFeatures: Map<String, Map<String, Double>>,
    val outcomeParticipantId: String?
)

data class ParticipantHistoryFeatureSummary(
    val participantId: String,
    val sampleCount: Int,
    val winCount: Int,
    val winRate: Double?,
    val meanMetrics: Map<String, Double>
)

data class SportHistoryFeatureSnapshot(
    val sportId: String,
    val competitionId: String,
    val seasonId: String,
    val requiredMetricKeys: Set<String>,
    val completeEventCount: Int,
    val backtestEligibleEventCount: Int,
    val latestDataAgeMinutes: Long,
    val events: List<SportHistoryFeatureSample>,
    val participants: List<ParticipantHistoryFeatureSummary>
)

/**
 * Builds sport-specific features from verified, exact-alias-resolved rows.
 * Rows are strictly cutoff-filtered and reduced to one copy per canonical event.
 * Scores alone never satisfy a metric profile.
 */
object SportHistoryFeatureAdapter {
    private val profiles: Map<String, SportMetricProfile> = listOf(
        profile("american-football", "offensive_epa_per_play", "defensive_epa_allowed_per_play", "plays_per_game", "turnovers_per_game"),
        profile("australian-rules", "scoring_shots_per_game", "inside_50s_per_game", "clearances_per_game", "contested_possessions_per_game"),
        profile("bandy", "goals_for_per_game", "goals_against_per_game", "shots_on_goal_per_game"),
        profile("baseball", "runs_created_per_game", "starting_pitcher_era", "bullpen_era", "on_base_plus_slugging"),
        profile("basketball", "offensive_rating", "defensive_rating", "possessions_per_game"),
        profile("boxing", "significant_strikes_landed_per_minute", "significant_strike_accuracy", "takedown_defence", "finish_rate"),
        profile("cricket", "batting_runs_per_innings", "batting_strike_rate", "bowling_economy", "wickets_per_innings"),
        profile("cycling", "normalized_power_wkg", "climbing_power_wkg", "fatigue_index"),
        profile("darts", "three_dart_average", "checkout_percentage", "first_nine_average"),
        profile("esports", "map_win_rate", "round_differential_per_map", "side_adjusted_win_rate", "roster_continuity"),
        profile("floorball", "goals_for_per_game", "goals_against_per_game", "shots_on_goal_per_game", "power_play_conversion"),
        profile("formula-1", "qualifying_gap_seconds", "long_run_pace_seconds", "tyre_degradation_per_lap", "pit_stop_seconds"),
        profile("futsal", "goals_for_per_game", "goals_against_per_game", "shot_conversion_rate", "turnovers_per_game"),
        profile("gaelic-sports", "goals_per_game", "points_per_game", "possessions_per_game", "turnovers_per_game"),
        profile("golf", "strokes_gained_tee_to_green", "strokes_gained_putting", "scoring_average", "driving_accuracy"),
        profile("greyhounds", "sectional_time_seconds", "early_speed_rating", "trap_adjusted_win_rate", "track_time_seconds"),
        profile("handball", "attack_efficiency", "defence_efficiency_allowed", "goalkeeper_save_rate", "turnovers_per_game"),
        profile("hockey", "shots_on_goal_per_game", "penalty_corner_conversion", "goals_for_per_game", "goalkeeper_save_percentage"),
        profile("horse-racing", "speed_rating", "class_rating", "pace_rating", "draw_adjusted_win_rate"),
        profile("ice-hockey", "expected_goals_for_per60", "expected_goals_against_per60", "save_percentage", "special_teams_rate"),
        profile("lacrosse", "offensive_efficiency", "faceoff_win_rate", "shots_on_goal_per_game", "goalkeeper_save_percentage"),
        profile("mma", "significant_strikes_landed_per_minute", "takedown_accuracy", "takedown_defence", "submission_attempts_per_15"),
        profile("motor-sports", "qualifying_gap_seconds", "race_pace_seconds", "reliability_rate", "pit_stop_seconds"),
        profile("rugby-union", "attack_points_per_22_entry", "defence_points_allowed_per_22_entry", "entries_per_match"),
        profile("sailing", "boat_speed_upwind", "boat_speed_downwind", "start_efficiency", "penalty_rate"),
        profile("snooker", "breaks_over_50_per_frame", "pot_success_rate", "safety_success_rate", "long_pot_success_rate"),
        profile("speedway", "heat_points_per_ride", "gate_position_advantage", "track_adjusted_win_rate", "start_reaction_seconds"),
        profile("table-tennis", "points_won_on_serve", "points_won_on_return", "unforced_errors_per_game", "first_attack_win_rate"),
        profile("tennis", "service_points_won", "return_points_won", "break_points_saved_rate", "surface_adjusted_elo"),
        profile("trotting", "sectional_time_seconds", "gait_fault_rate", "start_method_rating", "driver_win_rate"),
        profile("volleyball", "sideout_efficiency", "serve_ace_rate", "block_points_per_set", "opponent_attack_efficiency"),
        profile("water-polo", "goals_per_possession", "exclusion_conversion_rate", "goalkeeper_save_rate", "shots_per_game"),
        profile("winter-sports", "discipline_adjusted_time_seconds", "course_fit_rating", "weather_adjustment_index", "equipment_rating")
    ).associateBy { it.sportId }

    fun supportedSportIds(): Set<String> = profiles.keys

    fun profileFor(sportId: String): SportMetricProfile =
        profiles[sportId] ?: throw IllegalArgumentException(
            "No historical metric adapter exists for $sportId. Football has a dedicated xG adapter; Virtual Sports remains blocked."
        )

    fun build(
        records: List<VerifiedSportHistoryRecord>,
        sportId: String,
        competitionId: String,
        seasonId: String,
        asOfEpochMs: Long,
        minimumCompleteEvents: Int = 1
    ): SportHistoryFeatureSnapshot {
        val profile = profileFor(sportId)
        require(competitionId.isNotBlank() && seasonId.isNotBlank()) {
            "Select one canonical competition and season before building sport features."
        }
        require(asOfEpochMs > 0L && minimumCompleteEvents > 0)
        val qualifying = records.asSequence()
            .filter { it.sportId == sportId }
            .filter { it.canonicalCompetitionId == competitionId && it.seasonId == seasonId }
            .filter {
                it.startsAtEpochMs < asOfEpochMs &&
                    it.sourceUpdatedAtEpochMs < asOfEpochMs &&
                    it.retrievedAtEpochMs < asOfEpochMs &&
                    it.resultObservedAtEpochMs < asOfEpochMs
            }
            .filter { record ->
                record.participants.size >= 2 && record.participants.all { participant ->
                    participant.metrics.keys.containsAll(profile.requiredMetricKeys) &&
                        profile.requiredMetricKeys.all { participant.metrics[it]?.isFinite() == true }
                }
            }
            .groupBy { it.eventId }
            .values
            .map { copies -> copies.maxBy { it.resultObservedAtEpochMs } }
            .sortedBy { it.startsAtEpochMs }
            .toList()

        require(qualifying.size >= minimumCompleteEvents) {
            "Only " + qualifying.size + " complete " + sportId + " history events have the required provider metrics; at least " +
                minimumCompleteEvents + " are required. Missing or unlicensed metrics are not inferred."
        }

        val samples = qualifying.map { record ->
            val features = record.participants.associate { participant ->
                participant.canonicalParticipantId to profile.requiredMetricKeys.associateWith { key ->
                    participant.metrics.getValue(key)
                }
            }
            val winners = record.participants.filter { it.isWinner == true || it.rank == 1 }
                .map { it.canonicalParticipantId }.distinct()
            SportHistoryFeatureSample(
                eventId = record.eventId,
                sportId = sportId,
                startsAtEpochMs = record.startsAtEpochMs,
                participantFeatures = features,
                outcomeParticipantId = winners.singleOrNull()
            )
        }

        val observations = samples.flatMap { sample ->
            sample.participantFeatures.map { (participantId, metrics) ->
                Triple(participantId, metrics, sample.outcomeParticipantId == participantId)
            }
        }
        val summaries = observations.groupBy { it.first }.map { (participantId, rows) ->
            val metricMeans = profile.requiredMetricKeys.associateWith { key ->
                rows.map { it.second.getValue(key) }.average()
            }
            val decisions = samples.count { it.participantFeatures.containsKey(participantId) && it.outcomeParticipantId != null }
            val wins = rows.count { it.third }
            ParticipantHistoryFeatureSummary(
                participantId = participantId,
                sampleCount = rows.size,
                winCount = wins,
                winRate = if (decisions == 0) null else wins.toDouble() / decisions,
                meanMetrics = metricMeans
            )
        }.sortedByDescending { it.sampleCount }

        return SportHistoryFeatureSnapshot(
            sportId = sportId,
            competitionId = competitionId,
            seasonId = seasonId,
            requiredMetricKeys = profile.requiredMetricKeys,
            completeEventCount = samples.size,
            backtestEligibleEventCount = samples.count { it.outcomeParticipantId != null },
            latestDataAgeMinutes = qualifying.minOf { it.ageMinutesAtRetrieval },
            events = samples,
            participants = summaries
        )
    }

    private fun profile(sportId: String, vararg keys: String) =
        SportMetricProfile(sportId, keys.toSet(), "Provider-normalized historical form and performance metrics")
}
