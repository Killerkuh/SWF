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
import de.steamwar.bausystem.region.Point;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.region.RegionData;
import de.steamwar.bausystem.region.dynamic.path.PathRegion;
import de.steamwar.bausystem.shared.Pair;
import lombok.Getter;
import lombok.NonNull;
import org.bukkit.Location;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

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
    }

    /**
     * This method must be called from the super constructor in a way that everything is already initialized.
     */
    protected final void finishInit() {
        DynamicRegionSystem.INSTANCE.add(this);
        save();
    }

    public final void updateNeighbours() {
        List<Pair<PathRegion, NeighbourDirection>> list = DynamicRegionSystem.INSTANCE.getNeighbours(this)
                .filter(data -> data.getKey() instanceof PathRegion)
                .map(data -> (Pair<PathRegion, NeighbourDirection>) (Pair) data)
                .toList();
        // Calculate Garden State for all neighbouring PathRegions
        Set<UUID> needsFullReset = new HashSet<>();
        list.forEach(data -> {
            boolean previousGardenState = data.getKey().isGarden();
            data.getKey().calculateGardenState();
            if (data.getKey().isGarden() != previousGardenState) {
                needsFullReset.add(data.getKey().getID());
            }
        });
        // Updating world state for all neighbouring PathRegions
        list.forEach(data -> {
            if (needsFullReset.contains(data.getKey().getID())) {
                data.getKey().getArea().reset(null,null, false); // TODO: Implement!
            } else {
                data.getKey().update(this, data.getValue().opposite());
            }
        });
        // All full reset regions need to update their neighbours!
        needsFullReset.forEach(uuid -> {
            Region region = DynamicRegionSystem.INSTANCE.getRegion(uuid).orElse(null);
            if (!(region instanceof DynamicRegion dynamicRegion)) return;
            DynamicRegionSystem.INSTANCE.getNeighbours(dynamicRegion)
                    .filter(data -> data.getKey() instanceof PathRegion)
                    .map(data -> (Pair<PathRegion, NeighbourDirection>) (Pair) data)
                    .forEach(data -> {
                        if (data.getKey().isGarden()) return;
                        data.getKey().update(dynamicRegion, data.getValue().opposite());
                    });
        });
    }

    public void setRegionData(@NonNull RegionData regionData) {
        this.regionData = regionData;
        regionData.setStore(this);
    }

    @Override
    public void delete(Location location) {
        if (!getType().isDeletable()) return;
        DynamicRegionSystem.INSTANCE.remove(this);
        DynamicRegionRepository.deleteRegion(this);

        Point minPoint = getArea().getMinPoint(false);
        Point maxPoint = getArea().getMaxPoint(false);
        PasteUtils.reset(minPoint, maxPoint);

        this.updateNeighbours();
    }

    @Override
    public @NonNull UUID getID() {
        return id;
    }
}
