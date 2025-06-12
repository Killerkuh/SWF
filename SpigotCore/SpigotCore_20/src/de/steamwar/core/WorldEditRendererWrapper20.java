/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2020  SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.core;

import de.steamwar.entity.CWireframe;
import de.steamwar.entity.REntityServer;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class WorldEditRendererWrapper20 implements WorldEditRendererWrapper {

    private static final class BoxPair {
        private CWireframe regionBox;
        private CWireframe clipboardBox;

        public CWireframe get(boolean clipboard) {
            if (clipboard) {
                return clipboardBox;
            } else {
                return regionBox;
            }
        }

        public void set(boolean clipboard, CWireframe box) {
            if (clipboard) {
                this.clipboardBox = box;
            } else {
                this.regionBox = box;
            }
        }

        public void die() {
            if (clipboardBox != null) {
                clipboardBox.die();
            }
            if (regionBox != null) {
                regionBox.die();
            }
        }
    }

    private static final Map<Player, REntityServer> servers = new HashMap<>();
    private static final Map<Player, Map<Player, BoxPair>> boxes = new HashMap<>();

    @Override
    public void draw(Player player, Player owner, boolean clipboard, Vector pos1, Vector pos2) {
        REntityServer server = servers.computeIfAbsent(player, __ -> {
            REntityServer entityServer = new REntityServer();
            entityServer.addPlayer(player);
            return entityServer;
        });

        WorldEditRendererCUIEditor.Type type;
        if (player == owner) {
            type = clipboard ? WorldEditRendererCUIEditor.Type.CLIPBOARD : WorldEditRendererCUIEditor.Type.SELECTION;
        } else {
            type = clipboard ? WorldEditRendererCUIEditor.Type.CLIPBOARD_OTHER : WorldEditRendererCUIEditor.Type.SELECTION_OTHER;
        }
        float width = type.getWidth(player).value;
        Material material = type.getMaterial(player);
        if (material == Material.BARRIER) {
            hide(player, owner, clipboard, true);
            return;
        }
        BlockData block = material.createBlockData();

        BoxPair boxPair = boxes.computeIfAbsent(player, __ -> new HashMap<>()).computeIfAbsent(owner, __ -> new BoxPair());
        CWireframe box = boxPair.get(clipboard);
        if (box == null) {
            box = new CWireframe(server);
            boxPair.set(clipboard, box);
        }
        box.setPos1(null).setPos2(null);
        box.setPos1(pos1.toLocation(player.getWorld()));
        box.setPos2(pos2.toLocation(player.getWorld()));
        box.setWidth(width);
        box.setBlock(block);
    }

    @Override
    public void tick(Player player) {
        REntityServer server = servers.get(player);
        if (server != null) server.tick();
    }

    @Override
    public void hide(Player player, Player owner, boolean clipboard, boolean hide) {
        Map<Player, BoxPair> pairs = boxes.getOrDefault(player, Collections.emptyMap());
        if (owner != null) {
            BoxPair boxPair = pairs.get(owner);
            if (boxPair == null) return;
            CWireframe box = boxPair.get(clipboard);
            if (box != null) box.hide(hide);
        } else {
            pairs.values().forEach(boxPair -> {
                CWireframe box = boxPair.get(clipboard);
                if (box != null) box.hide(hide);
            });
        }
    }

    @Override
    public void remove(Player player) {
        Map<Player, BoxPair> removed = boxes.remove(player);
        if (removed != null) {
            removed.values().forEach(boxPair -> {
                boxPair.die();
            });
        }
        boxes.values().forEach(map -> {
            BoxPair boxPair = map.remove(player);
            if (boxPair == null) return;
            boxPair.die();
        });

        REntityServer server = servers.remove(player);
        if (server != null) server.close();
    }
}
