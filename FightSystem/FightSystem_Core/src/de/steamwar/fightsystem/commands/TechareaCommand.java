/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2025 SteamWar.de-Serverteam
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

package de.steamwar.fightsystem.commands;

import de.steamwar.command.SWCommand;
import de.steamwar.entity.CWireframe;
import de.steamwar.entity.REntityServer;
import de.steamwar.fightsystem.Config;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public class TechareaCommand extends SWCommand {
    private final REntityServer server = new REntityServer();
    private final CWireframe wireframe = new CWireframe(server);

    public TechareaCommand() {
        super("techarea");

        wireframe.setPos1(Config.BlueInsetRegion.getMinLocation(Config.world));
        wireframe.setPos2(Config.BlueInsetRegion.getMaxLocation(Config.world));
        wireframe.setBlock(Material.RED_CONCRETE.createBlockData());
    }

    @Register
    public void genericCommand(Player player) {
        if (server.getPlayers().contains(player)) {
            server.removePlayer(player);
        } else {
            server.addPlayer(player);
        }
    }
}
