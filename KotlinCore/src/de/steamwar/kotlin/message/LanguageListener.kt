/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2024 SteamWar.de-Serverteam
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

package de.steamwar.kotlin.message

import de.steamwar.kotlin.KotlinCore
import de.steamwar.sql.SteamwarUser
import org.bukkit.Bukkit
import org.bukkit.craftbukkit.v1_21_R1.entity.CraftPlayer
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerLocaleChangeEvent

object LanguageListener: Listener {

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOWEST)
    fun onPlayerJoin(event: PlayerJoinEvent) {
        val user = SteamwarUser.get(event.player.uniqueId)
        val player = event.player as CraftPlayer
        player.handle.`adventure$locale` = user.locale
    }

    @EventHandler
    fun onPlayerConfig(event: PlayerLocaleChangeEvent) {
        Bukkit.getScheduler().runTask(KotlinCore.plugin, Runnable {
            val user = SteamwarUser.get(event.player.uniqueId)
            val player = event.player as CraftPlayer
            player.handle.`adventure$locale` = user.locale
        })
    }
}