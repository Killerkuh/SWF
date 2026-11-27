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

package de.steamwar.mixin.fixture.valid;

import de.steamwar.mixin.Mixin;
import de.steamwar.mixin.Original;
import de.steamwar.mixin.Priority;
import de.steamwar.mixin.Surround;
import de.steamwar.mixin.fixture.target.Server;

// Sorts after ServerMixin by name, but its lower priority applies it first, so ServerMixin wraps it
@Priority(500)
@Mixin(Server.class)
public abstract class ServerPriorityMixin {
    @Surround
    public int compute(int x) {
        return original(x) * 2;
    }

    @Original("compute")
    private native int original(int x);
}
