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

package de.steamwar.bausystem.region.dynamic.modes;

import de.steamwar.bausystem.region.RegionBackups;
import de.steamwar.bausystem.region.RegionData;
import de.steamwar.bausystem.region.dynamic.DynamicRegion;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public class PlotRegionBackups implements RegionBackups {

    private final DynamicRegion region;
    private final Function<Backup, RegionData> regionDataConstructor;
    private final Map<BackupType, List<Backup>> backups = new EnumMap<>(BackupType.class);

    /**
     * @param region
     * @param regionDataConstructor construct the regionData copying the values from the region into the returned value.
     */
    public PlotRegionBackups(DynamicRegion region, Function<Backup, RegionData> regionDataConstructor) {
        this.region = region;
        this.regionDataConstructor = regionDataConstructor;

        // DynamicRegionRepository.loadRegionData();
    }

    @Override
    public Optional<Backup> create(BackupType backupType) {
        List<Backup> backupList = backups.computeIfAbsent(backupType, __ -> new ArrayList<>());

        // Cleanup backups if there are too many!
        backupList.sort(Backup::compareTo);
        while (backupList.size() >= backupType.maxBackups) {
            backupList.removeFirst().delete();
        }

        // Create backup and save!
        Backup backup = new BackupImpl(backupType, "", regionDataConstructor);
        // Create schematic and stuff?
        backup.save();
        backupList.add(backup);

        return Optional.of(backup);
    }

    @Override
    public @NonNull List<Backup> list() {
        return backups.values()
                .stream()
                .flatMap(List::stream)
                .collect(Collectors.toList());
    }

    @Override
    public @Nullable Backup get(@NonNull String name) {
        return backups.values()
                .stream()
                .flatMap(List::stream)
                .filter(backup -> backup.getName().equals(name))
                .findFirst()
                .orElse(null);
    }

    private final class BackupImpl extends Backup {

        public BackupImpl(@NonNull BackupType type, @NonNull String name, @NonNull Function<Backup, RegionData> regionDataConstructor) {
            super(type, name, regionDataConstructor);
        }

        @Override
        public boolean load() {
            throw new UnsupportedOperationException();
        }

        @Override
        public long getCreationTime() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void delete() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void save() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void load(RegionData regionData) {
            throw new UnsupportedOperationException();
        }
    }
}
