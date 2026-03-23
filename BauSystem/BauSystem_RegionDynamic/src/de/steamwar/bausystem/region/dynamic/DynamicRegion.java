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
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonWriter;
import de.steamwar.bausystem.region.DynamicRegionSystem;
import de.steamwar.bausystem.region.Point;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.region.RegionData;
import de.steamwar.bausystem.region.dynamic.path.PathArea;
import de.steamwar.bausystem.region.dynamic.path.PathRegion;
import de.steamwar.bausystem.shared.Pair;
import lombok.Getter;
import lombok.NonNull;
import org.bukkit.Location;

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

    private static Tile readTile(JsonObject tileData, String prefix) {
        JsonPrimitive xData = tileData.getAsJsonPrimitive(prefix + "_x");
        JsonPrimitive zData = tileData.getAsJsonPrimitive(prefix + "_z");
        if (xData == null || zData == null) return null;
        return Tile.fromTile(xData.getAsInt(), zData.getAsInt())
                .orElse(null);
    }

    protected static Tile readTile(JsonArray tileData) {
        if (tileData.size() != 1) return null;
        try {
            return readTile(tileData.get(0).getAsJsonObject(), "tile");
        } catch (IllegalStateException e) {
            return null;
        }
    }

    protected static List<Pair<Tile, Tile>> readQuantizedTiles(JsonArray tileData) {
        List<Pair<Tile, Tile>> list = new ArrayList<>();
        for (int i = 0; i < tileData.size(); i++) {
            JsonObject tileObject;
            try {
                tileObject = tileData.get(i).getAsJsonObject();
            } catch (IllegalArgumentException e) {
                return Collections.emptyList();
            }

            Tile tile = readTile(tileObject, "tile");
            if (tile != null) {
                list.add(new Pair<>(tile, null));
                continue;
            }

            Tile minTile = readTile(tileObject, "min");
            Tile maxTile = readTile(tileObject, "max");
            if (minTile == null || maxTile == null) {
                return Collections.emptyList();
            }
            list.add(new Pair<>(minTile, maxTile));
        }
        return list;
    }

    private static void writeTile(JsonWriter writer, Tile tile, String prefix) throws IOException {
        writer.name(prefix + "_x");
        writer.value(tile.getTileX());
        writer.name(prefix + "_z");
        writer.value(tile.getTileZ());
    }

    protected static void writeTile(JsonWriter writer, Tile tile) throws IOException {
        writer.beginObject();
        writeTile(writer, tile, "tile");
        writer.endObject();
    }

    protected static void writeQuantizedTiles(JsonWriter writer, List<Pair<Tile, Tile>> list) throws IOException {
        for (Pair<Tile, Tile> pair : list) {
            writer.beginObject();
            if (pair.getValue() == null) {
                writeTile(writer, pair.getKey(), "tile");
            } else {
                writeTile(writer, pair.getKey(), "min");
                writeTile(writer, pair.getValue(), "max");
            }
            writer.endObject();
        }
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

    public abstract void writeData(JsonWriter writer) throws IOException;

    public final void updateNeighbours() {
        List<Pair<PathRegion, NeighbourDirection>> list = DynamicRegionSystem.INSTANCE.getNeighbours(this)
                .filter(data -> data.getKey() instanceof PathRegion)
                .map(data -> (Pair<PathRegion, NeighbourDirection>) (Pair) data)
                .toList();
        // Calculate Garden State for all neighbouring PathRegions
        Set<UUID> needsFullReset = new HashSet<>();
        list.forEach(data -> {
            boolean previousGardenState = data.getKey().isGarden();
            data.getKey().calculateGardenState();
            if (data.getKey().isGarden() != previousGardenState) {
                needsFullReset.add(data.getKey().getID());
            }
        });
        // Updating world state for all neighbouring PathRegions
        list.forEach(data -> {
            if (needsFullReset.contains(data.getKey().getID())) {
                data.getKey().getArea().reset(null, null, false); // TODO: Implement!
            } else {
                data.getKey().update(this, data.getValue().opposite());
            }
        });
        // All full reset regions need to update their neighbours!
        needsFullReset.forEach(uuid -> {
            Region region = DynamicRegionSystem.INSTANCE.getRegion(uuid).orElse(null);
            if (!(region instanceof DynamicRegion dynamicRegion)) return;
            DynamicRegionSystem.INSTANCE.getNeighbours(dynamicRegion)
                    .filter(data -> data.getKey() instanceof PathRegion)
                    .map(data -> (Pair<PathRegion, NeighbourDirection>) (Pair) data)
                    .forEach(data -> {
                        if (data.getKey().isGarden()) return;
                        data.getKey().update(dynamicRegion, data.getValue().opposite());
                    });
        });
    }

    public void setRegionData(@NonNull RegionData regionData) {
        this.regionData = regionData;
        regionData.setStore(this);
    }

    @Override
    public void delete(Location location) {
        if (!getType().isDeletable()) return;
        DynamicRegionSystem.INSTANCE.remove(this);
        DynamicRegionRepository.deleteRegion(this);

        Point minPoint = getArea().getMinPoint(false);
        Point maxPoint = getArea().getMaxPoint(false);
        PasteUtils.reset(minPoint, maxPoint);

        this.updateNeighbours();
    }

    @Override
    public @NonNull UUID getID() {
        return id;
    }
}
