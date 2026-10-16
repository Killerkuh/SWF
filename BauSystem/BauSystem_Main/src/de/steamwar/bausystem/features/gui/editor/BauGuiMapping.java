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

package de.steamwar.bausystem.features.gui.editor;

import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.configplayer.Config;
import de.steamwar.bausystem.features.gui.BauGUI;
import de.steamwar.bausystem.linkage.BauGuiItem;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class BauGuiMapping {

    private static final HashMap<UUID, BauGuiMapping> fromUUID = new HashMap<>();
    private static final List<BauGuiMapping> mappings = new ArrayList<>();

    private static BukkitTask task;

    public static void startWatchdog() {
        if (task == null) {
            Bukkit.getScheduler().runTaskTimer(BauSystem.getInstance(), bukkitTask -> {
                mappings.forEach(BauGuiMapping::tick);
                if (BauGuiEditor.getOpen_Edits().isEmpty()) {
                    bukkitTask.cancel();
                    task = null;
                }
            }, 1, 1);
        }
    }

    @Getter
    private final Config config;
    @Getter
    private final Player owner;
    @Getter
    @Setter
    private boolean saved;

    protected BauGuiMapping(Config config, Player p) {
        this.config = config;
        this.owner = p;
        fromUUID.put(p.getUniqueId(), this);
        mappings.add(this);
    }

    public static BauGuiMapping getGuiMapping(Player p) {
        BauGuiMapping mapping = fromUUID.get(p.getUniqueId());

        if (mapping == null) {
            mapping = new BauGuiMapping(Config.STORE.get(p), p);
        }

        return mapping;
    }

    public boolean isShown(int id) {
        return config.getBauGui().getOrDefault(id, -1) >= 0;
    }

    public int getSlot(int id) {
        return config.getBauGui().get(id);
    }

    public Map<Integer, Integer> getMapping() {
        return internalReadMap();
    }

    public void setMapping(Map<Integer, Integer> mapping) {
        internalWriteMap(mapping);
    }

    public int getSize() {
        return config.getBauGuiSize();
    }

    public void setSize(int size) {
        if (size % 9 != 0) {
            return;
        }

        config.setBauGuiSize(size);
    }

    private void tick() {
        this.saved = false;
    }

    public void save() {
        if (saved) return;
        Config current = Config.STORE.get(owner);
        current.setBauGui(config.getBauGui());
        current.setBauGuiSize(config.getBauGuiSize());
        Config.STORE.save(owner);
        saved = true;
    }

    private Map<Integer, Integer> internalReadMap() {
        Map<Integer, Integer> map = new HashMap<>();
        for (Map.Entry<Integer, BauGuiItem> e : BauGUI.getITEMS().entrySet()) {
            Integer value = config.getBauGui().getOrDefault(e.getKey(), -1);
            if (value == -1) continue;
            map.put(e.getKey(), value);
        }
        return map;
    }

    private void internalWriteMap(Map<Integer, Integer> map) {
        for (Map.Entry<Integer, BauGuiItem> e : BauGUI.getITEMS().entrySet()) {
            config.getBauGui().remove(e.getKey());
            Integer value = map.getOrDefault(e.getKey(), -1);
            if (value == -1) continue;
            config.getBauGui().put(e.getKey(), value);
        }
    }
}
