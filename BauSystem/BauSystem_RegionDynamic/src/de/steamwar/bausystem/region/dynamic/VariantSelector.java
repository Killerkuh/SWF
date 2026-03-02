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

package de.steamwar.bausystem.region.dynamic;

import lombok.NonNull;

import java.io.File;
import java.time.LocalDate;
import java.time.Month;
import java.util.*;

public abstract class VariantSelector {

    private static final Random RANDOM = new Random();
    public static final VariantSelector EMPTY = new VariantSelector() {
        @Override
        public Optional<File> select(UUID regionID, int drift) {
            return Optional.empty();
        }
    };

    private VariantSelector() {
    }

    public abstract Optional<File> select(UUID regionID, int drift);

    public final VariantSelector or(VariantSelector other) {
        if (this == EMPTY) return other;
        VariantSelector self = this;
        return new VariantSelector() {
            @Override
            public Optional<File> select(UUID regionID, int drift) {
                return self.select(regionID, drift).or(() -> other.select(regionID, drift));
            }
        };
    }

    public final VariantSelector atDate(int day, Month month) {
        if (this == EMPTY) return this;
        VariantSelector self = this;
        return new VariantSelector() {
            @Override
            public Optional<File> select(UUID regionID, int drift) {
                LocalDate date = LocalDate.now();
                if (date.getDayOfMonth() == day && date.getMonth() == month) {
                    return self.select(regionID, drift);
                } else {
                    return Optional.empty();
                }
            }
        };
    }

    public static VariantSelector Get(@NonNull File directory) {
        final File[] files = directory.listFiles();
        if (files == null || files.length == 0) return EMPTY;
        if (files.length == 1) {
            final File file = files[0];
            return new VariantSelector() {
                @Override
                public Optional<File> select(UUID regionID, int drift) {
                    return Optional.of(file);
                }
            };
        }

        Arrays.sort(files, Comparator.comparing(File::getName));
        final int filesCount = files.length;
        return new VariantSelector() {
            @Override
            public Optional<File> select(UUID regionID, int drift) {
                RANDOM.setSeed(regionID.getLeastSignificantBits() ^ regionID.getMostSignificantBits() ^ drift);
                return Optional.of(files[RANDOM.nextInt(filesCount)]);
            }
        };
    }
}
