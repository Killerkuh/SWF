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

package de.steamwar.techhider.mixin;

import de.steamwar.mixin.Accessible;
import de.steamwar.mixin.CopyConstructor;
import de.steamwar.mixin.Mixin;
import de.steamwar.mixin.Mutable;
import de.steamwar.mixin.Shadow;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;

import java.util.List;

/**
 * ChunkHider copies the chunk data and replaces blocks and block entities.
 */
@Mixin(ClientboundLevelChunkPacketData.class)
public abstract class ClientboundLevelChunkPacketDataMixin {
    @Shadow
    @Accessible
    @Mutable
    private byte[] buffer;

    @Shadow
    @Accessible
    @Mutable
    private List<?> blockEntitiesData;

    /**
     * Shallow copy, generated from the actual fields.
     */
    @CopyConstructor
    public ClientboundLevelChunkPacketDataMixin(ClientboundLevelChunkPacketData original) {
        super();
    }
}
