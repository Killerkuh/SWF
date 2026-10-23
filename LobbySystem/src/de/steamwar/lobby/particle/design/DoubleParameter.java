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
public class DoubleParameter extends Parameter<Double> {

    private final double min;
    private final double max;
    private final double step;

    public DoubleParameter(String key, String nameKey, double defaultValue, double min, double max, double step) {
        super(key, nameKey, defaultValue);
        this.min = min;
        this.max = max;
        this.step = step;
    }

    @Override
    public JsonElement toJson(Double value) {
        return new JsonPrimitive(value);
    }

    @Override
    protected Double read(JsonElement json) {
        return json.getAsDouble();
    }

    @Override
    public Double validate(Double value) {
        if (value.isNaN()) {
            return getDefaultValue();
        }
        return Math.max(min, Math.min(max, value));
    }
}
