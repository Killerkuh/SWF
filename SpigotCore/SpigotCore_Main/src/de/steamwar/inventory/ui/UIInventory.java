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
import lombok.Getter;
import lombok.Setter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public abstract class UIInventory {
    protected final List<Player> viewers = new ArrayList<>();
    private final Map<Player, OpenPlayerInventory> callbacks = new HashMap<>();
    private final Map<Player, ItemStack[]> originalItems = new HashMap<>();

    private UIInventory parent;
    private Player currentRender;
    private final int playerSlots;

    private List<MemoHookMeta<?>> memoHooks = new ArrayList<>();
    private int buildHookCount = 0;

    protected UIInventory() {
        this(0);
    }

    protected UIInventory(int playerSlots) {
        this.playerSlots = playerSlots;
    }

    public abstract UIComponent render();
    public abstract Inventory createInventory(Player player);
    public abstract Message getMessages();

    void onClose() { }

    public  <T> T useMemo(Supplier<T> supplier, List<Object> dependencies) {
        int currentHook = buildHookCount++;

        if (currentHook >= memoHooks.size()) {
            T value = supplier.get();
            memoHooks.add(new MemoHookMeta<>(dependencies, value));
            return value;
        }

        MemoHookMeta<T> hook = (MemoHookMeta<T>) memoHooks.get(currentHook);

        if (!hook.getDependencies().equals(dependencies)) {
            hook.setDependencies(dependencies);
            T value = supplier.get();
            hook.setValue(value);
            return value;
        }

        return hook.getValue();
    }

    public <T> T useMemo(Supplier<T> supplier) {
        return useMemo(supplier, Collections.emptyList());
    }

    public void addViewer(Player... players) {
        viewers.addAll(Arrays.asList(players));

        for (Player player : players) {
            openInventory(player);
        }
    }

    private void openInventory(Player player) {
        if (playerSlots > 0) {
            originalItems.put(player, player.getInventory().getContents());
        }
        Inventory inventory = createInventory(player);
        renderPlayer(player, inventory);
        InventoryView view = player.openInventory(inventory);
        Core.getInstance().getLogger().info("[UIINV] Opened " + view.getTitle() + " for " + player.getName());
    }

    private void renderPlayer(Player player, Inventory inventory) {
        int width = Math.min(inventory.getSize(), 9);
        if (width < 9 && playerSlots > 0) {
            throw new IllegalArgumentException("Player Inventory is only supported in Chests");
        }

        int inventoryHeight = Math.max(inventory.getSize() / 9, 1);
        int height = inventoryHeight + playerSlots;
        int invSize = inventoryHeight * width;

        currentRender = player;
        buildHookCount = 0;
        ComponentRender render = render().render(new RenderContext(new Size(width, height), new Size(width, height), this));
        buildHookCount = -1;
        currentRender = null;

        if (render.getSize().getWidth() > width || render.getSize().getHeight() > height) {
            throw new IllegalArgumentException("The UIComponent does not fit in the inventory");
        }

        Message message = getMessages();

        ItemStack[] itemStacks = new ItemStack[inventory.getSize()];
        ItemStack[] playerStacks = new ItemStack[playerSlots > 0 ? 4 * 9 : 0];

        for (RenderItem item : render.getItems()) {
            int slot = item.getX() + item.getY() * 9;
            if (slot < invSize) {
                itemStacks[item.getX() + item.getY() * 9] = item.getItemStack().message(message).build(player);
            } else {
                playerStacks[(item.getX() + item.getY() * 9) - invSize] = item.getItemStack().message(message).build(player);
            }
        }

        inventory.setContents(itemStacks);
        if (playerSlots > 0) {
            ItemStack[] lastRow = new ItemStack[9];
            System.arraycopy(playerStacks, playerStacks.length - 9, lastRow, 0, 9);
            System.arraycopy(playerStacks, 0, playerStacks, 9, playerStacks.length - 9);
            System.arraycopy(lastRow, 0, playerStacks, 0, 9);

            // TODO: Update to Client-Side Only Update
            player.getInventory().setContents(playerStacks);
        }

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
            if (playerSlots > 0) {
                player.getInventory().setContents(originalItems.remove(player));
            }

            onClose();
        }
    }

    @Getter
    @Setter
    @AllArgsConstructor
    private class MemoHookMeta<T> {
        private List<Object> dependencies;
        private T value;
    }
}
