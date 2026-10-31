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

import de.steamwar.entity.REntity;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntitySpawnEvent;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Manages one {@link Hull} per key (e.g. a team or a region).
 * Which players may view which hull, when hulls are initialised and when this listener is registered is up to the user.
 */
public class HullHider<K> implements Listener {

    private final Map<K, Hull> hullMap = new LinkedHashMap<>();
    // Read on netty threads, replaced on every change
    private volatile Hull[] hulls = new Hull[0];

    public void addHull(K key, Hull hull) {
        hullMap.put(key, hull);
        hulls = hullMap.values().toArray(new Hull[0]);
    }

    public Hull getHull(K key) {
        return hullMap.get(key);
    }

    public void forEach(BiConsumer<K, Hull> consumer) {
        hullMap.forEach(consumer);
    }

    public void initialize(K key) {
        hullMap.get(key).initialize();
    }

    public void fill(K key, boolean visible) {
        hullMap.get(key).fill(visible);
    }

    public void fillAll(boolean visible) {
        for (Hull hull : hulls) {
            hull.fill(visible);
        }
    }

    public void setViewer(Player player, K key, boolean viewer) {
        Hull hull = hullMap.get(key);
        if (viewer) {
            hull.addViewer(player);
        } else {
            hull.removeViewer(player);
        }
    }

    public void forgetViewer(Player player) {
        for (Hull hull : hulls) {
            hull.forgetViewer(player);
        }
    }

    public boolean isBlockHidden(Player player, int x, int y, int z) {
        for (Hull hull : hulls) {
            if (hull.isBlockHidden(player, x, y, z)) {
                return true;
            }
        }

        return false;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPhysic(BlockPhysicsEvent e) {
        if (e.getBlock() == e.getSourceBlock() || e.getChangedType() == Material.AIR) {
            blockUpdate(e.getBlock(), e.getChangedType());
        }
    }

    public void blockUpdate(Block block, Material changedType) {
        for (Hull hull : hulls) {
            hull.updateBlockVisibility(block, changedType);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSpawn(EntitySpawnEvent e) {
        checkEntity(e.getEntity());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(EntityDeathEvent e) {
        for (Hull hull : hulls) {
            hull.removeEntity(e.getEntity());
        }
    }

    /**
     * Has to be called every tick for every entity, as entities can move into or out of the hidden part of a hull.
     */
    public void checkEntity(Entity entity) {
        for (Hull hull : hulls) {
            hull.checkEntity(entity);
        }
    }

    /**
     * Has to be called every tick after the entities have been checked.
     */
    public void sendUncoveredBlocks() {
        for (Hull hull : hulls) {
            hull.sendUncoveredBlocks();
        }
    }

    public void updateREntity(REntity e) {
        for (Hull hull : hulls) {
            hull.checkREntity(e);
        }
    }

    public void despawnREntity(REntity e) {
        for (Hull hull : hulls) {
            hull.removeREntity(e);
        }
    }
}
