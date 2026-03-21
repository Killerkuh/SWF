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
import de.steamwar.bausystem.region.Point;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.region.dynamic.VariantSelector;
import de.steamwar.bausystem.shared.Pair;
import de.steamwar.bausystem.utils.PasteBuilder;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;

@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class AreaBlock implements Region.Area {

    public enum CopyLocation {
        /**
         * If the CopyLocation is located in between the two Area.
         */
        CENTER,

        /**
         * If the CopyLocation is located on the side of the Area.
         */
        SIDE
    }

    /**
     * Returns North and then South Region in the Pair.
     */
    public static Pair<AreaBlock, AreaBlock> create(Region region, int yOffset, Point size, Point minExtension, Point maxExtension, CopyLocation copyLocation, int distance) {
        Point regionMinPoint = region.getArea().getMinPoint(false);
        Point regionMaxPoint = region.getArea().getMaxPoint(false);
        int regionSizeX = regionMaxPoint.getX() - regionMinPoint.getX() + 1;
        int regionSizeZ = regionMaxPoint.getZ() - regionMinPoint.getZ() + 1;

        int tempSizeZ = switch (copyLocation) {
            case CENTER -> size.getZ() * 2 + distance;
            case SIDE -> size.getZ() + distance;
        };

        // Calculate Offset Region to North
        int minOffsetX = regionSizeX / 2 - size.getX() / 2;
        int minOffsetZ = regionSizeZ / 2 - tempSizeZ / 2;

        // Calculate North Points
        Point northMinPoint = regionMinPoint.add(minOffsetX, yOffset, minOffsetZ);
        Point northMaxPoint = northMinPoint.add(size).subtract(1, 1, 1);
        Point northMinPointExtension = northMinPoint.subtract(minExtension);
        Point northMaxPointExtension = northMaxPoint.add(maxExtension);
        Point northCopyPoint = switch (copyLocation) {
            case CENTER -> northMinPoint.add(size.getX() / 2, 0, size.getZ());
            case SIDE -> northMinPoint.add(-1, 0, size.getZ() / 2);
        };
        // System.out.println(northMinPoint + " " + northMaxPoint + " @ " + northCopyPoint);
        // fill(northCopyPoint.add(0, -1, 0), northCopyPoint.add(0, -1, 0), Material.GOLD_BLOCK);
        // fill(northMinPointExtension, northMaxPointExtension, Material.RED_STAINED_GLASS);
        // fill(northMinPoint, northMaxPoint, Material.RED_WOOL);

        // Calculate Offset North to South
        minOffsetZ += distance;
        switch (copyLocation) {
            case CENTER -> minOffsetZ += size.getZ();
            case SIDE -> minOffsetZ -= 1;
        }

        // Calculate South Points
        Point southMinPoint = regionMinPoint.add(minOffsetX, yOffset, minOffsetZ);
        Point southMaxPoint = southMinPoint.add(size).subtract(1, 1, 1);
        Point southMinPointExtension = southMinPoint.subtract(minExtension);
        Point southMaxPointExtension = southMaxPoint.add(maxExtension);
        Point southCopyPoint = switch (copyLocation) {
            case CENTER -> southMinPoint.add(size.getX() / 2, 0, -1);
            case SIDE -> southMinPoint.add(-1, 0, size.getZ() / 2);
        };
        // System.out.println(southMinPoint + " " + southMaxPoint + " @ " + southCopyPoint);
        // fill(southCopyPoint.add(0, -1, 0), southCopyPoint.add(0, -1, 0), Material.GOLD_BLOCK);
        // fill(southMinPointExtension, southMaxPointExtension, Material.GREEN_STAINED_GLASS);
        // fill(southMinPoint, southMaxPoint, Material.GREEN_WOOL);

        AreaBlock northArea = new AreaBlock(region, northMinPoint, northMinPointExtension, northMaxPoint, northMaxPointExtension, northCopyPoint);
        AreaBlock southArea = new AreaBlock(region, southMinPoint, southMinPointExtension, southMaxPoint, southMaxPointExtension, southCopyPoint);
        return new Pair<>(northArea, southArea);
    }

    public static AreaBlock create(Region region, int yOffset, Point minExtension, Point maxExtension) {
        return null; // TODO: Is this needed?
    }

    /*
    private static final World WORLD = Bukkit.getWorlds().get(0);

    private static void fill(Point minPoint, Point maxPoint, Material material) {
        BlockData blockData = material.createBlockData();
        for (int x = minPoint.getX(); x <= maxPoint.getX(); x++) {
            for (int z = minPoint.getZ(); z <= maxPoint.getZ(); z++) {
                for (int y = minPoint.getY(); y <= maxPoint.getY(); y++) {
                    WORLD.setBlockData(x, y, z, blockData);
                }
            }
        }
    }
     */

    private final Region region;
    private final Point minPoint;
    private final Point minPointExtension;
    private final Point maxPoint;
    private final Point maxPointExtension;
    private final Point copyPoint;
    private VariantSelector selector = null;

    private AreaBlock(Region region, Point minPoint, Point minPointExtension, Point maxPoint, Point maxPointExtension, Point copyPoint) {
        this.region = region;
        this.minPoint = minPoint;
        this.minPointExtension = minPointExtension;
        this.maxPoint = maxPoint;
        this.maxPointExtension = maxPointExtension;
        this.copyPoint = copyPoint;
    }

    public AreaBlock withSelector(VariantSelector selector) {
        this.selector = selector;
        return this;
    }

    @Override
    public @NonNull Point getMinPoint(boolean extension) {
        return extension ? minPointExtension : minPoint;
    }

    @Override
    public @NonNull Point getMaxPoint(boolean extension) {
        return extension ? maxPointExtension : maxPoint;
    }

    @Override
    public @NonNull Point getCopyPoint() {
        return copyPoint;
    }

    @Override
    public @Nullable File getResetFile() {
        if (selector == null) return null;
        return selector.select(region.getID(), 0).orElse(null);
    }

    @Override
    public void place(PasteBuilder pasteBuilder, boolean extension) {
        EditSession editSession = pasteBuilder.pastePoint(copyPoint)
                .run();
        region.getHistory()
                .remember(editSession);
    }
}
