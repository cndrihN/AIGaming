package com.cndrih.aigaming.data

data class BookmakerPlatform(
    val key: String,
    val displayName: String,
    val website: String?,
    val logoUrl: String?
)

/**
 * Known official domains for bookmakers documented by The Odds API.
 * A bookmaker not in this catalogue remains visible by provider title but receives no guessed link.
 */
object BookmakerPlatformCatalog {
    private data class Brand(val domain: String, val website: String)

    private val brands = mapOf(
        "bet365_au" to Brand("bet365.com.au", "https://www.bet365.com.au/"),
        "betfair_ex_au" to Brand("betfair.com.au", "https://www.betfair.com.au/"),
        "betr_au" to Brand("betr.com.au", "https://www.betr.com.au/"),
        "betright" to Brand("betright.com.au", "https://www.betright.com.au/"),
        "ladbrokes_au" to Brand("ladbrokes.com.au", "https://www.ladbrokes.com.au/"),
        "neds" to Brand("neds.com.au", "https://www.neds.com.au/"),
        "picklebet_au" to Brand("picklebet.com", "https://picklebet.com/"),
        "playup" to Brand("playup.com.au", "https://www.playup.com.au/"),
        "pointsbetau" to Brand("pointsbet.com.au", "https://pointsbet.com.au/"),
        "sportsbet" to Brand("sportsbet.com.au", "https://www.sportsbet.com.au/"),
        "swiftbet" to Brand("swiftbet.com.au", "https://swiftbet.com.au/"),
        "tab" to Brand("tab.com.au", "https://www.tab.com.au/"),
        "tabtouch" to Brand("tabtouch.mobi", "https://www.tabtouch.mobi/"),
        "unibet" to Brand("unibet.com.au", "https://www.unibet.com.au/"),
        "onexbet" to Brand("1xbet.com", "https://1xbet.com/"),
        "sport888" to Brand("888sport.com", "https://www.888sport.com/"),
        "betsson" to Brand("betsson.com", "https://www.betsson.com/"),
        "betvictor" to Brand("betvictor.com", "https://www.betvictor.com/"),
        "pinnacle" to Brand("pinnacle.com", "https://www.pinnacle.com/"),
        "williamhill" to Brand("williamhill.com", "https://www.williamhill.com/"),
        "matchbook" to Brand("matchbook.com", "https://www.matchbook.com/"),
        "coolbet" to Brand("coolbet.com", "https://www.coolbet.com/"),
        "marathonbet" to Brand("marathonbet.co.uk", "https://www.marathonbet.co.uk/"),
        "betonlineag" to Brand("betonline.ag", "https://www.betonline.ag/"),
        "betmgm" to Brand("betmgm.com", "https://sports.betmgm.com/"),
        "fanduel" to Brand("fanduel.com", "https://sportsbook.fanduel.com/"),
        "draftkings" to Brand("draftkings.com", "https://sportsbook.draftkings.com/")
    )

    fun resolve(key: String, providerTitle: String): BookmakerPlatform {
        val brand = brands[key.lowercase(java.util.Locale.ROOT)]
        val favicon = brand?.domain?.let {
            "https://www.google.com/s2/favicons?domain=$it&sz=128"
        }
        return BookmakerPlatform(
            key = key,
            displayName = providerTitle.ifBlank { key },
            website = brand?.website,
            logoUrl = favicon
        )
    }
}
