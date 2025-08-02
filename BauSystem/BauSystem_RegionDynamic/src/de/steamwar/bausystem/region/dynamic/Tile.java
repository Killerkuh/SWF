/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2020  SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.bausystem.region.dynamic;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import org.bukkit.Location;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Tile {

    private static final int tileSize = 19;
    private static final int minTile = -1023;
    private static final int maxTile = 1023;

    public static Optional<Tile> fromLocation(Location location) {
        int x = (location.getBlockX() + 9) / tileSize;
        int z = (location.getBlockZ() + 9) / tileSize;
        if (location.getX() < -9) x--;
        if (location.getZ() < -9) z--;
        if (x < minTile || z < minTile) return Optional.empty();
        if (x > maxTile || z > maxTile) return Optional.empty();
        return Optional.of(new Tile(x, z));
    }

    private int x;
    private int z;

    public String toString() {
        return x + " : " + z;
    }

    public List<Tile> getNeighbors() {
        List<Tile> neighbors = new ArrayList<>();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (x == 0 && z == 0) continue;
                if (this.x + x < minTile || this.z + z < minTile) continue;
                if (this.x + x > maxTile || this.z + z > maxTile) continue;
                neighbors.add(new Tile(this.x + x, this.z + z));
            }
        }
        return neighbors;
    }
}
