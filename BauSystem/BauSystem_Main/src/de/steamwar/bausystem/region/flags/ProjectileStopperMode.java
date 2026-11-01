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

package de.steamwar.bausystem.region.flags;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProjectileStopperMode implements Flag.Value<ProjectileStopperMode> {
    ENABLED("FLAG_PROJECTILE_STOPPER_ENABLED"),
    DISABLED("FLAG_PROJECTILE_STOPPER_DISABLED");

    private static WindChargeInteractMode[] values;
    private final String chatValue;

    @Override
    public ProjectileStopperMode[] getValues() {
        return ProjectileStopperMode.values();
    }

    @Override
    public ProjectileStopperMode getValue() {
        return this;
    }

    @Override
    public ProjectileStopperMode getValueOf(final String name) {
        try {
            return ProjectileStopperMode.valueOf(name.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ProjectileStopperMode.ENABLED;
        }
    }
}
