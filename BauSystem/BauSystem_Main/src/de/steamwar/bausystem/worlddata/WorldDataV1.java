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

package de.steamwar.bausystem.worlddata;

import de.steamwar.bausystem.config.VersionedConfig;
import de.steamwar.bausystem.config.legacy.YapionReader;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.Map;

/**
 * The legacy world data that was stored in the YAPION format in options.yapion.
 */
@Getter
@Setter
@Deprecated
public class WorldDataV1 implements VersionedConfig {

    public static final int VERSION = 1;

    @Setter(AccessLevel.NONE)
    protected int version = VERSION;

    /**
     * Region name to the data of the region, the global region is stored with the name "global"
     */
    protected Map<String, RegionEntry> regions = new HashMap<>();

    /**
     * Warp name to warp
     */
    protected Map<String, WarpEntry> warps = new HashMap<>();

    @Getter
    @Setter
    public static class RegionEntry {

        protected String prototype = null;

        /**
         * Flag name to flag value name and "testblockSchematic" to the SchematicNode id
         */
        protected Map<String, Object> flagStorage = new HashMap<>();
    }

    @Getter
    @Setter
    public static class WarpEntry {

        protected double x;
        protected double y;
        protected double z;
        protected float yaw;
        protected float pitch;
        protected String material;
    }

    public static WorldDataV1 parse(String yapion) {
        Map<String, Object> object = YapionReader.parse(yapion);
        WorldDataV1 worldData = new WorldDataV1();

        if (object.get("regions") instanceof Map<?, ?> regions) {
            regions.forEach((name, value) -> {
                if (!(value instanceof Map<?, ?> region)) return;
                RegionEntry entry = new RegionEntry();
                if (region.get("prototype") instanceof String prototype) {
                    entry.prototype = prototype;
                }
                if (region.get("flagStorage") instanceof Map<?, ?> flagStorage) {
                    flagStorage.forEach((key, flag) -> entry.flagStorage.put((String) key, flag));
                }
                worldData.regions.put((String) name, entry);
            });
        }

        if (object.get("warps") instanceof Map<?, ?> warps) {
            warps.forEach((name, value) -> {
                if (!(value instanceof Map<?, ?> warp)) return;
                WarpEntry entry = new WarpEntry();
                entry.x = ((Number) warp.get("x")).doubleValue();
                entry.y = ((Number) warp.get("y")).doubleValue();
                entry.z = ((Number) warp.get("z")).doubleValue();
                entry.yaw = ((Number) warp.get("yaw")).floatValue();
                entry.pitch = ((Number) warp.get("pitch")).floatValue();
                entry.material = (String) warp.get("material");
                worldData.warps.put((String) name, entry);
            });
        }
        return worldData;
    }
}
