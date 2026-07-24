/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2026 SteamWar.de-Serverteam
 *
 *   This program is free software: you can redistribute it and/or modify
 *   it under the terms of the GNU Affero General Public License as published by
 *   the Free Software Foundation, either version 3 of the License, or
 *   (at your option) any later version.
 */

package de.steamwar.gamecore.config

import java.util.Properties
import java.util.UUID

/**
 * Typed view of every JVM system property historically consumed by FightSystem.
 *
 * Other game modes use the same names and parser, so launch behavior is
 * consistent across the complete GameCore family.
 */
data class GameRuntimeProperties(
    val checkSchematicId: Int,
    val prepareSchematicId: Int,
    val replayId: Int,
    val configFile: String,
    val fightId: Int,
    val blueLeader: UUID?,
    val redLeader: UUID?,
) {
    val isReplayServer: Boolean
        get() = replayId < 0

    companion object {
        const val CHECK_SCHEMATIC_ID = "checkSchemID"
        const val PREPARE_SCHEMATIC_ID = "prepareSchemID"
        const val REPLAY_ID = "replay"
        const val CONFIG_FILE = "config"
        const val FIGHT_ID = "fightID"
        const val BLUE_LEADER = "blueLeader"
        const val RED_LEADER = "redLeader"

        @JvmStatic
        @JvmOverloads
        fun load(properties: Properties = System.getProperties()): GameRuntimeProperties =
            GameRuntimeProperties(
                checkSchematicId = properties.int(CHECK_SCHEMATIC_ID),
                prepareSchematicId = properties.int(PREPARE_SCHEMATIC_ID),
                replayId = properties.int(REPLAY_ID),
                configFile = properties.getProperty(CONFIG_FILE, "config.yml"),
                fightId = properties.int(FIGHT_ID),
                blueLeader = properties.uuid(BLUE_LEADER),
                redLeader = properties.uuid(RED_LEADER),
            )

        private fun Properties.int(name: String): Int =
            getProperty(name, "0").toInt()

        private fun Properties.uuid(name: String): UUID? =
            getProperty(name)?.let(UUID::fromString)
    }
}
