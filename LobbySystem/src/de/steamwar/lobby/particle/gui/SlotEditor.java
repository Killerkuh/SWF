/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2026 SteamWar.de-Serverteam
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

package de.steamwar.lobby.particle.gui;

import de.steamwar.inventory.SWAnvilInv;
import de.steamwar.inventory.SWInventory;
import de.steamwar.inventory.SWItem;
import de.steamwar.lobby.LobbySystem;
import de.steamwar.lobby.particle.UnlockContext;
import de.steamwar.lobby.particle.slot.ParticleEntry;
import de.steamwar.lobby.particle.slot.ParticleSlot;
import de.steamwar.lobby.particle.slot.ParticleSlots;
import de.steamwar.lobby.util.LobbyPlayer;
import de.steamwar.sql.SteamwarUser;
import lombok.experimental.UtilityClass;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

import static de.steamwar.lobby.particle.gui.ParticleGuiText.*;

// Lists a slot's entries; slots the player has lost access to are shown read-only but can still be deleted
@UtilityClass
public class SlotEditor {

    // One row of entries above the bottom bar
    private final int SIZE = (ParticleSlots.MAX_ENTRIES + 8) / 9 * 9 + 9;
    private final int BACK = BottomBar.position(SIZE, BottomBar.BACK);
    private final int STATUS = BottomBar.position(SIZE, BottomBar.STATUS);
    private final int ADD_ENTRY = BottomBar.position(SIZE, BottomBar.ADD);
    private final int RENAME = BottomBar.position(SIZE, BottomBar.RENAME);
    private final int ICON = BottomBar.position(SIZE, BottomBar.ICON);
    private final int COST = BottomBar.position(SIZE, BottomBar.COST);
    private final int DELETE = BottomBar.position(SIZE, BottomBar.DELETE);

    public void open(Player player, int index) {
        LobbyPlayer lobbyPlayer = LobbyPlayer.getLobbyPlayer(player);
        ParticleSlot slot = lobbyPlayer.getSlot(index);
        if (slot == null) {
            ParticleMenu.open(player);
            return;
        }
        SteamwarUser user = SteamwarUser.get(player.getUniqueId());
        UnlockContext context = new UnlockContext(user);
        boolean editable = ParticleSlots.requirement(index).test(context);

        SWInventory inventory = new SWInventory(player, SIZE, slotTitle(slot, user, player));
        List<ParticleEntry> entries = slot.getEntries();
        for (int i = 0; i < entries.size(); i++) {
            ParticleEntry entry = entries.get(i);
            List<String> lore = new ArrayList<>(entrySummary(entry, context, player));
            if (editable) {
                lore.add("");
                lore.add(msg("PARTICLE_ENTRY_EDIT", player));
            }
            int entryIndex = i;
            inventory.setItem(i, new SWItem(entry.getDesign().getIcon(), designName(entry.getDesign(), player), lore, false, clickType -> {
                if (editable) EntryEditor.open(player, index, entryIndex);
            }));
        }

        inventory.setItem(BACK, new SWItem(Material.ARROW, msg("PARTICLE_BACK", player), clickType -> ParticleMenu.open(player)));
        inventory.setItem(COST, costItem(player, user, slot));
        // Locked slots can still be deleted, so players can clear what they made before losing the rank
        inventory.setItem(DELETE, new SWItem(Material.LAVA_BUCKET, msg("PARTICLE_SLOT_DELETE", player), List.of(msg("PARTICLE_SHIFT_TO_DELETE", player)), false, clickType -> {
            if (!clickType.isShiftClick()) return;
            if (lobbyPlayer.getActiveSlot() == index) {
                lobbyPlayer.deselect();
            }
            lobbyPlayer.setSlot(index, null);
            ParticleMenu.open(player);
        }));
        if (!editable) {
            List<String> lore = new ArrayList<>(requirement(ParticleSlots.requirement(index), player));
            inventory.setItem(STATUS, new SWItem(Material.BARRIER, msg("PARTICLE_LOCKED", player), lore, false, clickType -> {
            }));
            BottomBar.fillUnused(inventory, SIZE, false);
            fill(inventory, 0, SIZE);
            inventory.open();
            return;
        }

        inventory.setItem(ADD_ENTRY, new SWItem(Material.NETHER_STAR, msg("PARTICLE_SLOT_ADD_ENTRY", player), clickType -> {
            if (entries.size() >= ParticleSlots.MAX_ENTRIES) {
                LobbySystem.getMessage().send("PARTICLE_SLOT_MAX_ENTRIES", player);
                return;
            }
            Pickers.design(player, null, design -> {
                double previousCost = slot.cost();
                entries.add(new ParticleEntry(design));
                if (!allows(user, slot, previousCost)) {
                    entries.remove(entries.size() - 1);
                    LobbySystem.getMessage().send("PARTICLE_SLOT_OVER_BUDGET", player);
                    open(player, index);
                    return;
                }
                save(player, index, slot);
                EntryEditor.open(player, index, entries.size() - 1);
            }, () -> open(player, index));
        }));
        inventory.setItem(RENAME, new SWItem(Material.NAME_TAG, msg("PARTICLE_SLOT_RENAME", player), clickType -> {
            SWAnvilInv anvil = new SWAnvilInv(player, msg("PARTICLE_SLOT_RENAME_TITLE", player), slot.getName());
            anvil.setItem(Material.NAME_TAG);
            anvil.setCallback(name -> {
                String cleaned = name.replace("§", "").trim();
                slot.setName(cleaned.isEmpty() ? ParticleSlots.defaultName(index) : cleaned);
                save(player, index, slot);
                Bukkit.getScheduler().runTask(LobbySystem.getInstance(), () -> open(player, index));
            });
            anvil.open();
        }));
        inventory.setItem(ICON, new SWItem(slot.getDisplayIcon(), msg("PARTICLE_SLOT_ICON", player), clickType -> Pickers.icon(player, icon -> {
            slot.setIcon(icon);
            save(player, index, slot);
            open(player, index);
        }, () -> open(player, index))));
        BottomBar.fillUnused(inventory, SIZE, false);
        fill(inventory, 0, SIZE);
        inventory.open();
    }

    SWItem costItem(Player player, SteamwarUser user, ParticleSlot slot) {
        return new SWItem(Material.PAPER, msg("PARTICLE_SLOT_COST", player, number(slot.cost()), number(ParticleSlots.maxCost(user))), clickType -> {
        });
    }

    // The slot's particles per tick, with the share of the entry being edited
    SWItem costItem(Player player, SteamwarUser user, ParticleSlot slot, ParticleEntry entry) {
        return costItem(player, user, slot).setLore(msg("PARTICLE_ENTRY_COST_SHARE", player, number(entry.cost())));
    }

    // A change is fine within the budget, and also when it does not add particles to a slot already over it
    boolean allows(SteamwarUser user, ParticleSlot slot, double previousCost) {
        double cost = slot.cost();
        return cost <= ParticleSlots.maxCost(user) || cost <= previousCost;
    }

    void save(Player player, int index, ParticleSlot slot) {
        LobbyPlayer.getLobbyPlayer(player).setSlot(index, slot);
    }

    // Puts gray filler panes on the empty positions in the given range; the bottom bar uses black ones
    void fill(SWInventory inventory, int from, int to) {
        for (int position = from; position < to; position++) {
            if (!inventory.hasItem(position)) {
                inventory.setItem(position, new SWItem(Material.GRAY_STAINED_GLASS_PANE, " ", clickType -> {
                }));
            }
        }
    }
}
