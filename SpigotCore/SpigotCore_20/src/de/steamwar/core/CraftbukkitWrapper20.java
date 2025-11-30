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

package de.steamwar.core;

import com.comphenix.tinyprotocol.TinyProtocol;
import de.steamwar.Reflection;
import net.minecraft.world.level.World;
import net.minecraft.world.level.chunk.Chunk;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.bukkit.entity.Player;

import java.util.BitSet;

public class CraftbukkitWrapper20 implements CraftbukkitWrapper.ICraftbukkitWrapper {

    private static final Reflection.Method getHandle = Reflection.getMethod("org.bukkit.craftbukkit.CraftChunk", "getHandle", ChunkStatus.class);
    private static final Reflection.Method getLightEngine = Reflection.getTypedMethod(World.class, null, LevelLightEngine.class);
    private static final Reflection.Constructor clientBoundLevelChunkWithLightPacket = Reflection.getConstructor("net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket", Chunk.class, LevelLightEngine.class, BitSet.class, BitSet.class, boolean.class);

    @Override
    public void sendChunk(Player p, int chunkX, int chunkZ) {
        Chunk chunk = (Chunk) getHandle.invoke(p.getWorld().getChunkAt(chunkX, chunkZ), ChunkStatus.n);
        TinyProtocol.instance.sendPacket(p, clientBoundLevelChunkWithLightPacket.invoke(chunk, (LevelLightEngine) getLightEngine.invoke(chunk.r), null, null, true));
    }
}
