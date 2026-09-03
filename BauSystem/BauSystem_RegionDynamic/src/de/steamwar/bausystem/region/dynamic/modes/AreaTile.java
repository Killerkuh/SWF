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

import de.steamwar.bausystem.region.Point;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.region.dynamic.PasteUtils;
import de.steamwar.bausystem.region.dynamic.Tile;
import de.steamwar.bausystem.region.dynamic.VariantSelector;
import de.steamwar.bausystem.utils.PasteBuilder;
import de.steamwar.sql.SchematicNode;
import lombok.Getter;
import lombok.NonNull;

import java.io.File;

public class AreaTile extends Region.Area {

    @Getter
    private final Tile tile;
    private final Point minPoint;
    private final Point maxPoint;
    private final Point copyPoint;
    private final VariantSelector selector;

    public AreaTile(Tile tile, int tileX, int tileZ, VariantSelector selector) {
        this.tile = tile;
        minPoint = Point.fromLocation(tile.getMinLocation()).setY(WORLD_MIN_Y);
        maxPoint = Point.fromLocation(tile.add(tileX - 1, tileZ - 1).orElseThrow().getMaxLocation()).setY(WORLD_MAX_Y);
        int x = minPoint.getX() + (maxPoint.getX() - minPoint.getX()) / 2;
        int z = minPoint.getZ() + (maxPoint.getZ() - minPoint.getZ()) / 2;
        copyPoint = new Point(x, 0, z);
        this.selector = selector;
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
        return copyPoint;
    }

    @Override
    public void place(PasteBuilder pasteBuilder, boolean extension) {
        SchematicNode reset = selector.select().orElse(null);
        if (reset != null) PasteUtils.paste(reset, minPoint, 0);
    }
}
