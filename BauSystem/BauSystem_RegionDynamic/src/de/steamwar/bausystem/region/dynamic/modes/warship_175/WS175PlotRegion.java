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

package de.steamwar.bausystem.region.dynamic.modes.warship_175;

import com.google.gson.JsonArray;
import com.google.gson.stream.JsonWriter;
import de.steamwar.bausystem.region.*;
import de.steamwar.bausystem.region.dynamic.*;
import de.steamwar.bausystem.region.dynamic.modes.AreaBlock;
import de.steamwar.bausystem.region.dynamic.modes.AreaTile;
import de.steamwar.bausystem.region.dynamic.modes.PlotRegionBackups;
import de.steamwar.bausystem.region.dynamic.modes.PlotRegionData;
import de.steamwar.bausystem.region.flags.Flag;
import de.steamwar.bausystem.shared.Pair;
import de.steamwar.sql.GameModeConfig;
import lombok.NonNull;
import org.bukkit.Bukkit;
import org.bukkit.Material;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

@RegionConstructorData(
        identifier = "warship_plot_175",
        name = "WarShipPlot 175",
        material = Material.BIRCH_BOAT,
        widthX = Tile.tileSize * WS175PlotRegion.TILE_X,
        widthZ = Tile.tileSize * WS175PlotRegion.TILE_Z
)
public class WS175PlotRegion extends DynamicRegion {

    protected static final int TILE_X = 11;
    protected static final int TILE_Z = 10;

    private static final File DIRECTORY = new File(Bukkit.getWorlds().get(0).getWorldFolder(), "sections/warship_175/plot");
    private static final VariantSelector REGION = VariantSelector.Get(new File(DIRECTORY, "region"));
    private static final VariantSelector TESTBLOCK = VariantSelector.Get(new File(DIRECTORY, "testblock"));
    private static final VariantSelector WIREFRAME = VariantSelector.Get(new File(DIRECTORY, "wireframe"));

    private final AreaTile area;
    private final AreaBlock northArea;
    private final AreaBlock southArea;
    private final RegionHistory history;
    private final RegionBackups backups;

    public WS175PlotRegion(Tile tile) {
        this(UUID.randomUUID(), tile);
        finishCreate();
    }

    public WS175PlotRegion(UUID id, JsonArray tileData) {
        this(id, TileUtils.readTile(tileData));
        finishLoad();
    }

    private WS175PlotRegion(UUID id, Tile tile) {
        super(id, null);
        area = new AreaTile(tile, TILE_X, TILE_Z, REGION);

        Pair<AreaBlock, AreaBlock> pair = AreaBlock.create(this, 25, new Point(175, 58, 39), new Point(12, 0, 8), new Point(12, 0, 8), AreaBlock.CopyLocation.SIDE, 132);
        northArea = pair.getKey();
        southArea = pair.getValue();

        regionData = new PlotRegionData(this);
        history = new RegionHistory.Impl(10);
        backups = new PlotRegionBackups(this, PlotRegionData::new);
    }

    @Override
    public void writeTileData(JsonWriter writer) throws IOException {
        TileUtils.writeTile(writer, area.getTile());
    }

    @Override
    public @NonNull RegionType getType() {
        return RegionType.WET;
    }

    @Override
    public @NonNull Area getArea() {
        return area;
    }

    @Override
    public @NonNull Area getBuildArea() {
        return switch (regionData.get(Flag.TESTBLOCK).getWithDefault()) {
            case NO_VALUE -> Area.EMPTY;
            case NORTH -> southArea.withSelector(WIREFRAME);
            case SOUTH -> northArea.withSelector(WIREFRAME);
        };
    }

    @Override
    public @NonNull Area getTestblockArea() {
        return switch (regionData.get(Flag.TESTBLOCK).getWithDefault()) {
            case NO_VALUE -> Area.EMPTY;
            case NORTH -> northArea.withSelector(TESTBLOCK);
            case SOUTH -> southArea.withSelector(TESTBLOCK);
        };
    }

    @Override
    public @NonNull GameModeConfig<Material, String> getGameModeConfig() {
        return WS175Utils.GAME_MODE_CONFIG;
    }

    @Override
    public @NonNull RegionHistory getHistory() {
        return history;
    }

    @Override
    public @NonNull RegionBackups getBackups() {
        return backups;
    }

    @Override
    public void save() {
        DynamicRegionRepository.saveRegion(this);
    }

    @Override
    public void load(RegionData regionData) {
        DynamicRegionRepository.loadRegionData(this, regionData);
    }
}
