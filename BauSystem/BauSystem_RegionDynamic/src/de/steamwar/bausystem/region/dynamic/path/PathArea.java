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
import de.steamwar.bausystem.region.dynamic.DynamicRegion;
import de.steamwar.bausystem.region.dynamic.PasteUtils;
import de.steamwar.bausystem.region.dynamic.Tile;
import de.steamwar.bausystem.region.dynamic.VariantSelector;
import de.steamwar.bausystem.shared.Pair;
import de.steamwar.bausystem.utils.PasteBuilder;
import de.steamwar.sql.SchematicNode;
import lombok.NonNull;
import org.bukkit.Bukkit;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.Optional;
import java.util.function.BiConsumer;

import static de.steamwar.bausystem.region.RegionType.ConnectionType.*;

public class PathArea extends Region.Area {

    private static final File PATH_DIR = new File(Bukkit.getWorlds().get(0).getWorldFolder(), "sections/path");
    private static final File FALLBACK_SCHEM = new File(PATH_DIR, "Fallback.schem");

    private static final VariantSelector CENTER = VariantSelector.Folder("Path", "Center");

    private static final VariantSelector SIDE_VOID = VariantSelector.Folder("Path", "Edge", "Void");
    private static final VariantSelector CORNER_INNER_VOID = VariantSelector.Folder("Path", "Corner", "Inner", "Void");
    private static final VariantSelector CORNER_OUTER_VOID = VariantSelector.Folder("Path", "Corner", "Outer", "Void");

    private static final VariantSelector SIDE_WATER = VariantSelector.Folder("Path", "Edge", "Water");
    private static final VariantSelector CORNER_INNER_WATER = VariantSelector.Folder("Path", "Corner", "Inner", "Water");
    private static final VariantSelector CORNER_OUTER_WATER = VariantSelector.Folder("Path", "Corner", "Outer", "Water");

    private static final VariantSelector SIDE_CLOSED = VariantSelector.Get(new File(PATH_DIR, "side/closed"));
    private static final VariantSelector CORNER_INNER_CLOSED = VariantSelector.Get(new File(PATH_DIR, "cinner/closed"));
    private static final VariantSelector CORNER_OUTER_CLOSED = VariantSelector.Get(new File(PATH_DIR, "couter/closed"));

    private static final VariantSelector GARDEN = VariantSelector.Folder("Path", "Garden");
    private static final VariantSelector SIDE_GARDEN = VariantSelector.Get(new File(PATH_DIR, "side/garden"));
    private static final VariantSelector SIDE_GARDEN_CONNECTED = VariantSelector.Get(new File(PATH_DIR, "side/garden_connected"));
    private static final VariantSelector CORNER_INNER_GARDEN = VariantSelector.Get(new File(PATH_DIR, "cinner/garden"));
    private static final VariantSelector CORNER_OUTER_GARDEN = VariantSelector.Get(new File(PATH_DIR, "couter/garden"));

    private static final VariantSelector TORII_CENTER = VariantSelector.Schematic("Path", "Torii", "Center");
    private static final VariantSelector TORII_SIDE_VOID = VariantSelector.Schematic("Path", "Torii", "Edge_Void");
    private static final VariantSelector TORII_SIDE_WATER = VariantSelector.Schematic("Path", "Torii", "Edge_Water");

    private static final SelectorSide SELECTOR_SIDE = new SelectorSide()
            .Case(Path, CENTER)
            .Case(Void, SIDE_VOID)
            .Case(Water, SIDE_WATER)
            .Case(Plot, SIDE_CLOSED)
            .Case(Garden, SIDE_GARDEN_CONNECTED);

    private static final SelectorCorner SELECTOR_CORNER = new SelectorCorner()
            // Path to Path
            .Case(Path, Path, Path, CENTER, RotationCorrection.UsingOrdinal)
            // Path to Global
            .Case(Path, Void, Void, SIDE_VOID, RotationCorrection.WithCorrection)
            .Case(Void, Path, Path, SIDE_VOID)
            .Case(Void, Path, Void, SIDE_VOID)
            .Case(Path, Void, Path, SIDE_VOID, RotationCorrection.WithCorrection)
            .Case(Void, Void, Void, CORNER_OUTER_VOID, RotationCorrection.UsingOrdinal)
            .Case(Void, Void, Path, CORNER_OUTER_VOID, RotationCorrection.UsingOrdinal)
            .Case(Path, Path, Void, CORNER_INNER_VOID, RotationCorrection.UsingOrdinal)
            // Path to Water
            .Case(Path, Water, Water, SIDE_WATER, RotationCorrection.WithCorrection)
            .Case(Water, Path, Path, SIDE_WATER)
            .Case(Water, Path, Water, SIDE_WATER)
            .Case(Path, Water, Path, SIDE_WATER, RotationCorrection.WithCorrection)
            .Case(Water, Water, Water, CORNER_OUTER_WATER, RotationCorrection.UsingOrdinal)
            .Case(Water, Water, Path, CORNER_OUTER_WATER, RotationCorrection.UsingOrdinal)
            .Case(Path, Path, Water, CORNER_INNER_WATER, RotationCorrection.UsingOrdinal)
            // Path to Closed
            .Case(Path, Plot, Plot, SIDE_CLOSED, RotationCorrection.WithCorrection)
            .Case(Plot, Path, Path, SIDE_CLOSED)
            .Case(Plot, Path, Plot, SIDE_CLOSED)
            .Case(Path, Plot, Path, SIDE_CLOSED, RotationCorrection.WithCorrection)
            .Case(Plot, Plot, Plot, CORNER_OUTER_CLOSED, RotationCorrection.UsingOrdinal)
            .Case(Plot, Plot, Path, CORNER_OUTER_CLOSED, RotationCorrection.UsingOrdinal)
            .Case(Path, Path, Plot, CORNER_INNER_CLOSED, RotationCorrection.UsingOrdinal)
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
    private final Tile tile;
    private final Point minPoint;
    private final Point maxPoint;

    public PathArea(Tile tile, PathRegion region) {
        this.region = region;
        this.tile = tile;

        minPoint = Point.fromLocation(tile.getMinLocation()).setY(WORLD_MIN_Y);
        maxPoint = Point.fromLocation(tile.getMaxLocation()).setY(WORLD_MAX_Y);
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
    public @NonNull Point getCopyPoint(boolean extension) {
        return Point.ZERO;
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

    public void reset(PathSide side, boolean torii) {
        SchematicNode reset = null;
        VariantSelector selector = SELECTOR_SIDE.Select(tile, side);
        if (torii) {
            if (selector == SIDE_VOID) {
                selector = TORII_SIDE_VOID;
            } else if (selector == SIDE_WATER) {
                selector = TORII_SIDE_WATER;
            }
        }
        if (selector != null) reset = selector.select().orElse(null);
        if (selector == null || reset == null) {
            if (!BauSystem.DEV_SERVER) return;
            // reset = FALLBACK_SCHEM;
            return;
        }

        PasteUtils.paste(reset, minPoint.add(side.pasteOffsetX, 0, side.pasteOffsetZ), side.rotate);
    }

    public void reset(PathCorner corner) {
        SchematicNode reset = null;
        Pair<VariantSelector, RotationCorrection> pair = SELECTOR_CORNER.Select(tile, corner);
        VariantSelector selector = pair.getKey();
        RotationCorrection rotationCorrection = pair.getValue();
        if (selector != null) reset = selector.select().orElse(null);
        if (selector == null || reset == null) {
            if (!BauSystem.DEV_SERVER) return;
            // reset = FALLBACK_SCHEM;
            // rotationCorrection = RotationCorrection.Unchanged;
            return;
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

        PasteUtils.paste(reset, minPoint.add(corner.pasteOffsetX, 0, corner.pasteOffsetZ), rotate);
    }

    @Override
    public void place(PasteBuilder pasteBuilder, boolean extension) {
        if (region.isGarden()) {
            SchematicNode reset = GARDEN.select().orElse(null);
            if (reset != null) PasteUtils.paste(reset, minPoint, 0);
            return;
        }

        SchematicNode reset = (region.getToriiSide() != null ? TORII_CENTER : CENTER).select().orElse(null);
        if (reset != null) {
            PasteUtils.paste(reset, minPoint.add(7, 0, 7), region.getToriiSide() != null ? region.getToriiSide().rotate : 0);
        }

        for (PathSide side : PathSide.values()) {
            reset(side, region.getToriiSide() != null);
        }

        for (PathCorner corner : PathCorner.values()) {
            reset(corner);
        }
    }

    protected PathSide getToriiSide() {
        VariantSelector north = SELECTOR_SIDE.Select(tile, PathSide.North);
        VariantSelector south = SELECTOR_SIDE.Select(tile, PathSide.South);
        boolean zAxis = false;
        if (isValidTorriVariantSelector(north) && isValidTorriVariantSelector(south)) {
            zAxis = true;
        }

        VariantSelector east = SELECTOR_SIDE.Select(tile, PathSide.East);
        VariantSelector west = SELECTOR_SIDE.Select(tile, PathSide.West);
        boolean xAxis = false;
        if (isValidTorriVariantSelector(east) && isValidTorriVariantSelector(west)) {
            xAxis = true;
        }

        if (xAxis && zAxis) return null;

        VariantSelector northEast = SELECTOR_CORNER.Select(tile, PathCorner.NorthEast).getKey();
        if (!isValidTorriVariantSelector(northEast)) return null;
        VariantSelector northWest = SELECTOR_CORNER.Select(tile, PathCorner.NorthWest).getKey();
        if (!isValidTorriVariantSelector(northWest)) return null;
        VariantSelector southEast = SELECTOR_CORNER.Select(tile, PathCorner.SouthEast).getKey();
        if (!isValidTorriVariantSelector(southEast)) return null;
        VariantSelector southWest = SELECTOR_CORNER.Select(tile, PathCorner.SouthWest).getKey();
        if (!isValidTorriVariantSelector(southWest)) return null;

        if (zAxis) {
            return PathSide.North;
        } else if (xAxis) {
            return PathSide.West;
        } else {
            return null;
        }
    }

    private boolean isValidTorriVariantSelector(VariantSelector selector) {
        return selector == SIDE_VOID || selector == SIDE_WATER;
    }

    protected static RegionType.ConnectionType getConnectionType(Tile source, PathSide side, PathSide optionalSide) {
        Optional<Tile> optionalTile = source.add(side.tileOffsetX, side.tileOffsetZ);
        if (optionalSide != null) {
            optionalTile = optionalTile.flatMap(t -> t.add(optionalSide.tileOffsetX, optionalSide.tileOffsetZ));
        }
        if (optionalTile.isEmpty()) {
            return Void;
        }
        Tile tile = optionalTile.get();
        Region region = DynamicRegionSystem.INSTANCE.get(tile);
        if (region instanceof PathRegion pathRegion && pathRegion.isGarden()) {
            return Garden;
        }
        if (!(region instanceof DynamicRegion dynamicRegion)) {
            return region.getType().getConnectionType();
        }
        DynamicRegion.PathConnectResult result = dynamicRegion.shouldPathConnect(source, side.opposite(), optionalSide != null);
        return switch (result) {
            case ALWAYS -> Path;
            case NEVER -> Void;
            default -> region.getType().getConnectionType();
        };
    }
}
