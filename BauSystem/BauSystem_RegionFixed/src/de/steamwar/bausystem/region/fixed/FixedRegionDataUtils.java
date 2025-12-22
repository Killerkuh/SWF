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

import de.steamwar.bausystem.region.RegionData;
import de.steamwar.bausystem.region.flags.Flag;
import de.steamwar.bausystem.worlddata.WorldData;
import lombok.NonNull;
import lombok.experimental.UtilityClass;
import yapion.hierarchy.types.YAPIONObject;

@UtilityClass
public class FixedRegionDataUtils {

    public void saveRegionData(@NonNull String identifier, @NonNull RegionData regionData) {
        YAPIONObject yapionObject = new YAPIONObject();
        YAPIONObject flagData = yapionObject.getOrSetDefault("flagStorage", new YAPIONObject());
        regionData.getBackedMap().forEach((flag, value) -> {
            flagData.put(flag.name(), value.name());
        });
        regionData.getBackedProperties().forEach(property -> {
            yapionObject.put(property.field, property.writer.apply(property.get()));
        });
        WorldData.getRegionsData().put(identifier, yapionObject);
        WorldData.write();
    }

    public void loadRegionData(@NonNull String identifier, @NonNull RegionData regionData) {
        YAPIONObject values = WorldData.getRegionsData().getObject(identifier);
        if (values == null) return;
        YAPIONObject flagData = values.getObjectOrDefault("flagStorage", new YAPIONObject());
        for (final Flag flag : Flag.getFlags()) {
            if (!regionData.has(flag).isWritable()) continue;

            try {
                String s = flagData.getPlainValue(flag.name());
                regionData.getBackedMap().put(flag, flag.valueOfValue(s));
            } catch (Exception e) {
                regionData.getBackedMap().put(flag, (Flag.Value<?>) flag.getDefaultValue());
            }
        }
        regionData.getBackedProperties().forEach(property -> {
            Object object = values.getPlainValue(property.field);
            property.set(property.loader.apply(object));
        });
    }
}
