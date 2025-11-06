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

package de.steamwar.bausystem.features.world;

import de.steamwar.bausystem.Permission;
import de.steamwar.linkage.Linked;
import de.steamwar.sql.NodeData;
import de.steamwar.sql.SchematicData;
import de.steamwar.sql.SchematicNode;
import de.steamwar.sql.SteamwarUser;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

@Linked
public class ClipboardListener implements Listener {

    private static final String CLIPBOARD_SCHEMNAME = "//copy";

    @EventHandler
    public void onLogin(PlayerJoinEvent e) {
        if (!Permission.SUPERVISOR.hasPermission(e.getPlayer())) return;

        SchematicNode schematic;
        try {
            schematic = SchematicNode.getSchematicNode(SteamwarUser.get(e.getPlayer().getUniqueId()).getId(), CLIPBOARD_SCHEMNAME, (Integer) null);
        } catch (Exception ex) {
            return;
        }
        if (schematic == null) return;
        try {
            new SchematicData(schematic).loadToPlayer(e.getPlayer());
        } catch (Exception ex) {
            // ignore cause players do all kind of stuff with schematics.... like massively oversized schems
            schematic.delete();
        }
    }

    @EventHandler
    public void onLogout(PlayerQuitEvent e) {
        if (!Permission.SUPERVISOR.hasPermission(e.getPlayer())) return;

        SchematicNode schematic = SchematicNode.getSchematicNode(SteamwarUser.get(e.getPlayer().getUniqueId()).getId(), CLIPBOARD_SCHEMNAME, (Integer) null);
        boolean newSchem = false;
        if (schematic == null) {
            schematic = SchematicNode.createSchematic(SteamwarUser.get(e.getPlayer().getUniqueId()).getId(), CLIPBOARD_SCHEMNAME, null);
            newSchem = true;
        }

        try {
            NodeData.get(schematic).forEach(NodeData::delete);
            SchematicData.saveFromPlayer(e.getPlayer(), schematic);
        } catch (Exception ex) {
            if (newSchem) {
                schematic.delete();
            }
        }
    }
}
