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

package de.steamwar.lobby.util;

import de.steamwar.lobby.particle.CompiledSet;
import de.steamwar.lobby.particle.UnlockContext;
import de.steamwar.lobby.particle.slot.ParticlePreset;
import de.steamwar.lobby.particle.slot.ParticleSlot;
import de.steamwar.lobby.particle.slot.ParticleSlots;
import de.steamwar.lobby.particle.slot.Presets;
import de.steamwar.sql.SteamwarUser;
import de.steamwar.sql.UserConfig;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class LobbyPlayer {

    private static final String ACTIVE_KEY = "lobby-particle-active";
    private static final String ACTIVE_SLOT_PREFIX = "slot:";
    private static final String ACTIVE_PRESET_PREFIX = "preset:";

    private static Map<UUID, LobbyPlayer> cache = new HashMap<>();

    private final UUID uuid;
    private final ParticleSlot[] slots = new ParticleSlot[ParticleSlots.COUNT];
    private final boolean[] loadedSlots = new boolean[ParticleSlots.COUNT];
    // At most one of activeSlot and activePreset is set
    private int activeSlot = -1;
    private ParticlePreset activePreset;
    private CompiledSet compiledSet;
    private int userId;

    private boolean fly;

    private LobbyPlayer(UUID uuid) {
        this.uuid = uuid;
        userId = SteamwarUser.get(uuid).getId();
        cache.put(uuid, this);
        String active = UserConfig.getConfig(userId, ACTIVE_KEY);
        if (active != null && active.startsWith(ACTIVE_SLOT_PREFIX)) {
            try {
                int index = Integer.parseInt(active.substring(ACTIVE_SLOT_PREFIX.length())) - 1;
                if (index >= 0 && index < ParticleSlots.COUNT) {
                    activeSlot = index;
                }
            } catch (NumberFormatException e) {
                // Ignore unreadable selection, the player simply has no particle selected
            }
        } else if (active != null && active.startsWith(ACTIVE_PRESET_PREFIX)) {
            activePreset = Presets.byId(active.substring(ACTIVE_PRESET_PREFIX.length()));
        }
        recompile();
    }

    public boolean isFlying() {
        return fly;
    }

    public void setFly(boolean fly) {
        this.fly = fly;
    }

    public ParticleSlot getSlot(int index) {
        if (!loadedSlots[index]) {
            slots[index] = ParticleSlots.load(userId, index);
            loadedSlots[index] = true;
        }
        return slots[index];
    }

    // Null deletes the slot
    public void setSlot(int index, ParticleSlot slot) {
        ParticleSlots.save(userId, index, slot);
        slots[index] = slot;
        loadedSlots[index] = true;
        if (index == activeSlot) {
            recompile();
        }
    }

    public int getActiveSlot() {
        return activeSlot;
    }

    public ParticlePreset getActivePreset() {
        return activePreset;
    }

    // Returns false when the slot is empty or locked for this player
    public boolean selectSlot(int index) {
        if (getSlot(index) == null || !ParticleSlots.requirement(index).test(unlockContext())) {
            return false;
        }
        activeSlot = index;
        activePreset = null;
        saveSelection();
        recompile();
        return true;
    }

    // Returns false when the preset is locked for this player
    public boolean selectPreset(ParticlePreset preset) {
        if (!preset.getRequirement().test(unlockContext())) {
            return false;
        }
        activeSlot = -1;
        activePreset = preset;
        saveSelection();
        recompile();
        return true;
    }

    public void deselect() {
        activeSlot = -1;
        activePreset = null;
        saveSelection();
        recompile();
    }

    public CompiledSet getCompiledSet() {
        return compiledSet;
    }

    // A locked selection shows nothing but stays selected, so it comes back once the rank does
    public void recompile() {
        UnlockContext context = unlockContext();
        if (activeSlot >= 0) {
            ParticleSlot slot = getSlot(activeSlot);
            compiledSet = slot != null && ParticleSlots.requirement(activeSlot).test(context) ? CompiledSet.of(slot, context) : null;
        } else if (activePreset != null) {
            compiledSet = activePreset.getRequirement().test(context) ? CompiledSet.of(activePreset, context) : null;
        } else {
            compiledSet = null;
        }
    }

    private void saveSelection() {
        if (activeSlot >= 0) {
            UserConfig.updatePlayerConfig(userId, ACTIVE_KEY, ACTIVE_SLOT_PREFIX + (activeSlot + 1));
        } else if (activePreset != null) {
            UserConfig.updatePlayerConfig(userId, ACTIVE_KEY, ACTIVE_PRESET_PREFIX + activePreset.getId());
        } else {
            UserConfig.removePlayerConfig(userId, ACTIVE_KEY);
        }
    }

    private UnlockContext unlockContext() {
        return new UnlockContext(SteamwarUser.get(uuid));
    }

    public static LobbyPlayer getLobbyPlayer(UUID uuid) {
        LobbyPlayer lobbyPlayer = cache.get(uuid);
        return lobbyPlayer == null ? new LobbyPlayer(uuid) : lobbyPlayer;
    }

    public static LobbyPlayer getLobbyPlayer(Player player) {
        return getLobbyPlayer(player.getUniqueId());
    }
}
