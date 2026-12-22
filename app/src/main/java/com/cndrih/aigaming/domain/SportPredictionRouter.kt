package com.cndrih.aigaming.domain

/**
 * Explicit entry point from the sport catalogue to implemented domain baselines.
 * This router refuses to silently apply an unrelated model to an unsupported sport.
 */
object SportPredictionRouter {
    fun predictHeadToHead(
        sportId: String,
        input: EloContestInput
    ): EloContestPrediction {
        val sport = SportRegistry.requireById(sportId)
        require(sport.categoryType == SportCategoryType.SPORT) {
            "${sport.displayName} is a competition category; select its parent sport and competition."
        }
        require(sport.modelFamily == SportModelFamily.PLAYER_RATING) {
            "${sport.displayName} does not use the player-rating model family."
        }
        require(sport.availability == ModelAvailability.ELO_HEAD_TO_HEAD_BASELINE) {
            "A head-to-head rating baseline is not yet enabled for ${sport.displayName}."
        }
        return EloRatingPredictionEngine.predict(input)
    }

    fun predictBasketball(
        sportId: String,
        input: BasketballPredictionInput,
        totalPointsLine: Double? = null
    ): BasketballPredictionResult {
        val sport = SportRegistry.requireById(sportId)
        require(sport.categoryType == SportCategoryType.SPORT && sport.id == "basketball") {
            "${sport.displayName} is not the basketball model route."
        }
        require(sport.availability == ModelAvailability.BASKETBALL_BASELINE) {
            "The basketball baseline is not enabled for ${sport.displayName}."
        }
        return BasketballPredictionEngine.predict(input, totalPointsLine)
    }

    fun predictBaseball(
        sportId: String,
        input: BaseballPredictionInput,
        totalRunsLine: Double? = null
    ): BaseballPredictionResult {
        val sport = SportRegistry.requireById(sportId)
        require(sport.categoryType == SportCategoryType.SPORT && sport.id == "baseball") {
            "${sport.displayName} is not the baseball model route."
        }
        require(sport.availability == ModelAvailability.BASEBALL_BASELINE) {
            "The baseball baseline is not enabled for ${sport.displayName}."
        }
        return BaseballPredictionEngine.predict(input, totalRunsLine)
    }
    fun predictAustralianRules(sportId: String, input: AustralianRulesPredictionInput, totalPointsLine: Double? = null): AustralianRulesPredictionResult {
        require(sportId == "australian-rules" && SportRegistry.requireById(sportId).availability == ModelAvailability.AUSTRALIAN_RULES_BASELINE)
        return AustralianRulesPredictionEngine.predict(input, totalPointsLine)
    }
    fun predictCricket(sportId: String, input: CricketPredictionInput): CricketPredictionResult {
        require(sportId == "cricket" && SportRegistry.requireById(sportId).availability == ModelAvailability.CRICKET_FORMAT_BASELINES)
        return CricketPredictionEngine.predict(input)
    }
    fun predictHockey(sportId: String, input: HockeyPredictionInput, totalGoalsLine: Double? = null): HockeyPredictionResult {
        require(sportId == "hockey" && SportRegistry.requireById(sportId).availability == ModelAvailability.HOCKEY_BASELINE)
        return HockeyPredictionEngine.predict(input, totalGoalsLine)
    }
    fun predictAmericanFootball(
        sportId: String,
        input: AmericanFootballPredictionInput,
        totalPointsLine: Double? = null
    ): AmericanFootballPredictionResult {
        val sport = SportRegistry.requireById(sportId)
        require(sport.categoryType == SportCategoryType.SPORT && sport.id == "american-football") {
            "${sport.displayName} is not the American Football model route."
        }
        require(sport.availability == ModelAvailability.AMERICAN_FOOTBALL_BASELINE) {
            "The American Football baseline is not enabled for ${sport.displayName}."
        }
        return AmericanFootballPredictionEngine.predict(input, totalPointsLine)
    }
    fun predictRugbyUnion(
        sportId: String,
        input: RugbyUnionPredictionInput,
        totalPointsLine: Double? = null
    ): RugbyUnionPredictionResult {
        val sport = SportRegistry.requireById(sportId)
        require(sport.categoryType == SportCategoryType.SPORT && sport.id == "rugby-union") {
            "${sport.displayName} is not the Rugby Union model route."
        }
        require(sport.availability == ModelAvailability.RUGBY_UNION_BASELINE) {
            "The Rugby Union baseline is not enabled for ${sport.displayName}."
        }
        return RugbyUnionPredictionEngine.predict(input, totalPointsLine)
    }
    fun predictAdditionalTeamSport(sportId: String, input: TeamSportRateInput, overLine: Double? = null): TeamSportRateResult {
        val expected = when (sportId) {
            "bandy" -> TeamSportCode.BANDY
            "handball" -> TeamSportCode.HANDBALL
            "ice-hockey" -> TeamSportCode.ICE_HOCKEY
            "floorball" -> TeamSportCode.FLOORBALL
            "futsal" -> TeamSportCode.FUTSAL
            "lacrosse" -> TeamSportCode.LACROSSE
            "water-polo" -> TeamSportCode.WATER_POLO
            else -> throw IllegalArgumentException("No additional team-sport baseline for " + sportId)
        }
        val definition = SportRegistry.requireById(sportId)
        require(definition.categoryType == SportCategoryType.SPORT && definition.availability == ModelAvailability.TEAM_SPORT_RATE_BASELINE)
        require(input.sport == expected) { "Input sport does not match route " + sportId }
        return TeamSportRateEngine.predict(input, overLine)
    }
    fun predictCombat(input: CombatPredictionInput): CombatPredictionResult {
        val expected = SportRegistry.requireById(input.sportId)
        require(expected.availability == ModelAvailability.COMBAT_BASELINE)
        return CombatPredictionEngine.predict(input)
    }

    fun predictVolleyball(input: VolleyballPredictionInput): VolleyballPredictionResult {
        require(SportRegistry.requireById("volleyball").availability == ModelAvailability.VOLLEYBALL_SET_BASELINE)
        return VolleyballPredictionEngine.predict(input)
    }

    fun predictEsports(input: EsportsPredictionInput): EsportsPredictionResult {
        require(SportRegistry.requireById("esports").availability == ModelAvailability.ESPORTS_SERIES_BASELINE)
        return EsportsPredictionEngine.predict(input)
    }

    fun predictFieldEvent(input: FieldEventPredictionInput): FieldEventPredictionResult {
        val sport = SportRegistry.requireById(input.sportId)
        require(sport.availability == ModelAvailability.FIELD_EVENT_BASELINE)
        return FieldEventPredictionEngine.predict(input)
    }

    fun predictIndividualMatch(input: IndividualMatchPredictionInput): IndividualMatchPredictionResult {
        val sport = SportRegistry.requireById(input.sportId)
        require(sport.availability == ModelAvailability.INDIVIDUAL_FORMAT_BASELINE)
        return IndividualMatchPredictionEngine.predict(input)
    }

    fun predictGaelic(input: GaelicSportsPredictionInput): GaelicSportsPredictionResult {
        require(SportRegistry.requireById("gaelic-sports").availability == ModelAvailability.GAELIC_SCORE_BASELINE)
        return GaelicSportsPredictionEngine.predict(input)
    }
}
