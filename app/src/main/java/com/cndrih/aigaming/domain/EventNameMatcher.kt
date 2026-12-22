package com.cndrih.aigaming.domain

/** Matches only the same two named participants; no fuzzy or partial team matching. */
object EventNameMatcher {
    fun isExactMatch(
        requestedHome: String,
        requestedAway: String,
        feedHome: String,
        feedAway: String
    ): Boolean {
        val home = normalize(requestedHome)
        val away = normalize(requestedAway)
        val candidateHome = normalize(feedHome)
        val candidateAway = normalize(feedAway)
        if (home.isBlank() || away.isBlank() || candidateHome.isBlank() || candidateAway.isBlank()) {
            return false
        }
        return (home == candidateHome && away == candidateAway) ||
            (home == candidateAway && away == candidateHome)
    }

    fun isSameSelection(requested: String, offered: String): Boolean {
        val left = normalize(requested)
        val right = normalize(offered)
        if (left.isBlank() || right.isBlank()) return false
        if (left == right) return true
        return left in DRAW_NAMES && right in DRAW_NAMES
    }

    private fun normalize(value: String): String =
        value.lowercase(java.util.Locale.ROOT).filter { it.isLetterOrDigit() }

    private val DRAW_NAMES = setOf("draw", "tie", "thedraw", "x")
}
