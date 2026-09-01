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

package de.steamwar.core.worldedit;

import com.sk89q.worldedit.math.BlockVector3;
import de.steamwar.core.Core;
import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.util.Vector;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Stream;

public class SteamEditSelectAdjacent {

    private static final BlockFace[] FACES = {
            BlockFace.NORTH,
            BlockFace.SOUTH,
            BlockFace.EAST,
            BlockFace.WEST,
            BlockFace.UP,
            BlockFace.DOWN,
    };

    private Location min;
    private Location max;

    private SteamEdit.AdjacentFilter filter;

    private LinkedHashSet<Location> frontier = new LinkedHashSet<>();

    public SteamEditSelectAdjacent(Location origin) {
        // TODO: Fix the flood fill algorithm!
        min = origin.clone();
        max = origin.clone();
        frontier.add(origin);
        filter = SteamEdit.ADJACENT_FILTERS.apply(origin);

        long time = System.currentTimeMillis();
        for (int i = 0; i < 500_000 && !frontier.isEmpty(); i++) {
            if (System.currentTimeMillis() - time > 1000) break;
            expandNext();
        }

        Core.getInstance().getLogger().finer(System.currentTimeMillis() - time + "ms " + frontier.size() + " " + min + " to " + max);
    }

    public BlockVector3 pos1() {
        return BlockVector3.at(min.getBlockX(), min.getBlockY(), min.getBlockZ());
    }

    public BlockVector3 pos2() {
        return BlockVector3.at(max.getBlockX(), max.getBlockY(), max.getBlockZ());
    }

    private boolean inside(Location loc, int offset) {
        return loc.getBlockX() >= min.getBlockX() + offset && loc.getBlockX() <= max.getBlockX() - offset &&
                loc.getBlockY() >= min.getBlockY() + offset && loc.getBlockY() <= max.getBlockY() - offset &&
                loc.getBlockZ() >= min.getBlockZ() + offset && loc.getBlockZ() <= max.getBlockZ() - offset;
    }

    public void expandNext() {
        Location location = frontier.removeFirst();
        expand(location);
    }

    private void expand(Location loc) {
        for (BlockFace face : FACES) {
            Vector direction = face.getDirection();
            Location location = loc.clone().add(direction);
            if (!filter.contains(location.getBlockX(), location.getBlockY(), location.getBlockZ())) continue;
            if (inside(location, 0)) continue;
            List<Location> layer = Stream.concat(selectFrontier(direction.getBlockX() == 0 ? null : loc.getBlockX(), direction.getBlockY() == 0 ? null : loc.getBlockY(), direction.getBlockZ() == 0 ? null : loc.getBlockZ())
                    .map(Location::clone)
                    .map(l -> l.add(direction)), Stream.of(location))
                    .filter(l -> !l.getBlock().isEmpty())
                    .filter(l -> !l.getBlock().isLiquid())
                    .toList();
            if (layer.isEmpty()) continue;

            if (direction.getBlockX() < 0 || direction.getBlockY() < 0 || direction.getBlockZ() < 0) {
                min.add(direction);
            } else {
                max.add(direction);
            }
            layer.stream().filter(l -> !inside(l, 1))
                    .filter(l -> filter.contains(l.getBlockX(), l.getBlockY(), l.getBlockZ()))
                    .forEach(frontier::add);
        }
    }

    private Stream<Location> selectFrontier(Integer x, Integer y, Integer z) {
        Stream<Location> stream = frontier.stream();
        if (x != null) stream = stream.filter(loc -> loc.getBlockX() == x);
        if (y != null) stream = stream.filter(loc -> loc.getBlockY() == y);
        if (z != null) stream = stream.filter(loc -> loc.getBlockZ() == z);
        return stream;
    }
}
