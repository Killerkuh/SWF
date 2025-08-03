/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2020  SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.bausystem.region.dynamic;

import de.steamwar.bausystem.region.*;
import lombok.NonNull;

import java.util.UUID;

public abstract class DynamicRegion implements Region {

    protected final UUID id;
    protected final int minX;
    protected final int minZ;

    protected final RegionHistory history = new RegionHistory.Impl(20);
    protected final RegionBackups backups;

    protected DynamicRegion(int minX, int minZ) {
        this.id = UUID.randomUUID();
        this.minX = minX;
        this.minZ = minZ;
        backups = RegionDataRepository.getBackups(this);
        RegionDataRepository.saveRegion(this);
        DynamicRegionSystem.INSTANCE.add(this);
    }

    protected DynamicRegion(RegionConstructorData regionConstructorData) {
        this.id = regionConstructorData.uuid;
        this.minX = regionConstructorData.minX;
        this.minZ = regionConstructorData.minZ;
        backups = RegionDataRepository.getBackups(this);
        DynamicRegionSystem.INSTANCE.add(this);
    }

    public RegionConstructorData getRegionConstructorData() {
        return new RegionConstructorData.RegionConstructorDataBuilder()
                .regionClass(this.getClass().getSimpleName())
                .uuid(id)
                .minX(minX)
                .minZ(minZ)
                .build();
    }

    @Override
    public @NonNull UUID getID() {
        return id;
    }

    public abstract void update(DynamicRegion updateFrom);

    public abstract void setFlags(FlagStorage flags);

    public void delete() {
        DynamicRegionSystem.INSTANCE.delete(this);
        RegionDataRepository.deleteRegion(this);
    }

    @Override
    public @NonNull RegionHistory getHistory() {
        return history;
    }

    @Override
    public @NonNull RegionBackups getBackups() {
        return backups;
    }
}
