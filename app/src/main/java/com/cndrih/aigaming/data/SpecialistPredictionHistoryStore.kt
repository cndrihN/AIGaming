package com.cndrih.aigaming.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class SpecialistPredictionHistoryEntry(
    val id: String,
    val sportId: String,
    val title: String,
    val summary: String,
    val inputs: Map<String, String>,
    val createdAtEpochMs: Long
)

/** Local-only history for deterministic specialist model runs. */
class SpecialistPredictionHistoryStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "specialist_prediction_history_v1",
        Context.MODE_PRIVATE
    )

    @Synchronized
    fun save(
        sportId: String,
        title: String,
        summary: String,
        inputs: Map<String, String>
    ): SpecialistPredictionHistoryEntry {
        require(sportId.isNotBlank() && title.isNotBlank() && summary.isNotBlank())
        val savedInputs = inputs.entries.take(60).associate { (key, value) ->
            key.take(80) to value.take(12_000)
        }
        val entry = SpecialistPredictionHistoryEntry(
            id = UUID.randomUUID().toString(),
            sportId = sportId.take(80),
            title = title.take(120),
            summary = summary.take(12_000),
            inputs = savedInputs,
            createdAtEpochMs = System.currentTimeMillis()
        )
        val next = (listOf(entry) + readAll().filterNot { it.id == entry.id }).take(MAX_ENTRIES)
        val array = JSONArray().apply {
            next.forEach { row ->
                put(
                    JSONObject()
                        .put("id", row.id)
                        .put("sportId", row.sportId)
                        .put("title", row.title)
                        .put("summary", row.summary)
                        .put("createdAtEpochMs", row.createdAtEpochMs)
                        .put("inputs", JSONObject(row.inputs))
                )
            }
        }
        preferences.edit().putString(KEY_ENTRIES, array.toString()).apply()
        return entry
    }

    @Synchronized
    fun recent(sportId: String? = null, limit: Int = 20): List<SpecialistPredictionHistoryEntry> {
        require(limit in 1..100)
        return readAll()
            .asSequence()
            .filter { sportId == null || it.sportId == sportId }
            .sortedByDescending { it.createdAtEpochMs }
            .take(limit)
            .toList()
    }

    private fun readAll(): List<SpecialistPredictionHistoryEntry> {
        val array = runCatching { JSONArray(preferences.getString(KEY_ENTRIES, "[]")) }
            .getOrElse { JSONArray() }
        return (0 until array.length()).mapNotNull { index ->
            val row = array.optJSONObject(index) ?: return@mapNotNull null
            val id = row.optString("id")
            val sport = row.optString("sportId")
            val title = row.optString("title")
            val summary = row.optString("summary")
            val created = row.optLong("createdAtEpochMs", 0L)
            if (id.isBlank() || sport.isBlank() || title.isBlank() || summary.isBlank() || created <= 0L) {
                return@mapNotNull null
            }
            val inputJson = row.optJSONObject("inputs") ?: JSONObject()
            val inputs = buildMap {
                val keys = inputJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, inputJson.optString(key).take(12_000))
                }
            }
            SpecialistPredictionHistoryEntry(
                id = id,
                sportId = sport,
                title = title,
                summary = summary,
                inputs = inputs,
                createdAtEpochMs = created
            )
        }
    }

    private companion object {
        const val KEY_ENTRIES = "entries"
        const val MAX_ENTRIES = 100
    }
}
