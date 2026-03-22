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

package de.steamwar.bausystem.region.dynamic.special;

import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.region.DynamicRegionSystem;
import de.steamwar.bausystem.region.Point;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.region.dynamic.DynamicRegion;
import de.steamwar.bausystem.region.dynamic.PasteUtils;
import de.steamwar.bausystem.region.dynamic.Tile;
import de.steamwar.bausystem.region.dynamic.VariantSelector;
import de.steamwar.bausystem.utils.PasteBuilder;
import lombok.NonNull;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

public class SpecialArea implements Region.Area {

    public static final File SPECIAL_PATH_DIR = new File(Bukkit.getWorlds().get(0).getWorldFolder(), "sections/special");

    private final DynamicRegion region;
    private final UUID regionIdentifier;
    private final Tile tile;
    private final Point minPoint;
    private final Point maxPoint;
    private final Point copyPoint;
    private final VariantSelector resetFiles;

    public SpecialArea(Tile tile, DynamicRegion region, VariantSelector resetFiles) {
        this.region = region;
        this.regionIdentifier = region.getID();
        this.tile = tile;

        minPoint = Point.fromLocation(tile.getMinLocation()).setY(WORLD_MIN_Y);
        maxPoint = Point.fromLocation(tile.getMaxLocation()).setY(WORLD_MAX_Y);
        copyPoint = Point.fromLocation(tile.getCenterLocation());

        this.resetFiles = resetFiles;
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

    private boolean resetting = false;

    @Override
    public void reset(Location location, PasteBuilder pasteBuilder, boolean extension) {
        if (resetting) return;
        AtomicBoolean hasResetting = new AtomicBoolean(false);
        List<Region> regions = DynamicRegionSystem.INSTANCE.getConnectedRegions(region)
                .peek(region -> {
                    if (((SpecialArea) region.getArea()).resetting) hasResetting.set(true);
                })
                .toList();
        if (hasResetting.get()) return;

        regions.forEach(region -> {
            ((SpecialArea) region.getArea()).resetting = true;
        });

        for (int i = 0; i < regions.size(); i++) {
            final int offset = i / 10;
            final Region region = regions.get(i);
            Bukkit.getScheduler().runTaskLater(BauSystem.getInstance(), () -> {
                region.getArea().place(null, null, false); // TODO: Fix this!
            }, offset);
        }
    }

    @Override
    public void place(Location location, PasteBuilder pasteBuilder, boolean extension) {
        File resetFile = resetFiles.select(regionIdentifier, 0).orElse(null);
        if (resetFile != null) PasteUtils.paste(resetFile, minPoint, 0);
        resetting = false;
    }
}
