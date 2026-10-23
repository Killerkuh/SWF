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
import org.bukkit.event.inventory.ClickType;

import java.util.ArrayList;
import java.util.List;

import static de.steamwar.lobby.particle.gui.ParticleGuiText.*;

// Lists a slot's entries; opened read-only for slots the player has lost access to
@UtilityClass
public class SlotEditor {

    private final int BACK = 45;
    private final int ADD_ENTRY = 47;
    private final int RENAME = 48;
    private final int ICON = 49;
    private final int COST = 50;
    private final int DELETE = 53;

    public void open(Player player, int index) {
        open(player, index, false);
    }

    public void view(Player player, int index) {
        open(player, index, true);
    }

    private void open(Player player, int index, boolean readOnly) {
        LobbyPlayer lobbyPlayer = LobbyPlayer.getLobbyPlayer(player);
        ParticleSlot slot = lobbyPlayer.getSlot(index);
        if (slot == null) {
            ParticleMenu.open(player);
            return;
        }
        SteamwarUser user = SteamwarUser.get(player.getUniqueId());
        UnlockContext context = new UnlockContext(user);
        // Locked slots can only ever be viewed, whatever the caller asked for
        boolean locked = !ParticleSlots.requirement(index).test(context);
        boolean editable = !readOnly && !locked;

        SWInventory inventory = new SWInventory(player, 54, msg(editable ? "PARTICLE_SLOT_EDITOR" : "PARTICLE_SLOT_VIEWER", player, slot.getName()));
        List<ParticleEntry> entries = slot.getEntries();
        for (int i = 0; i < entries.size(); i++) {
            ParticleEntry entry = entries.get(i);
            List<String> lore = new ArrayList<>(entrySummary(entry, context, player));
            if (editable) {
                lore.add("");
                lore.add(msg("PARTICLE_ENTRY_EDIT", player));
                lore.add(msg("PARTICLE_ENTRY_DUPLICATE", player));
                lore.add(msg("PARTICLE_ENTRY_DELETE", player));
            }
            int entryIndex = i;
            inventory.setItem(i, new SWItem(icon(entry), designName(entry.getDesign(), player), lore, false, clickType -> {
                if (!editable) return;
                if (clickType == ClickType.SHIFT_RIGHT) {
                    entries.remove(entryIndex);
                    save(player, index, slot);
                } else if (clickType == ClickType.RIGHT) {
                    if (entries.size() >= ParticleSlots.MAX_ENTRIES) {
                        LobbySystem.getMessage().send("PARTICLE_SLOT_MAX_ENTRIES", player);
                        return;
                    }
                    entries.add(entryIndex + 1, new ParticleEntry(entry.getDesign(), entry.getValues().copy()));
                    if (!fits(user, slot)) {
                        entries.remove(entryIndex + 1);
                        LobbySystem.getMessage().send("PARTICLE_SLOT_OVER_BUDGET", player);
                        return;
                    }
                    save(player, index, slot);
                } else {
                    EntryEditor.open(player, index, entryIndex);
                    return;
                }
                open(player, index);
            }));
        }

        inventory.setItem(BACK, new SWItem(Material.ARROW, msg("PARTICLE_BACK", player), clickType -> ParticleMenu.open(player)));
        if (!editable) {
            List<String> lore = new ArrayList<>(requirement(ParticleSlots.requirement(index), player));
            inventory.setItem(ICON, new SWItem(Material.BARRIER, msg("PARTICLE_LOCKED", player), lore, false, clickType -> {
            }));
            inventory.open();
            return;
        }

        inventory.setItem(ADD_ENTRY, new SWItem(Material.NETHER_STAR, msg("PARTICLE_SLOT_ADD_ENTRY", player), clickType -> {
            if (entries.size() >= ParticleSlots.MAX_ENTRIES) {
                LobbySystem.getMessage().send("PARTICLE_SLOT_MAX_ENTRIES", player);
                return;
            }
            Pickers.design(player, design -> {
                entries.add(new ParticleEntry(design));
                if (!fits(user, slot)) {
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
        inventory.setItem(COST, costItem(player, user, slot));
        inventory.setItem(DELETE, new SWItem(Material.LAVA_BUCKET, msg("PARTICLE_SLOT_DELETE", player), List.of(msg("PARTICLE_SLOT_DELETE_CONFIRM", player)), false, clickType -> {
            if (!clickType.isShiftClick()) return;
            if (lobbyPlayer.getActiveSlot() == index) {
                lobbyPlayer.deselect();
            }
            lobbyPlayer.setSlot(index, null);
            ParticleMenu.open(player);
        }));
        inventory.open();
    }

    SWItem costItem(Player player, SteamwarUser user, ParticleSlot slot) {
        return new SWItem(Material.PAPER, msg("PARTICLE_SLOT_COST", player, number(slot.cost()), number(ParticleSlots.maxCost(user))), clickType -> {
        });
    }

    boolean fits(SteamwarUser user, ParticleSlot slot) {
        return slot.cost() <= ParticleSlots.maxCost(user);
    }

    void save(Player player, int index, ParticleSlot slot) {
        LobbyPlayer.getLobbyPlayer(player).setSlot(index, slot);
    }

    Material icon(ParticleEntry entry) {
        return entry.getDesign().getIcon();
    }
}
