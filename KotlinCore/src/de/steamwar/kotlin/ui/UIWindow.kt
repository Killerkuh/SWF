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

package de.steamwar.kotlin.ui

import de.steamwar.kotlin.KotlinCore
import de.steamwar.kotlin.ui.context.WindowContext
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.event.inventory.InventoryType
import org.bukkit.inventory.Inventory

class UIWindow(val bukkitInv: Inventory, val player: Player, val render: WindowContext.() -> Unit): Listener {
    val onClicks = mutableMapOf<Int, (event: InventoryClickEvent) -> Unit>()
    private var updating = false

    constructor(size: Int, title: String, player: Player, render: WindowContext.() -> Unit): this(
        Bukkit.createInventory(null, size * 9, Component.translatable(title)), player, render
    )

    constructor(type: InventoryType, title: String, player: Player, render: WindowContext.() -> Unit): this(
        Bukkit.createInventory(null, type, Component.translatable(title)), player, render
    )

    fun open() {
        render(getContext())
        openInv()
    }

    fun openInv() {
        updating = true
        player.openInventory(bukkitInv)
        Bukkit.getPluginManager().registerEvents(this, KotlinCore.plugin)
        updating = false
    }

    @EventHandler
    fun onInventoryClick(event: InventoryClickEvent) {
        if (event.whoClicked != player) return

        event.isCancelled = true
        onClicks[event.slot]?.invoke(event)
    }

    @EventHandler
    fun onInventoryClose(event: InventoryCloseEvent) {
        if (event.player != player) return

        onClose()

        InventoryClickEvent.getHandlerList().unregister(this)
        InventoryCloseEvent.getHandlerList().unregister(this)
    }

    fun getContext() = WindowContext(this)

    fun onClose() {
        if (updating) return

        onClicks.clear()
    }
}