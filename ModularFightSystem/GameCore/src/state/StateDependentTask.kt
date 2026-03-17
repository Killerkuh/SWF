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

import de.steamwar.modularfightsystem.ArenaMode
import de.steamwar.modularfightsystem.Config
import de.steamwar.modularfightsystem.KEnumSet
import org.bukkit.Bukkit
import org.bukkit.scheduler.BukkitTask

class StateDependentTask(active: Boolean, states: KEnumSet<*>, val runnable: () -> Unit, val delay: Long, val period: Long): StateDependent(active, states) {
    constructor(modes: KEnumSet<ArenaMode>, states: KEnumSet<*>, runnable: () -> Unit, delay: Long, period: Long) : this(
        Config.mode in modes, states, runnable, delay, period)

    init {
        register()
    }

    var task: BukkitTask? = null

    override fun enable() {
        task = Bukkit.getScheduler().runTaskTimer(Config.plugin, runnable, delay, period)
    }

    override fun disable() {
        task?.cancel()
    }
}