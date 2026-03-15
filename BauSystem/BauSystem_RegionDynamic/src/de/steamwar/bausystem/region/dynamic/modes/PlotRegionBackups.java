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

import com.sk89q.worldedit.EditSession;
import de.steamwar.bausystem.region.RegionBackups;
import de.steamwar.bausystem.region.RegionData;
import de.steamwar.bausystem.region.dynamic.DynamicRegion;
import de.steamwar.bausystem.region.dynamic.DynamicRegionRepository;
import de.steamwar.bausystem.region.dynamic.PasteUtils;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.*;
import java.util.function.Function;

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
        Backup backup = new BackupImpl(this, backupType, "", regionDataConstructor, region);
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
                .toList();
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

        private static final String SCHEM_FILE = "backup.schem";

        private final PlotRegionBackups parent;
        private final File folder;
        private final DynamicRegion region;

        public BackupImpl(PlotRegionBackups parent, @NonNull BackupType type, @NonNull String name, @NonNull Function<Backup, RegionData> regionDataConstructor, DynamicRegion region) {
            super(type, name, regionDataConstructor);
            this.parent = parent;
            folder = new File("");
            this.region = region;
        }

        @Override
        public boolean load() {
            File file = new File(folder, SCHEM_FILE);
            if (!file.exists()) return false;
            EditSession editSession = PasteUtils.paste(file, region.getArea().getMinPoint(false), 0);
            if (editSession == null) return false;
            region.getHistory().remember(editSession);
            regionData.copyInto(region.getRegionData());
            return true;
        }

        @Override
        public long getCreationTime() {
            throw new UnsupportedOperationException();
        }

        @Override
        public void delete() {
            parent.backups.getOrDefault(type, Collections.emptyList())
                    .remove(this);
            DynamicRegionRepository.deleteDir(folder);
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
