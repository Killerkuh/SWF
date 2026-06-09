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

import de.steamwar.kotlin.ui.RenderBoundary
import de.steamwar.kotlin.ui.RenderMarker
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.ItemStack

@RenderMarker
open class GroupContext(val parent: GroupContext?, val init: GroupContext.() -> Unit): RenderBoundary(parent) {
    val children = mutableListOf<RenderBoundary>()

    override fun destroy() {
        children.forEach { it.destroy() }
        super.destroy()
    }

    init {
        init(this)
    }

    open fun renderItem(x: Int, y: Int, item: ItemStack, onClick: (event: InventoryClickEvent) -> Unit) {
        parent?.renderItem(x, y, item, onClick)
    }

    fun group(init: GroupContext.() -> Unit) {
        children.add(GroupContext(this, init))
    }

    override fun render() {
        children.forEach { it.destroy() }
        children.clear()
        init(this)
    }
}