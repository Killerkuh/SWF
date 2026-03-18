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

package de.steamwar.bausystem.region.dynamic.modes.miniwargear;

import de.steamwar.bausystem.region.RegionBackups;
import de.steamwar.bausystem.region.RegionData;
import de.steamwar.bausystem.region.RegionHistory;
import de.steamwar.bausystem.region.RegionType;
import de.steamwar.bausystem.region.dynamic.*;
import de.steamwar.bausystem.region.dynamic.modes.AreaTile;
import de.steamwar.bausystem.region.dynamic.modes.DisplayRegionData;
import de.steamwar.sql.GameModeConfig;
import lombok.NonNull;
import org.bukkit.Bukkit;
import org.bukkit.Material;

import java.io.File;
import java.util.UUID;

@RegionConstructorData(
        identifier = "miniwargear_display",
        name = "MiniWarGearDisplay",
        material = Material.END_STONE_BRICK_SLAB,
        widthX = MWGDisplayRegion.TILE_X * Tile.tileSize,
        widthZ = MWGDisplayRegion.TILE_Z * Tile.tileSize
)
public class MWGDisplayRegion extends DynamicRegion {

    protected static final int TILE_X = 3;
    protected static final int TILE_Z = 2;

    private static final File DIRECTORY = new File(Bukkit.getWorlds().get(0).getWorldFolder(), "sections/miniwargear/display");
    private static final VariantSelector SELECTOR = VariantSelector.Get(DIRECTORY);

    private Area area;
    private Tile tile;

    public MWGDisplayRegion(UUID id, int minX, int minZ) {
        super(id, minX, minZ);
    }

    @Override
    public void init() {
        tile = Tile.fromXZ(minX, minZ).orElseThrow();
        area = new AreaTile(tile, TILE_X, TILE_Z, this, SELECTOR);
        regionData = new DisplayRegionData(this);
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
        return Area.EMPTY;
    }

    @Override
    public @NonNull Area getTestblockArea() {
        return Area.EMPTY;
    }

    @Override
    public @NonNull GameModeConfig<Material, String> getGameModeConfig() {
        return MWGUtils.GAME_MODE_CONFIG;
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
}
