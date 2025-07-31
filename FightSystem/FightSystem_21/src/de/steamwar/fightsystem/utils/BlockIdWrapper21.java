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

package de.steamwar.fightsystem.utils;

import de.steamwar.Reflection;
import de.steamwar.fightsystem.Config;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.block.CraftBlockState;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.craftbukkit.util.CraftMagicNumbers;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public class BlockIdWrapper21 implements BlockIdWrapper {
    static Int2ObjectMap<ChunkMap.TrackedEntity> tracker;

    static Reflection.Field<Object> chunkMap = Reflection.getField(ServerChunkCache.class, "chunkMap", Object.class);
    static {
        ServerChunkCache chunkCache = ((CraftWorld) Config.world).getHandle().getChunkSource();
        Object map = chunkMap.get(chunkCache);
        Reflection.Field<Int2ObjectMap> eMapField = Reflection.getField(map.getClass(), "entityMap", Int2ObjectMap.class);
        tracker = eMapField.get(map);
    }

    @Override
    public Material idToMaterial(int blockState) {
        return CraftMagicNumbers.getMaterial(net.minecraft.world.level.block.Block.stateById(blockState)).getItemType();
    }

    @Override
    public int blockToId(Block block) {
        return net.minecraft.world.level.block.Block.getId(((CraftBlockState) block.getState()).getHandle());
    }

    @Override
    public void setBlock(World world, int x, int y, int z, int blockState) {
        BlockState blockData = net.minecraft.world.level.block.Block.stateById(blockState);
        ServerLevel level = ((CraftWorld) world).getHandle();
        BlockPos pos = new BlockPos(x, y, z);

        level.removeBlockEntity(pos);
        level.setBlock(pos, blockData, blockState);
        level.getChunkSource().blockChanged(pos);
    }

    @Override
    public void trackEntity(Player player, Entity entity) {
        ChunkMap.TrackedEntity trackedEntity = tracker.get(entity.getEntityId());
        if (trackedEntity != null) {
            trackedEntity.updatePlayer(((CraftPlayer) player).getHandle());
        }
    }

    @Override
    public void untrackEntity(Player player, Entity entity) {
        ChunkMap.TrackedEntity trackedEntity = tracker.get(entity.getEntityId());
        if (trackedEntity != null) {
            trackedEntity.removePlayer(((CraftPlayer) player).getHandle());
        }
    }
}
