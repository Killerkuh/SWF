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

import com.sk89q.worldedit.extent.clipboard.Clipboard;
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
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;

import static de.steamwar.bausystem.region.RegionType.ConnectionType.*;

public class PathArea implements Region.Area {

    private static final File PATH_DIR = new File(Bukkit.getWorlds().get(0).getWorldFolder(), "sections/path");
    private static final File FALLBACK_SCHEM = new File(PATH_DIR, "Fallback.schem");

    private static final VariantSelector CENTER_NORMAL = VariantSelector.Get(new File(PATH_DIR, "center/normal"));

    private static final VariantSelector SIDE_GLOBAL = VariantSelector.Get(new File(PATH_DIR, "side/global"));
    private static final VariantSelector CORNER_INNER_GLOBAL = VariantSelector.Get(new File(PATH_DIR, "cinner/global"));
    private static final VariantSelector CORNER_OUTER_GLOBAL = VariantSelector.Get(new File(PATH_DIR, "couter/global"));

    private static final VariantSelector SIDE_WATER = VariantSelector.Get(new File(PATH_DIR, "side/water"));
    private static final VariantSelector CORNER_INNER_WATER = VariantSelector.Get(new File(PATH_DIR, "cinner/water"));
    private static final VariantSelector CORNER_OUTER_WATER = VariantSelector.Get(new File(PATH_DIR, "couter/water"));

    private static final VariantSelector SIDE_CLOSED = VariantSelector.Get(new File(PATH_DIR, "side/closed"));
    private static final VariantSelector CORNER_INNER_CLOSED = VariantSelector.Get(new File(PATH_DIR, "cinner/closed"));
    private static final VariantSelector CORNER_OUTER_CLOSED = VariantSelector.Get(new File(PATH_DIR, "couter/closed"));

    private static final VariantSelector GARDEN = VariantSelector.Get(new File(PATH_DIR, "garden"));
    private static final VariantSelector SIDE_GARDEN = VariantSelector.Get(new File(PATH_DIR, "side/garden"));
    private static final VariantSelector SIDE_GARDEN_CONNECTED = VariantSelector.Get(new File(PATH_DIR, "side/garden_connected"));
    private static final VariantSelector CORNER_INNER_GARDEN = VariantSelector.Get(new File(PATH_DIR, "cinner/garden"));
    private static final VariantSelector CORNER_OUTER_GARDEN = VariantSelector.Get(new File(PATH_DIR, "couter/garden"));

    private static final SelectorSide SELECTOR_SIDE = new SelectorSide()
            .Case(Path, CENTER_NORMAL)
            .Case(Global, SIDE_GLOBAL)
            .Case(Water, SIDE_WATER)
            .Case(Closed, SIDE_CLOSED)
            .Case(Garden, SIDE_GARDEN_CONNECTED);

    private static final SelectorCorner SELECTOR_CORNER = new SelectorCorner()
            // Path to Path
            .Case(Path, Path, Path, CENTER_NORMAL, RotationCorrection.UsingOrdinal)
            // Path to Global
            .Case(Path, Global, Global, SIDE_GLOBAL, RotationCorrection.WithCorrection)
            .Case(Global, Path, Path, SIDE_GLOBAL)
            .Case(Global, Path, Global, SIDE_GLOBAL)
            .Case(Path, Global, Path, SIDE_GLOBAL, RotationCorrection.WithCorrection)
            .Case(Global, Global, Global, CORNER_OUTER_GLOBAL, RotationCorrection.UsingOrdinal)
            .Case(Global, Global, Path, CORNER_OUTER_GLOBAL, RotationCorrection.UsingOrdinal)
            .Case(Path, Path, Global, CORNER_INNER_GLOBAL, RotationCorrection.UsingOrdinal)
            // Path to Water
            .Case(Path, Water, Water, SIDE_WATER, RotationCorrection.WithCorrection)
            .Case(Water, Path, Path, SIDE_WATER)
            .Case(Water, Path, Water, SIDE_WATER)
            .Case(Path, Water, Path, SIDE_WATER, RotationCorrection.WithCorrection)
            .Case(Water, Water, Water, CORNER_OUTER_WATER, RotationCorrection.UsingOrdinal)
            .Case(Water, Water, Path, CORNER_OUTER_WATER, RotationCorrection.UsingOrdinal)
            .Case(Path, Path, Water, CORNER_INNER_WATER, RotationCorrection.UsingOrdinal)
            // Path to Closed
            .Case(Path, Closed, Closed, SIDE_CLOSED, RotationCorrection.WithCorrection)
            .Case(Closed, Path, Path, SIDE_CLOSED)
            .Case(Closed, Path, Closed, SIDE_CLOSED)
            .Case(Path, Closed, Path, SIDE_CLOSED, RotationCorrection.WithCorrection)
            .Case(Closed, Closed, Closed, CORNER_OUTER_CLOSED, RotationCorrection.UsingOrdinal)
            .Case(Closed, Closed, Path, CORNER_OUTER_CLOSED, RotationCorrection.UsingOrdinal)
            .Case(Path, Path, Closed, CORNER_INNER_CLOSED, RotationCorrection.UsingOrdinal)
            // Path to Garden
            .Case(Path, Garden, Garden, SIDE_GARDEN, RotationCorrection.WithCorrection)
            .Case(Garden, Path, Path, SIDE_GARDEN)
            .Case(Garden, Path, Garden, SIDE_GARDEN)
            .Case(Path, Garden, Path, SIDE_GARDEN, RotationCorrection.WithCorrection)
            .Case(Garden, Garden, Garden, CORNER_OUTER_GARDEN, RotationCorrection.UsingOrdinal)
            .Case(Garden, Garden, Path, CORNER_OUTER_GARDEN, RotationCorrection.UsingOrdinal)
            .Case(Path, Path, Garden, CORNER_INNER_GARDEN, RotationCorrection.UsingOrdinal)
            ;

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
        return Point.ZERO;
    }

    @Override
    public boolean inRegion(Location location, boolean extension) {
        return inRegion(location.getBlockX(), location.getBlockZ(), extension);
    }

    @Override
    public boolean inRegion(int x, int z, boolean extension) {
        // TODO: Implement further!
        return Region.Area.super.inRegion(x, z, extension);
    }

    @Override
    public @Nullable Clipboard copy(boolean extension) {
        return null;
    }

    @Override
    public void forEachChunk(BiConsumer<Integer, Integer> executor) {
    }

    @Override
    public boolean isChunkOutside(int chunkX, int chunkZ) {
        return true;
    }

    public void reset(PathSide side) {
        File resetFile = null;
        VariantSelector selector = SELECTOR_SIDE.Select(tile, side);
        if (selector != null) resetFile = selector.select(regionIdentifier, side.ordinal() + side.rotate).orElse(null);
        if (selector == null || resetFile == null) {
            if (!BauSystem.DEV_SERVER) return;
            resetFile = FALLBACK_SCHEM;
        }

        PasteUtils.paste(resetFile, minPoint.add(side.pasteOffsetX, 0, side.pasteOffsetZ), side.rotate);
    }

    public void reset(PathCorner corner) {
        File resetFile = null;
        Pair<VariantSelector, RotationCorrection> pair = SELECTOR_CORNER.Select(tile, corner);
        VariantSelector selector = pair.getKey();
        RotationCorrection rotationCorrection = pair.getValue();
        if (selector != null) resetFile = selector.select(regionIdentifier, corner.side1.ordinal() * corner.side2.ordinal() + corner.side1.rotate * corner.side2.rotate).orElse(null);
        if (selector == null || resetFile == null) {
            if (!BauSystem.DEV_SERVER) return;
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

    @Override
    public void place(Location location, PasteBuilder pasteBuilder, boolean extension) {
        if (region.isGarden()) {
            File resetFile = GARDEN.select(regionIdentifier, 0).orElse(null);
            if (resetFile != null) {
                PasteUtils.paste(resetFile, minPoint, 0);
            }
            return;
        }

        File resetFile = CENTER_NORMAL.select(regionIdentifier, 0).orElse(null);
        if (resetFile != null) {
            PasteUtils.paste(resetFile, minPoint.add(7, 0, 7), 0);
        }

        for (PathSide side : PathSide.values()) {
            reset(side);
        }

        for (PathCorner corner : PathCorner.values()) {
            reset(corner);
        }
    }

    protected static RegionType.ConnectionType getConnectionType(Tile tile, PathSide side, PathSide optionalSide) {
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
