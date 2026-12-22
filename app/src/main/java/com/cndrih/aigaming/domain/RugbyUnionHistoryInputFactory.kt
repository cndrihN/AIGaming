package com.cndrih.aigaming.domain

/** Input generated only from verified, alias-resolved Rugby Union participant metrics. */
data class RugbyUnionHistoryInputSnapshot(
    val input: RugbyUnionPredictionInput,
    val competitionId: String,
    val seasonId: String,
    val historicalEventsUsed: Int,
    val latestSourceUpdatedAtEpochMs: Long,
    val latestRetrievedAtEpochMs: Long
)

object RugbyUnionHistoryInputFactory {
    private data class TeamSample(
        val record: VerifiedSportHistoryRecord,
        val metrics: Map<String, Double>
    )

    fun create(
        homeTeamId: String,
        awayTeamId: String,
        homeTeamName: String,
        awayTeamName: String,
        records: List<VerifiedSportHistoryRecord>,
        asOfEpochMs: Long,
        competitionId: String? = null,
        seasonId: String? = null,
        eventStartAtEpochMs: Long? = null
    ): RugbyUnionHistoryInputSnapshot {
        require(homeTeamId.isNotBlank() && awayTeamId.isNotBlank() && homeTeamId != awayTeamId) {
            "Distinct canonical home and away team IDs are required."
        }
        require(homeTeamName.isNotBlank() && awayTeamName.isNotBlank()) {
            "Home and away team names are required."
        }
        require(asOfEpochMs > 0L) { "Prediction reference timestamp is required." }
        require(eventStartAtEpochMs == null || eventStartAtEpochMs > 0L) {
            "Selected fixture kickoff timestamp is invalid."
        }

        val cutoff = eventStartAtEpochMs ?: asOfEpochMs
        val rugbyRecords = records.filter {
            it.sportId == "rugby-union" &&
                it.startsAtEpochMs < cutoff &&
                it.sourceUpdatedAtEpochMs < cutoff &&
                it.retrievedAtEpochMs < cutoff &&
                it.canonicalCompetitionId != null &&
                it.seasonId != null
        }
        require(rugbyRecords.isNotEmpty()) {
            "No verified Rugby Union history before the selected fixture kickoff is cached yet."
        }
        val groups = rugbyRecords.map { it.canonicalCompetitionId to it.seasonId }.distinct()
        val chosenGroup = when {
            competitionId != null && seasonId != null -> competitionId to seasonId
            groups.size == 1 -> groups.single()
            else -> throw IllegalArgumentException(
                "Select a single canonical Rugby Union competition and season before using its history."
            )
        }
        require(!chosenGroup.first.isNullOrBlank() && !chosenGroup.second.isNullOrBlank()) {
            "Rugby Union history must resolve to a canonical competition and season."
        }

        val scoped = rugbyRecords.filter {
            it.canonicalCompetitionId == chosenGroup.first && it.seasonId == chosenGroup.second
        }.distinctBy { it.providerId + ":" + it.providerEventId }

        fun samples(teamId: String): List<TeamSample> =
            scoped.mapNotNull { record ->
                // Include the team's verified games at either venue; the selected fixture alone
                // defines which team occupies the home/away model input.
                val participant = record.participants.singleOrNull {
                    it.canonicalParticipantId == teamId
                } ?: return@mapNotNull null
                val required = listOf(
                    "attack_points_per_22_entry",
                    "defence_points_allowed_per_22_entry",
                    "entries_per_match"
                )
                if (!required.all { key -> participant.metrics[key]?.isFinite() == true }) return@mapNotNull null
                val attack = participant.metrics.getValue("attack_points_per_22_entry")
                val defence = participant.metrics.getValue("defence_points_allowed_per_22_entry")
                val entries = participant.metrics.getValue("entries_per_match")
                if (attack !in 0.0..15.0 || defence !in 0.0..15.0 || entries !in 2.0..20.0) return@mapNotNull null
                TeamSample(record, participant.metrics)
            }

        val homeSamples = samples(homeTeamId)
        val awaySamples = samples(awayTeamId)
        require(homeSamples.isNotEmpty()) {
            "No complete licensed home-role 22-entry metrics are available for $homeTeamName."
        }
        require(awaySamples.isNotEmpty()) {
            "No complete licensed away-role 22-entry metrics are available for $awayTeamName."
        }

        fun mean(rows: List<TeamSample>, key: String, default: Double? = null): Double {
            val values = rows.mapNotNull { sample -> sample.metrics[key]?.takeIf { it.isFinite() } }
            if (values.isEmpty()) {
                return default
                    ?: throw IllegalArgumentException("Provider history is missing required metric '$key'.")
            }
            return values.average()
        }

        val allSamples = homeSamples + awaySamples
        val latestRetrievedAt = allSamples.maxOf { it.record.retrievedAtEpochMs }
        val latestSourceUpdatedAt = allSamples.maxOf { it.record.sourceUpdatedAtEpochMs }
        require(asOfEpochMs >= latestRetrievedAt) {
            "Prediction reference time cannot precede the latest history retrieval time."
        }
        val ageMinutes = ((asOfEpochMs - latestRetrievedAt) / 60_000L)
            .coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val entries = allSamples.map { it.metrics.getValue("entries_per_match") }.average()

        val input = RugbyUnionPredictionInput(
            homeTeam = homeTeamName,
            awayTeam = awayTeamName,
            homeAttackPointsPer22Entry = mean(homeSamples, "attack_points_per_22_entry"),
            homeDefencePointsAllowedPer22Entry = mean(homeSamples, "defence_points_allowed_per_22_entry"),
            awayAttackPointsPer22Entry = mean(awaySamples, "attack_points_per_22_entry"),
            awayDefencePointsAllowedPer22Entry = mean(awaySamples, "defence_points_allowed_per_22_entry"),
            expected22EntriesPerTeam = entries,
            homeSetPiecePointsAdjustment = mean(homeSamples, "set_piece_points_adjustment", 0.0),
            awaySetPiecePointsAdjustment = mean(awaySamples, "set_piece_points_adjustment", 0.0),
            homeDisciplinePointsAdjustment = mean(homeSamples, "discipline_points_adjustment", 0.0),
            awayDisciplinePointsAdjustment = mean(awaySamples, "discipline_points_adjustment", 0.0),
            homeRosterPointsAdjustment = mean(homeSamples, "roster_points_adjustment", 0.0),
            awayRosterPointsAdjustment = mean(awaySamples, "roster_points_adjustment", 0.0),
            homeMatchesUsed = homeSamples.size,
            awayMatchesUsed = awaySamples.size,
            dataAgeMinutes = ageMinutes
        )
        return RugbyUnionHistoryInputSnapshot(
            input = input,
            competitionId = chosenGroup.first!!,
            seasonId = chosenGroup.second!!,
            historicalEventsUsed = allSamples.map { it.record.eventId }.distinct().size,
            latestSourceUpdatedAtEpochMs = latestSourceUpdatedAt,
            latestRetrievedAtEpochMs = latestRetrievedAt
        )
    }
}
