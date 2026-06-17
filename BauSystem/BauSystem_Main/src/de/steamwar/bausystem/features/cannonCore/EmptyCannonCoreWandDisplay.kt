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

import de.steamwar.core.SWPlayer
import de.steamwar.cursor.Cursor
import org.bukkit.Material
import org.bukkit.entity.Player

class EmptyCannonCoreWandDisplay : SWPlayer.Component {
    val coresDisplay: CannonCoresDisplay
    var cursor: Cursor

    constructor(owner: Player) {
        coresDisplay = CannonCoresDisplay(owner)
        SWPlayer.of(owner).setComponent(this)

        cursor = Cursor(
            coresDisplay.displayServer, owner, Material.GLASS, Material.COMMAND_BLOCK,
            listOf(
                Cursor.CursorMode.BLOCK_ALIGNED
            ),
        ) { location, hitEntity, action ->
            print("Hello")
        }
    }

    override fun onMount(player: SWPlayer) {
        coresDisplay.onMount(player)
    }

    override fun onUnmount(player: SWPlayer) {

        player.getComponent(Cursor::class.java)
            .filter { it === cursor }
            .ifPresent { player.removeComponent(Cursor::class.java) }

        coresDisplay.onUnmount(player)
    }
}
