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

package de.steamwar.lobby.particle;

import de.steamwar.inventory.SWItem;
import de.steamwar.inventory.SWListInv;
import de.steamwar.lobby.LobbySystem;
import de.steamwar.lobby.particle.slot.ParticlePreset;
import de.steamwar.lobby.particle.slot.Presets;
import de.steamwar.lobby.util.LobbyPlayer;
import de.steamwar.sql.SteamwarUser;
import lombok.experimental.UtilityClass;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

// Lists the presets a player has unlocked; the slot menus replace this
@UtilityClass
public class ParticleInventory {

    public void openInventory(Player player) {
        LobbyPlayer lobbyPlayer = LobbyPlayer.getLobbyPlayer(player);
        UnlockContext context = new UnlockContext(SteamwarUser.get(player.getUniqueId()));

        List<SWListInv.SWListEntry<ParticlePreset>> presetList = new ArrayList<>();
        for (ParticlePreset preset : Presets.all()) {
            if (!preset.getRequirement().test(context)) continue;
            List<String> lore = new ArrayList<>();
            lore.add("");
            lore.add(LobbySystem.getMessage().parse("PARTICLE_SELECT", player));
            presetList.add(new SWListInv.SWListEntry<>(new SWItem(preset.getIcon(), translate(preset.getNameKey(), player), lore, preset == lobbyPlayer.getActivePreset(), clickType -> {
            }), preset));
        }

        SWListInv<ParticlePreset> inventory = new SWListInv<>(player, LobbySystem.getMessage().parse("PARTICLE_INVENTORY", player), false, presetList, (clickType, preset) -> {
            if (preset == null) return;
            lobbyPlayer.selectPreset(preset);
            player.closeInventory();
            if (ParticleListener.disabled(player)) {
                LobbySystem.getMessage().send("PARTICLE_DEACTIVATED", player);
            }
        });
        inventory.setItem(49, Material.BARRIER, LobbySystem.getMessage().parse("PARTICLE_DESELECT", player), new ArrayList<>(), false, clickType -> {
            lobbyPlayer.deselect();
            player.closeInventory();
        });
        inventory.open();
    }

    private String translate(String key, Player player) {
        try {
            return LobbySystem.getMessage().parse(key, player);
        } catch (Exception e) {
            return key;
        }
    }
}
