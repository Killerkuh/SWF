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

package de.steamwar.bausystem.worlddata.converter;

import de.steamwar.bausystem.config.ConfigConverter;
import de.steamwar.bausystem.worlddata.WorldData;
import de.steamwar.bausystem.worlddata.WorldDataV1;

@Deprecated
public class WorldDataV1ToV2Converter implements ConfigConverter<WorldDataV1, WorldData> {

    private static final String GLOBAL_REGION = "global";
    private static final String TESTBLOCK_SCHEMATIC = "testblockSchematic";

    @Override
    public int version() {
        return WorldDataV1.VERSION;
    }

    @Override
    public WorldData convert(WorldDataV1 old) {
        WorldData worldData = new WorldData();
        old.getRegions().forEach((name, region) -> {
            if (name.equals(GLOBAL_REGION)) {
                worldData.setGlobalRegion(convert(region));
            } else {
                worldData.getRegions().put(name, convert(region));
            }
        });
        old.getWarps().forEach((name, warp) -> worldData.getWarps().put(name, convert(warp)));
        return worldData;
    }

    private WorldData.RegionEntry convert(WorldDataV1.RegionEntry old) {
        WorldData.RegionEntry region = new WorldData.RegionEntry();
        region.setPrototype(old.getPrototype());
        old.getFlagStorage().forEach((key, value) -> {
            if (value == null) return;
            if (key.equals(TESTBLOCK_SCHEMATIC)) {
                region.setTestblockSchematic(((Number) value).intValue());
            } else {
                region.getFlags().put(key, value.toString());
            }
        });
        return region;
    }

    private WorldData.WarpEntry convert(WorldDataV1.WarpEntry old) {
        WorldData.WarpEntry warp = new WorldData.WarpEntry();
        warp.setX(old.getX());
        warp.setY(old.getY());
        warp.setZ(old.getZ());
        warp.setYaw(old.getYaw());
        warp.setPitch(old.getPitch());
        warp.setMaterial(old.getMaterial());
        return warp;
    }
}
