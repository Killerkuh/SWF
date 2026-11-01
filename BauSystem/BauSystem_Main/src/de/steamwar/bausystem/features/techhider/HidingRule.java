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

package de.steamwar.bausystem.features.techhider;

import de.steamwar.bausystem.region.Point;
import de.steamwar.bausystem.region.Region;
import de.steamwar.hullhider.HullRegion;
import de.steamwar.techhider.ObfuscationConfig;

/**
 * Hides the blocks of an obfuscation config within an area, or everywhere if the area is null.
 */
public record HidingRule(HullRegion area, ObfuscationConfig obfuscation) {

    public static HidingRule everywhere(ObfuscationConfig obfuscation) {
        return new HidingRule(null, obfuscation);
    }

    /**
     * Covers the area including its extension.
     */
    public static HidingRule of(Region.Area area, ObfuscationConfig obfuscation) {
        Point min = area.getMinPoint(true);
        Point max = area.getMaxPoint(true);
        return new HidingRule(HullRegion.fromInclusive(min.getX(), min.getY(), min.getZ(), max.getX(), max.getY(), max.getZ()), obfuscation);
    }

    public boolean covers(int x, int y, int z) {
        return area == null || area.contains(x, y, z);
    }

    public boolean coversChunk(int chunkX, int chunkZ) {
        return area == null || !area.chunkOutside(chunkX, chunkZ);
    }
}
