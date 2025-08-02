/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2020  SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.bausystem.region.fixed;

import de.steamwar.bausystem.region.*;
import lombok.NonNull;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class FixedRegion implements Region {

    private UUID uuid;
    private FixedFlagStorage flagStorage;
    private Prototype prototype;

    public FixedRegion(String name, FixedFlagStorage flagStorage, Prototype prototype) {
        uuid = UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8));
        this.flagStorage = flagStorage;
        this.prototype = prototype;
    }

    @Override
    public @NonNull UUID getID() {
        return uuid;
    }

    @Override
    public @NonNull RegionType getType() {
        return RegionType.NORMAL;
    }

    @Override
    public @NonNull FlagStorage getFlags() {
        return flagStorage;
    }

    @Override
    public @NonNull Area getArea() {
        return null;
    }

    @Override
    public @NonNull Area getBuildArea() {
        return null;
    }

    @Override
    public @NonNull Area getTestblockArea() {
        return null;
    }

    @Override
    public @NonNull RegionConfig getGameModeConfig() {
        return null;
    }

    @Override
    public @NonNull RegionHistory getHistory() {
        return null;
    }

    @Override
    public @NonNull RegionBackups getBackups() {
        return null;
    }
}
