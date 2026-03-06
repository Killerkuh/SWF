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

package de.steamwar.bausystem.region;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum RegionType {

    GLOBAL(ConnectionType.Global),
    /**
     * This should not be used by the DynamicRegionSystem
     */
    NORMAL(ConnectionType.Closed),

    SPAWN(ConnectionType.Closed),
    SPAWN_PATH(ConnectionType.Path),
    SPAWN_EXTENSION(ConnectionType.Closed),
    PATH(ConnectionType.Path),

    DRY(ConnectionType.Closed),
    DRY_SPECIAL(ConnectionType.Closed),
    WET(ConnectionType.Water),
    WET_SPECIAL(ConnectionType.Water),
    ;

    private final ConnectionType connectionType;

    public boolean isGlobal() {
        return this == GLOBAL;
    }

    public boolean isDeletable() {
        return this == NORMAL || this == SPAWN_EXTENSION || this == PATH || this == DRY || this == DRY_SPECIAL || this == WET || this == WET_SPECIAL;
    }

    public boolean isSpecial() {
        return this == DRY_SPECIAL || this == WET_SPECIAL;
    }

    public boolean isSpawn() {
        return this == SPAWN || this == SPAWN_PATH || this == SPAWN_EXTENSION;
    }

    public boolean isPath() {
        return this == PATH || this == SPAWN_PATH;
    }

    public enum ConnectionType {
        Closed,
        Path,
        Water,
        Global,
        Garden,
    }
}
