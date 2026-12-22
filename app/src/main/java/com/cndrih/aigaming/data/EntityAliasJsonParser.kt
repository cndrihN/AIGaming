package com.cndrih.aigaming.data

import com.cndrih.aigaming.domain.AliasEntityType
import com.cndrih.aigaming.domain.EntityAlias
import org.json.JSONArray
import org.json.JSONObject

/** Parses user-reviewed canonical identity mappings; no fuzzy aliases are inferred. */
object EntityAliasJsonParser {
    fun parse(json: String): List<EntityAlias> {
        val array = runCatching { JSONArray(json) }
            .getOrElse { throw IllegalArgumentException("Alias mappings must be a valid JSON array.") }
        return (0 until array.length()).map { index ->
            val item = array.optJSONObject(index)
                ?: throw IllegalArgumentException("Alias mapping #${index + 1} must be an object.")
            val type = runCatching {
                AliasEntityType.valueOf(item.optString("type").trim().uppercase())
            }.getOrElse { throw IllegalArgumentException("Alias mapping #${index + 1} type must be PARTICIPANT or COMPETITION.") }
            val aliasesJson = item.optJSONArray("aliases") ?: JSONArray()
            val aliases = (0 until aliasesJson.length()).mapNotNull { aliasesJson.optString(it).takeIf(String::isNotBlank) }.toSet()
            val idsJson = item.optJSONObject("providerIds") ?: JSONObject()
            val providerIds = buildMap {
                val keys = idsJson.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    idsJson.optString(key).takeIf(String::isNotBlank)?.let { put(key, it) }
                }
            }
            EntityAlias(
                entityType = type,
                canonicalId = item.optString("canonicalId").trim(),
                canonicalName = item.optString("canonicalName").trim(),
                aliases = aliases,
                providerIds = providerIds
            )
        }
    }
}
