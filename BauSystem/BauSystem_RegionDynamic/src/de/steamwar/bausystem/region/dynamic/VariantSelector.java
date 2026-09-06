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

import de.steamwar.sql.SchematicNode;
import lombok.NonNull;

import java.io.File;
import java.time.LocalDate;
import java.time.Month;
import java.util.*;

public abstract class VariantSelector {

    public static final int BaseNodeId = 179925;

    private static final SchematicNode BaseNode = Objects.requireNonNull(SchematicNode.byId(BaseNodeId));

    private static final Random RANDOM = new Random();
    public static final VariantSelector EMPTY = new VariantSelector() {
        @Override
        public Optional<SchematicNode> select() {
            return Optional.empty();
        }
    };

    private VariantSelector() {
    }

    public abstract Optional<SchematicNode> select();

    public final VariantSelector or(VariantSelector other) {
        if (this == EMPTY) return other;
        VariantSelector self = this;
        return new VariantSelector() {
            @Override
            public Optional<SchematicNode> select() {
                return self.select().or(() -> other.select());
            }
        };
    }

    public final VariantSelector atDate(int day, Month month) {
        if (this == EMPTY) return this;
        VariantSelector self = this;
        return new VariantSelector() {
            @Override
            public Optional<SchematicNode> select() {
                LocalDate date = LocalDate.now();
                if (date.getDayOfMonth() == day && date.getMonth() == month) {
                    return self.select();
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
                public Optional<SchematicNode> select() {
                    return Optional.empty();
                    // return Optional.of(file);
                }
            };
        }

        Arrays.sort(files, Comparator.comparing(File::getName));
        final int filesCount = files.length;
        return new VariantSelector() {
            @Override
            public Optional<SchematicNode> select() {
                return Optional.empty();
                // return Optional.of(files[RANDOM.nextInt(filesCount)]);
            }
        };
    }

    public static VariantSelector Folder(String... path) {
        SchematicNode folder = folder(path);
        SchematicNode[] schematics = SchematicNode.getSchematicNodeInNode(folder.getId()).toArray(SchematicNode[]::new);
        if (schematics.length == 0) return EMPTY;
        if (schematics.length == 1) {
            final SchematicNode node = schematics[0];
            return new VariantSelector() {
                @Override
                public Optional<SchematicNode> select() {
                    return Optional.of(node);
                }
            };
        }

        final int count = schematics.length;
        return new VariantSelector() {
            @Override
            public Optional<SchematicNode> select() {
                return Optional.of(schematics[RANDOM.nextInt(count)]);
            }
        };
    }

    public static VariantSelector Schematic(String... path) {
        SchematicNode schematic = folder(path);
        return new VariantSelector() {
            @Override
            public Optional<SchematicNode> select() {
                return Optional.of(schematic);
            }
        };
    }

    private static SchematicNode folder(String[] path) {
        SchematicNode current = BaseNode;
        for (int i = 0; i < path.length; i++) {
            SchematicNode node = SchematicNode.getSchematicNode(current.getId(), path[i]);
            if (node == null) throw new NullPointerException("Path " + path[i] + " not found in " + current.getId());
            current = node;
        }
        return current;
    }
}
