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

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.math.transform.AffineTransform;
import de.steamwar.bausystem.region.DynamicRegionSystem;
import de.steamwar.bausystem.region.Point;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.region.RegionType;
import de.steamwar.bausystem.region.dynamic.Tile;
import de.steamwar.bausystem.region.dynamic.VariantSelector;
import de.steamwar.bausystem.utils.FlatteningWrapper;
import de.steamwar.bausystem.utils.PasteBuilder;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.Optional;
import java.util.UUID;

public class PathArea implements Region.Area {

    private static final File PATH_DIR = new File(Bukkit.getWorlds().get(0).getWorldFolder(), "sections/path");

    private static final VariantSelector CENTER_NORMAL = VariantSelector.Get(new File(PATH_DIR, "center/normal"));
    private static final VariantSelector SIDE_GLOBAL = VariantSelector.Get(new File(PATH_DIR, "side/global"));

    @RequiredArgsConstructor
    private enum Side {
        North(0, -1, 7, 0, 0),
        South(0, 1, 7, 14, 180),
        West(-1, 0,  0, 7, 90),
        East(1, 0,  14, 7, 270),
        ;

        private final int tileOffsetX;
        private final int tileOffsetZ;
        private final int pasteOffsetX;
        private final int pasteOffsetZ;
        private final int rotate;
    }

    @RequiredArgsConstructor
    private enum Corner {
        NorthEast(Side.North, Side.East, 14, 0, 0, -90),
        NorthWest(Side.North, Side.West, 0, 0, 0, 90),
        SouthEast(Side.South, Side.East, 14, 14, 180, 90),
        SouthWest(Side.South, Side.West, 0, 14, 180, -90),
        ;

        private final Side side1;
        private final Side side2;
        private final int pasteOffsetX;
        private final int pasteOffsetZ;
        private final int rotate;
        private final int rotateCorrection;
    }

    private final UUID regionIdentifier;
    private final Tile tile;
    private final Point minPoint;
    private final Point maxPoint;
    private final Point copyPoint;

    public PathArea(Tile tile, PathRegion region) {
        this.regionIdentifier = region.getID();
        this.tile = tile;

        minPoint = Point.fromLocation(tile.getMinLocation()).setY(WORLD_MIN_Y);
        maxPoint = Point.fromLocation(tile.getMaxLocation()).setY(WORLD_MAX_Y);
        copyPoint = Point.fromLocation(tile.getCenterLocation());
    }

    @Override
    public @NonNull Point getMinPoint(boolean extension) {
        return minPoint;
    }

    @Override
    public @NonNull Point getMaxPoint(boolean extension) {
        return maxPoint;
    }

    @Override
    public @NonNull Point getCopyPoint() {
        return copyPoint;
    }

    @Override
    public @Nullable File getResetFile() {
        return null; // I know what I do!
    }

    @Override
    public void reset(PasteBuilder pasteBuilder, boolean extension) {
        if (surroundedByPath()) {
            // TODO: Implement Garden case!
        }

        File resetFile = CENTER_NORMAL.select(regionIdentifier, 0).orElse(null);
        if (resetFile != null) {
            paste(resetFile, minPoint.add(7, 0, 7), 0);
        }

        for (Side side : Side.values()) {
            RegionType.ConnectionType connectionType = getConnectionType(side, null);

            VariantSelector selector = switch (connectionType) {
                case Path -> CENTER_NORMAL;
                case Water -> null;
                case Closed -> null;
                case Global -> SIDE_GLOBAL;
            };
            if (selector == null) {
                continue;
            }

            resetFile = selector.select(regionIdentifier, side.ordinal() + side.rotate).orElse(null);
            if (resetFile == null) {
                continue;
            }

            paste(resetFile, minPoint.add(side.pasteOffsetX, 0, side.pasteOffsetZ), side.rotate);
        }

        for (Corner corner : Corner.values()) {
            RegionType.ConnectionType connectionType1 = getConnectionType(corner.side1, null);
            RegionType.ConnectionType connectionType2 = getConnectionType(corner.side2, null);
            RegionType.ConnectionType connectionType3 = getConnectionType(corner.side1, corner.side2);

            VariantSelector selector = null;
            int rotate = corner.rotate;
            if (connectionType1 == RegionType.ConnectionType.Path && connectionType2 == connectionType3) {
                selector = switch (connectionType2) {
                    case Global -> SIDE_GLOBAL;
                    case Closed -> null;
                    case Water -> null;
                    case Path -> null;
                };
                rotate += corner.rotateCorrection;
            }
            if (connectionType1 == RegionType.ConnectionType.Global && connectionType2 == connectionType3) {
                selector = switch (connectionType2) {
                    case Global -> null;
                    case Closed -> null;
                    case Water -> null;
                    case Path -> SIDE_GLOBAL;
                };
            }

            if (connectionType2 == RegionType.ConnectionType.Path && connectionType1 == connectionType3) {
                selector = switch (connectionType1) {
                    case Global -> SIDE_GLOBAL;
                    case Closed -> null;
                    case Water -> null;
                    case Path -> null;
                };
            }
            if (connectionType2 == RegionType.ConnectionType.Global && connectionType1 == connectionType3) {
                selector = switch (connectionType1) {
                    case Global -> null;
                    case Closed -> null;
                    case Water -> null;
                    case Path -> SIDE_GLOBAL;
                };
                rotate += corner.rotateCorrection;
            }
            if (connectionType1 == RegionType.ConnectionType.Path && connectionType1 == connectionType2 && connectionType1 == connectionType3) {
                selector = CENTER_NORMAL;
                rotate = 90 * corner.ordinal();
            }
            if (selector == null) {
                continue;
            }

            resetFile = selector.select(regionIdentifier, corner.side1.ordinal() * corner.side2.ordinal() + corner.side1.rotate * corner.side2.rotate).orElse(null);
            if (resetFile == null) {
                continue;
            }

            paste(resetFile, minPoint.add(corner.pasteOffsetX, 0, corner.pasteOffsetZ), rotate);
        }
    }

    private boolean surroundedByPath() {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (x == 0 && z == 0) continue;
                Optional<Tile> optionalTile = this.tile.add(x, z);
                if (optionalTile.isEmpty()) {
                    return false;
                }
                if (DynamicRegionSystem.INSTANCE.get(optionalTile.get().getCenterLocation()).getType() != RegionType.PATH) {
                    return false;
                }
            }
        }
        return true;
    }

    private RegionType.ConnectionType getConnectionType(Side side, Side optionalSide) {
        Optional<Tile> optionalTile = this.tile.add(side.tileOffsetX, side.tileOffsetZ);
        if (optionalSide != null) {
            optionalTile = optionalTile.flatMap(tile -> tile.add(optionalSide.tileOffsetX, optionalSide.tileOffsetZ));
        }
        return optionalTile.map(tile -> DynamicRegionSystem.INSTANCE.get(tile.getCenterLocation()).getType().getConnectionType())
                .orElse(RegionType.ConnectionType.Global);
    }

    private void paste(File file, Point minPoint, int rotate) {
        Clipboard clipboard = FlatteningWrapper.impl.loadSchematic(file);
        BlockVector3 offset = clipboard.getRegion().getMinimumPoint().subtract(clipboard.getOrigin());
        BlockVector3 to = minPoint.toBlockVector3().subtract(offset);
        clipboard.paste(BukkitAdapter.adapt(Bukkit.getWorlds().get(0)), to, false, true, new AffineTransform().rotateY(rotate));
    }
}
