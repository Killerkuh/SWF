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

package de.steamwar.bausystem.region.dynamic;

import com.google.gson.JsonArray;
import com.google.gson.stream.JsonWriter;
import de.steamwar.bausystem.region.DynamicRegionSystem;
import de.steamwar.bausystem.region.Point;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.region.RegionData;
import de.steamwar.bausystem.region.dynamic.path.PathRegion;
import de.steamwar.bausystem.region.dynamic.path.PathSide;
import de.steamwar.bausystem.utils.PasteBuilder;
import lombok.Getter;
import lombok.NonNull;

import java.io.IOException;
import java.util.*;

public abstract class DynamicRegion implements Region {

    protected final UUID id;

    @Getter
    protected RegionData regionData = null;

    /**
     * This Constructor should be used if a Region is placed newly onto the world!
     *
     * @param tile this parameter is never used but forces the implementor to have it as a parameter
     */
    protected DynamicRegion(Tile tile) {
        this.id = UUID.randomUUID();
    }

    /**
     * This constructor is used for loading the Region from a file
     *
     * @param id
     * @param tileData this parameter is never used but forces the implementor to have it as a parameter
     */
    protected DynamicRegion(UUID id, JsonArray tileData) {
        this.id = id;
    }

    /**
     * This method should be called when a Region is created and needs to be saved afterward
     */
    protected final void finishCreate() {
        finishLoad();
        save();
    }

    /**
     * This method should be called when a Region is loaded from file!
     */
    protected final void finishLoad() {
        DynamicRegionSystem.INSTANCE.add(this);
    }

    public abstract void writeTileData(JsonWriter writer) throws IOException;

    public final void updateNeighbours() {
        List<DynamicRegionSystem.Neighbour<PathRegion>> list = DynamicRegionSystem.INSTANCE.getNeighbours(this)
                .map(neighbour -> neighbour.as(PathRegion.class))
                .filter(Objects::nonNull)
                .toList();
        // Calculate Garden State for all neighbouring PathRegions
        Set<UUID> needsFullReset = new HashSet<>();
        list.forEach(data -> {
            boolean previousGardenState = data.region().isGarden();
            PathSide previousToriState = data.region().getToriiSide();
            data.region().calculateGardenState();
            data.region().calculateToriiState();
            if (data.region().isGarden() != previousGardenState) {
                needsFullReset.add(data.region().getID());
            } else if (data.region().getToriiSide() != previousToriState) {
                needsFullReset.add(data.region().getID());
            }
        });
        // Updating world state for all neighbouring PathRegions
        list.forEach(data -> {
            if (needsFullReset.contains(data.region().getID())) {
                data.region().getArea().reset(new PasteBuilder(), false);
            } else {
                data.region().update(this, data.direction().opposite());
            }
        });
        // All full reset regions need to update their neighbours!
        needsFullReset.forEach(uuid -> {
            Region region = DynamicRegionSystem.INSTANCE.getRegion(uuid).orElse(null);
            if (!(region instanceof DynamicRegion dynamicRegion)) return;
            DynamicRegionSystem.INSTANCE.getNeighbours(dynamicRegion)
                    .map(neighbour -> neighbour.as(PathRegion.class))
                    .filter(Objects::nonNull)
                    .forEach(data -> {
                        if (data.region().isGarden()) return;
                        data.region().update(dynamicRegion, data.direction().opposite());
                    });
        });
    }

    public void setRegionData(@NonNull RegionData regionData) {
        this.regionData = regionData;
        regionData.setStore(this);
    }

    @NonNull
    public PathConnectResult shouldPathConnect(Tile source, PathSide side, boolean diagonal) {
        return PathConnectResult.BY_TYPE;
    }

    public enum PathConnectResult {
        ALWAYS,
        NEVER,
        BY_TYPE,
        ;

        public static PathConnectResult of(Boolean result) {
            return of(result, NEVER);
        }

        public static PathConnectResult of(Boolean result, PathConnectResult falseResult) {
            if (result == null) return BY_TYPE;
            if (result) {
                return ALWAYS;
            } else {
                return falseResult;
            }
        }
    }

    @Override
    public void delete() {
        if (!getType().isDeletable()) return;
        DynamicRegionSystem.INSTANCE.remove(this);
        DynamicRegionRepository.deleteRegion(this);

        Point minPoint = getArea().getMinPoint(false);
        Point maxPoint = getArea().getMaxPoint(false);
        PasteUtils.reset(minPoint, maxPoint);

        this.updateNeighbours();
    }

    @Override
    public final @NonNull UUID getID() {
        return id;
    }

    @Override
    public final void save() {
        DynamicRegionRepository.saveRegion(this);
    }

    @Override
    public final void load(RegionData regionData) {
        DynamicRegionRepository.loadRegionData(this, regionData);
    }
}
