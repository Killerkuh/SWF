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
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.BuiltInClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardWriter;
import de.steamwar.bausystem.region.RegionBackups;
import de.steamwar.bausystem.region.RegionData;
import de.steamwar.bausystem.region.dynamic.DynamicRegion;
import de.steamwar.bausystem.region.dynamic.DynamicRegionRepository;
import de.steamwar.bausystem.region.dynamic.PasteUtils;
import lombok.NonNull;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.logging.Level;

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

        // Load all Backups of the Region
        for (BackupType backupType : BackupType.values()) {
            File backupsTypeDirectory = DynamicRegionRepository.getBackupsTypeDirectory(region, backupType);
            if (!backupsTypeDirectory.exists()) continue;
            File[] backupsDirectory = backupsTypeDirectory.listFiles();
            if (backupsDirectory == null) continue;

            List<Backup> backupList = backups.computeIfAbsent(backupType, __ -> new ArrayList<>());
            for (File backupDirectory : backupsDirectory) {
                backupList.add(new BackupImpl(backupType, region, backupDirectory));
            }
        }
    }

    @Override
    public Optional<Backup> create(BackupType backupType) {
        List<Backup> backupList = backups.computeIfAbsent(backupType, __ -> new ArrayList<>());

        // Cleanup backups if there are too many!
        backupList.sort(Backup::compareTo);
        while (backupList.size() >= backupType.maxBackups) {
            backupList.removeFirst().delete(null);
        }

        // Create backup and save!
        Backup backup = new BackupImpl(backupType, region);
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

        private final DynamicRegion region;

        public BackupImpl(@NonNull BackupType type, DynamicRegion region) {
            super(type, LocalDateTime.now().format(FORMATTER), regionDataConstructor);
            region.getRegionData().copyInto(regionData);
            this.region = region;

            File backupDirectory = DynamicRegionRepository.getBackupDirectory(region, this);
            backupDirectory.mkdirs();

            DynamicRegionRepository.saveBackup(region, this);
            Clipboard clipboard = region.getArea().copy(false);
            try (ClipboardWriter writer = BuiltInClipboardFormat.SPONGE_SCHEMATIC.getWriter(new FileOutputStream(new File(backupDirectory, SCHEM_FILE)))) {
                writer.write(clipboard);
            } catch (IOException e) {
                Bukkit.getLogger().log(Level.SEVERE, e.getMessage(), e);
            }
        }

        public BackupImpl(@NonNull BackupType type, DynamicRegion region, File backupDirectory) {
            super(type, backupDirectory.getName(), regionDataConstructor);
            this.region = region;
            DynamicRegionRepository.loadRegionData(region, this, regionData);
        }

        @Override
        public boolean load() {
            File file = new File(DynamicRegionRepository.getBackupDirectory(region, this), SCHEM_FILE);
            if (!file.exists()) return false;
            EditSession editSession = PasteUtils.paste(file, region.getArea().getMinPoint(false), 0);
            if (editSession == null) return false;
            region.getHistory().remember(editSession);
            regionData.copyInto(region.getRegionData());
            return true;
        }

        @Override
        public long getCreationTime() {
            return DynamicRegionRepository.getBackupDirectory(region, this).lastModified();
        }

        @Override
        public void delete(Location location) {
            backups.getOrDefault(type, Collections.emptyList())
                    .remove(this);
            DynamicRegionRepository.deleteBackup(region, this);
        }
    }
}
