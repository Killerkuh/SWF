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

import com.sk89q.worldedit.extent.clipboard.Clipboard;
import de.steamwar.bausystem.utils.FlatteningWrapper;
import de.steamwar.bausystem.utils.PasteBuilder;
import de.steamwar.sql.GameModeConfig;
import lombok.NonNull;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;

import javax.annotation.Nullable;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

public interface Region extends RegionDataStore {

    static Stream<Region> getRegions() {
        return RegionSystem.INSTANCE.getRegions();
    }

    static Region getRegion(Location location) {
        return RegionSystem.INSTANCE.get(location);
    }

    static Region getGlobalRegion() {
        return RegionSystem.INSTANCE.getGlobalRegion();
    }

    @NonNull
    UUID getID();

    @NonNull
    RegionType getType();

    @NonNull
    RegionData getRegionData();

    @NonNull
    Area getArea();

    @NonNull
    Area getBuildArea();

    @NonNull
    Area getTestblockArea();

    @NonNull
    GameModeConfig<Material, String> getGameModeConfig();

    @NonNull
    RegionHistory getHistory();

    @NonNull
    RegionBackups getBackups();

    abstract class Area {

        public static final int WORLD_MIN_Y = Bukkit.getWorlds().get(0).getMinHeight();
        public static final int WORLD_MAX_Y = Bukkit.getWorlds().get(0).getMaxHeight();

        public static final Area EMPTY = new Area() {
            @Override
            protected boolean isEmptyInternal() {
                return true;
            }

            @Override
            public Point getMinPoint(boolean extension) {
                return Point.ZERO;
            }

            @Override
            public Point getMaxPoint(boolean extension) {
                return Point.ZERO;
            }

            @Override
            public Point getCopyPoint(boolean extension) {
                return Point.ZERO;
            }

            @Override
            public boolean inRegion(Location location, boolean extension) {
                return false;
            }

            @Override
            public boolean inRegion(int x, int z, boolean extension) {
                return false;
            }

            @Override
            public Clipboard copy(boolean extension) {
                return null;
            }

            @Override
            public void place(PasteBuilder pasteBuilder, boolean extension) {
            }

            @Override
            public void forEachChunk(BiConsumer<Integer, Integer> executor) {
            }

            @Override
            public boolean isChunkOutside(int chunkX, int chunkZ) {
                return false;
            }
        };

        public final boolean isEmpty() {
            return isEmptyInternal();
        }

        boolean isEmptyInternal() {
            return false;
        }

        @NonNull
        public abstract Point getMinPoint(boolean extension);

        @NonNull
        public abstract Point getMaxPoint(boolean extension);

        @NonNull
        public abstract Point getCopyPoint(boolean extension);

        public boolean inRegion(Location location, boolean extension) {
            Point minPoint = getMinPoint(extension);
            Point maxPoint = getMaxPoint(extension);
            if (location.getBlockX() < minPoint.getX() || location.getBlockX() > maxPoint.getX()) return false;
            if (location.getBlockY() < minPoint.getY() || location.getBlockY() > maxPoint.getY()) return false;
            if (location.getBlockZ() < minPoint.getZ() || location.getBlockZ() > maxPoint.getZ()) return false;
            return true;
        }

        public boolean inRegion(int x, int z, boolean extension) {
            Point minPoint = getMinPoint(extension);
            Point maxPoint = getMaxPoint(extension);
            if (x < minPoint.getX() || x > maxPoint.getX()) return false;
            if (z < minPoint.getZ() || z > maxPoint.getZ()) return false;
            return true;
        }

        @Nullable
        public Clipboard copy(boolean extension) {
            return FlatteningWrapper.impl.copy(getMinPoint(extension), getMaxPoint(extension), getCopyPoint(extension));
        }

        public void reset(PasteBuilder pasteBuilder, boolean extension) {
            place(pasteBuilder, extension);
        }

        public abstract void place(PasteBuilder pasteBuilder, boolean extension);

        public void forEachChunk(BiConsumer<Integer, Integer> executor) {
            Point minPoint = getMinPoint(false);
            Point maxPoint = getMaxPoint(false);
            for (int x = (int) Math.floor(minPoint.getX() / 16.0); x <= (int) Math.ceil(maxPoint.getX() / 16.0); x++) {
                for (int z = (int) Math.floor(minPoint.getZ() / 16.0); z <= (int) Math.ceil(maxPoint.getZ() / 16.0); z++) {
                    executor.accept(x, z);
                }
            }
        }

        public boolean isChunkOutside(int chunkX, int chunkZ) {
            Point minPoint = getMinPoint(true);
            Point maxPoint = getMaxPoint(true);
            return Math.floor(minPoint.getX() / 16.0) > chunkX || chunkX >= Math.ceil(maxPoint.getX() / 16.0) ||
                    Math.floor(minPoint.getZ() / 16.0) > chunkZ || chunkZ >= Math.ceil(maxPoint.getZ() / 16.0);
        }
    }
}
