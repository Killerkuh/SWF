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

package de.steamwar.bausystem.features.slaves.laufbau;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.bukkit.Registry;
import org.bukkit.craftbukkit.block.CraftBlockType;
import org.bukkit.craftbukkit.util.CraftVoxelShape;
import org.bukkit.util.VoxelShape;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

public class BoundingBoxLoader21 implements BoundingBoxLoader.IBoundingBoxLoader {

    @Override
    public void init() {
        AtomicLong counter = new AtomicLong();
        AtomicReference<VoxelShape> shape = new AtomicReference<>();
        long time = System.currentTimeMillis();
        Registry.BLOCK.forEach(blockType -> {
            Block block = CraftBlockType.bukkitToMinecraftNew(blockType);
            block.getStateDefinition().getPossibleStates().forEach(blockState -> {
                VoxelShape voxelShape = new CraftVoxelShape(blockState.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, CollisionContext.empty()));
                shape.set(voxelShape);
                counter.incrementAndGet();
                // System.out.println(blockState + ": " + voxelShape);
            });
        });
        System.out.println(System.currentTimeMillis() - time + "ms " + shape.get() + " " + counter.get());
    }
}
