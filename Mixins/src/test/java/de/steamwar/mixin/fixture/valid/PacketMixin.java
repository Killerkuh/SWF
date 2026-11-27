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

import de.steamwar.mixin.Add;
import de.steamwar.mixin.Mixin;
import de.steamwar.mixin.Overwrite;
import de.steamwar.mixin.Shadow;
import de.steamwar.mixin.fixture.target.Packet;

@Mixin(Packet.class)
public abstract class PacketMixin {
    @Shadow
    private int id;
    @Shadow
    private int action;

    @Add
    public PacketMixin() {
        super();
    }

    @Add
    public PacketMixin(int id, int action) {
        super();
        this.id = id;
        this.action = action;
    }

    @Overwrite
    public PacketMixin(Object entity, int action) {
        super();
        this.id = -1;
        this.action = action;
    }
}
