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

package de.steamwar.inventory.ui;

import de.steamwar.core.Core;
import de.steamwar.inventory.ui.util.ComponentRender;
import de.steamwar.inventory.ui.util.RenderContext;
import de.steamwar.inventory.ui.util.RenderItem;
import de.steamwar.inventory.ui.util.Size;
import de.steamwar.message.Message;
import lombok.AllArgsConstructor;
import lombok.Setter;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public abstract class UIInventory {
    protected final List<Player> viewers = new ArrayList<>();
    private final Map<Player, OpenPlayerInventory> callbacks = new HashMap<>();

    private UIInventory parent;
    private Player currentRender;

    public abstract UIComponent render();
    public abstract Inventory createInventory(Player player);
    public abstract Message getMessages();

    void onClose() { }

    public void addViewer(Player... players) {
        viewers.addAll(Arrays.asList(players));

        for (Player player : players) {
            openInventory(player);
        }
    }

    private void openInventory(Player player) {
        Inventory inventory = createInventory(player);
        renderPlayer(player, inventory);
        InventoryView view = player.openInventory(inventory);
        Core.getInstance().getLogger().info("[UIINV] Opened " + view.getTitle() + " for " + player.getName());
    }

    private void renderPlayer(Player player, Inventory inventory) {
        int width = Math.min(inventory.getSize(), 9);
        int height = Math.max(inventory.getSize() / 9, 1);

        currentRender = player;
        ComponentRender render = render().render(new RenderContext(new Size(width, height), new Size(width, height), this));
        currentRender = null;

        if (render.getSize().getWidth() > width || render.getSize().getHeight() > height) {
            throw new IllegalArgumentException("The UIComponent does not fit in the inventory");
        }

        Message message = getMessages();

        ItemStack[] itemStacks = new ItemStack[inventory.getSize()];

        render.getItems().forEach(item -> itemStacks[item.getX() + item.getY() * 9] = item.getItemStack().message(message).build(player));

        inventory.setContents(itemStacks);

        Map<Integer, Function<InventoryClickEvent, Boolean>> clickEventMap = render.getItems().stream()
                .filter(item -> item.getClickEvent() != null)
                .collect(Collectors.toMap(renderItem -> renderItem.getX() + renderItem.getY() * 9, RenderItem::getClickEvent));

        callbacks.computeIfAbsent(player, p -> new OpenPlayerInventory(p, clickEventMap).register()).setCallbacks(clickEventMap);
    }

    protected void updateTitle(String title, Object... params) {
        if (currentRender != null) {
            currentRender.getOpenInventory().setTitle(getMessages().parse(title, currentRender, params));
        }
    }

    protected void updateUI() {
        viewers.forEach(player -> renderPlayer(player, player.getOpenInventory().getTopInventory()));
    }

    protected void push(Player player, UIInventory inventory) {
        inventory.parent = this;
        inventory.addViewer(player);
        viewers.remove(player);
    }

    protected void pop(Player player) {
        if(parent == null)
            return;

        parent.addViewer(player);
    }

    @AllArgsConstructor
    @Setter
    private class OpenPlayerInventory implements Listener {
        private final Player player;
        private Map<Integer, Function<InventoryClickEvent, Boolean>> callbacks;

        OpenPlayerInventory register() {
            Core.getInstance().getServer().getPluginManager().registerEvents(this, Core.getInstance());
            return this;
        }

        @EventHandler
        public void onInventoryClick(InventoryClickEvent e) {
            if (!player.equals(e.getWhoClicked()))
                return;

            if (callbacks.containsKey(e.getRawSlot()) && callbacks.get(e.getRawSlot()) != null) {
                e.setCancelled(true);
                Core.getInstance().getLogger().info("[UIINV] " + e.getWhoClicked().getName() + " " + e.getClick().name() + " clicked " + e.getRawSlot() + " on " + (e.getCurrentItem() != null ? e.getCurrentItem().getItemMeta().getDisplayName() : "[EMPTY]") + " in " + e.getView().getTitle());
                if (callbacks.get(e.getRawSlot()).apply(e)) {
                    updateUI();
                }
            }
        }

        @EventHandler
        public void onInventoryClose(InventoryCloseEvent e){
            if(!player.equals(e.getPlayer()))
                return;

            InventoryClickEvent.getHandlerList().unregister(this);
            InventoryCloseEvent.getHandlerList().unregister(this);
            Core.getInstance().getLogger().info("[UIINV] " + player.getName() + " closed " + e.getView().getTitle());
            if(callbacks.containsKey(-1))
                callbacks.get(-1).apply(null);

            viewers.remove(player);
            UIInventory.this.callbacks.remove(player);

            onClose();
        }
    }
}
