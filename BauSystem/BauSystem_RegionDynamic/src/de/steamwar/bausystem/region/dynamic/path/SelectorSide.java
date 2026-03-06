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

class SelectorSide {

    private VariantSelector[] selectors = new VariantSelector[RegionType.ConnectionType.values().length];

    protected SelectorSide Case(RegionType.ConnectionType type, VariantSelector selector) {
        selectors[type.ordinal()] = selector;
        return this;
    }

    public VariantSelector Select(Tile tile, PathArea.Side side) {
        RegionType.ConnectionType type = PathArea.getConnectionType(tile, side, null);
        return selectors[type.ordinal()];
    }
}
