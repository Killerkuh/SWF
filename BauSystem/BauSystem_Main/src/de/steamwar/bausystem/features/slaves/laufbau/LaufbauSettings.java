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

package de.steamwar.bausystem.features.slaves.laufbau;

import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.shared.Pair;
import de.steamwar.inventory.SWItem;
import de.steamwar.inventory.SWListInv;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class LaufbauSettings {

    private static Set<Pair<Material, String>> groups = new LinkedHashSet<>();

    static {
        BlockBoundingBox.elements.forEach(blockBoundingBox -> {
            groups.add(new Pair<>(blockBoundingBox.getMaterial(), blockBoundingBox.getName()));
        });
    }

    private Player p;

    public LaufbauSettings(Player p) {
        this.p = p;
        open();
    }

    public void open() {
        List<SWListInv.SWListEntry<Pair<Material, String>>> list = new ArrayList<>();
        for (Pair<Material, String> group : groups) {
            list.add(new SWListInv.SWListEntry<>(createItem(group.getKey(), group.getValue()), group));
        }
        SWListInv<Pair<Material, String>> inv = new SWListInv<>(p, BauSystem.MESSAGE.parse("LAUFBAU_SETTINGS_GUI_NAME", p), false, list, (clickType, group) -> {
            toggle(group.getKey());
            open();
        });
        inv.open();
    }

    public SWItem createItem(Material material, String name) {
        SWItem swItem = new SWItem(material, name);
        ItemMeta itemMeta = swItem.getItemMeta();
        List<String> lore = new ArrayList<>();
        if (itemMeta != null && itemMeta.getLore() != null) {
            lore = itemMeta.getLore();
        }
        lore.add("");
        lore.add(BauSystem.MESSAGE.parse(LaufbauConfig.STORE.get(p).getDeactivated().contains(material) ? "LAUFBAU_SETTINGS_INACTIVE" : "LAUFBAU_SETTINGS_ACTIVE", p));
        lore.add("");
        lore.add(BauSystem.MESSAGE.parse("LAUFBAU_SETTINGS_TOGGLE", p));
        if (itemMeta != null) itemMeta.setLore(lore);
        swItem.setItemMeta(itemMeta);
        return swItem;
    }

    public void toggle(Material material) {
        Set<Material> deactivated = LaufbauConfig.STORE.get(p).getDeactivated();
        if (!deactivated.remove(material)) deactivated.add(material);
    }
}
