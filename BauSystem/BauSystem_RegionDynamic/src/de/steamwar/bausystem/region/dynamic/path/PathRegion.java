/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2020  SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.bausystem.region.dynamic.path;

import de.steamwar.bausystem.region.FlagStorage;
import de.steamwar.bausystem.region.RegionConfig;
import de.steamwar.bausystem.region.RegionHistory;
import de.steamwar.bausystem.region.RegionType;
import de.steamwar.bausystem.region.dynamic.DynamicRegion;
import de.steamwar.bausystem.region.dynamic.NonNormalFlagStorage;
import de.steamwar.bausystem.region.dynamic.RegionConstructorData;
import de.steamwar.bausystem.region.dynamic.RegionDataRepository;
import de.steamwar.bausystem.region.dynamic.spawn.SpawnAreaTile;
import de.steamwar.bausystem.region.dynamic.spawn.SpawnResetter;
import lombok.NonNull;
import org.bukkit.Bukkit;

import java.io.File;

public class PathRegion extends DynamicRegion {

    private static final File SECTIONS_DIR = new File(Bukkit.getWorlds().get(0).getWorldFolder(), "sections");
    private static final File RESET_FILE = new File(SECTIONS_DIR, "path/Path.schem"); // Temp

    private FlagStorage flagStorage = new NonNormalFlagStorage();
    private final Area area;
    private final RegionConfig config = new RegionConfig(null);

    public PathRegion(int minX, int minZ) {
        super(minX, minZ);
        RegionDataRepository.loadFlagStorage(this, flagStorage);
        if (minX >= -28 && minX <= 10 && minZ >= -28 && minZ <= 10) {
            area = new SpawnAreaTile(minX, minZ, RESET_FILE, this);
        } else {
            area = new PathAreaTile(minX, minZ, this);
        }
    }

    public PathRegion(RegionConstructorData regionConstructorData) {
        super(regionConstructorData);
        RegionDataRepository.loadFlagStorage(this, flagStorage);
        if (minX >= -28 && minX <= 10 && minZ >= -28 && minZ <= 10) {
            area = new SpawnAreaTile(minX, minZ, RESET_FILE, this);
        } else {
            area = new PathAreaTile(minX, minZ, this);
        }
    }

    @Override
    public void update(DynamicRegion updateFrom) {
        if (area instanceof PathAreaTile) {
            area.reset(null, false);
        }
    }

    @Override
    public void setFlags(FlagStorage flags) {
    }

    @Override
    public @NonNull RegionType getType() {
        if (area instanceof SpawnAreaTile) {
            return RegionType.SPAWN_EXTENSION;
        } else {
            return RegionType.PATH;
        }
    }

    @Override
    public @NonNull FlagStorage getFlags() {
        return flagStorage;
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
    public @NonNull RegionConfig getGameModeConfig() {
        return config;
    }

    @Override
    public @NonNull RegionHistory getHistory() {
        return RegionHistory.EMPTY;
    }
}
