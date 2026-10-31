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

package de.steamwar.hullhider;

import org.bukkit.entity.Player;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The players of a {@link Hull}. Whether an added player may see the hull contents or sees the hull blocks instead is decided by {@link #isViewer(Player)}.
 * Stores the players, so every hull needs its own instance.
 */
public abstract sealed class Viewers {

    // Concurrent as it is read on netty threads
    protected final Set<UUID> players = ConcurrentHashMap.newKeySet();

    /**
     * @return whether the player may see the hull contents instead of the hull blocks
     */
    public abstract boolean isViewer(Player player);

    /**
     * @return whether the player was not added before
     */
    public boolean addViewer(Player player) {
        return players.add(player.getUniqueId());
    }

    /**
     * @return whether the player was added before
     */
    public boolean removeViewer(Player player) {
        return players.remove(player.getUniqueId());
    }

    /**
     * Hidden from everybody, only added players may see the hull contents.
     */
    public static final class HiddenByDefault extends Viewers {
        @Override
        public boolean isViewer(Player player) {
            return players.contains(player.getUniqueId());
        }
    }

    /**
     * Visible to everybody, only added players see the hull blocks instead of the hull contents.
     */
    public static final class VisibleByDefault extends Viewers {
        @Override
        public boolean isViewer(Player player) {
            return !players.contains(player.getUniqueId());
        }
    }
}
