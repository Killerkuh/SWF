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

import de.steamwar.bausystem.BauSystem;
import de.steamwar.linkage.Linked;
import de.steamwar.linkage.api.Enable;
import lombok.Getter;
import lombok.ToString;
import net.minecraft.core.BlockPos;
import net.minecraft.locale.Language;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.block.data.AnaloguePowerable;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Powerable;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.block.data.type.Bed;
import org.bukkit.block.data.type.Door;
import org.bukkit.craftbukkit.block.CraftBlockType;
import org.bukkit.craftbukkit.block.data.CraftBlockData;
import org.bukkit.craftbukkit.util.CraftVoxelShape;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.VoxelShape;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@ToString
@Getter
public class BlockBoundingBox {

    @Linked
    public static class Loader implements Enable {

        @Override
        public void enable() {
            long time = System.currentTimeMillis();
            Registry.BLOCK.forEach(blockType -> {
                Block block = CraftBlockType.bukkitToMinecraftNew(blockType);
                Material material = blockType.asMaterial();
                if (!material.isItem()) return;
                if (!material.isBlock()) return;
                if (material == Material.WATER) return;
                if (material == Material.BAMBOO) return;
                if (material == Material.DRIPSTONE_BLOCK) return;
                if (material.getBlastResistance() <= 0.0) return;
                if (material.getBlastResistance() > 9.0) return;

                block.getStateDefinition().getPossibleStates().forEach(blockState -> {
                    VoxelShape voxelShape = new CraftVoxelShape(blockState.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, CollisionContext.empty()));
                    Collection<BoundingBox> boundingBoxes = voxelShape.getBoundingBoxes();
                    if (boundingBoxes.isEmpty()) return;

                    double minX = Double.MAX_VALUE;
                    double minY = Double.MAX_VALUE;
                    double minZ = Double.MAX_VALUE;
                    double maxX = Double.MIN_VALUE;
                    double maxY = Double.MIN_VALUE;
                    double maxZ = Double.MIN_VALUE;
                    for (BoundingBox boundingBox : boundingBoxes) {
                        minX = Math.min(minX, boundingBox.getMinX());
                        minY = Math.min(minY, boundingBox.getMinY());
                        minZ = Math.min(minZ, boundingBox.getMinZ());

                        maxX = Math.max(maxX, boundingBox.getMaxX());
                        maxY = Math.max(maxY, boundingBox.getMaxY());
                        maxZ = Math.max(maxZ, boundingBox.getMaxZ());
                    }

                    // Ignore Full Blocks
                    if (maxX - minX == 1 && maxY - minY == 1 && maxZ - minZ == 1) return;

                    BlockData blockData = CraftBlockData.createData(blockState);
                    if (blockData instanceof Powerable powerable && powerable.isPowered()) return; // No powered blocks!
                    if (blockData instanceof AnaloguePowerable analoguePowerable && analoguePowerable.getPower() > 0) return; // No powered blocks!
                    if (blockData instanceof Door) return; // Doors dont seem to be 2 blocks tall?
                    if (blockData instanceof Bed) return;  // Beds dont seem to be 2 blocks tall?
                    if (blockData instanceof Waterlogged waterlogged && waterlogged.isWaterlogged()) return;

                    String key = material.isItem()
                            ? material.getItemTranslationKey()   // "item.minecraft.diamond" / "block.minecraft.stone"
                            : material.getBlockTranslationKey(); // for block-only materials like WATER

                    new BlockBoundingBox(
                            blockData,
                            boundingBoxes.stream().map(Cuboid::new).collect(Collectors.toList()),
                            material,
                            "§f" + Language.getInstance().getOrDefault(key)
                    );
                });
            });
            BauSystem.getInstance().getLogger().info("Laufbau init > " + (System.currentTimeMillis() - time) + "ms " + elements.size() + " blocks");
            elements.sort(Comparator.<BlockBoundingBox>comparingDouble(value -> value.material.getBlastResistance()).thenComparing(value -> value.name));
        }
    }

    public static List<BlockBoundingBox> elements = new ArrayList<>();

    public BlockData blockData;
    public List<Cuboid> cuboidList;
    private double volume;
    public Material material;
    public String name;

    public BlockBoundingBox(BlockData blockData, List<Cuboid> cuboidList, Material material, String name) {
        this.blockData = blockData;
        this.cuboidList = cuboidList;
        this.material = material;
        this.name = name;
        volume = cuboidList.stream().mapToDouble(Cuboid::volume).sum();

        // Override/Ignore items with worse/better blast resistance
        for (int i = 0; i < elements.size(); i++) {
            BlockBoundingBox other = elements.get(i);
            if (other.cuboidList.equals(cuboidList)) {
                if (other.material.getBlastResistance() < material.getBlastResistance()) {
                    elements.remove(i);
                    break;
                } else {
                    return;
                }
            }
        }
        elements.add(this);
    }

    public double volume() {
        return volume;
    }
}
