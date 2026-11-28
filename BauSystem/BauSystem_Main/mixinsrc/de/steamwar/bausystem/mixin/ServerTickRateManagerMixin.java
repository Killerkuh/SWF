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

package de.steamwar.bausystem.mixin;

import de.steamwar.mixin.Accessible;
import de.steamwar.mixin.Add;
import de.steamwar.mixin.Mixin;
import de.steamwar.mixin.Redirect;
import de.steamwar.mixin.Shadow;
import net.minecraft.network.protocol.game.ClientboundTickingStatePacket;
import net.minecraft.server.ServerTickRateManager;
import net.minecraft.world.TickRateManager;

/**
 * TickManager reads the remaining and total sprint ticks, and shows clients a tick rate of 20 while
 * {@link #steamwar$fakeTickRate} is set (their animations stay smooth at other tick rates).
 */
@Mixin(ServerTickRateManager.class)
public abstract class ServerTickRateManagerMixin {
    @Shadow
    @Accessible
    private long remainingSprintTicks;

    @Shadow
    @Accessible
    private long scheduledCurrentSprintTicks;

    /** Sends the ticking state to all players */
    @Shadow
    @Accessible
    private native void updateStateToClients();

    @Add
    public static boolean steamwar$fakeTickRate;

    // updateStateToClients and updateJoiningPlayer are the only places that create the packet
    @Redirect.Call(method = "updateStateToClients", owner = ClientboundTickingStatePacket.class, name = "from", since = "7d6a9c8b")
    @Redirect.Call(method = "updateJoiningPlayer", owner = ClientboundTickingStatePacket.class, name = "from", since = "15974742")
    private static ClientboundTickingStatePacket steamwar$tickingState(TickRateManager manager) {
        if (!steamwar$fakeTickRate) return ClientboundTickingStatePacket.from(manager);
        return new ClientboundTickingStatePacket(20, manager.isFrozen());
    }
}
