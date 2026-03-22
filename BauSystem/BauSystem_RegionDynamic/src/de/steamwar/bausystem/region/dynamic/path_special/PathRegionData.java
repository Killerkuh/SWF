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

package de.steamwar.bausystem.region.dynamic.path_special;

import de.steamwar.bausystem.region.RegionData;
import de.steamwar.bausystem.region.RegionFlagPolicy;
import de.steamwar.bausystem.region.flags.FireMode;
import de.steamwar.bausystem.region.flags.Flag;
import de.steamwar.bausystem.region.flags.ProtectMode;
import de.steamwar.bausystem.region.flags.TNTMode;
import de.steamwar.core.Core;
import lombok.NonNull;

public class PathRegionData extends RegionData {

    public PathRegionData(PathRegion pathRegion) {
        super(pathRegion);
    }

    @Override
    protected void initialize() {
        flagMap.put(Flag.TNT, TNTMode.DENY);
        flagMap.put(Flag.FIRE, FireMode.DENY);
        flagMap.put(Flag.PROTECT, ProtectMode.INACTIVE);
    }

    @Override
    public @NonNull <T extends Enum<T> & Flag.Value<T>> RegionFlagPolicy has(@NonNull Flag<T> flag) {
        if (flag.oneOf(Flag.TNT, Flag.FIRE, Flag.PROTECT)) {
            return RegionFlagPolicy.READ_ONLY;
        }
        if (flag.oneOf(Flag.ITEMS) && Core.getVersion() >= 20) {
            return RegionFlagPolicy.WRITABLE;
        }
        if (flag.oneOf(Flag.FREEZE)) {
            return RegionFlagPolicy.WRITABLE;
        }
        return RegionFlagPolicy.NOT_APPLICABLE;
    }
}
