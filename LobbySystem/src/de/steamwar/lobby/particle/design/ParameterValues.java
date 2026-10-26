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

import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ParameterValues {

    private final Map<String, Object> values = new HashMap<>();

    @SuppressWarnings("unchecked")
    public <T> T get(Parameter<T> parameter) {
        Object value = values.get(parameter.getKey());
        return value == null ? parameter.getDefaultValue() : (T) value;
    }

    public <T> ParameterValues set(Parameter<T> parameter, T value) {
        values.put(parameter.getKey(), parameter.validate(value));
        return this;
    }

    // Skips the builder's limits; only for presets, which are never stored
    public <T> ParameterValues setUnchecked(Parameter<T> parameter, T value) {
        values.put(parameter.getKey(), value);
        return this;
    }

    // Puts back values saved with copy()
    public void restore(ParameterValues saved) {
        values.clear();
        values.putAll(saved.values);
    }

    public ParameterValues copy() {
        ParameterValues copy = new ParameterValues();
        copy.values.putAll(values);
        return copy;
    }

    public JsonObject toJson(List<Parameter<?>> parameters) {
        JsonObject json = new JsonObject();
        parameters.forEach(parameter -> write(json, parameter));
        return json;
    }

    public static ParameterValues fromJson(JsonObject json, List<Parameter<?>> parameters) {
        ParameterValues values = new ParameterValues();
        parameters.forEach(parameter -> values.values.put(parameter.getKey(), parameter.fromJson(json.get(parameter.getKey()))));
        return values;
    }

    private <T> void write(JsonObject json, Parameter<T> parameter) {
        json.add(parameter.getKey(), parameter.toJson(get(parameter)));
    }
}
