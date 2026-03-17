/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2026 SteamWar.de-Serverteam
 *
 *   This program is free software: you can redistribute it and/or modify
 *   it under the terms of the GNU Affero General Public License as published by
 *   the Free Software Foundation, either version 3 of the License, or
 *   (at your option) any later version.
 *
 *   This program is distributed in the hope that it will be useful,
 *   but WITHOUT ANY WARRANTY; without even the implied warranty of
 *   MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *   GNU Affero General Public License for more details.
 *
 *   You should have received a copy of the GNU Affero General Public License
 *   along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.modularfightsystem

enum class ArenaMode {
    NORMAL,
    EVENT,
    TEST,
    CHECK,
    PREPARE,
    REPLAY;

    companion object {
        val All = enumSetAll<ArenaMode>()

        val Normal = enumSetOf(NORMAL)
        val Event = enumSetOf(EVENT)
        val Test = enumSetOf(TEST)
        val Check = enumSetOf(CHECK)
        val Prepare = enumSetOf(PREPARE)
        val Replay = enumSetOf(REPLAY)

        val AntiReplay = Replay.complement()
        val AntiTest = Test.complement()
        val AntiEvent = Event.complement()
        val AntiTestCheckPrepare = enumSetOf(TEST, CHECK, PREPARE).complement()
        val AntiPrepare = Prepare.complement()
        val VariableTeams = enumSetOf(EVENT, REPLAY, CHECK).complement()
        val ManualTeams = enumSetOf(EVENT, REPLAY).complement()
        val RankedEvent = enumSetOf(EVENT, REPLAY)
        val Restartable = enumSetOf(NORMAL, TEST)
        val NotRestartable = enumSetOf(EVENT, REPLAY)
        val SoloLeader = enumSetOf(TEST, CHECK, PREPARE)
        val NotOnBau = enumSetOf(TEST, CHECK, PREPARE, REPLAY).complement()
        val SeriousFight = enumSetOf(TEST, CHECK, REPLAY).complement()
    }
}