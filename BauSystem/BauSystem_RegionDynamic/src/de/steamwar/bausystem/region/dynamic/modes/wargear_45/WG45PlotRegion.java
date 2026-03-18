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

package de.steamwar.bausystem.region.dynamic.modes.wargear_45;

import de.steamwar.bausystem.region.RegionBackups;
import de.steamwar.bausystem.region.RegionData;
import de.steamwar.bausystem.region.RegionHistory;
import de.steamwar.bausystem.region.RegionType;
import de.steamwar.bausystem.region.dynamic.*;
import de.steamwar.bausystem.region.dynamic.modes.AreaTile;
import de.steamwar.bausystem.region.dynamic.modes.PlotRegionBackups;
import de.steamwar.bausystem.region.dynamic.modes.PlotRegionData;
import de.steamwar.bausystem.region.dynamic.modes.miniwargear.MWGUtils;
import de.steamwar.bausystem.region.dynamic.modes.warship_230.WS230Utils;
import de.steamwar.bausystem.region.flags.Flag;
import de.steamwar.sql.GameModeConfig;
import lombok.NonNull;
import org.bukkit.Bukkit;
import org.bukkit.Material;

import java.io.File;
import java.util.UUID;

@RegionConstructorData(
        identifier = "wargear_plot_45",
        name = "WarGearPlot 45",
        material = Material.END_STONE_BRICKS,
        widthX = Tile.tileSize * WG45PlotRegion.TILE_X,
        widthZ = Tile.tileSize * WG45PlotRegion.TILE_Z
)
public class WG45PlotRegion extends DynamicRegion {

    protected static final int TILE_X = 7;
    protected static final int TILE_Z = 10;

    private static final File DIRECTORY = new File(Bukkit.getWorlds().get(0).getWorldFolder(), "sections/wargear_45/plot");
    private static final VariantSelector REGION = VariantSelector.Get(new File(DIRECTORY, "region"));
    private static final VariantSelector TESTBLOCK = VariantSelector.Get(new File(DIRECTORY, "testblock"));
    private static final VariantSelector WIREFRAME = VariantSelector.Get(new File(DIRECTORY, "wireframe"));

    private AreaTile area;
    private Area northArea;
    private Area southArea;
    private final RegionHistory history;
    private final RegionBackups backups;

    public WG45PlotRegion(UUID id, int minX, int minZ) {
        super(id, minX, minZ);
        history = new RegionHistory.Impl(10);
        backups = new PlotRegionBackups(this, PlotRegionData::new);
    }

    @Override
    public void init() {
        Tile tile = Tile.fromXZ(minX, minZ).orElseThrow();
        area = new AreaTile(tile, TILE_X, TILE_Z, this, REGION);
        // northArea = new AreaBlock();
        // southArea = new AreaBlock();
        northArea = Area.EMPTY; // TODO: Replace!
        southArea = Area.EMPTY; // TODO: Replace!
        regionData = new PlotRegionData(this);
    }

    @Override
    public @NonNull RegionType getType() {
        return RegionType.DRY;
    }

    @Override
    public @NonNull Area getArea() {
        return area;
    }

    @Override
    public @NonNull Area getBuildArea() {
        return switch (regionData.get(Flag.TESTBLOCK).getWithDefault()) {
            case NO_VALUE -> Area.EMPTY;
            case NORTH -> northArea;//.withSelector(WIREFRAME);
            case SOUTH -> southArea;//.withSelector(WIREFRAME);
        };
    }

    @Override
    public @NonNull Area getTestblockArea() {
        return switch (regionData.get(Flag.TESTBLOCK).getWithDefault()) {
            case NO_VALUE -> Area.EMPTY;
            case NORTH -> southArea;//.withSelector(TESTBLOCK);
            case SOUTH -> northArea;//.withSelector(TESTBLOCK);
        };
    }

    @Override
    public @NonNull GameModeConfig<Material, String> getGameModeConfig() {
        return WG45Utils.GAME_MODE_CONFIG;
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
