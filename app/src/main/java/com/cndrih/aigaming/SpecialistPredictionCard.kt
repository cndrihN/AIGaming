package com.cndrih.aigaming

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cndrih.aigaming.domain.*
import com.cndrih.aigaming.data.SpecialistPredictionHistoryEntry
import com.cndrih.aigaming.data.SpecialistPredictionHistoryStore
import com.cndrih.aigaming.data.StoredSportsFixture
import com.cndrih.aigaming.data.EntityAliasJsonParser
import com.cndrih.aigaming.data.VerifiedSportHistoryStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.Date
import java.text.SimpleDateFormat

private data class PredictionMarketSnapshot(val firstName: String, val secondName: String, val outcomes: List<String>, val probabilities: List<Double>)

private data class PredictionField(
    val key: String,
    val label: String,
    val decimal: Boolean = true,
    val multiline: Boolean = false,
    val hint: String = ""
)

@Composable
fun SpecialistPredictionCard(sport: SportDefinition, selectedFixture: StoredSportsFixture? = null) {
    val context = LocalContext.current
    val historyStore = remember(context.applicationContext) { SpecialistPredictionHistoryStore(context.applicationContext) }
    val fields = remember(sport.id) { predictionFields(sport.id) }
    var history by remember(sport.id) { mutableStateOf(historyStore.recent(sport.id, limit = 6)) }
    var openedHistory by remember { mutableStateOf<SpecialistPredictionHistoryEntry?>(null) }
    var values by rememberSaveable(sport.id) { mutableStateOf(fields.associate { field -> field.key to when (field.key) { "format" -> "T20"; "code" -> "GAELIC_FOOTBALL"; else -> "" } }) }
    var historyPrefillStatus by remember(sport.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(sport.id, selectedFixture?.providerId, selectedFixture?.fixtureId) {
        selectedFixture?.let { fixture ->
            if (fixture.sport.equals(sport.id, true) || fixture.sport.equals(sport.providerSportCode, true)) {
                val eventNames = mapOf(
                    "home" to fixture.homeTeam,
                    "away" to fixture.awayTeam,
                    "aName" to fixture.homeTeam,
                    "bName" to fixture.awayTeam
                )
                val matchingFields = eventNames.filterKeys { key -> fields.any { it.key == key } }
                if (matchingFields.isNotEmpty()) values = values + matchingFields

                if (sport.id == "rugby-union") {
                    historyPrefillStatus = "Looking for alias-matched licensed Rugby Union performance history…"
                    try {
                        val preferences = context.getSharedPreferences("history_gateway_settings", android.content.Context.MODE_PRIVATE)
                        val aliases = EntityAliasMatcher(EntityAliasJsonParser.parse(
                            preferences.getString("aliases_json", "[]") ?: "[]"
                        ))
                        val records = withContext(Dispatchers.IO) {
                            VerifiedSportHistoryStore(context.applicationContext).use { store ->
                                store.recordsForSport("rugby-union")
                            }
                        }
                        val historyProviderId = records.firstOrNull()?.providerId.orEmpty()
                        val homeAlias = aliases.resolve(AliasEntityType.PARTICIPANT, historyProviderId, null, fixture.homeTeam)
                            as? AliasResolution.Matched
                            ?: throw IllegalArgumentException("Home team has no exact canonical alias.")
                        val awayAlias = aliases.resolve(AliasEntityType.PARTICIPANT, historyProviderId, null, fixture.awayTeam)
                            as? AliasResolution.Matched
                            ?: throw IllegalArgumentException("Away team has no exact canonical alias.")
                        val competitionAlias = aliases.resolve(
                            AliasEntityType.COMPETITION, historyProviderId, null, fixture.competition
                        ) as? AliasResolution.Matched
                        val seasonId = preferences.getString("season_id", null)
                        val historySnapshot = RugbyUnionHistoryInputFactory.create(
                            homeTeamId = homeAlias.canonicalId,
                            awayTeamId = awayAlias.canonicalId,
                            homeTeamName = fixture.homeTeam,
                            awayTeamName = fixture.awayTeam,
                            records = records,
                            asOfEpochMs = System.currentTimeMillis(),
                            eventStartAtEpochMs = fixture.startAtEpochMs,
                            competitionId = competitionAlias?.canonicalId,
                            seasonId = seasonId
                        )
                        val input = historySnapshot.input
                        values = values + mapOf(
                            "home" to fixture.homeTeam,
                            "away" to fixture.awayTeam,
                            "hAttack" to input.homeAttackPointsPer22Entry.toString(),
                            "hDefence" to input.homeDefencePointsAllowedPer22Entry.toString(),
                            "aAttack" to input.awayAttackPointsPer22Entry.toString(),
                            "aDefence" to input.awayDefencePointsAllowedPer22Entry.toString(),
                            "entries" to input.expected22EntriesPerTeam.toString(),
                            "hSetPiece" to input.homeSetPiecePointsAdjustment.toString(),
                            "aSetPiece" to input.awaySetPiecePointsAdjustment.toString(),
                            "hDiscipline" to input.homeDisciplinePointsAdjustment.toString(),
                            "aDiscipline" to input.awayDisciplinePointsAdjustment.toString(),
                            "hRoster" to input.homeRosterPointsAdjustment.toString(),
                            "aRoster" to input.awayRosterPointsAdjustment.toString(),
                            "homeAdv" to input.homeAdvantagePoints.toString(),
                            "sd" to input.marginStandardDeviation.toString(),
                            "hSamples" to input.homeMatchesUsed.toString(),
                            "aSamples" to input.awayMatchesUsed.toString(),
                            "age" to input.dataAgeMinutes.toString()
                        )
                        historyPrefillStatus = "Prefilled from ${historySnapshot.historicalEventsUsed} verified Rugby Union events · ${input.homeMatchesUsed} home samples · ${input.awayMatchesUsed} away samples · ${historySnapshot.competitionId} / ${historySnapshot.seasonId}."
                    } catch (error: Exception) {
                        historyPrefillStatus = "Verified Rugby Union history was not applied: ${error.message ?: error.javaClass.simpleName} Enter provider-backed statistics manually; final scores alone are insufficient."
                    }
                }
            }
        }
    }
    var report by remember(sport.id) { mutableStateOf<String?>(null) }
    var error by remember(sport.id) { mutableStateOf<String?>(null) }
    var marketSnapshot by remember(sport.id) { mutableStateOf<PredictionMarketSnapshot?>(null) }

    fun value(key: String): String = values[key].orEmpty().trim()
    fun number(key: String): Double = value(key).toDoubleOrNull()
        ?: throw IllegalArgumentException("Enter a valid number for ${fields.firstOrNull { it.key == key }?.label ?: key}.")
    fun optional(key: String, fallback: Double = 0.0): Double = value(key).takeIf { it.isNotBlank() }?.toDoubleOrNull() ?: fallback
    fun integer(key: String): Int {
        val parsed = value(key).toDoubleOrNull()
            ?: throw IllegalArgumentException("Enter a whole number for ${fields.firstOrNull { it.key == key }?.label ?: key}.")
        require(parsed.isFinite() && parsed % 1.0 == 0.0 && parsed in 0.0..100_000.0) {
            "Enter a valid whole number for ${fields.firstOrNull { it.key == key }?.label ?: key}."
        }
        return parsed.toInt()
    }
    fun optionalInt(key: String, fallback: Int = 0): Int = value(key).toIntOrNull() ?: fallback
    fun name(key: String): String = value(key).takeIf { it.isNotBlank() }
        ?: throw IllegalArgumentException("Enter both team, athlete or competitor names.")
    fun pct(number: Double): String = String.format(Locale.US, "%.1f%%", number * 100.0)
    fun stats(model: String, evidence: EvidenceQuality, vararg lines: String): String =
        (listOf(model) + lines.toList() + "Evidence quality: ${evidence.name}. This is a research baseline, not a calibrated guarantee.").joinToString("\n")

    val fieldGroups = remember(fields) { fields }
    Card(shape = RoundedCornerShape(22.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("SPORT-SPECIFIC PREDICTION ENGINE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(sport.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(predictionIntro(sport.id), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            selectedFixture?.takeIf {
                it.sport.equals(sport.id, true) || it.sport.equals(sport.providerSportCode, true)
            }?.let { fixture ->
                Text(
                    "Selected event: ${fixture.homeTeam} vs ${fixture.awayTeam}. Event names are prefilled; statistical inputs remain unchanged.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            historyPrefillStatus?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (it.startsWith("Looking for")) {
                    ShimmerSkeletonContent(lines = 2, showLeadingAvatar = true)
                }
            }
            fieldGroups.forEach { field ->
                OutlinedTextField(
                    value = values[field.key].orEmpty(),
                    onValueChange = { values = values + (field.key to it) },
                    label = { Text(field.label) },
                    placeholder = { if (field.multiline) Text(field.label) },
                    supportingText = { if (field.hint.isNotBlank()) Text("Format/example: ${field.hint}") },
                    keyboardOptions = KeyboardOptions(keyboardType = if (field.decimal) KeyboardType.Decimal else KeyboardType.Text),
                    minLines = if (field.multiline) 4 else 1,
                    maxLines = if (field.multiline) 8 else 1,
                    singleLine = !field.multiline,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Button(onClick = {
                try {
                    error = null
                    marketSnapshot = null
                    val calculatedReport = when (sport.id) {
                        "boxing", "mma" -> {
                            fun athlete(prefix: String) = CombatAthleteStats(
                                name = name(prefix + "Name"),
                                strikeRatePerMinute = number(prefix + "StrikeRate"),
                                strikeAccuracy = number(prefix + "StrikeAccuracy"),
                                strikeDefence = number(prefix + "StrikeDefence"),
                                knockdownsPer15Minutes = optional(prefix + "Knockdowns"),
                                takedownsPer15Minutes = optional(prefix + "Takedowns"),
                                takedownAccuracy = optional(prefix + "TakedownAccuracy"),
                                takedownDefence = optional(prefix + "TakedownDefence"),
                                controlMinutesPer15Minutes = optional(prefix + "Control"),
                                submissionAttemptsPer15Minutes = optional(prefix + "Submissions"),
                                reachCm = number(prefix + "Reach"),
                                ageYears = integer(prefix + "Age"),
                                daysSinceLastFight = integer(prefix + "Layoff"),
                                ratedFights = integer(prefix + "Samples")
                            )
                            val out = SportPredictionRouter.predictCombat(
                                CombatPredictionInput(sport.id, athlete("a"), athlete("b"), integer("rounds"), integer("age"))
                            )
                            marketSnapshot = PredictionMarketSnapshot(out.athleteA, out.athleteB, listOf(out.athleteA, "Draw", out.athleteB), listOf(out.athleteAWinProbability, out.drawProbability, out.athleteBWinProbability))
                            stats(out.modelName, out.evidenceQuality,
                                "${out.athleteA}: ${pct(out.athleteAWinProbability)} win",
                                "Draw: ${pct(out.drawProbability)}",
                                "${out.athleteB}: ${pct(out.athleteBWinProbability)} win",
                                "A stoppage / decision: ${pct(out.athleteAStoppageWinProbability)} / ${pct(out.athleteADecisionWinProbability)}",
                                "B stoppage / decision: ${pct(out.athleteBStoppageWinProbability)} / ${pct(out.athleteBDecisionWinProbability)}",
                                "Expected finish round: ${out.expectedFinishRound?.let { String.format(Locale.US, "%.1f", it) } ?: "No reliable finish projection"}")
                        }
                        "volleyball" -> {
                            fun team(prefix: String) = VolleyballTeamStats(
                                name(prefix + "Name"), number(prefix + "Rating"), number(prefix + "Serve"),
                                number(prefix + "Sideout"), number(prefix + "Attack"), number(prefix + "Blocks"),
                                number(prefix + "Reception"), number(prefix + "Form"), integer(prefix + "Samples")
                            )
                            val out = SportPredictionRouter.predictVolleyball(
                                VolleyballPredictionInput(team("a"), team("b"), integer("bestOf"), integer("age"))
                            )
                            marketSnapshot = PredictionMarketSnapshot(out.teamA, out.teamB, listOf(out.teamA, out.teamB), listOf(out.teamAMatchWinProbability, out.teamBMatchWinProbability))
                            stats("Volleyball set-by-set baseline", out.evidenceQuality,
                                "${out.teamA} match win: ${pct(out.teamAMatchWinProbability)}",
                                "${out.teamB} match win: ${pct(out.teamBMatchWinProbability)}",
                                "A set win: ${pct(out.teamASetWinProbability)}",
                                "A straight-sets win: ${pct(out.teamAStraightSetsProbability)}",
                                "Deciding set: ${pct(out.decidingSetProbability)}",
                                "Expected total sets: ${String.format(Locale.US, "%.2f", out.expectedTotalSets)}")
                        }
                        "esports" -> {
                            fun team(prefix: String) = EsportsTeamStats(
                                name(prefix + "Name"), number(prefix + "Rating"), number(prefix + "MapWin"),
                                number(prefix + "PatchFit"), number(prefix + "Continuity"), number(prefix + "SideWin"),
                                number(prefix + "MapFit"), number(prefix + "Form"), integer(prefix + "Samples")
                            )
                            val out = SportPredictionRouter.predictEsports(
                                EsportsPredictionInput(value("game"), value("patch"), team("a"), team("b"), integer("bestOf"), integer("age"))
                            )
                            marketSnapshot = PredictionMarketSnapshot(out.teamA, out.teamB, listOf(out.teamA, out.teamB), listOf(out.teamAMatchWinProbability, out.teamBMatchWinProbability))
                            stats("Esports game/patch/series baseline · ${out.gameTitle} · patch ${out.patch}", out.evidenceQuality,
                                "${out.teamA} match win: ${pct(out.teamAMatchWinProbability)}",
                                "${out.teamB} match win: ${pct(out.teamBMatchWinProbability)}",
                                "A map win: ${pct(out.teamAMapWinProbability)}",
                                "A sweep: ${pct(out.teamASweepProbability)}",
                                "Deciding map: ${pct(out.decidingMapProbability)}",
                                "Expected maps: ${String.format(Locale.US, "%.2f", out.expectedMaps)}")
                        }
                        "cycling", "formula-1", "golf", "greyhounds", "horse-racing", "motor-sports", "sailing", "speedway", "trotting", "winter-sports" -> {
                            val entrants = value("entrants").lines().mapNotNull { line ->
                                val parts = line.split('|').map { it.trim() }
                                if (parts.all { it.isBlank() }) null else {
                                    require(parts.size == 9) { "Each entrant must use 9 pipe-separated fields." }
                                    FieldEntrant(parts[0], parts[1].toDouble(), parts[2].toDouble(), parts[3].toDouble(),
                                        parts[4].toDouble(), parts[5].toDouble(), parts[6].toDouble(), parts[7].toDouble(), parts[8].toInt())
                                }
                            }
                            val out = SportPredictionRouter.predictFieldEvent(
                                FieldEventPredictionInput(sport.id, value("event").ifBlank { sport.displayName },
                                    entrants, integer("places"), integer("age"))
                            )
                            stats("Full-field ${sport.displayName} Plackett–Luce baseline · ${out.eventName}", out.evidenceQuality,
                                "Place slots: ${out.placeSlots}",
                                *out.entrants.map { "${it.name}: win ${pct(it.winProbability)} · place ${pct(it.placeProbability)}" }.toTypedArray(),
                                "Feature basis: ${out.featureSummary}")
                        }
                        "tennis", "table-tennis", "darts", "snooker" -> {
                            val a = IndividualContestantStats(name("aName"), number("aRating"), number("aPrimary"),
                                number("aSecondary"), if (sport.id == "snooker") number("aTertiary") else optional("aTertiary"), optional("aContext"), integer("aSamples"))
                            val b = IndividualContestantStats(name("bName"), number("bRating"), number("bPrimary"),
                                number("bSecondary"), if (sport.id == "snooker") number("bTertiary") else optional("bTertiary"), optional("bContext"), integer("bSamples"))
                            val out = SportPredictionRouter.predictIndividualMatch(
                                IndividualMatchPredictionInput(sport.id, a, b, integer("bestOf"), integer("age"))
                            )
                            marketSnapshot = PredictionMarketSnapshot(out.contestantA, out.contestantB, listOf(out.contestantA, out.contestantB), listOf(out.matchWinProbabilityA, out.matchWinProbabilityB))
                            stats(out.modelLabel, out.evidenceQuality,
                                "${out.contestantA} match win: ${pct(out.matchWinProbabilityA)}",
                                "${out.contestantB} match win: ${pct(out.matchWinProbabilityB)}",
                                "Segment (game/leg/frame/set) win for A: ${pct(out.segmentWinProbabilityA)}",
                                "A straight win: ${pct(out.straightWinProbabilityA)}",
                                "Deciding segment: ${pct(out.decidingSegmentProbability)}",
                                "Expected segments: ${String.format(Locale.US, "%.2f", out.expectedSegments)}")
                        }
                        "gaelic-sports" -> {
                            val code = when (value("code").uppercase().replace(' ', '_')) {
                                "HURLING" -> GaelicSportCode.HURLING
                                "GAELIC_FOOTBALL", "FOOTBALL" -> GaelicSportCode.GAELIC_FOOTBALL
                                else -> throw IllegalArgumentException("Choose GAELIC_FOOTBALL or HURLING for the event code.")
                            }
                            fun team(prefix: String) = GaelicTeamStats(
                                name(prefix + "Name"), number(prefix + "Goals"), number(prefix + "Points"),
                                number(prefix + "Possessions"), number(prefix + "Suppression"),
                                number(prefix + "SetPiece"), number(prefix + "Form"), integer(prefix + "Samples")
                            )
                            val out = SportPredictionRouter.predictGaelic(GaelicSportsPredictionInput(
                                code, team("a"), team("b"), number("homeAdv"), number("sd"),
                                value("totalLine").takeIf { it.isNotBlank() }?.toDouble(), integer("age")
                            ))
                            marketSnapshot = PredictionMarketSnapshot(out.teamA, out.teamB, listOf(out.teamA, "Draw", out.teamB), listOf(out.teamAWinProbability, out.drawProbability, out.teamBWinProbability))
                            stats("Gaelic ${code.name.replace('_', ' ')} scoring baseline", out.evidenceQuality,
                                "${out.teamA}: ${pct(out.teamAWinProbability)} win · expected ${String.format(Locale.US, "%.1f", out.teamAScorePoints)} pts",
                                "Draw: ${pct(out.drawProbability)}",
                                "${out.teamB}: ${pct(out.teamBWinProbability)} win · expected ${String.format(Locale.US, "%.1f", out.teamBScorePoints)} pts",
                                "A goals/points: ${String.format(Locale.US, "%.2f", out.teamAGoals)} / ${String.format(Locale.US, "%.2f", out.teamAPoints)}",
                                "B goals/points: ${String.format(Locale.US, "%.2f", out.teamBGoals)} / ${String.format(Locale.US, "%.2f", out.teamBPoints)}",
                                "Expected total score points: ${String.format(Locale.US, "%.1f", out.expectedTotalScore)}",
                                "Over line probability: ${out.overLineProbability?.let(::pct) ?: "Not requested"}")
                        }
                        "american-football" -> {
                            val out = SportPredictionRouter.predictAmericanFootball(sport.id, AmericanFootballPredictionInput(
                                name("home"), name("away"), number("hOff"), number("hDef"), number("aOff"), number("aDef"),
                                number("drives"), optional("hTo"), optional("aTo"), optional("hSt"), optional("aSt"),
                                optional("hRoster"), optional("aRoster"), optional("homeAdv", 1.5), optional("sd", 14.0),
                                integer("hSamples"), integer("aSamples"), integer("age")
                            ), value("line").takeIf { it.isNotBlank() }?.toDouble())
                            marketSnapshot = PredictionMarketSnapshot(name("home"), name("away"), listOf(name("home"), name("away")), listOf(out.homeWinProbability, out.awayWinProbability))
                            stats(out.modelName, out.evidenceQuality,
                                "${name("home")}: ${pct(out.homeWinProbability)} · expected ${String.format(Locale.US, "%.1f", out.expectedHomePoints)} pts",
                                "${name("away")}: ${pct(out.awayWinProbability)} · expected ${String.format(Locale.US, "%.1f", out.expectedAwayPoints)} pts",
                                "Expected total: ${String.format(Locale.US, "%.1f", out.expectedTotalPoints)} · margin ${String.format(Locale.US, "%.1f", out.expectedPointMargin)}",
                                "Over line probability: ${out.overThresholdProbability?.let(::pct) ?: "Not requested"}")
                        }
                        "australian-rules" -> {
                            val out = SportPredictionRouter.predictAustralianRules(sport.id, AustralianRulesPredictionInput(
                                name("home"), name("away"), number("hShots"), number("hGoalRate"), number("aShots"), number("aGoalRate"),
                                number("entries"), optional("hTerritory"), optional("aTerritory"), optional("hClearance"),
                                optional("aClearance"), optional("hRoster"), optional("aRoster"), optional("homeAdv", 5.0),
                                optional("sd", 24.0), integer("hSamples"), integer("aSamples"), integer("age")
                            ), value("line").takeIf { it.isNotBlank() }?.toDouble())
                            marketSnapshot = PredictionMarketSnapshot(name("home"), name("away"), listOf(name("home"), "Draw", name("away")), listOf(out.homeWinProbability, out.drawProbability, out.awayWinProbability))
                            stats(out.modelName, out.evidenceQuality,
                                "${name("home")}: ${pct(out.homeWinProbability)} · ${String.format(Locale.US, "%.1f", out.expectedHomePoints)} pts",
                                "Draw: ${pct(out.drawProbability)}",
                                "${name("away")}: ${pct(out.awayWinProbability)} · ${String.format(Locale.US, "%.1f", out.expectedAwayPoints)} pts",
                                "Expected score: ${String.format(Locale.US, "%.1f", out.expectedHomeGoals)} goals + ${String.format(Locale.US, "%.1f", out.expectedHomeBehinds)} behinds vs ${String.format(Locale.US, "%.1f", out.expectedAwayGoals)} goals + ${String.format(Locale.US, "%.1f", out.expectedAwayBehinds)} behinds",
                                "Total points: ${String.format(Locale.US, "%.1f", out.expectedTotalPoints)}")
                        }
                        "baseball" -> {
                            val out = SportPredictionRouter.predictBaseball(sport.id, BaseballPredictionInput(
                                name("home"), name("away"), number("hRuns"), number("aRuns"),
                                optional("hLineup"), optional("aLineup"), optional("hStarter"), optional("aStarter"),
                                optional("hBullpen"), optional("aBullpen"), optional("park", 1.0), optional("homeAdv", 0.15),
                                integer("hSamples"), integer("aSamples"), integer("age")
                            ), value("line").takeIf { it.isNotBlank() }?.toDouble())
                            marketSnapshot = PredictionMarketSnapshot(name("home"), name("away"), listOf(name("home"), name("away")), listOf(out.homeWinProbability, out.awayWinProbability))
                            stats(out.modelName, out.evidenceQuality,
                                "${name("home")}: ${pct(out.homeWinProbability)} · ${String.format(Locale.US, "%.2f", out.expectedHomeRuns)} runs",
                                "${name("away")}: ${pct(out.awayWinProbability)} · ${String.format(Locale.US, "%.2f", out.expectedAwayRuns)} runs",
                                "Expected total runs: ${String.format(Locale.US, "%.2f", out.expectedTotalRuns)}",
                                "Over line probability: ${out.overThresholdProbability?.let(::pct) ?: "Not requested"}",
                                "Tie probability is split evenly in the winner approximation; extra innings are not simulated.")
                        }
                        "basketball" -> {
                            val out = SportPredictionRouter.predictBasketball(sport.id, BasketballPredictionInput(
                                name("home"), name("away"), number("hOff"), number("hDef"), number("aOff"), number("aDef"),
                                number("pace"), optional("homeAdv", 2.0), optional("hRoster"), optional("aRoster"),
                                optional("sd", 12.0), integer("hSamples"), integer("aSamples"), integer("age")
                            ), value("line").takeIf { it.isNotBlank() }?.toDouble())
                            marketSnapshot = PredictionMarketSnapshot(name("home"), name("away"), listOf(name("home"), name("away")), listOf(out.homeWinProbability, out.awayWinProbability))
                            stats(out.modelName, out.evidenceQuality,
                                "${name("home")}: ${pct(out.homeWinProbability)} · ${String.format(Locale.US, "%.1f", out.expectedHomePoints)} pts",
                                "${name("away")}: ${pct(out.awayWinProbability)} · ${String.format(Locale.US, "%.1f", out.expectedAwayPoints)} pts",
                                "Expected total points: ${String.format(Locale.US, "%.1f", out.expectedTotalPoints)} · margin ${String.format(Locale.US, "%.1f", out.expectedPointMargin)}",
                                "Over line probability: ${out.overThresholdProbability?.let(::pct) ?: "Not requested"}")
                        }
                        "cricket" -> {
                            val format = when(value("format").uppercase()) {
                                "TEST" -> CricketFormat.TEST
                                "ODI" -> CricketFormat.ODI
                                "T20" -> CricketFormat.T20
                                else -> throw IllegalArgumentException("Format must be TEST, ODI or T20.")
                            }
                            val tossWinner = value("tossWinner").takeIf { it.isNotBlank() }
                            val tossDecision = value("tossDecision").takeIf { it.isNotBlank() }?.let {
                                when(it.uppercase()) { "BAT" -> CricketTossDecision.BAT; "FIELD" -> CricketTossDecision.FIELD; else -> throw IllegalArgumentException("Toss decision must be BAT or FIELD.") }
                            }
                            val out = SportPredictionRouter.predictCricket(sport.id, CricketPredictionInput(
                                format, name("home"), name("away"), number("hBat"), number("aBat"),
                                number("hBowl"), number("aBowl"), number("overs"), optional("hSurvival", .92),
                                optional("aSurvival", .92), tossWinner, tossDecision, optional("pitch", 1.0),
                                optional("weather", 0.0), optional("hConditions"), optional("aConditions"),
                                optional("drawPropensity", .18), integer("hSamples"), integer("aSamples"), integer("age")
                            ))
                            marketSnapshot = PredictionMarketSnapshot(name("home"), name("away"), listOf(name("home"), "Draw/tie", name("away")), listOf(out.homeWinProbability, out.drawOrTieProbability, out.awayWinProbability))
                            stats(out.modelName, out.evidenceQuality,
                                "${name("home")}: ${pct(out.homeWinProbability)} · expected ${String.format(Locale.US, "%.1f", out.expectedHomeRuns)} runs",
                                "Draw/tie: ${pct(out.drawOrTieProbability)}",
                                "${name("away")}: ${pct(out.awayWinProbability)} · expected ${String.format(Locale.US, "%.1f", out.expectedAwayRuns)} runs",
                                "Expected total runs: ${String.format(Locale.US, "%.1f", out.expectedTotalRuns)} · innings/team ${out.inningsPerTeam} · overs/innings ${String.format(Locale.US, "%.1f", out.expectedOversPerInnings)}")
                        }
                        "hockey" -> {
                            val out = SportPredictionRouter.predictHockey(sport.id, HockeyPredictionInput(
                                name("home"), name("away"), number("hShots"), number("aShots"), number("hConversion"),
                                number("aConversion"), number("hKeeper"), number("aKeeper"), number("hCorners"),
                                number("aCorners"), number("hCornerConversion"), number("aCornerConversion"),
                                optional("hPower"), optional("aPower"), optional("hDiscipline"), optional("aDiscipline"),
                                optional("homeAdv", .25), integer("hSamples"), integer("aSamples"), integer("age")
                            ), value("line").takeIf { it.isNotBlank() }?.toDouble())
                            marketSnapshot = PredictionMarketSnapshot(name("home"), name("away"), listOf(name("home"), "Draw", name("away")), listOf(out.homeWinProbability, out.drawProbability, out.awayWinProbability))
                            stats(out.modelName, out.evidenceQuality,
                                "${name("home")}: ${pct(out.homeWinProbability)} · ${String.format(Locale.US, "%.2f", out.expectedHomeGoals)} goals",
                                "Draw: ${pct(out.drawProbability)}",
                                "${name("away")}: ${pct(out.awayWinProbability)} · ${String.format(Locale.US, "%.2f", out.expectedAwayGoals)} goals",
                                "Expected total goals: ${String.format(Locale.US, "%.2f", out.expectedTotalGoals)}",
                                "Over line probability: ${out.overThresholdProbability?.let(::pct) ?: "Not requested"}",
                                "This catalogue category is field hockey, not ice hockey.")
                        }
                        "rugby-union" -> {
                            val out = SportPredictionRouter.predictRugbyUnion(sport.id, RugbyUnionPredictionInput(
                                name("home"), name("away"), number("hAttack"), number("hDefence"), number("aAttack"),
                                number("aDefence"), number("entries"), optional("hSetPiece"), optional("aSetPiece"),
                                optional("hDiscipline"), optional("aDiscipline"), optional("hRoster"), optional("aRoster"),
                                optional("homeAdv", 2.0), optional("sd", 12.0), integer("hSamples"), integer("aSamples"), integer("age")
                            ), value("line").takeIf { it.isNotBlank() }?.toDouble())
                            marketSnapshot = PredictionMarketSnapshot(name("home"), name("away"), listOf(name("home"), "Draw", name("away")), listOf(out.homeWinProbability, out.drawProbability, out.awayWinProbability))
                            stats(out.modelName, out.evidenceQuality,
                                "${name("home")}: ${pct(out.homeWinProbability)} · ${String.format(Locale.US, "%.1f", out.expectedHomePoints)} pts",
                                "Draw: ${pct(out.drawProbability)}",
                                "${name("away")}: ${pct(out.awayWinProbability)} · ${String.format(Locale.US, "%.1f", out.expectedAwayPoints)} pts",
                                "Total points: ${String.format(Locale.US, "%.1f", out.expectedTotalPoints)} · margin ${String.format(Locale.US, "%.1f", out.expectedPointMargin)}",
                                "Over line probability: ${out.overThresholdProbability?.let(::pct) ?: "Not requested"}")
                        }
                        "bandy", "floorball", "futsal", "handball", "ice-hockey", "lacrosse", "water-polo" -> {
                            val code = when(sport.id) {
                                "bandy" -> TeamSportCode.BANDY; "floorball" -> TeamSportCode.FLOORBALL
                                "futsal" -> TeamSportCode.FUTSAL; "handball" -> TeamSportCode.HANDBALL
                                "ice-hockey" -> TeamSportCode.ICE_HOCKEY; "lacrosse" -> TeamSportCode.LACROSSE
                                else -> TeamSportCode.WATER_POLO
                            }
                            val out = SportPredictionRouter.predictAdditionalTeamSport(sport.id, TeamSportRateInput(
                                code, name("home"), name("away"), number("hOpp"), number("aOpp"),
                                number("hConversion"), number("aConversion"), optional("hSuppression"),
                                optional("aSuppression"), value("hKeeper").takeIf { it.isNotBlank() }?.toDouble(),
                                value("aKeeper").takeIf { it.isNotBlank() }?.toDouble(), optional("hSpecial"),
                                optional("aSpecial"), optional("homeAdv", .25), integer("hSamples"), integer("aSamples"), integer("age")
                            ), value("line").takeIf { it.isNotBlank() }?.toDouble())
                            marketSnapshot = PredictionMarketSnapshot(name("home"), name("away"), listOf(name("home"), "Draw", name("away")), listOf(out.homeWinProbability, out.drawProbability, out.awayWinProbability))
                            stats("${sport.displayName} scoring-rate baseline", out.evidenceQuality,
                                "${name("home")}: ${pct(out.homeWinProbability)} · expected ${String.format(Locale.US, "%.2f", out.expectedHomeScore)}",
                                "Draw: ${pct(out.drawProbability)}",
                                "${name("away")}: ${pct(out.awayWinProbability)} · expected ${String.format(Locale.US, "%.2f", out.expectedAwayScore)}",
                                "Expected total: ${String.format(Locale.US, "%.2f", out.expectedTotal)}",
                                "Over line probability: ${out.overLineProbability?.let(::pct) ?: "Not requested"}",
                                out.settlementNote)
                        }
                        else -> throw IllegalArgumentException("No dedicated prediction route is enabled for ${sport.displayName}.")
                    }
                    report = calculatedReport
                    historyStore.save(sport.id, sport.displayName, calculatedReport, values)
                    history = historyStore.recent(sport.id, limit = 6)
                } catch (failure: Exception) {
                    report = null
                    error = failure.message ?: "The model could not calculate this scenario."
                }
            }, modifier = Modifier.fillMaxWidth()) {
                Text("Calculate ${sport.displayName} prediction")
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            report?.let {
                HorizontalDivider()
                Text("MODEL OUTPUT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
            marketSnapshot?.let { market ->
                BookmakerComparisonCard(
                    homeTeam = market.firstName,
                    awayTeam = market.secondName,
                    outcomeNames = market.outcomes,
                    modelProbabilities = market.probabilities
                )
            }
            if (history.isNotEmpty()) {
                HorizontalDivider()
                Text("RECENT ${sport.displayName.uppercase(Locale.getDefault())} PREDICTIONS",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                history.forEach { entry ->
                    TextButton(
                        onClick = { openedHistory = entry },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(entry.createdAtEpochMs)),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(entry.summary.lineSequence().take(2).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall, maxLines = 2)
                        }
                    }
                }
            }
            openedHistory?.let { entry ->
                AlertDialog(
                    onDismissRequest = { openedHistory = null },
                    title = { Text("${entry.title} · saved prediction") },
                    text = {
                        Column(
                            Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault()).format(Date(entry.createdAtEpochMs)),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(entry.summary, style = MaterialTheme.typography.bodyMedium)
                            HorizontalDivider()
                            Text("Saved inputs", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            entry.inputs.forEach { (key, inputValue) ->
                                if (inputValue.isNotBlank()) {
                                    Text(key, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    Text(inputValue, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { openedHistory = null }) { Text("Close") }
                    }
                )
            }
            Text("Enter current verified statistics. Empty inputs are not inferred from AI text. Evidence labels describe sample size and freshness only; they are not proof of predictive calibration.",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun predictionIntro(sportId: String): String = when (sportId) {
    "boxing", "mma" -> "Opponent-adjusted striking and, for MMA, grappling inputs. Outputs win, decision/stoppage split and a cautious finish-round estimate."
    "volleyball" -> "Set-level serve, side-out, attack and block model. Outputs match, straight-set, deciding-set and expected-set probabilities."
    "esports" -> "Game title, patch, roster, side and map-pool aware map and best-of-series probabilities."
    "cycling", "formula-1", "golf", "greyhounds", "horse-racing", "motor-sports", "sailing", "speedway", "trotting", "winter-sports" ->
        "Enter the complete field. A field-wide ranking model estimates each entrant's win and top-place probability; two-runner head-to-head inputs are not substituted for a race."
    "tennis" -> "Serve-point and return-point strengths feed a best-of-sets model."
    "table-tennis" -> "Rally point and serve/receive indicators feed a best-of-games model."
    "darts" -> "Three-dart scoring, checkout and throw-order indicators feed a best-of-legs model."
    "snooker" -> "Break-building, potting and safety indicators feed a best-of-frames model."
    "gaelic-sports" -> "Select Gaelic football or hurling. Uses separate code-specific scoring feature treatment and keeps goals and points visible."
    "american-football" -> "Drive efficiency, points allowed per drive, possessions, turnovers and special teams."
    "australian-rules" -> "Scoring shots, goal/behind conversion, entries, territory and clearances."
    "baseball" -> "Expected runs, lineup, starting pitcher, bullpen and park run factor. Tie splitting is an approximation; extra innings are not simulated."
    "basketball" -> "Points per 100 possessions, expected pace, roster changes and margin distribution."
    "cricket" -> "Choose Test, ODI or T20; rates and expected overs are checked against that format. Toss and weather context are optional."
    "hockey" -> "Field hockey shot conversion, goalkeeper and penalty-corner scoring. This does not use ice hockey statistics."
    "rugby-union" -> "Attack and defence points per opposition 22 entry, expected entries, set-piece and discipline."
    else -> "Sport-specific inputs drive the relevant statistical baseline."
}

private fun predictionFields(sportId: String): List<PredictionField> {
    fun t(key: String, label: String, hint: String = "") = PredictionField(key, label, decimal = false, hint = hint)
    fun n(key: String, label: String, hint: String = "") = PredictionField(key, label, decimal = true, hint = hint)
    fun names() = listOf(t("home", "Home / participant A"), t("away", "Away / participant B"))
    fun samples() = listOf(n("hSamples", "Home matches used", "whole number"), n("aSamples", "Away matches used", "whole number"), n("age", "Data age (minutes)", "whole number"))
    fun optionalAdjustments(vararg pairs: Pair<String, String>) = pairs.map { n(it.first, it.second, "optional; defaults to 0") }
    return when (sportId) {
        "boxing", "mma" -> buildList {
            add(t("aName", "Fighter A")); add(t("bName", "Fighter B"))
            listOf("a" to "Fighter A", "b" to "Fighter B").forEach { (p, label) ->
                add(n(p+"StrikeRate", "$label strikes per minute")); add(n(p+"StrikeAccuracy", "$label strike accuracy (0–1)"))
                add(n(p+"StrikeDefence", "$label strike defence (0–1)")); add(n(p+"Reach", "$label reach (cm)"))
                add(n(p+"Age", "$label age (years)")); add(n(p+"Layoff", "$label days since last fight"))
                add(n(p+"Samples", "$label rated fights"))
                add(n(p+"Knockdowns", "$label knockdowns per 15 min", "optional; defaults to 0"))
                if (sportId == "mma") {
                    add(n(p+"Takedowns", "$label takedowns per 15 min", "optional; defaults to 0"))
                    add(n(p+"TakedownAccuracy", "$label takedown accuracy (0–1)", "optional; defaults to 0"))
                    add(n(p+"TakedownDefence", "$label takedown defence (0–1)", "optional; defaults to 0"))
                    add(n(p+"Control", "$label control minutes per 15 min", "optional; defaults to 0"))
                    add(n(p+"Submissions", "$label submission attempts per 15 min", "optional; defaults to 0"))
                }
            }
            add(n("rounds", "Scheduled rounds", "3–12")); add(n("age", "Data age (minutes)", "whole number"))
        }
        "volleyball" -> buildList {
            add(n("bestOf", "Best of sets (3 or 5)")); add(n("age", "Data age (minutes)"))
            listOf("a" to "Team A", "b" to "Team B").forEach { (p, label) ->
                add(t(p+"Name", "$label name")); add(n(p+"Rating", "$label rating"))
                add(n(p+"Serve", "$label serve-point rate (0.35–0.80)")); add(n(p+"Sideout", "$label side-out rate (0.35–0.90)"))
                add(n(p+"Attack", "$label attack efficiency (-0.2–0.6)")); add(n(p+"Blocks", "$label blocks per set"))
                add(n(p+"Reception", "$label reception error rate (0–0.30)")); add(n(p+"Form", "$label recent form (-20 to 20)"))
                add(n(p+"Samples", "$label matches used"))
            }
        }
        "esports" -> buildList {
            add(t("game", "Game title")); add(t("patch", "Patch / game version")); add(n("bestOf", "Best of maps (1, 3, 5 or 7)")); add(n("age", "Data age (minutes)"))
            listOf("a" to "Team A", "b" to "Team B").forEach { (p, label) ->
                add(t(p+"Name", "$label name")); add(n(p+"Rating", "$label rating"))
                add(n(p+"MapWin", "$label map win rate (0–1)")); add(n(p+"PatchFit", "$label patch familiarity (0–1)"))
                add(n(p+"Continuity", "$label roster continuity (0–1)")); add(n(p+"SideWin", "$label side win rate (0–1)"))
                add(n(p+"MapFit", "$label map-pool fit (-20 to 20)")); add(n(p+"Form", "$label recent form (-20 to 20)"))
                add(n(p+"Samples", "$label maps played"))
            }
        }
        "cycling", "formula-1", "golf", "greyhounds", "horse-racing", "motor-sports", "sailing", "speedway", "trotting", "winter-sports" ->
            listOf(t("event", "Event / race / tournament"), n("places", "Number of paid places (1–5)"), n("age", "Data age (minutes)"),
                PredictionField("entrants", "Full field (2–40 entrants), one per line — name|rating 0–100|form -20..20|discipline fit -20..20|conditions fit -20..20|start position -20..20|reliability 0..1|team support -20..20|sample count", false, true,
                    "Example: Rider A|78|4|12|0|2|0.93|8|16"))
        "tennis", "table-tennis", "darts", "snooker" -> buildList {
            add(n("bestOf", "Best of sets / games / legs / frames (odd number)")); add(n("age", "Data age (minutes)"))
            listOf("a" to "Player A", "b" to "Player B").forEach { (p, label) ->
                add(t(p+"Name", "$label name")); add(n(p+"Rating", "$label rating"))
                val metrics = when(sportId) {
                    "tennis" -> listOf("aPrimary" to "serve-point win rate (0.45–0.80)", "aSecondary" to "return-point win rate (0.25–0.60)", "aTertiary" to "surface adjustment (-1 to 1)")
                    "table-tennis" -> listOf("aPrimary" to "point win rate (0.35–0.70)", "aSecondary" to "serve/receive edge (-0.2 to 0.2)", "aTertiary" to "rally/rotation edge (-0.2 to 0.2)")
                    "darts" -> listOf("aPrimary" to "three-dart average (30–150)", "aSecondary" to "checkout rate (0.05–0.80)", "aTertiary" to "throw-order edge (-1 to 1)")
                    else -> listOf("aPrimary" to "points per visit (20–100)", "aSecondary" to "pot success (0.4–1.0)", "aTertiary" to "safety success (0.3–1.0)")
                }
                metrics.forEachIndexed { index, pair ->
                    val key = when(index){0->p+"Primary";1->p+"Secondary";else->p+"Tertiary"}
                    add(n(key, "$label ${pair.second}", if(index==2 && sportId != "snooker") "optional; defaults to 0" else "required"))
                }
                add(n(p+"Context", "$label context adjustment", "optional; defaults to 0"))
                add(n(p+"Samples", "$label rated matches"))
            }
        }
        "gaelic-sports" -> buildList {
            add(t("code", "Code: GAELIC_FOOTBALL or HURLING", "GAELIC_FOOTBALL"))
            add(n("homeAdv", "Home advantage points")); add(n("sd", "Score-margin standard deviation")); add(n("totalLine", "Optional total score line"))
            add(n("age", "Data age (minutes)"))
            listOf("a" to "Team A", "b" to "Team B").forEach { (p,label) ->
                add(t(p+"Name", "$label name")); add(n(p+"Goals", "$label goals per possession"))
                add(n(p+"Points", "$label points per possession")); add(n(p+"Possessions", "$label possessions per match"))
                add(n(p+"Suppression", "$label opponent suppression (-0.8 to 0.8)")); add(n(p+"SetPiece", "$label set-piece points per match"))
                add(n(p+"Form", "$label form (-20 to 20)")); add(n(p+"Samples", "$label matches used"))
            }
        }
        "american-football" -> names() + listOf(
            n("hOff","Home offensive points per drive"), n("hDef","Home defensive points allowed per drive"),
            n("aOff","Away offensive points per drive"), n("aDef","Away defensive points allowed per drive"),
            n("drives","Expected drives per team"), n("hTo","Home turnover points adjustment"), n("aTo","Away turnover points adjustment"),
            n("hSt","Home special-teams adjustment"), n("aSt","Away special-teams adjustment"),
            n("hRoster","Home roster adjustment"), n("aRoster","Away roster adjustment"), n("homeAdv","Home-field points","default 1.5"),
            n("sd","Margin SD","default 14"), n("line","Optional total points line")
        ) + samples()
        "australian-rules" -> names() + listOf(
            n("hShots","Home scoring shots per entry"),n("hGoalRate","Home goals per scoring shot"),n("aShots","Away scoring shots per entry"),
            n("aGoalRate","Away goals per scoring shot"),n("entries","Expected entries per team"),
            n("hTerritory","Home territory adjustment"),n("aTerritory","Away territory adjustment"),
            n("hClearance","Home clearance adjustment"),n("aClearance","Away clearance adjustment"),
            n("hRoster","Home roster points adjustment"),n("aRoster","Away roster points adjustment"),
            n("homeAdv","Home advantage points","default 5"),n("sd","Margin SD","default 24"),n("line","Optional total points line")
        ) + samples()
        "baseball" -> names() + listOf(
            n("hRuns","Home baseline expected runs"),n("aRuns","Away baseline expected runs"),
            n("hLineup","Home lineup adjustment runs"),n("aLineup","Away lineup adjustment runs"),
            n("hStarter","Home starting-pitcher run prevention"),n("aStarter","Away starting-pitcher run prevention"),
            n("hBullpen","Home bullpen run prevention"),n("aBullpen","Away bullpen run prevention"),
            n("park","Park run factor","default 1.0"),n("homeAdv","Home field runs","default 0.15"),n("line","Optional total runs line")
        ) + samples()
        "basketball" -> names() + listOf(
            n("hOff","Home offensive rating / 100 possessions"),n("hDef","Home defensive rating / 100 possessions"),
            n("aOff","Away offensive rating / 100 possessions"),n("aDef","Away defensive rating / 100 possessions"),
            n("pace","Expected pace (possessions)"),n("homeAdv","Home-court points","default 2"),
            n("hRoster","Home roster point adjustment"),n("aRoster","Away roster point adjustment"),
            n("sd","Margin SD","default 12"),n("line","Optional total points line")
        ) + samples()
        "cricket" -> names() + listOf(
            t("format","Format: TEST, ODI or T20","T20"),n("hBat","Home batting runs per over"),n("aBat","Away batting runs per over"),
            n("hBowl","Home bowling runs conceded per over"),n("aBowl","Away bowling runs conceded per over"),
            n("overs","Expected overs per innings"),n("hSurvival","Home wicket survival factor","default 0.92"),
            n("aSurvival","Away wicket survival factor","default 0.92"),t("tossWinner","Optional toss winner (exact team name)"),
            t("tossDecision","Optional toss decision BAT or FIELD"),n("pitch","Pitch run multiplier","default 1"),
            n("weather","Weather lost-overs fraction","default 0"),n("hConditions","Home conditions runs adjustment"),
            n("aConditions","Away conditions runs adjustment"),n("drawPropensity","Test draw propensity","default 0.18")
        ) + samples()
        "hockey" -> names() + listOf(
            n("hShots","Home shots on target"),n("aShots","Away shots on target"),n("hConversion","Home shot conversion"),
            n("aConversion","Away shot conversion"),n("hKeeper","Home goalkeeper save rate"),n("aKeeper","Away goalkeeper save rate"),
            n("hCorners","Home penalty corners"),n("aCorners","Away penalty corners"),
            n("hCornerConversion","Home penalty-corner conversion"),n("aCornerConversion","Away penalty-corner conversion"),
            n("hPower","Home power-play adjustment"),n("aPower","Away power-play adjustment"),
            n("hDiscipline","Home discipline adjustment"),n("aDiscipline","Away discipline adjustment"),
            n("homeAdv","Home advantage goals","default 0.25"),n("line","Optional total goals line")
        ) + samples()
        "rugby-union" -> names() + listOf(
            n("hAttack","Home attack points per 22 entry"),n("hDefence","Home defence points allowed per 22 entry"),
            n("aAttack","Away attack points per 22 entry"),n("aDefence","Away defence points allowed per 22 entry"),
            n("entries","Expected 22 entries per team"),n("hSetPiece","Home set-piece adjustment"),n("aSetPiece","Away set-piece adjustment"),
            n("hDiscipline","Home discipline adjustment"),n("aDiscipline","Away discipline adjustment"),
            n("hRoster","Home roster adjustment"),n("aRoster","Away roster adjustment"),
            n("homeAdv","Home advantage points","default 2"),n("sd","Margin SD","default 12"),n("line","Optional total points line")
        ) + samples()
        "bandy","floorball","futsal","handball","ice-hockey","lacrosse","water-polo" -> names() + listOf(
            n("hOpp","Home scoring opportunities"),n("aOpp","Away scoring opportunities"),
            n("hConversion","Home scoring conversion rate"),n("aConversion","Away scoring conversion rate"),
            n("hSuppression","Home opponent suppression"),n("aSuppression","Away opponent suppression"),
            n("hKeeper","Home goalkeeper save rate (optional)"),n("aKeeper","Away goalkeeper save rate (optional)"),
            n("hSpecial","Home special-teams adjustment"),n("aSpecial","Away special-teams adjustment"),
            n("homeAdv","Home scoring advantage"),n("line","Optional total score line")
        ) + samples()
        else -> emptyList()
    }
}

@Composable
fun SportInsightsCard(sport: SportDefinition) {
    val guide = remember(sport.id) { SportMarketCatalog.forSport(sport.id) }
    val playbook = remember(sport.id) { GameAnalysisPlaybook.profileFor(sport.id) }
    Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("SPORT GUIDE & MARKET STRATEGY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(guide.description, style = MaterialTheme.typography.bodyMedium)
            Text("Markets to analyse", fontWeight = FontWeight.Bold)
            Text(guide.markets.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
            Text("Pre-match checklist", fontWeight = FontWeight.Bold)
            playbook.preMatchChecklist.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            Text("Market approach", fontWeight = FontWeight.Bold)
            Text(playbook.marketApproach, style = MaterialTheme.typography.bodySmall)
            Text("In-play review", fontWeight = FontWeight.Bold)
            Text(playbook.inPlayChecks, style = MaterialTheme.typography.bodySmall)
            Text("Pass conditions", fontWeight = FontWeight.Bold)
            playbook.passConditions.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            HorizontalDivider()
            Text("Settlement: ${guide.settlementWarning}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Strategies are research checklists, not instructions or guarantees. A market should be passed when current, comparable evidence is not available.",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun OddsPayoutToolsCard() {
    var mode by rememberSaveable { mutableStateOf("single") }
    var stake by rememberSaveable { mutableStateOf("10") }
    var odds by rememberSaveable { mutableStateOf("2.00") }
    var placeFraction by rememberSaveable { mutableStateOf("5") }
    var result by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    Card(shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("ODDS & PAYOUT CALCULATOR", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(mode == "single", { mode = "single"; result = null }, SegmentedButtonDefaults.itemShape(0, 3)) { Text("Single") }
                SegmentedButton(mode == "accumulator", { mode = "accumulator"; result = null }, SegmentedButtonDefaults.itemShape(1, 3)) { Text("Accumulator") }
                SegmentedButton(mode == "each-way", { mode = "each-way"; result = null }, SegmentedButtonDefaults.itemShape(2, 3)) { Text("Each-way") }
            }
            OutlinedTextField(stake, { stake = it }, Modifier.fillMaxWidth(), label = { Text("Total stake") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
            OutlinedTextField(odds, { odds = it }, Modifier.fillMaxWidth(),
                label = { Text(if (mode == "accumulator") "Leg decimal odds (comma-separated)" else "Decimal odds") },
                supportingText = { Text(if (mode == "accumulator") "Example: 1.80,2.10,1.95" else "Use the price displayed by your bookmaker") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
            if (mode == "each-way") {
                OutlinedTextField(placeFraction, { placeFraction = it }, Modifier.fillMaxWidth(),
                    label = { Text("Place fraction denominator") },
                    supportingText = { Text("Example: 5 means 1/5 of win-odds profit") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
            }
            Button(onClick = {
                try {
                    val amount = stake.toDouble()
                    result = when (mode) {
                        "accumulator" -> {
                            val prices = odds.split(',').map { it.trim().toDouble() }
                            val estimate = BookmakerPayoutCalculator.calculateAccumulator(amount, prices)
                            "Combined odds: ${String.format(Locale.US, "%.3f", estimate.combinedOdds)}\nGross return: ${String.format(Locale.US, "%.2f", estimate.grossReturn)}\nNet profit: ${String.format(Locale.US, "%.2f", estimate.netProfit)}"
                        }
                        "each-way" -> {
                            val estimate = BookmakerPayoutCalculator.calculateEachWay(amount, odds.toDouble(), placeFraction.toInt())
                            "Total stake split: win ${String.format(Locale.US, "%.2f", estimate.winStake)} + place ${String.format(Locale.US, "%.2f", estimate.placeStake)}\nPlace odds: ${String.format(Locale.US, "%.3f", estimate.placeOdds)}\nWinner gross/net: ${String.format(Locale.US, "%.2f", estimate.grossReturnIfWinner)} / ${String.format(Locale.US, "%.2f", estimate.netProfitIfWinner)}\nPlaced-only gross/net: ${String.format(Locale.US, "%.2f", estimate.grossReturnIfPlacedOnly)} / ${String.format(Locale.US, "%.2f", estimate.netProfitIfPlacedOnly)}\nUnplaced gross/net: ${String.format(Locale.US, "%.2f", estimate.grossReturnIfUnplaced)} / ${String.format(Locale.US, "%.2f", estimate.netProfitIfUnplaced)}"
                        }
                        else -> {
                            val estimate = BookmakerPayoutCalculator.calculate(amount, odds.toDouble())
                            "Gross return: ${String.format(Locale.US, "%.2f", estimate.grossReturn)}\nNet profit: ${String.format(Locale.US, "%.2f", estimate.netProfit)}\nRaw implied probability: ${String.format(Locale.US, "%.1f%%", 100.0 / estimate.decimalOdds)}"
                        }
                    }
                    error = null
                } catch (failure: Exception) {
                    result = null
                    error = failure.message ?: "Check the stake and odds."
                }
            }, modifier = Modifier.fillMaxWidth()) { Text("Calculate hypothetical payout") }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            result?.let {
                HorizontalDivider()
                Text(it, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
            Text("Illustrative arithmetic only. It does not fetch or verify prices or place bets. Each-way calculations assume equal win/place stakes and the entered place fraction; dead heats, deductions, non-runner rules and bookmaker terms are excluded. Accumulator calculations assume every leg wins.",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
