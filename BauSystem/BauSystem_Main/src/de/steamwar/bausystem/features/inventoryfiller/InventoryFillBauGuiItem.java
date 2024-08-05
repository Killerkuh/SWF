package de.steamwar.bausystem.features.inventoryfiller;

import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.Permission;
import de.steamwar.bausystem.configplayer.Config;
import de.steamwar.bausystem.linkage.specific.BauGuiItem;
import de.steamwar.inventory.SWItem;
import de.steamwar.linkage.Linked;
import de.steamwar.linkage.LinkedInstance;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;

import java.util.Collections;

@Linked
public class InventoryFillBauGuiItem extends BauGuiItem {
    public InventoryFillBauGuiItem() {
        super(34);
    }

    @LinkedInstance
    public InventoryFillerCommand command;

    @Override
    public Permission permission() {
        return Permission.MEMBER;
    }

    @Override
    public ItemStack getItem(Player player) {
        String loreKey = Config.getInstance().get(player).getPlainValueOrDefault("inventoryfill", false) ? "OTHER_ITEMS_INVENTORY_FILL_LORE_ACTIVE" : "OTHER_ITEMS_INVENTORY_FILL_LORE_INACTIVE";
        return new SWItem(Material.HOPPER, BauSystem.MESSAGE.parse("OTHER_ITEMS_INVENTORY_FILL_NAME", player), Collections.singletonList(BauSystem.MESSAGE.parse(loreKey, player)), false, clickType -> {}).getItemStack();
    }

    @Override
    public boolean click(ClickType click, Player p) {
        command.toggle(p);
        return false;
    }
}
