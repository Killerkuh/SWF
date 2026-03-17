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

package de.steamwar.modularfightsystem.state

abstract class FightStateMachine<T: Enum<*>>(initialState: T) {
    init {
        instance = this
    }

    var state: T = initialState
        set(value) {
            field = value

            stateDependents.forEach { dependent -> dependent.enabled = value in dependent.states }
        }

    private val stateDependents = mutableListOf<StateDependent>()

    fun register(stateDependent: StateDependent) {
        if (stateDependent.states.isEmpty() or !stateDependent.active) return
        stateDependents.add(stateDependent)
        stateDependent.enabled = state in stateDependent.states
    }

    companion object {
        lateinit var instance: FightStateMachine<*>
            private set
    }
}