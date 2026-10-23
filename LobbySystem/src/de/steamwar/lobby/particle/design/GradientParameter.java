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

package de.steamwar.lobby.particle.design;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import lombok.Getter;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

// An empty gradient means a random colour per spawn
@Getter
public class GradientParameter extends Parameter<List<Color>> {

    private final int maxColors;

    public GradientParameter(String key, String nameKey, int maxColors) {
        super(key, nameKey, List.of());
        this.maxColors = maxColors;
    }

    @Override
    public JsonElement toJson(List<Color> value) {
        JsonArray array = new JsonArray();
        value.forEach(color -> array.add(color.getRGB() & 0xFFFFFF));
        return array;
    }

    @Override
    protected List<Color> read(JsonElement json) {
        List<Color> colors = new ArrayList<>();
        for (JsonElement element : json.getAsJsonArray()) {
            colors.add(new Color(element.getAsInt() & 0xFFFFFF));
        }
        return colors;
    }

    @Override
    public List<Color> validate(List<Color> value) {
        return List.copyOf(value.size() > maxColors ? value.subList(0, maxColors) : value);
    }
}
