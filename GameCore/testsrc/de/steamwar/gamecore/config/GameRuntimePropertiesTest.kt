package de.steamwar.gamecore.config

import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.nullValue
import org.junit.Test
import java.util.Properties
import java.util.UUID

class GameRuntimePropertiesTest {
    @Test
    fun loadsEveryFightSystemRuntimeProperty() {
        val blueLeader = UUID.randomUUID()
        val redLeader = UUID.randomUUID()
        val properties = Properties().apply {
            setProperty(GameRuntimeProperties.CHECK_SCHEMATIC_ID, "11")
            setProperty(GameRuntimeProperties.PREPARE_SCHEMATIC_ID, "12")
            setProperty(GameRuntimeProperties.REPLAY_ID, "-13")
            setProperty(GameRuntimeProperties.CONFIG_FILE, "event.yml")
            setProperty(GameRuntimeProperties.FIGHT_ID, "14")
            setProperty(GameRuntimeProperties.BLUE_LEADER, blueLeader.toString())
            setProperty(GameRuntimeProperties.RED_LEADER, redLeader.toString())
        }

        val runtime = GameRuntimeProperties.load(properties)

        assertThat(runtime.checkSchematicId, equalTo(11))
        assertThat(runtime.prepareSchematicId, equalTo(12))
        assertThat(runtime.replayId, equalTo(-13))
        assertThat(runtime.configFile, equalTo("event.yml"))
        assertThat(runtime.fightId, equalTo(14))
        assertThat(runtime.blueLeader, equalTo(blueLeader))
        assertThat(runtime.redLeader, equalTo(redLeader))
        assertThat(runtime.isReplayServer, equalTo(true))
    }

    @Test
    fun usesFightSystemDefaults() {
        val runtime = GameRuntimeProperties.load(Properties())

        assertThat(runtime.checkSchematicId, equalTo(0))
        assertThat(runtime.prepareSchematicId, equalTo(0))
        assertThat(runtime.replayId, equalTo(0))
        assertThat(runtime.configFile, equalTo("config.yml"))
        assertThat(runtime.fightId, equalTo(0))
        assertThat(runtime.blueLeader, nullValue())
        assertThat(runtime.redLeader, nullValue())
        assertThat(runtime.isReplayServer, equalTo(false))
    }
}
