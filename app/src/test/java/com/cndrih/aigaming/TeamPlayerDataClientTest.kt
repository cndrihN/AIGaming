package com.cndrih.aigaming

import com.cndrih.aigaming.data.TeamPlayerDataClient
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class TeamPlayerDataClientTest {
    @Test fun parsesTeamAndRejectsUnsafeImageUrls() {
        val team = TeamPlayerDataClient.parseTeam(
            JSONObject("""{"id":"club-1","name":"Example FC","logoUrl":"javascript:alert(1)","rank":2,"played":10,"wins":7}"""),
            1234L
        )
        assertEquals("Example FC", team.name)
        assertEquals(2, team.rank)
        assertEquals(10, team.played)
        assertNull(team.logoUrl)
        assertEquals(1234L, team.updatedAtEpochMs)
    }

    @Test fun parsesPlayerSeasonHistory() {
        val player = TeamPlayerDataClient.parsePlayer(
            JSONObject("""{"id":"p-1","teamId":"club-1","name":"Sample Player","position":"Forward","number":9,"appearances":12,"goals":8,"history":[{"season":"2025/26","team":"Example FC","appearances":20,"goals":11,"assists":4}]}"""),
            2000L
        )
        assertEquals("Sample Player", player.name)
        assertEquals(8, player.goals)
        assertEquals(1, player.history.size)
        assertEquals("2025/26", player.history.single().season)
        assertEquals(11, player.history.single().goals)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPlayerWithoutTeamId() {
        TeamPlayerDataClient.parsePlayer(JSONObject("""{"id":"p-1","name":"Missing team"}"""), 1L)
    }
}
