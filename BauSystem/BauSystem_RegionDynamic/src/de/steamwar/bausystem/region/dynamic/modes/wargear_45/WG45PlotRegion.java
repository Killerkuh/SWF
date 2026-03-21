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

import de.steamwar.bausystem.region.*;
import de.steamwar.bausystem.region.dynamic.*;
import de.steamwar.bausystem.region.dynamic.modes.AreaBlock;
import de.steamwar.bausystem.region.dynamic.modes.AreaTile;
import de.steamwar.bausystem.region.dynamic.modes.PlotRegionBackups;
import de.steamwar.bausystem.region.dynamic.modes.PlotRegionData;
import de.steamwar.bausystem.region.dynamic.modes.miniwargear.MWGUtils;
import de.steamwar.bausystem.region.dynamic.modes.warship_230.WS230Utils;
import de.steamwar.bausystem.region.flags.Flag;
import de.steamwar.bausystem.shared.Pair;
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

    private final AreaTile area;
    private final AreaBlock northArea;
    private final AreaBlock southArea;
    private final RegionHistory history;
    private final RegionBackups backups;

    public WG45PlotRegion(UUID id, int minX, int minZ) {
        super(id, minX, minZ);
        Tile tile = Tile.fromXZ(minX, minZ).orElseThrow();
        area = new AreaTile(tile, TILE_X, TILE_Z, this, REGION);

        Pair<AreaBlock, AreaBlock> pair = AreaBlock.create(this, 36, new Point(67, 41, 47), new Point(16, 0, 16), new Point(16, 16, 16), AreaBlock.CopyLocation.CENTER, 50);
        northArea = pair.getKey();
        southArea = pair.getValue();

        regionData = new PlotRegionData(this);
        history = new RegionHistory.Impl(10);
        backups = new PlotRegionBackups(this, PlotRegionData::new);
        finishInit();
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
