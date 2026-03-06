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

import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.region.DynamicRegionSystem;
import de.steamwar.bausystem.region.Point;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.region.RegionType;
import de.steamwar.bausystem.region.dynamic.PasteUtils;
import de.steamwar.bausystem.region.dynamic.Tile;
import de.steamwar.bausystem.region.dynamic.VariantSelector;
import de.steamwar.bausystem.shared.Pair;
import de.steamwar.bausystem.utils.PasteBuilder;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.Optional;
import java.util.UUID;

import static de.steamwar.bausystem.region.RegionType.ConnectionType.*;

public class PathArea implements Region.Area {

    private static final File PATH_DIR = new File(Bukkit.getWorlds().get(0).getWorldFolder(), "sections/path");
    private static final File FALLBACK_SCHEM = new File(PATH_DIR, "Fallback.schem");

    private static final VariantSelector CENTER_NORMAL = VariantSelector.Get(new File(PATH_DIR, "center/normal"));
    private static final VariantSelector SIDE_GLOBAL = VariantSelector.Get(new File(PATH_DIR, "side/global"));
    private static final VariantSelector CORNER_INNER_GLOBAL = VariantSelector.Get(new File(PATH_DIR, "cinner/global"));
    private static final VariantSelector CORNER_OUTER_GLOBAL = VariantSelector.Get(new File(PATH_DIR, "couter/global"));

    private static final SelectorSide SELECTOR_SIDE = new SelectorSide()
            .Case(Path, CENTER_NORMAL)
            .Case(Global, SIDE_GLOBAL);

    private static final SelectorCorner SELECTOR_CORNER = new SelectorCorner()
            // Path to Global!
            .Case(Path, Global, Global, SIDE_GLOBAL, RotationCorrection.WithCorrection)
            .Case(Global, Path, Path, SIDE_GLOBAL)
            .Case(Global, Path, Global, SIDE_GLOBAL)
            .Case(Path, Global, Path, SIDE_GLOBAL, RotationCorrection.WithCorrection)
            .Case(Path, Path, Path, CENTER_NORMAL, RotationCorrection.UsingOrdinal)
            .Case(Global, Global, Global, CORNER_OUTER_GLOBAL, RotationCorrection.UsingOrdinal)
            .Case(Global, Global, Path, CORNER_OUTER_GLOBAL, RotationCorrection.UsingOrdinal)
            .Case(Path, Path, Global, CORNER_INNER_GLOBAL, RotationCorrection.UsingOrdinal)
            ;

    @RequiredArgsConstructor
    protected enum Side {
        North(0, -1, 7, 0, 0),
        South(0, 1, 7, 14, 180),
        West(-1, 0, 0, 7, 90),
        East(1, 0, 14, 7, 270),
        ;

        private final int tileOffsetX;
        private final int tileOffsetZ;
        private final int pasteOffsetX;
        private final int pasteOffsetZ;
        private final int rotate;
    }

    @RequiredArgsConstructor
    protected enum Corner {
        NorthEast(Side.North, Side.East, 14, 0, 0, -90),
        NorthWest(Side.North, Side.West, 0, 0, 0, 90),
        SouthWest(Side.South, Side.West, 0, 14, 180, -90),
        SouthEast(Side.South, Side.East, 14, 14, 180, 90),
        ;

        protected final Side side1;
        protected final Side side2;
        private final int pasteOffsetX;
        private final int pasteOffsetZ;
        private final int rotate;
        private final int rotateCorrection;
    }

    protected enum RotationCorrection {
        Unchanged,
        WithCorrection,
        UsingOrdinal,
    }

    private final PathRegion region;
    private final UUID regionIdentifier;
    private final Tile tile;
    private final Point minPoint;
    private final Point maxPoint;
    private final Point copyPoint;

    public PathArea(Tile tile, PathRegion region) {
        this.region = region;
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
        if (region.isGarden()) {
            // TODO: Implement Garden case!
        }

        File resetFile = CENTER_NORMAL.select(regionIdentifier, 0).orElse(null);
        if (resetFile != null) {
            PasteUtils.paste(resetFile, minPoint.add(7, 0, 7), 0);
        }

        for (Side side : Side.values()) {
            VariantSelector selector = SELECTOR_SIDE.Select(tile, side);
            if (selector != null) resetFile = selector.select(regionIdentifier, side.ordinal() + side.rotate).orElse(null);
            if (selector == null || resetFile == null) {
                if (!BauSystem.DEV_SERVER) continue;
                resetFile = FALLBACK_SCHEM;
            }

            PasteUtils.paste(resetFile, minPoint.add(side.pasteOffsetX, 0, side.pasteOffsetZ), side.rotate);
        }

        for (Corner corner : Corner.values()) {
            Pair<VariantSelector, RotationCorrection> pair = SELECTOR_CORNER.Select(tile, corner);
            VariantSelector selector = pair.getKey();
            RotationCorrection rotationCorrection = pair.getValue();
            if (selector != null) resetFile = selector.select(regionIdentifier, corner.side1.ordinal() * corner.side2.ordinal() + corner.side1.rotate * corner.side2.rotate).orElse(null);
            if (selector == null || resetFile == null) {
                if (!BauSystem.DEV_SERVER) continue;
                resetFile = FALLBACK_SCHEM;
                rotationCorrection = RotationCorrection.Unchanged;
            }

            int rotate = corner.rotate;
            switch (rotationCorrection) {
                case Unchanged:
                    break;
                case UsingOrdinal:
                    rotate = corner.ordinal() * 90;
                    break;
                case WithCorrection:
                    rotate += corner.rotateCorrection;
                    break;
            }

            PasteUtils.paste(resetFile, minPoint.add(corner.pasteOffsetX, 0, corner.pasteOffsetZ), rotate);
        }
    }

    protected static RegionType.ConnectionType getConnectionType(Tile tile, Side side, Side optionalSide) {
        Optional<Tile> optionalTile = tile.add(side.tileOffsetX, side.tileOffsetZ);
        if (optionalSide != null) {
            optionalTile = optionalTile.flatMap(t -> t.add(optionalSide.tileOffsetX, optionalSide.tileOffsetZ));
        }
        if (optionalTile.isEmpty()) {
            return RegionType.ConnectionType.Global;
        }
        tile = optionalTile.get();
        Region region = DynamicRegionSystem.INSTANCE.get(tile.getCenterLocation());
        if (region instanceof PathRegion pathRegion) {
            return pathRegion.isGarden() ? Garden : Path;
        }
        return region.getType().getConnectionType();
    }
}
