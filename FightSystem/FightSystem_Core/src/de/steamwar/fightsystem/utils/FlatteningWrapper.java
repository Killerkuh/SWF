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

import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.block.data.type.Dispenser;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockDataMeta;
import org.bukkit.inventory.meta.ItemMeta;

public class FlatteningWrapper {
    public static final FlatteningWrapper impl = new FlatteningWrapper();

    public DyeColor getSilver() {
        return DyeColor.LIGHT_GRAY;
    }

    public boolean isWater(Block block) {
        if(block.getType() == Material.WATER)
            return true;

        BlockData data = block.getBlockData();
        if(!(data instanceof Waterlogged))
            return false;

        return ((Waterlogged) data).isWaterlogged();
    }

    public boolean removeWater(Block block) {
        Material type = block.getType();
        if(type == Material.WATER || type == Material.LAVA){
            block.setType(Material.AIR);
            return true;
        }

        BlockData data = block.getBlockData();
        if(!(data instanceof Waterlogged))
            return false;

        Waterlogged waterlogged = (Waterlogged) data;
        if(waterlogged.isWaterlogged()){
            block.setType(Material.AIR);
            return true;
        }

        return false;
    }

    public boolean containsBlockMeta(ItemMeta meta) {
        return meta instanceof BlockDataMeta && ((BlockDataMeta)meta).hasBlockData();
    }

    public boolean hasAttributeModifier(ItemStack stack) {
        return stack.hasItemMeta() && stack.getItemMeta() != null && stack.getItemMeta().hasAttributeModifiers();
    }

    public boolean doRecord(BlockPhysicsEvent e) {
        return e.getBlock() == e.getSourceBlock() || e.getChangedType() == Material.AIR;
    }

    public void forceLoadChunk(World world, int cX, int cZ) {
        world.setChunkForceLoaded(cX, cZ, true);
    }

    public boolean checkPistonMoving(Block block) {
        return block.getType() == Material.MOVING_PISTON;
    }

    public boolean isFacingWater(Block dispenser) {
        return dispenser.getRelative(((Dispenser) dispenser.getBlockData()).getFacing()).isLiquid();
    }

    public boolean isCrouching(Player player) {
        return player.getPose() == Pose.SWIMMING;
    }

    public void sendBlockChange(Player player, Block block, Material type) {
        player.sendBlockChange(block.getLocation(), type.createBlockData());
    }
}
