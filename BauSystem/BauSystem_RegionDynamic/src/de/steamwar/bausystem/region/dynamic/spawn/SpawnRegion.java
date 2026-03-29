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

package de.steamwar.bausystem.region.dynamic.spawn;

import com.google.gson.JsonArray;
import com.google.gson.stream.JsonWriter;
import de.steamwar.bausystem.region.RegionBackups;
import de.steamwar.bausystem.region.RegionHistory;
import de.steamwar.bausystem.region.RegionType;
import de.steamwar.bausystem.region.dynamic.DynamicRegion;
import de.steamwar.bausystem.region.dynamic.RegionConstructorData;
import de.steamwar.bausystem.region.dynamic.Tile;
import de.steamwar.bausystem.region.dynamic.TileUtils;
import de.steamwar.bausystem.region.dynamic.path.PathRegionData;
import de.steamwar.bausystem.region.dynamic.path.PathSide;
import de.steamwar.sql.GameModeConfig;
import lombok.Getter;
import lombok.NonNull;
import org.bukkit.Material;

import java.io.IOException;
import java.util.UUID;

@RegionConstructorData(
        identifier = "spawn",
        name = "Spawn",
        widthX = SpawnRegion.TILE_X,
        widthZ = SpawnRegion.TILE_Z,
        material = Material.LODESTONE,
        placeable = false
)
public class SpawnRegion extends DynamicRegion {

    protected static final int TILE_X = 1;
    protected static final int TILE_Z = 1;

    @Getter
    private final Tile tile;

    @Getter
    private final PathSide pathSide;
    private final SpawnArea area;

    public SpawnRegion(Tile tile) {
        this(UUID.randomUUID(), tile);
        finishCreate();
    }

    public SpawnRegion(UUID id, JsonArray tileData) {
        this(id, TileUtils.readTile(tileData));
        finishLoad();
    }

    private SpawnRegion(UUID id, Tile tile) {
        super(id, null);
        this.tile = tile;
        if (tile.equals(Tile.TILE_PZ)) {
            pathSide = PathSide.East;
        } else if (tile.equals(Tile.TILE_NZ)) {
            pathSide = PathSide.West;
        } else if (tile.equals(Tile.TILE_ZP)) {
            pathSide = PathSide.South;
        } else if (tile.equals(Tile.TILE_ZN)) {
            pathSide = PathSide.North;
        } else {
            pathSide = null;
        }
        area = new SpawnArea(tile);
        regionData = PathRegionData.INSTANCE;
    }

    @Override
    public void writeTileData(JsonWriter writer) throws IOException {
        TileUtils.writeTile(writer, tile);
    }

    @Override
    public @NonNull RegionType getType() {
        if (tile.equals(Tile.ZERO)) {
            return RegionType.SPAWN;
        } else if (pathSide != null) {
            return RegionType.SPAWN_PATH;
        } else {
            return RegionType.SPAWN_EXTENSION;
        }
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
