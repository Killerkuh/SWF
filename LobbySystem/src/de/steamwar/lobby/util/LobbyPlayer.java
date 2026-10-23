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
import de.steamwar.lobby.particle.ParticleEnum;
import de.steamwar.lobby.particle.ParticleInventory;
import de.steamwar.lobby.particle.UnlockContext;
import de.steamwar.lobby.particle.slot.ParticleSlot;
import de.steamwar.lobby.particle.slot.ParticleSlots;
import de.steamwar.sql.SteamwarUser;
import de.steamwar.sql.UserConfig;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class LobbyPlayer {

    private static final String ACTIVE_KEY = "lobby-particle-active";
    private static final String ACTIVE_SLOT_PREFIX = "slot:";

    private static Map<UUID, LobbyPlayer> cache = new HashMap<>();

    private final UUID uuid;
    private ParticleEnum particle;
    private final ParticleSlot[] slots = new ParticleSlot[ParticleSlots.COUNT];
    private final boolean[] loadedSlots = new boolean[ParticleSlots.COUNT];
    private int activeSlot = -1;
    private CompiledSet compiledSet;
    private int userId;

    private boolean fly;

    private LobbyPlayer(UUID uuid) {
        this.uuid = uuid;
        userId = SteamwarUser.get(uuid).getId();
        cache.put(uuid, this);
        particle = null;
        String saved = UserConfig.getConfig(userId, "lobby-particle");
        if (saved != null) {
            particle = ParticleInventory.convertFromString(saved);
        }
        String active = UserConfig.getConfig(userId, ACTIVE_KEY);
        if (active != null && active.startsWith(ACTIVE_SLOT_PREFIX)) {
            try {
                int index = Integer.parseInt(active.substring(ACTIVE_SLOT_PREFIX.length())) - 1;
                if (index >= 0 && index < ParticleSlots.COUNT) {
                    activeSlot = index;
                }
            } catch (NumberFormatException e) {
                // Ignore unreadable selection, the player simply has no slot selected
            }
        }
        recompile();
    }

    public boolean isFlying() {
        return fly;
    }

    public void setFly(boolean fly) {
        this.fly = fly;
    }

    public ParticleEnum getParticle() {
        return particle;
    }

    public void setParticle(ParticleEnum particle) {
        if (particle == null) {
            UserConfig.removePlayerConfig(userId, "lobby-particle");
        } else {
            String saved = ParticleInventory.convertToString(particle);
            UserConfig.updatePlayerConfig(userId, "lobby-particle", saved);
        }
        setActiveSlot(-1);
        this.particle = particle;
        recompile();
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

    // Returns false when the slot is empty or locked for this player
    public boolean selectSlot(int index) {
        if (getSlot(index) == null || !ParticleSlots.requirement(index).test(unlockContext())) {
            return false;
        }
        if (particle != null) {
            UserConfig.removePlayerConfig(userId, "lobby-particle");
            particle = null;
        }
        setActiveSlot(index);
        recompile();
        return true;
    }

    public CompiledSet getCompiledSet() {
        return compiledSet;
    }

    // A locked active slot shows nothing but stays selected, so it comes back once the rank does
    public void recompile() {
        if (activeSlot >= 0) {
            ParticleSlot slot = getSlot(activeSlot);
            UnlockContext context = unlockContext();
            compiledSet = slot != null && ParticleSlots.requirement(activeSlot).test(context) ? CompiledSet.of(slot, context) : null;
        } else {
            compiledSet = particle == null ? null : CompiledSet.of(particle.getParticle().getParticleElement());
        }
    }

    private void setActiveSlot(int index) {
        if (index == activeSlot) {
            return;
        }
        activeSlot = index;
        if (index < 0) {
            UserConfig.removePlayerConfig(userId, ACTIVE_KEY);
        } else {
            UserConfig.updatePlayerConfig(userId, ACTIVE_KEY, ACTIVE_SLOT_PREFIX + (index + 1));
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
