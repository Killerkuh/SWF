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

package de.steamwar.bausystem.region.dynamic.path;

import com.google.gson.JsonArray;
import com.google.gson.stream.JsonWriter;
import de.steamwar.bausystem.region.*;
import de.steamwar.bausystem.region.dynamic.*;
import de.steamwar.sql.GameModeConfig;
import lombok.Getter;
import lombok.NonNull;
import org.bukkit.Material;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

@RegionConstructorData(
        identifier = "path",
        name = "Path",
        material = Material.DIRT_PATH,
        widthX = PathRegion.TILE_X,
        widthZ = PathRegion.TILE_Z
)
public class PathRegion extends DynamicRegion {

    protected static final int TILE_X = 1;
    protected static final int TILE_Z = 1;

    private final PathArea area;
    @Getter
    private final Tile tile;

    public PathRegion(Tile tile) {
        this(UUID.randomUUID(), tile);
        finishCreate();
    }

    public PathRegion(UUID id, JsonArray tileData) {
        this(id, TileUtils.readTile(tileData));
        finishLoad();
    }

    private PathRegion(UUID id, Tile tile) {
        super(id, null);
        this.tile = tile;
        area = new PathArea(tile, this);
        regionData = PathRegionData.INSTANCE;
        calculateGardenState();
        calculateToriiState();
    }

    @Override
    public void writeTileData(JsonWriter writer) throws IOException {
        TileUtils.writeTile(writer, tile);
    }

    @Override
    public @NonNull PathConnectResult shouldPathConnect(Tile source, PathSide side, boolean diagonal) {
        if (diagonal) {
            // Needed for inner corners of Small Spawn
            if (!(Math.abs(source.getTileX()) == 2 && source.getTileZ() == 0) && !(source.getTileX() == 0 && Math.abs(source.getTileZ()) == 2)) {
                return PathConnectResult.BY_TYPE;
            }
            return PathConnectResult.of(!(tile.equals(Tile.TILE_NN) || tile.equals(Tile.TILE_NP) || tile.equals(Tile.TILE_PN) || tile.equals(Tile.TILE_PP)));
        }
        return PathConnectResult.BY_TYPE;
    }

    public void update(DynamicRegion updateFrom, NeighbourDirection direction) {
        for (PathSide side : direction.getSideUpdates()) {
            area.reset(side, toriiSide != null);
        }
        for (PathCorner corner : direction.getCornerUpdates()) {
            area.reset(corner);
        }
    }

    @Getter
    private boolean garden = false;

    public void calculateGardenState() {
        garden = false;
        for (PathSide pathSide : PathSide.values()) {
            Optional<Tile> optionalTile = tile.add(pathSide.tileOffsetX, pathSide.tileOffsetZ);
            if (optionalTile.isEmpty()) return;
            if (DynamicRegionSystem.INSTANCE.get(optionalTile.get()).getType() != RegionType.PATH) return;
        }
        for (PathCorner pathCorner : PathCorner.values()) {
            Optional<Tile> optionalTile = tile.add(pathCorner.side1.tileOffsetX + pathCorner.side2.tileOffsetX, pathCorner.side1.tileOffsetZ + pathCorner.side2.tileOffsetZ);
            if (optionalTile.isEmpty()) return;
            if (DynamicRegionSystem.INSTANCE.get(optionalTile.get()).getType() != RegionType.PATH) return;
        }
        garden = true;
    }

    @Getter
    private PathSide toriiSide = null;

    public void calculateToriiState() {
        if ((Math.abs(tile.getTileX()) + Math.abs(tile.getTileZ())) % 2 == 0) {
            toriiSide = null;
            return;
        }
        toriiSide = area.getToriiSide();

        if (true) return;
        // Push Torii State to adjacent Path if valid Torii region!
        if (toriiSide != null) return;
        for (Tile adjacent : tile.neighboursPlus().toList()) {
            Region region = DynamicRegionSystem.INSTANCE.get(adjacent);
            if (region instanceof PathRegion pathRegion) {
                if (pathRegion.hasAdjacentToriiState()) continue;
                pathRegion.toriiSide = pathRegion.area.getToriiSide();
            }
        }
    }

    private boolean hasAdjacentToriiState() {
        for (Tile adjacent : tile.neighboursPlus().toList()) {
            Region region = DynamicRegionSystem.INSTANCE.get(adjacent);
            if (region instanceof PathRegion pathRegion && pathRegion.toriiSide != null) return true;
        }
        return false;
    }

    @Override
    public @NonNull RegionType getType() {
        return RegionType.PATH;
    }

    @Override
    public @NonNull Area getArea() {
        return area;
    }

    @Override
    public @NonNull Area getBuildArea() {
        return Area.EMPTY;
    }

    @Override
    public @NonNull Area getTestblockArea() {
        return Area.EMPTY;
    }

    @Override
    public @NonNull GameModeConfig<Material, String> getGameModeConfig() {
        return GameModeConfig.getDefaults();
    }

    @Override
    public @NonNull RegionHistory getHistory() {
        return RegionHistory.EMPTY;
    }

    @Override
    public @NonNull RegionBackups getBackups() {
        return RegionBackups.EMPTY;
    }
}
