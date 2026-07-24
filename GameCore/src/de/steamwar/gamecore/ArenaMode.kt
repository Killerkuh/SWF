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

import de.steamwar.gamecore.config.GameRuntimeProperties
import java.util.Collections
import java.util.EnumSet

/**
 * Canonical arena mode model, ported from FightSystem.
 */
enum class ArenaMode {
    NORMAL,
    EVENT,
    TEST,
    CHECK,
    PREPARE,
    REPLAY;

    companion object {
        @JvmField val All: Set<ArenaMode> = immutable(EnumSet.allOf(ArenaMode::class.java))

        @JvmField val Normal: Set<ArenaMode> = immutable(EnumSet.of(NORMAL))
        @JvmField val Check: Set<ArenaMode> = immutable(EnumSet.of(CHECK))
        @JvmField val Event: Set<ArenaMode> = immutable(EnumSet.of(EVENT))
        @JvmField val Test: Set<ArenaMode> = immutable(EnumSet.of(TEST, CHECK))
        @JvmField val Prepare: Set<ArenaMode> = immutable(EnumSet.of(PREPARE))
        @JvmField val Replay: Set<ArenaMode> = immutable(EnumSet.of(REPLAY, TEST))

        @JvmField val AntiReplay: Set<ArenaMode> = complement(REPLAY)
        @JvmField val AntiTest: Set<ArenaMode> = complement(TEST, CHECK)
        @JvmField val AntiEvent: Set<ArenaMode> = complement(EVENT)
        @JvmField val AntiTestCheckPrepare: Set<ArenaMode> = complement(TEST, CHECK, PREPARE)
        @JvmField val AntiPrepare: Set<ArenaMode> = complement(PREPARE)
        @JvmField val VariableTeams: Set<ArenaMode> = complement(EVENT, REPLAY, CHECK)
        @JvmField val ManualTeams: Set<ArenaMode> = complement(EVENT, REPLAY)
        @JvmField val RankedEvent: Set<ArenaMode> = immutable(EnumSet.of(EVENT, REPLAY))
        @JvmField val Restartable: Set<ArenaMode> = immutable(EnumSet.of(NORMAL, TEST))
        @JvmField val NotRestartable: Set<ArenaMode> = immutable(EnumSet.of(EVENT, REPLAY))
        @JvmField val SoloLeader: Set<ArenaMode> = immutable(EnumSet.of(TEST, CHECK, PREPARE))
        @JvmField val NotOnBau: Set<ArenaMode> = complement(TEST, CHECK, PREPARE, REPLAY)
        @JvmField val SeriousFight: Set<ArenaMode> = complement(TEST, CHECK, REPLAY)

        @JvmStatic
        fun from(properties: GameRuntimeProperties): ArenaMode = when {
            properties.checkSchematicId != 0 -> CHECK
            properties.prepareSchematicId != 0 -> PREPARE
            properties.fightId >= 1 -> EVENT
            properties.fightId == -1 -> TEST
            properties.replayId != 0 -> REPLAY
            else -> NORMAL
        }

        private fun complement(vararg modes: ArenaMode): Set<ArenaMode> =
            immutable(EnumSet.complementOf(EnumSet.copyOf(modes.toSet())))

        private fun immutable(modes: EnumSet<ArenaMode>): Set<ArenaMode> =
            Collections.unmodifiableSet(modes)
    }
}
