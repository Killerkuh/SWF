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

import de.steamwar.inventory.SWInventory;
import de.steamwar.inventory.SWItem;
import de.steamwar.lobby.LobbySystem;
import de.steamwar.lobby.particle.ParticleListener;
import de.steamwar.lobby.particle.ParticleRequirement;
import de.steamwar.lobby.particle.UnlockContext;
import de.steamwar.lobby.particle.slot.ParticlePreset;
import de.steamwar.lobby.particle.slot.ParticleSlot;
import de.steamwar.lobby.particle.slot.ParticleSlots;
import de.steamwar.lobby.particle.slot.Presets;
import de.steamwar.lobby.util.LobbyPlayer;
import de.steamwar.sql.SteamwarUser;
import lombok.experimental.UtilityClass;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

import static de.steamwar.lobby.particle.gui.ParticleGuiText.*;

// The particle item's menu: the player's slots in the top row, their unlocked presets below
@UtilityClass
public class ParticleMenu {

    private final int NO_PARTICLE_POSITION = 8;
    private final int PRESET_START = 18;

    public void open(Player player) {
        LobbyPlayer lobbyPlayer = LobbyPlayer.getLobbyPlayer(player);
        UnlockContext context = new UnlockContext(SteamwarUser.get(player.getUniqueId()));
        List<ParticlePreset> presets = Presets.all().stream().filter(preset -> preset.getRequirement().test(context)).toList();
        int rows = presets.isEmpty() ? 1 : Math.min(6, 2 + (presets.size() + 8) / 9);

        SWInventory inventory = new SWInventory(player, rows * 9, msg("PARTICLE_INVENTORY", player));
        for (int index = 0; index < ParticleSlots.COUNT; index++) {
            inventory.setItem(index, slotItem(player, lobbyPlayer, context, index));
        }
        inventory.setItem(NO_PARTICLE_POSITION, new SWItem(Material.BARRIER, msg("PARTICLE_DESELECT", player), clickType -> {
            lobbyPlayer.deselect();
            player.closeInventory();
        }));

        for (int i = 0; i < presets.size() && PRESET_START + i < rows * 9; i++) {
            ParticlePreset preset = presets.get(i);
            List<String> lore = new ArrayList<>();
            lore.add("");
            lore.add(msg("PARTICLE_SELECT", player));
            inventory.setItem(PRESET_START + i, new SWItem(preset.getIcon(), ParticleGuiText.name(preset.getNameKey(), player), lore, preset == lobbyPlayer.getActivePreset(), clickType -> {
                lobbyPlayer.selectPreset(preset);
                selected(player);
            }));
        }
        inventory.open();
    }

    private SWItem slotItem(Player player, LobbyPlayer lobbyPlayer, UnlockContext context, int index) {
        ParticleSlot slot = lobbyPlayer.getSlot(index);
        ParticleRequirement requirement = ParticleSlots.requirement(index);
        boolean unlocked = requirement.test(context);

        if (slot == null) {
            if (!unlocked) {
                List<String> lore = new ArrayList<>(ParticleGuiText.requirement(requirement, player));
                return new SWItem(Material.BARRIER, msg("PARTICLE_LOCKED", player), lore, false, clickType -> {
                });
            }
            List<String> lore = List.of(msg("PARTICLE_SLOT_CREATE", player));
            return new SWItem(Material.GRAY_STAINED_GLASS_PANE, msg("PARTICLE_SLOT_EMPTY", player), lore, false, clickType -> {
                lobbyPlayer.setSlot(index, new ParticleSlot(ParticleSlots.defaultName(index)));
                SlotEditor.open(player, index);
            });
        }

        List<String> lore = new ArrayList<>(ParticleGuiText.slotSummary(slot, player));
        lore.add("");
        String name = slotName(slot, context.getUser(), player);
        if (!unlocked) {
            lore.add(msg("PARTICLE_LOCKED", player));
            lore.addAll(ParticleGuiText.requirement(requirement, player));
            lore.add(msg("PARTICLE_SLOT_VIEW", player));
            return new SWItem(slot.getDisplayIcon(), name, lore, false, clickType -> SlotEditor.open(player, index));
        }
        if (slot.getEntries().isEmpty()) {
            lore.add(msg("PARTICLE_SLOT_OPEN", player));
            return new SWItem(slot.getDisplayIcon(), name, lore, false, clickType -> SlotEditor.open(player, index));
        }

        // A slot with entries is switched on and off with a click; shift click edits it
        boolean active = lobbyPlayer.getActiveSlot() == index;
        if (active) {
            lore.add(msg("PARTICLE_SLOT_ACTIVE", player));
        }
        lore.add(msg(active ? "PARTICLE_SLOT_CLICK_STOP" : "PARTICLE_SLOT_CLICK_USE", player));
        lore.add(msg("PARTICLE_SLOT_SHIFT_EDIT", player));
        return new SWItem(slot.getDisplayIcon(), name, lore, active, clickType -> {
            if (clickType.isShiftClick()) {
                SlotEditor.open(player, index);
            } else if (active) {
                lobbyPlayer.deselect();
                open(player);
            } else if (lobbyPlayer.selectSlot(index)) {
                selected(player);
            }
        });
    }

    void selected(Player player) {
        player.closeInventory();
        if (ParticleListener.disabled(player)) {
            LobbySystem.getMessage().send("PARTICLE_DEACTIVATED", player);
        }
    }
}
