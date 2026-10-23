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

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import lombok.Getter;

@Getter
public class IntParameter extends Parameter<Integer> {

    private final int min;
    private final int max;

    public IntParameter(String key, String nameKey, int defaultValue, int min, int max) {
        super(key, nameKey, defaultValue);
        this.min = min;
        this.max = max;
    }

    @Override
    public JsonElement toJson(Integer value) {
        return new JsonPrimitive(value);
    }

    @Override
    protected Integer read(JsonElement json) {
        return json.getAsInt();
    }

    @Override
    public Integer validate(Integer value) {
        return Math.max(min, Math.min(max, value));
    }
}
