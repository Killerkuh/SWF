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

package de.steamwar.bausystem.features.hotbar;

import de.steamwar.bausystem.configplayer.Config;
import lombok.experimental.UtilityClass;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

@UtilityClass
public class DefaultHotbar {

    public void updateHotbar(Player p) {
        ItemStack[] hotbar = new ItemStack[13];
        System.arraycopy(p.getInventory().getContents(), 0, hotbar, 0, 9);
        System.arraycopy(p.getInventory().getArmorContents(), 0, hotbar, 9, 4);
        Config.STORE.get(p).setHotbar(copy(hotbar));
        Config.STORE.save(p);
    }

    public void setHotbar(Player p) {
        ItemStack[] hotbar = getItems(p);
        ItemStack[] inv = p.getInventory().getContents();
        ItemStack[] armor = p.getInventory().getArmorContents();
        System.arraycopy(hotbar, 0, inv, 0, 9);
        System.arraycopy(hotbar, 9, armor, 0, 4);
        p.getInventory().setContents(inv);
        p.getInventory().setArmorContents(armor);
    }

    public ItemStack[] getItems(Player p) {
        return copy(Config.STORE.get(p).getHotbar());
    }

    public ItemStack[] defaultHotbar() {
        ItemStack[] hotbar = new ItemStack[13];
        hotbar[0] = item(Material.WOODEN_AXE, "WorldEdit Wand", "Left click: select pos #1", "Right click: select pos #2");
        hotbar[1] = item(Material.COMPASS, "Navigation Wand", "Left click: jump to location", "Right click: pass through walls");
        hotbar[8] = item(Material.NETHER_STAR, "§eBau GUI");
        hotbar[11] = new ItemStack(Material.ELYTRA);
        return hotbar;
    }

    private ItemStack item(Material material, String name, String... lore) {
        ItemStack itemStack = new ItemStack(material);
        ItemMeta meta = itemStack.getItemMeta();
        meta.setDisplayName(name);
        if (lore.length > 0) {
            meta.setLore(List.of(lore));
        }
        itemStack.setItemMeta(meta);
        return itemStack;
    }

    private ItemStack[] copy(ItemStack[] hotbar) {
        ItemStack[] copy = new ItemStack[13];
        for (int i = 0; i < Math.min(hotbar.length, copy.length); i++) {
            copy[i] = hotbar[i] == null ? null : hotbar[i].clone();
        }
        return copy;
    }
}
