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

import de.steamwar.bausystem.region.*;
import de.steamwar.bausystem.region.dynamic.DynamicRegion;
import de.steamwar.bausystem.region.dynamic.DynamicRegionRepository;
import de.steamwar.bausystem.region.dynamic.RegionConstructorData;
import de.steamwar.bausystem.region.dynamic.Tile;
import de.steamwar.sql.GameModeConfig;
import lombok.NonNull;
import org.bukkit.Material;

import java.util.UUID;

@RegionConstructorData(
        identifier = "path",
        widthX = Tile.tileSize,
        widthZ = Tile.tileSize
)
public class PathRegion extends DynamicRegion {

    private PathArea area;
    private Tile tile;

    public PathRegion(UUID id, int minX, int minZ) {
        super(id, minX, minZ);
    }

    @Override
    public void init() {
        tile = Tile.fromXZ(minX, minZ).orElseThrow();
        area = new PathArea(tile, this);
        regionData = new PathRegionData(this);
    }

    @Override
    public void update(DynamicRegion updateFrom) {
        gardenCache = null;
        // TODO: Improve
        area.reset(null, false);
    }

    private Boolean gardenCache = null;

    public boolean isGarden() {
        if (gardenCache == null) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    if (x == 0 && z == 0) continue;
                    Tile t = tile.add(x, z).orElse(null);
                    if (t == null) {
                        gardenCache = false;
                        return false;
                    }
                    if (!DynamicRegionSystem.INSTANCE.get(t).getType().isPath()) {
                        gardenCache = false;
                        return false;
                    }
                }
            }
            gardenCache = true;
        }
        return gardenCache;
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
    public void saveRegion() {
        DynamicRegionRepository.saveRegion(this);
    }

    @Override
    public void loadRegion(RegionData regionData) {
        DynamicRegionRepository.loadRegionData(this, regionData);
    }
}
