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
public enum PathCorner {
    NorthEast(PathSide.North, PathSide.East, 14, 0, 0, -90),
    NorthWest(PathSide.North, PathSide.West, 0, 0, 0, 90),
    SouthWest(PathSide.South, PathSide.West, 0, 14, 180, -90),
    SouthEast(PathSide.South, PathSide.East, 14, 14, 180, 90),
    ;

    public final PathSide side1;
    public final PathSide side2;
    public final int pasteOffsetX;
    public final int pasteOffsetZ;
    public final int rotate;
    public final int rotateCorrection;
}
