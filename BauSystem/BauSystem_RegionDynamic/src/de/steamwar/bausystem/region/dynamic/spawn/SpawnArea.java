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

package de.steamwar.bausystem.region.dynamic.spawn;

import de.steamwar.bausystem.region.DynamicRegionSystem;
import de.steamwar.bausystem.region.Point;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.region.RegionType;
import de.steamwar.bausystem.region.dynamic.DynamicRegion;
import de.steamwar.bausystem.region.dynamic.PasteUtils;
import de.steamwar.bausystem.region.dynamic.Tile;
import de.steamwar.bausystem.region.dynamic.VariantSelector;
import de.steamwar.bausystem.utils.PasteBuilder;
import lombok.NonNull;

import java.util.List;

public class SpawnArea extends Region.Area {

    private static final VariantSelector SPAWN_BIG = VariantSelector.Schematic(179980);

    private final Tile tile;

    public SpawnArea(Tile tile) {
        this.tile = tile;
    }

    @Override
    public @NonNull Point getMinPoint(boolean extension) {
        return Point.fromLocation(tile.getMinLocation()).setY(WORLD_MIN_Y);
    }

    @Override
    public @NonNull Point getMaxPoint(boolean extension) {
        return Point.fromLocation(tile.getMaxLocation()).setY(WORLD_MAX_Y);
    }

    @Override
    public @NonNull Point getCopyPoint(boolean extension) {
        return Point.ZERO;
    }

    @Override
    public void reset(PasteBuilder pasteBuilder, boolean extension) {
        List<DynamicRegion> regions = DynamicRegionSystem.INSTANCE.getNeighbours(DynamicRegionSystem.INSTANCE.get(Tile.ZERO))
                .map(DynamicRegionSystem.Neighbour::region)
                .toList();

        if (regions.stream().map(DynamicRegion::getType).allMatch(RegionType::isSpawn)) {
            PasteUtils.paste(SPAWN_BIG.select().orElseThrow(), Tile.TILE_NN.getMinPoint().setY(WORLD_MIN_Y), 0);
            return;
        }

        for (DynamicRegion region : regions) {
            if (region.getArea() instanceof SpawnArea spawnArea) {
                spawnArea.place(new PasteBuilder(), false);
            }
        }
    }

    @Override
    public void place(PasteBuilder pasteBuilder, boolean extension) {

    }
}
