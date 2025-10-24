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

package de.steamwar.bausystem.features;

import de.steamwar.bausystem.linkage.specific.RegionedCommand;
import de.steamwar.bausystem.region.Region;
import de.steamwar.linkage.Linked;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

import java.util.ArrayList;
import java.util.List;

@Linked
public class MoveListener implements Listener {

    public static final List<RegionedCommand> regionedCommands = new ArrayList<>();

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Region from = Region.getRegion(event.getFrom());
        Region to = Region.getRegion(event.getTo());
        if (from.getID().equals(to.getID())) return;
        event.getPlayer().updateCommands();
    }

    @EventHandler
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        event.getPlayer().updateCommands();
    }

    @EventHandler
    public void onPlayerCommandSend(PlayerCommandSendEvent event) {
        Region region = Region.getRegion(event.getPlayer().getLocation());
        for (RegionedCommand regionedCommand : this.regionedCommands) {
            if (!regionedCommand.check(event.getPlayer(), region)) {
                event.getCommands().removeAll(regionedCommand.commandsAndAliases);
            }
        }
    }
}
