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

package de.steamwar.inventory.ui.item;

import de.steamwar.core.FlatteningWrapper;
import de.steamwar.core.TrickyTrialsWrapper;
import de.steamwar.inventory.SWItem;
import de.steamwar.message.Message;
import de.steamwar.message.SubMessage;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;
import java.util.stream.Collectors;

public class ItemBuilder {
    private static final Map<DyeColor, Integer> DYE_COLOR_INTEGER_MAP = new EnumMap<>(DyeColor.class);

    static {
        DYE_COLOR_INTEGER_MAP.put(DyeColor.BLACK, 16);
        DYE_COLOR_INTEGER_MAP.put(DyeColor.RED, 1);
        DYE_COLOR_INTEGER_MAP.put(DyeColor.GREEN, 2);
        DYE_COLOR_INTEGER_MAP.put(DyeColor.BROWN, 3);
        DYE_COLOR_INTEGER_MAP.put(DyeColor.BLUE, 4);
        DYE_COLOR_INTEGER_MAP.put(DyeColor.PURPLE, 5);
        DYE_COLOR_INTEGER_MAP.put(DyeColor.CYAN, 6);
        DYE_COLOR_INTEGER_MAP.put(DyeColor.LIGHT_GRAY, 7);
        DYE_COLOR_INTEGER_MAP.put(DyeColor.GRAY, 8);
        DYE_COLOR_INTEGER_MAP.put(DyeColor.PINK, 9);
        DYE_COLOR_INTEGER_MAP.put(DyeColor.LIME, 10);
        DYE_COLOR_INTEGER_MAP.put(DyeColor.YELLOW, 11);
        DYE_COLOR_INTEGER_MAP.put(DyeColor.LIGHT_BLUE, 12);
        DYE_COLOR_INTEGER_MAP.put(DyeColor.MAGENTA, 13);
        DYE_COLOR_INTEGER_MAP.put(DyeColor.ORANGE, 14);
        DYE_COLOR_INTEGER_MAP.put(DyeColor.WHITE, 15);
    }

    private final ItemStack itemStack;
    private final ItemMeta itemMeta;
    private Message message = null;
    private SubMessage translateName = null;
    private List<SubMessage> translateLore = null;

    private ItemBuilder(Material material) {
        this(new ItemStack(material));
    }
    private ItemBuilder(ItemStack item) {
        this.itemStack = item;
        this.itemMeta = itemStack.getItemMeta();
    }

    public static ItemBuilder of(Material material) {
        return new ItemBuilder(material);
    }

    public static ItemBuilder of(ItemStack itemStack) {
        return new ItemBuilder(itemStack.getType()).amount(itemStack.getAmount());
    }

    private static ItemBuilder of(Material material, Byte meta) {
        ItemStack itemStack;
        try {
            itemStack = new ItemStack(material, 1, (short)0, meta);
        } catch (IllegalArgumentException e) {
            itemStack = new ItemStack(material, 1);
        }

        return new ItemBuilder(itemStack);
    }

    public static ItemBuilder color(DyeColor color) {
        return ItemBuilder.of(SWItem.getDye(DYE_COLOR_INTEGER_MAP.get(color)), DYE_COLOR_INTEGER_MAP.get(color).byteValue());
    }

    public static ItemBuilder skull(OfflinePlayer player) {
        return skull(player.getName());
    }

    public static ItemBuilder skull(String name) {
        return ItemBuilder.of(FlatteningWrapper.impl.setSkullOwner(name));
    }

    public ItemBuilder message(Message message) {
        if (this.message == null) {
            this.message = message;
        }
        return this;
    }

    public ItemStack build(Player player) {
        if (message != null) {
            if (translateName != null) {
                itemMeta.setDisplayName(message.parse(translateName.getMessage(), player, translateName.getParams()));
            }
            if (translateLore != null) {
                itemMeta.setLore(translateLore.stream().map(subMessage -> message.parse(subMessage.getMessage(), player, subMessage.getParams())).collect(Collectors.toList()));
            }
        }
        itemStack.setItemMeta(itemMeta);
        return itemStack;
    }

    public ItemBuilder amount(int amount) {
        itemStack.setAmount(amount);
        return this;
    }

    public ItemBuilder displayName(String name) {
        itemMeta.setDisplayName(name);
        return this;
    }

    public ItemBuilder lore(String... lore) {
        if (itemMeta.hasLore()) {
            List<String> loreList = itemMeta.getLore();
            loreList.addAll(Arrays.asList(lore));
            itemMeta.setLore(loreList);
        } else {
            itemMeta.setLore(Arrays.asList(lore));
        }

        return this;
    }

    public ItemBuilder translateName(String name, Object... params) {
        this.translateName = new SubMessage(name, params);
        return this;
    }

    public ItemBuilder addTranslateLore(SubMessage... lore) {
        if (this.translateLore == null) {
            this.translateLore = Arrays.asList(lore);
        } else {
            this.translateLore.addAll(Arrays.asList(lore));
        }

        return this;
    }

    public ItemBuilder enchanted() {
        itemMeta.addEnchant(TrickyTrialsWrapper.impl.getUnbreakingEnchantment(), 10, true);
        return this;
    }

    public ItemBuilder enchanted(boolean enchanted) {
        if(enchanted) {
            return enchanted();
        } else {
            return this;
        }
    }

    public ItemBuilder hideFlags() {
        for (ItemFlag flag : EnumSet.allOf(ItemFlag.class)) {
            itemMeta.addItemFlags(flag);
        }
        return this;
    }

    public ItemBuilder customModel(int modelData) {
        itemMeta.setCustomModelData(modelData);
        return this;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;

        ItemBuilder that = (ItemBuilder) o;
        return Objects.equals(itemStack, that.itemStack) && Objects.equals(itemMeta, that.itemMeta) && Objects.equals(message, that.message) && Objects.equals(translateName, that.translateName) && Objects.equals(translateLore, that.translateLore);
    }

    @Override
    public String toString() {
        return "ItemBuilder{" +
                "itemStack=" + itemStack +
                ", itemMeta=" + itemMeta +
                ", message=" + message +
                ", translateName=" + translateName +
                ", translateLore=" + translateLore +
                '}';
    }
}
