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
import lombok.NonNull;
import org.bukkit.Location;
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

    public PathRegion(Tile minTile, PathArea area) {
        super(minTile);
        this.area = new PathArea();
        regionData = new PathRegionData(this);
        finishCreate();
    }

    public PathRegion(UUID id, JsonArray tileData) {
        super(id, tileData);
        area = new PathArea(readQuantizedTiles(tileData));
        regionData = new PathRegionData(this);
        finishLoad();
    }

    @Override
    public void writeData(JsonWriter writer) throws IOException {
        writeQuantizedTiles(writer, area.quantize());
    }

    public void add(Tile tile) {
        if (area.addTile(tile)) {
            save();
        }
    }

    public void update(Tile toUpdate, NeighbourDirection toDirection) {
        for (PathSide side : toDirection.getSideUpdates()) {
            area.reset(toUpdate, side);
        }
        for (PathCorner corner : toDirection.getCornerUpdates()) {
            area.reset(toUpdate, corner);
        }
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
    public void delete(Location location) {
        Tile tile = Tile.fromLocation(location).orElse(null);
        if (tile == null) return;
        boolean delete = area.removeTile(tile);
        if (delete) {
            DynamicRegionSystem.INSTANCE.remove(this);
            DynamicRegionRepository.deleteRegion(this);
        }

        Point minPoint = Point.fromLocation(tile.getMinLocation());
        Point maxPoint = Point.fromLocation(tile.getMaxLocation());
        PasteUtils.reset(minPoint, maxPoint);

        this.updateNeighbours();
        if (!delete) {
            save();
        }
    }
}
