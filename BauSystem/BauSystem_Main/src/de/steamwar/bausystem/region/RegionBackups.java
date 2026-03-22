/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2025 SteamWar.de-Serverteam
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

package de.steamwar.bausystem.region;

import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.bukkit.Location;

import javax.annotation.CheckReturnValue;
import javax.annotation.Nullable;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public interface RegionBackups {

    DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy.MM.dd' 'HH:mm:ss");

    @RequiredArgsConstructor
    enum BackupType {
        MANUAL(5),
        AUTOMATIC(20),
        ;

        public final int maxBackups;
    }

    @Getter
    abstract class Backup implements RegionDataStore, Comparable<Backup> {
        @NonNull
        protected final BackupType type;

        @NonNull
        protected final String name;

        @NonNull
        protected final RegionData regionData;

        protected Backup(@NonNull BackupType type, @NonNull String name, @NonNull Function<Backup, RegionData> regionDataConstructor) {
            this.type = type;
            this.name = name;
            regionData = regionDataConstructor.apply(this);
        }

        @CheckReturnValue
        public abstract boolean load();

        @Override
        public final void save() {
        }

        public abstract long getCreationTime();

        @Override
        public int compareTo(Backup o) {
            return Long.compare(getCreationTime(), o.getCreationTime());
        }

        @Override
        public final void load(RegionData regionData) {
        }

        @SuppressWarnings("java:S3038") // This forces everybody to implement 'delete' for Backups!
        @Override
        public abstract void delete(Location location);
    }

    @CheckReturnValue
    Optional<Backup> create(BackupType backupType);

    @NonNull
    List<Backup> list();

    @Nullable
    Backup get(@NonNull String name);

    RegionBackups EMPTY = new RegionBackups() {
        @Override
        public Optional<Backup> create(BackupType backupType) {
            return Optional.empty();
        }

        @Override
        public @NonNull List<Backup> list() {
            return List.of();
        }

        @Nullable
        @Override
        public Backup get(@NonNull String name) {
            return null;
        }
    };
}
