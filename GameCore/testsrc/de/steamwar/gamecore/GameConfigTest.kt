package de.steamwar.gamecore

import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.nullValue
import org.junit.Test

class GameConfigTest {
    @Test
    fun usesFightSystemDefaults() {
        assertThat(GameConfig.CheckSchemID, equalTo(0))
        assertThat(GameConfig.PrepareSchemID, equalTo(0))
        assertThat(GameConfig.ReplayID, equalTo(0))
        assertThat(GameConfig.ConfigFile, equalTo("config.yml"))
        assertThat(GameConfig.EventKampfID, equalTo(0))
        assertThat(GameConfig.BlueLeader, nullValue())
        assertThat(GameConfig.RedLeader, nullValue())
        assertThat(GameConfig.mode, equalTo(ArenaMode.NORMAL))
        assertThat(GameConfig.test(), equalTo(false))
        assertThat(GameConfig.replayserver(), equalTo(false))
    }
}
