package de.steamwar.gamecore

import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.junit.Test

class ArenaModeTest {
    @Test
    fun resolvesEveryFightSystemArenaMode() {
        assertThat(mode(), equalTo(ArenaMode.NORMAL))
        assertThat(mode(eventKampfID = 42), equalTo(ArenaMode.EVENT))
        assertThat(mode(eventKampfID = -1), equalTo(ArenaMode.TEST))
        assertThat(mode(replayID = 42), equalTo(ArenaMode.REPLAY))
        assertThat(mode(prepareSchemID = 42), equalTo(ArenaMode.PREPARE))
        assertThat(mode(checkSchemID = 42), equalTo(ArenaMode.CHECK))
    }

    @Test
    fun keepsFightSystemResolutionPrecedence() {
        val resolved = mode(checkSchemID = 1, prepareSchemID = 2, eventKampfID = 3, replayID = 4)

        assertThat(resolved, equalTo(ArenaMode.CHECK))
    }

    private fun mode(
        checkSchemID: Int = 0,
        prepareSchemID: Int = 0,
        eventKampfID: Int = 0,
        replayID: Int = 0,
    ): ArenaMode = GameConfig.resolveArenaMode(checkSchemID, prepareSchemID, eventKampfID, replayID)
}
