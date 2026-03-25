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
import java.util.UUID;

@RegionConstructorData(
        identifier = "path",
        name = "Path",
        material = Material.DIRT_PATH,
        widthX = Tile.tileSize,
        widthZ = Tile.tileSize
)
public class PathRegion extends DynamicRegion {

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
        regionData = new PathRegionData(this);
        calculateGardenState();
    }

    @Override
    public void writeTileData(JsonWriter writer) throws IOException {
        TileUtils.writeTile(writer, tile);
    }

    public void update(DynamicRegion updateFrom, NeighbourDirection direction) {
        for (PathSide side : direction.getSideUpdates()) {
            area.reset(side);
        }
        for (PathCorner corner : direction.getCornerUpdates()) {
            area.reset(corner);
        }
    }

    @Getter
    private boolean garden = false;

    public void calculateGardenState() {
        garden = false;
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (x == 0 && z == 0) continue;
                Tile t = tile.add(x, z).orElse(null);
                if (t == null) {
                    return;
                }
                if (!DynamicRegionSystem.INSTANCE.get(t).getType().isPath()) {
                    return;
                }
            }
        }
        garden = true;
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

    @Override
    public void save() {
        DynamicRegionRepository.saveRegion(this);
    }

    @Override
    public void load(RegionData regionData) {
        DynamicRegionRepository.loadRegionData(this, regionData);
    }

    @Override
    public String toString() {
        return tile + "=" + getID();
    }
}
