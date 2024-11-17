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

import com.comphenix.tinyprotocol.Reflection
import de.steamwar.kotlin.KotlinCore
import de.steamwar.sql.SteamwarUser
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerLocaleChangeEvent
import java.util.Locale

object LanguageListener: Listener {

    private val getHandleMethod = Reflection.getMethod("{obc}.entity.CraftPlayer", "getHandle")
    private val localeField = Reflection.getField("{nms.server.level}.EntityPlayer", "adventure\$locale", Locale::class.java)

    private val Player.handle
        get() = getHandleMethod.invoke(this)

    private var Player.adventureLocale
        get() = localeField.get(handle) as Locale
        set(value) {
            localeField.set(handle, value)
        }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOWEST)
    fun onPlayerJoin(event: PlayerJoinEvent) {
        event.player.adventureLocale = SteamwarUser.get(event.player.uniqueId).locale
    }

    @EventHandler
    fun onPlayerConfig(event: PlayerLocaleChangeEvent) {
        Bukkit.getScheduler().runTask(KotlinCore.plugin, Runnable {
            event.player.adventureLocale = SteamwarUser.get(event.player.uniqueId).locale
        })
    }
}