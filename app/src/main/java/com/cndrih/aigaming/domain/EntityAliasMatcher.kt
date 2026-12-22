package com.cndrih.aigaming.domain

import java.text.Normalizer
import java.util.Locale

enum class AliasEntityType { PARTICIPANT, COMPETITION }

data class EntityAlias(
    val entityType: AliasEntityType,
    val canonicalId: String,
    val canonicalName: String,
    val aliases: Set<String>,
    val providerIds: Map<String, String> = emptyMap()
) {
    init {
        require(canonicalId.isNotBlank() && canonicalName.isNotBlank())
        require(aliases.none { it.isBlank() })
        require(providerIds.all { it.key.isNotBlank() && it.value.isNotBlank() })
    }
}

sealed interface AliasResolution {
    data class Matched(val canonicalId: String, val canonicalName: String, val matchedAlias: String) : AliasResolution
    data class Ambiguous(val canonicalIds: Set<String>) : AliasResolution
    data object Unmatched : AliasResolution
}

/**
 * Conservative alias resolver. Normalization handles punctuation, case and diacritics, but
 * deliberately does not use fuzzy similarity: a wrong team/competition merge contaminates history.
 */
class EntityAliasMatcher(aliases: Collection<EntityAlias>) {
    private val aliases = aliases.toList()

    init {
        require(this.aliases.map { it.entityType to it.canonicalId }.distinct().size == this.aliases.size) {
            "Each entity type/canonical ID pair must be unique."
        }
    }

    fun resolve(
        entityType: AliasEntityType,
        providerId: String,
        providerEntityId: String?,
        displayName: String
    ): AliasResolution {
        val normalizedName = normalize(displayName)
        if (normalizedName.isBlank()) return AliasResolution.Unmatched

        val candidates = aliases.filter { it.entityType == entityType }
        if (!providerEntityId.isNullOrBlank() && providerId.isNotBlank()) {
            val byProviderId = candidates.filter { it.providerIds[providerId] == providerEntityId }
            if (byProviderId.size == 1) {
                val found = byProviderId.single()
                return AliasResolution.Matched(found.canonicalId, found.canonicalName, providerEntityId)
            }
            if (byProviderId.size > 1) return AliasResolution.Ambiguous(byProviderId.map { it.canonicalId }.toSet())
        }

        val matched = candidates.filter { entity ->
            sequenceOf(entity.canonicalName).plus(entity.aliases.asSequence())
                .any { normalize(it) == normalizedName }
        }
        return when (matched.size) {
            0 -> AliasResolution.Unmatched
            1 -> AliasResolution.Matched(
                matched.single().canonicalId,
                matched.single().canonicalName,
                displayName
            )
            else -> AliasResolution.Ambiguous(matched.map { it.canonicalId }.toSet())
        }
    }

    companion object {
        fun normalize(value: String): String {
            val decomposed = Normalizer.normalize(value.trim(), Normalizer.Form.NFD)
            return decomposed
                .replace(Regex("\\p{M}+"), "")
                .lowercase(Locale.ROOT)
                .replace("&", " and ")
                .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
                .trim()
                .replace(Regex("\\s+"), " ")
        }
    }
}
