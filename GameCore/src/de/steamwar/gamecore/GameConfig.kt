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

package de.steamwar.gamecore

import java.util.UUID

/**
 * Runtime configuration shared by all GameCore game modes.
 *
 * The values are supplied as JVM system properties by the game server launcher.
 */
object GameConfig {
    @JvmField
    val CheckSchemID: Int = System.getProperty("checkSchemID", "0").toInt()

    @JvmField
    val PrepareSchemID: Int = System.getProperty("prepareSchemID", "0").toInt()

    @JvmField
    val ReplayID: Int = System.getProperty("replay", "0").toInt()

    @JvmField
    val ConfigFile: String = System.getProperty("config", "config.yml")

    @JvmField
    val EventKampfID: Int = System.getProperty("fightID", "0").toInt()

    @JvmField
    val BlueLeader: UUID? = System.getProperty("blueLeader")?.let(UUID::fromString)

    @JvmField
    val RedLeader: UUID? = System.getProperty("redLeader")?.let(UUID::fromString)

    @JvmField
    val mode: ArenaMode = resolveArenaMode(CheckSchemID, PrepareSchemID, EventKampfID, ReplayID)

    @JvmStatic
    fun test(): Boolean = ArenaMode.Test.contains(mode)

    @JvmStatic
    fun replayserver(): Boolean = ReplayID < 0

    internal fun resolveArenaMode(
        checkSchemID: Int,
        prepareSchemID: Int,
        eventKampfID: Int,
        replayID: Int,
    ): ArenaMode = when {
        checkSchemID != 0 -> ArenaMode.CHECK
        prepareSchemID != 0 -> ArenaMode.PREPARE
        eventKampfID >= 1 -> ArenaMode.EVENT
        eventKampfID == -1 -> ArenaMode.TEST
        replayID != 0 -> ArenaMode.REPLAY
        else -> ArenaMode.NORMAL
    }
}
