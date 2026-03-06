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

package de.steamwar.bausystem.region.dynamic;

import de.steamwar.bausystem.region.dynamic.path.PathCorner;
import de.steamwar.bausystem.region.dynamic.path.PathSide;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Set;

@AllArgsConstructor
@Getter
public enum NeighbourDirection {
    North(0, -1, Set.of(PathSide.North), Set.of(PathCorner.NorthEast, PathCorner.NorthWest)),
    South(0, 1, Set.of(PathSide.South), Set.of(PathCorner.SouthEast, PathCorner.SouthWest)),
    West(-1, 0, Set.of(PathSide.West), Set.of(PathCorner.NorthWest, PathCorner.SouthWest)),
    East(1, 0, Set.of(PathSide.East), Set.of(PathCorner.NorthEast, PathCorner.SouthEast)),
    NorthWest(-1, -1, Set.of(), Set.of(PathCorner.NorthWest)),
    NorthEast(1, -1, Set.of(), Set.of(PathCorner.NorthEast)),
    SouthWest(-1, 1, Set.of(), Set.of(PathCorner.SouthWest)),
    SouthEast(1, 1, Set.of(), Set.of(PathCorner.SouthEast)),
    ;

    private final int tileOffsetX;
    private final int tileOffsetZ;
    private final Set<PathSide> sideUpdates;
    private final Set<PathCorner> cornerUpdates;

    public NeighbourDirection opposite() {
        return switch (this) {
            case North -> South;
            case South -> North;
            case East -> West;
            case West -> East;
            case NorthWest -> SouthEast;
            case NorthEast -> SouthWest;
            case SouthWest -> NorthEast;
            case SouthEast -> NorthWest;
        };
    }
}
