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

package de.steamwar.bausystem.region.dynamic;

import de.steamwar.bausystem.region.DynamicRegionSystem;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.region.RegionData;
import lombok.Getter;
import lombok.NonNull;

import java.util.UUID;

public abstract class DynamicRegion implements Region {

    @Getter
    protected final UUID id;
    protected final int minX;
    protected final int minZ;

    @Getter
    protected RegionData regionData = null;

    protected DynamicRegion(UUID id, int minX, int minZ) {
        this.id = id;
        this.minX = minX;
        this.minZ = minZ;
        DynamicRegionSystem.INSTANCE.add(this);
        // TODO: Implement further
    }

    public void update(DynamicRegion updateFrom) {
    }

    public void setRegionData(@NonNull RegionData regionData) {
        regionData.setStore(this);
        this.regionData = regionData;
    }

    public void delete() {
        if (getType().isCannotDelete()) return;
        DynamicRegionSystem.INSTANCE.remove(this);
        // TODO: Implement!
    }
}
