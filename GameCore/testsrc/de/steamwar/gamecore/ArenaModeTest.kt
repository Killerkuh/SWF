package de.steamwar.gamecore

import de.steamwar.gamecore.config.GameRuntimeProperties
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.junit.Test
import java.util.Properties

class ArenaModeTest {
    @Test
    fun resolvesEveryFightSystemArenaMode() {
        assertThat(mode(), equalTo(ArenaMode.NORMAL))
        assertThat(mode(GameRuntimeProperties.FIGHT_ID to "42"), equalTo(ArenaMode.EVENT))
        assertThat(mode(GameRuntimeProperties.FIGHT_ID to "-1"), equalTo(ArenaMode.TEST))
        assertThat(mode(GameRuntimeProperties.REPLAY_ID to "42"), equalTo(ArenaMode.REPLAY))
        assertThat(mode(GameRuntimeProperties.PREPARE_SCHEMATIC_ID to "42"), equalTo(ArenaMode.PREPARE))
        assertThat(mode(GameRuntimeProperties.CHECK_SCHEMATIC_ID to "42"), equalTo(ArenaMode.CHECK))
    }

    @Test
    fun keepsFightSystemResolutionPrecedence() {
        val resolved = mode(
            GameRuntimeProperties.CHECK_SCHEMATIC_ID to "1",
            GameRuntimeProperties.PREPARE_SCHEMATIC_ID to "2",
            GameRuntimeProperties.FIGHT_ID to "3",
            GameRuntimeProperties.REPLAY_ID to "4",
        )

        assertThat(resolved, equalTo(ArenaMode.CHECK))
    }

    private fun mode(vararg values: Pair<String, String>): ArenaMode {
        val properties = Properties().apply {
            values.forEach { (name, value) -> setProperty(name, value) }
        }
        return ArenaMode.from(GameRuntimeProperties.load(properties))
    }
}
