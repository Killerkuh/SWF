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

package de.steamwar.bausystem.region.dynamic.path;

import de.steamwar.bausystem.region.RegionType;
import de.steamwar.bausystem.region.dynamic.Tile;
import de.steamwar.bausystem.region.dynamic.VariantSelector;
import de.steamwar.bausystem.shared.Pair;

class SelectorCorner {

    private static final int BITS;
    private static final int SELECTOR_COUNT;

    static {
        int values = RegionType.ConnectionType.values().length;
        BITS = (int) Math.ceil(Math.log(values) / Math.log(2));
        SELECTOR_COUNT = (int) Math.pow(2, BITS * 3D);
    }

    private VariantSelector[] selectors = new VariantSelector[SELECTOR_COUNT];
    private PathArea.RotationCorrection[] rotationCorrections = new PathArea.RotationCorrection[SELECTOR_COUNT];

    private int getIndex(RegionType.ConnectionType left, RegionType.ConnectionType right, RegionType.ConnectionType diagonal) {
        int index = left.ordinal();
        index = index << BITS | right.ordinal();
        return index << BITS | diagonal.ordinal();
    }

    public SelectorCorner Case(RegionType.ConnectionType left, RegionType.ConnectionType right, RegionType.ConnectionType diagonal, VariantSelector selector) {
        int index = getIndex(left, right, diagonal);
        selectors[index] = selector;
        rotationCorrections[index] = PathArea.RotationCorrection.Unchanged;
        return this;
    }

    public SelectorCorner Case(RegionType.ConnectionType left, RegionType.ConnectionType right, RegionType.ConnectionType diagonal, VariantSelector selector, PathArea.RotationCorrection rotationCorrection) {
        int index = getIndex(left, right, diagonal);
        selectors[index] = selector;
        rotationCorrections[index] = rotationCorrection;
        return this;
    }

    public Pair<VariantSelector, PathArea.RotationCorrection> Select(Tile tile, PathCorner corner) {
        RegionType.ConnectionType left = PathArea.getConnectionType(tile, corner.side1, null, RegionType.ConnectionType.Closed);
        RegionType.ConnectionType right = PathArea.getConnectionType(tile, corner.side2, null, RegionType.ConnectionType.Closed);
        RegionType.ConnectionType diagonal = PathArea.getConnectionType(tile, corner.side1, corner.side2);
        int index = getIndex(left, right, diagonal);
        return new Pair<>(selectors[index], rotationCorrections[index]);
    }
}
