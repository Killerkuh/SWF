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

package de.steamwar.bausystem.region.dynamic;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonWriter;
import lombok.experimental.UtilityClass;

import java.io.IOException;

@UtilityClass
public class TileUtils {

    private static Tile readTile(JsonObject tileData, String prefix) {
        JsonPrimitive xData = tileData.getAsJsonPrimitive(prefix + "_x");
        JsonPrimitive zData = tileData.getAsJsonPrimitive(prefix + "_z");
        if (xData == null || zData == null) return null;
        return Tile.fromTile(xData.getAsInt(), zData.getAsInt())
                .orElse(null);
    }

    public static Tile readTile(JsonArray tileData) {
        if (tileData.size() != 1) return null;
        try {
            return readTile(tileData.get(0).getAsJsonObject(), "tile");
        } catch (IllegalStateException e) {
            return null;
        }
    }

    private static void writeTile(JsonWriter writer, Tile tile, String prefix) throws IOException {
        writer.name(prefix + "_x");
        writer.value(tile.getTileX());
        writer.name(prefix + "_z");
        writer.value(tile.getTileZ());
    }

    public static void writeTile(JsonWriter writer, Tile tile) throws IOException {
        writer.beginObject();
        writeTile(writer, tile, "tile");
        writer.endObject();
    }
}
