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
import lombok.Getter;

@Getter
public abstract class Parameter<T> {

    private final String key;
    private final String nameKey;
    private final T defaultValue;

    protected Parameter(String key, String nameKey, T defaultValue) {
        this.key = key;
        this.nameKey = nameKey;
        this.defaultValue = defaultValue;
    }

    public abstract JsonElement toJson(T value);

    // Returns null when the stored value cannot be used
    protected abstract T read(JsonElement json);

    public T fromJson(JsonElement json) {
        if (json == null || json.isJsonNull()) {
            return defaultValue;
        }
        try {
            T value = read(json);
            return value == null ? defaultValue : validate(value);
        } catch (RuntimeException e) {
            return defaultValue;
        }
    }

    public T validate(T value) {
        return value;
    }
}
