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

package de.steamwar.bausystem.region.fixed;

import de.steamwar.bausystem.region.FlagOptional;
import de.steamwar.bausystem.region.FlagStorage;
import de.steamwar.bausystem.region.RegionFlagPolicy;
import de.steamwar.bausystem.region.flags.ColorMode;
import de.steamwar.bausystem.region.flags.Flag;
import de.steamwar.bausystem.region.flags.ProtectMode;
import de.steamwar.bausystem.region.flags.TNTMode;
import de.steamwar.bausystem.worlddata.WorldData;
import de.steamwar.core.Core;
import lombok.NonNull;
import yapion.hierarchy.types.YAPIONObject;

import java.util.HashMap;
import java.util.Map;

public class FixedGlobalFlagStorage implements FlagStorage {

    private Map<Flag<?>, Flag.Value<?>> flagMap = new HashMap<>();
    private YAPIONObject data;

    public FixedGlobalFlagStorage(YAPIONObject data) {
        flagMap.put(Flag.TNT, TNTMode.DENY);
        this.data = data;
        for (final Flag flag : Flag.getFlags()) {
            if (!has(flag).isWritable()) continue;
            try {
                String s = data.getPlainValue(flag.name());
                flagMap.put(flag, flag.valueOfValue(s));
            } catch (Exception e) {
                flagMap.put(flag, (Flag.Value<?>) flag.getDefaultValue());
            }
        }
    }

    @Override
    public @NonNull <T extends Enum<T> & Flag.Value<T>> RegionFlagPolicy has(@NonNull Flag<T> flag) {
        if (flag.oneOf(Flag.COLOR)) {
            return RegionFlagPolicy.READ_ONLY;
        }
        if (flag.oneOf(Flag.ITEMS) && Core.getVersion() >= 20) {
            return RegionFlagPolicy.WRITABLE;
        }
        if (flag.oneOf(Flag.TNT, Flag.FIRE, Flag.FREEZE)) {
            return RegionFlagPolicy.WRITABLE;
        }
        return RegionFlagPolicy.NOT_APPLICABLE;
    }

    @Override
    public <T extends Enum<T> & Flag.Value<T>> boolean set(@NonNull Flag<T> flag, @NonNull T value) {
        if (has(flag).isWritable()) {
            data.put(flag.name(), value.name());
            WorldData.write();
            return flagMap.put(flag, value) != value;
        } else {
            return false;
        }
    }

    @Override
    public @NonNull <T extends Enum<T> & Flag.Value<T>> FlagOptional<T> get(@NonNull Flag<T> flag) {
        if (flag.oneOf(Flag.COLOR)) {
            return FlagOptional.of((Flag) flag, ColorMode.YELLOW);
        }
        if (flag.oneOf(Flag.PROTECT)) {
            return FlagOptional.of((Flag) flag, ProtectMode.INACTIVE);
        }
        return FlagOptional.of(flag, (T) flagMap.get(flag));
    }

    @Override
    public void clear() {
        for (Flag flag : Flag.getFlags()) {
            if (flag == Flag.TESTBLOCK) continue;
            if (flag == Flag.COLOR) continue;
            if (flag == Flag.CHANGED) continue;
            flagMap.remove(flag);
        }
    }

    @Override
    public Map<Flag<?>, Flag.Value<?>> getBackedMap() {
        return flagMap;
    }

    @Override
    public String toString() {
        return "FixedGlobalFlagStorage{" +
                "flagMap=" + flagMap +
                '}';
    }
}
