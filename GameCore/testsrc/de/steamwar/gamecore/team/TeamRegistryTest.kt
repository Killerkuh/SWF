package de.steamwar.gamecore.team

import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.junit.Test

class TeamRegistryTest {
    private data class Team(
        private val id: String,
        private val players: Collection<String>,
    ) : GameTeam<String> {
        override fun teamId() = id
        override fun members() = players
    }

    @Test
    fun findsMembersAndOppositeTeam() {
        val red = Team("red", listOf("Ada"))
        val blue = Team("blue", listOf("Linus"))
        val registry = TeamRegistry(listOf(red, blue))

        assertThat(registry.findTeam("Ada"), equalTo(red))
        assertThat(registry.opposite(red), equalTo(blue))
    }
}
