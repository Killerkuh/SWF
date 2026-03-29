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

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum PathSide {
    North(0, -1, 7, 0, 0),
    South(0, 1, 7, 14, 180),
    West(-1, 0, 0, 7, 90),
    East(1, 0, 14, 7, 270),
    ;

    public final int tileOffsetX;
    public final int tileOffsetZ;
    public final int pasteOffsetX;
    public final int pasteOffsetZ;
    public final int rotate;

    public PathSide opposite() {
        return switch (this) {
            case North -> South;
            case South -> North;
            case East -> West;
            case West -> East;
        };
    }
}
