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

package de.steamwar.bausystem.features.cannonCore

import de.steamwar.bausystem.BauSystem
import de.steamwar.bausystem.utils.ItemUtils
import de.steamwar.core.SWPlayer
import de.steamwar.inventory.SWItem
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerItemHeldEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.plugin.java.JavaPlugin

object CannonCoreWand : Listener {
    val wandId = "CANNON_CORE_WAND"
    val wandMaterial = Material.BREEZE_ROD


    fun getWandItem(): ItemStack {
        val title = "§eCannon Core Wand"
        val lore = listOf(
            "§eRight Click §8- §7Create a new cannon core"
        )

        val wand = SWItem(wandMaterial, title, lore, false, null)
        val item = wand.itemStack
        return ItemUtils.setItem(item, wandId)
    }

    fun isWandItem(itemStack: ItemStack?): Boolean {
        return ItemUtils.isItem(itemStack, wandId)
    }

    @EventHandler
    fun onPlayerEquip(event: PlayerItemHeldEvent) {
        val player = event.player
        val swPlayer = SWPlayer.of(event.player)
        val item = player.inventory.getItem(event.newSlot)

        if (isWandItem(item)) {
            scheduleDisplayUpdate(player)
        } else {
            swPlayer.removeComponent(EmptyCannonCoreWandDisplay::class.java)
        }
    }

    private fun scheduleDisplayUpdate(player: Player) {
        BauSystem.runTaskLater(JavaPlugin.getPlugin(BauSystem::class.java), Runnable { updateDisplay(player) }, 2)
    }

    private fun updateDisplay(player: Player) {
        if (isWandItem(player.inventory.itemInMainHand)) {
            EmptyCannonCoreWandDisplay(player)
        }
    }
}
