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
import de.steamwar.entity.REntityServer
import org.bukkit.entity.Player

class CannonCoresDisplay: SWPlayer.Component {
    val displayServer = REntityServer()
    val unlisten: () -> Unit

    constructor(owner: Player) {
        unlisten = CannonCore.activeCores.observe( { cores ->
            displayServer.entities.forEach { it.die() }
            cores.forEach { CannonCoreEntity(displayServer, it.location) { _, _ -> println("Handler clicked at ${it.location}") } }
        })
    }

    override fun onMount(player: SWPlayer) {
        displayServer.addPlayer(player.player)
    }

    override fun onUnmount(player: SWPlayer?) {
        unlisten()
        displayServer.close()
    }
}
