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

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.world.block.BlockTypes;
import de.steamwar.bausystem.region.DynamicRegionSystem;
import de.steamwar.bausystem.region.Point;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.region.RegionData;
import lombok.Getter;
import lombok.NonNull;
import org.bukkit.Bukkit;

import java.util.UUID;
import java.util.stream.Collectors;

public abstract class DynamicRegion implements Region {

    protected final UUID id;
    protected final int minX;
    protected final int minZ;

    @Getter
    protected RegionData regionData = null;

    protected DynamicRegion(UUID id, int minX, int minZ) {
        this.id = id;
        this.minX = minX;
        this.minZ = minZ;
        init();
        DynamicRegionSystem.INSTANCE.add(this);
        saveRegion();
    }

    public abstract void init();

    public void update(DynamicRegion updateFrom) {
        // TODO: Implement further
    }

    public void setRegionData(@NonNull RegionData regionData) {
        this.regionData = regionData;
        regionData.setStore(this);
    }

    public void delete() {
        if (!getType().isDeletable()) return;
        DynamicRegionSystem.INSTANCE.remove(this);
        DynamicRegionRepository.deleteRegion(this);

        Point minPoint = getArea().getMinPoint(false);
        Point maxPoint = getArea().getMaxPoint(false);

        EditSession editSession = WorldEdit.getInstance()
                .newEditSessionBuilder()
                .world(BukkitAdapter.adapt(Bukkit.getWorlds().get(0)))
                .checkMemory(false)
                .allowedRegionsEverywhere()
                .limitUnlimited()
                .changeSetNull()
                .build();
        editSession.setBlocks((com.sk89q.worldedit.regions.Region) new CuboidRegion(minPoint.toBlockVector3(), maxPoint.toBlockVector3()), BlockTypes.AIR.getDefaultState());
        editSession.close();

        DynamicRegionSystem.INSTANCE.getNeighbours(this).collect(Collectors.toList())
                .forEach(r -> r.update(this));
    }

    @Override
    public @NonNull UUID getID() {
        return id;
    }
}
