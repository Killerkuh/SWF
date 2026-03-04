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

import de.steamwar.bausystem.region.RegionBackups;
import de.steamwar.bausystem.region.RegionData;
import de.steamwar.bausystem.region.RegionHistory;
import de.steamwar.bausystem.region.RegionType;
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

    public PathRegion(UUID id, int minX, int minZ) {
        super(id, minX, minZ);
    }

    @Override
    public void init() {
        area = new PathArea(Tile.fromXZ(minX, minZ).orElseThrow(), this);
        regionData = new PathRegionData(this);
    }

    @Override
    public void update(DynamicRegion updateFrom) {
        // TODO: Improve
        area.reset(null, false);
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
