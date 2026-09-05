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

package de.steamwar.bausystem.region.dynamic;

import de.steamwar.bausystem.region.Point;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import org.bukkit.Location;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Getter
@EqualsAndHashCode
public class Tile {

    public static final Tile ZERO = new Tile(0, 0);

    public static final Tile TILE_PZ = new Tile(1, 0);
    public static final Tile TILE_DPZ = new Tile(2, 0);
    public static final Tile TILE_NZ = new Tile(-1, 0);
    public static final Tile TILE_DNZ = new Tile(-2, 0);
    public static final Tile TILE_ZP = new Tile(0, 1);
    public static final Tile TILE_ZDP = new Tile(0, 2);
    public static final Tile TILE_ZN = new Tile(0, -1);
    public static final Tile TILE_ZDN = new Tile(0, -2);

    public static final Tile TILE_PP = new Tile(1, 1);
    public static final Tile TILE_PN = new Tile(1, -1);
    public static final Tile TILE_NP = new Tile(-1, 1);
    public static final Tile TILE_NN = new Tile(-1, -1);

    public static final int tileSize = 21;
    public static final int tileOffset = tileSize / 2;
    public static final int maxTile = 127;
    public static final int minTile = -maxTile;
    public static final int tilesPerAxis = maxTile * 2 + 1;

    private final int tileX;
    private final int tileZ;

    private Tile(int tileX, int tileZ) {
        this.tileX = tileX;
        this.tileZ = tileZ;
    }

    public static Optional<Tile> fromTile(int tileX, int tileZ) {
        if (tileX < minTile || tileZ < minTile) return Optional.empty();
        if (tileX > maxTile || tileZ > maxTile) return Optional.empty();
        return Optional.of(new Tile(tileX, tileZ));
    }

    public static Optional<Tile> fromLocation(Location location) {
        return fromXZ(location.getBlockX(), location.getBlockZ());
    }

    public static Optional<Tile> fromPoint(Point point) {
        return fromXZ(point.getX(), point.getZ());
    }

    public static Optional<Tile> fromXZ(int x, int z) {
        x = (int) Math.floor((x + tileOffset) / (double) tileSize);
        z = (int) Math.floor((z + tileOffset) / (double) tileSize);
        return fromTile(x, z);
    }

    public static int getMinX(int tileX) {
        return tileX * tileSize - tileOffset;
    }

    public int getMinX() {
        return getMinX(tileX);
    }

    public static int getMinZ(int tileZ) {
        return tileZ * tileSize - tileOffset;
    }

    public int getMinZ() {
        return getMinZ(tileZ);
    }

    public static int getMaxX(int tileX) {
        return tileX * tileSize + tileOffset;
    }

    public int getMaxX() {
        return getMaxX(tileX);
    }

    public static int getMaxZ(int tileZ) {
        return tileZ * tileSize + tileOffset;
    }

    public int getMaxZ() {
        return getMaxZ(tileZ);
    }

    public static Location getMinLocation(int tileX, int tileZ) {
        return new Location(null, getMinX(tileX), 0, getMinZ(tileZ));
    }

    public Point getMinPoint() {
        return new Point(getMinX(tileX), 0, getMinZ(tileZ));
    }

    public Location getMinLocation() {
        return getMinLocation(tileX, tileZ);
    }

    public static Location getMaxLocation(int tileX, int tileZ) {
        return new Location(null, getMaxX(tileX), 0, getMaxZ(tileZ));
    }

    public Location getMaxLocation() {
        return getMaxLocation(tileX, tileZ);
    }

    public static Location getCenterLocation(int tileX, int tileZ) {
        return new Location(null, tileX * tileSize, 0, tileZ * tileSize);
    }

    public Location getCenterLocation() {
        return getCenterLocation(tileX, tileZ);
    }

    public Optional<Tile> add(int offsetX, int offsetZ) {
        return fromTile(tileX + offsetX, tileZ + offsetZ);
    }

    public static long getId(int tileX, int tileZ) {
        return (tileX + maxTile) * tilesPerAxis + tileZ + maxTile;
    }

    public long getId() {
        return getId(tileX, tileZ);
    }

    public Stream<Tile> neighboursPlus() {
        List<Tile> tiles = new ArrayList<>();
        add(-1, 0).ifPresent(tiles::add);
        add(1, 0).ifPresent(tiles::add);
        add(0, -1).ifPresent(tiles::add);
        add(0, 1).ifPresent(tiles::add);
        return tiles.stream();
    }

    public Stream<Tile> neighboursRing() {
        List<Tile> tiles = new ArrayList<>();
        add(-1, -1).ifPresent(tiles::add);
        add(-1, 0).ifPresent(tiles::add);
        add(-1, 1).ifPresent(tiles::add);
        add(0, -1).ifPresent(tiles::add);
        add(0, 1).ifPresent(tiles::add);
        add(1, -1).ifPresent(tiles::add);
        add(1, 0).ifPresent(tiles::add);
        add(1, 1).ifPresent(tiles::add);
        return tiles.stream();
    }

    @Override
    public String toString() {
        return tileX + ":" + tileZ;
    }

    public String display() {
        StringBuilder st = new StringBuilder();
        if (tileX >= 0) {
            st.append("+");
        }
        st.append(tileX);

        st.append(" / ");

        if (tileZ >= 0) {
            st.append("+");
        }
        st.append(tileZ);
        return st.toString();
    }
}
