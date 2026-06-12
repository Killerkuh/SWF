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

package de.steamwar.kotlin.ui.context

import de.steamwar.kotlin.ui.RenderMarker
import de.steamwar.kotlin.ui.UIWindow
import org.bukkit.Material
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryType
import org.bukkit.inventory.ItemStack

@RenderMarker
class WindowContext(val window: UIWindow): GroupContext(null, {}) {
    override fun renderItem(x: Int, y: Int, item: ItemStack, onClick: (event: InventoryClickEvent) -> Unit) {
        val slot = calculateSlot(x, y)
        window.bukkitInv.setItem(slot, item)
        window.onClicks[slot] = onClick
    }

    override fun resetSlot(x: Int, y: Int) {
        val slot = calculateSlot(x, y)
        window.bukkitInv.setItem(slot, ItemStack.of(Material.AIR))
        window.onClicks.remove(slot)
    }

    private fun calculateSlot(x: Int, y: Int) = when (window.inventory.type) {
        InventoryType.DROPPER, InventoryType.DISPENSER -> x + y * 3
        InventoryType.HOPPER -> x
        else -> x + y * 9
    }

    fun outsideClick(click: (event: InventoryClickEvent) -> Unit) {
        window.onClicks[-999] = click
    }

    var skipDoubleClick = true
}