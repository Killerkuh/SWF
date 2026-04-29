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

package de.steamwar.schematicsystem.autocheck;

import com.sk89q.jnbt.CompoundTag;
import com.sk89q.worldedit.entity.Entity;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.world.block.BaseBlock;
import de.steamwar.core.Core;
import de.steamwar.schematicsystem.autocheck.AutoChecker.InventoryScanResult;
import de.steamwar.sql.GameModeConfig;
import de.steamwar.sql.SchematicType;
import org.bukkit.Material;

import java.util.*;
import java.util.stream.Collectors;

public class AutoChecker15 implements AutoChecker.IAutoChecker {

    public AutoChecker.BlockScanResult scan(Clipboard clipboard) {
        AutoChecker.BlockScanResult result = new AutoChecker.BlockScanResult();
        BlockVector3 min = clipboard.getMinimumPoint();
        BlockVector3 max = clipboard.getMaximumPoint();
        for(int x = min.getBlockX(); x <= max.getBlockX(); x++){
            for(int y = min.getBlockY(); y <= max.getBlockY(); y++) {
                for (int z = min.getBlockZ(); z <= max.getBlockZ(); z++) {
                    final BaseBlock block = clipboard.getFullBlock(BlockVector3.at(x, y, z));
                    final Material material = Material.matchMaterial(block.getBlockType().getId());
                    if(material == null) {
                        continue;
                    }

                    result.getBlockCounts().merge(material, 1, Integer::sum);

                    if(AutoCheckerItems.impl.getInventoryMaterials().contains(material)) {
                       InventoryScanResult inventoryResult = checkInventory(result, block, material, new BlockPos(x, y, z));
                       result.getInventoryScans().put(new BlockPos(x, y, z), inventoryResult);
                    }

                    if(x == min.getBlockX() || x == max.getBlockX() || y == max.getBlockY() || z == min.getBlockZ() || z == max.getBlockZ()) {
                        result.getDesignBlocks().computeIfAbsent(material, m -> new ArrayList<>()).add(new BlockPos(x, y, z));
                    }
                }
            }
        }
        return result;
    }

    private InventoryScanResult checkInventory(AutoChecker.BlockScanResult result, BaseBlock block, Material material, BlockPos pos) {
        CompoundTag nbt = block.getNbtData();
        if(nbt == null) {
            result.getDefunctNbt().add(pos);
            return null;
        }


        if(material == Material.JUKEBOX && nbt.getValue().containsKey("RecordItem")){
            result.getRecords().add(pos);
            return null;
        }

        List<CompoundTag> items = nbt.getList("Items", CompoundTag.class);
        if(items.isEmpty())
            return null; //Leeres Inventar

        Map<Material, Integer> inventoryItemCounts = new HashMap<>();
        for(CompoundTag item : items){
            if(!item.containsKey("id")){
                result.getDefunctNbt().add(pos);
                continue;
            }

            Material itemType = Material.matchMaterial(item.getString("id"));
            if(itemType == null) //Leere Slots
                continue;

        
                

            if (item.containsKey("tag")) {
                result.getForbiddenNbt().computeIfAbsent(pos, blockVector3 -> new HashSet<>()).add(itemType);
            }
            else {
                int count = Core.getVersion() >= 21 ? item.getInt("count") : item.getByte("Count");
                inventoryItemCounts.merge(itemType, count, Integer::sum);
            }
        }
        return new InventoryScanResult(material, inventoryItemCounts);
    }

    @Override
    public AutoCheckerResult check(Clipboard clipboard, GameModeConfig<Material, String> type) {
        return AutoCheckerResult.builder()
                .type(type)
                .height(clipboard.getDimensions().getBlockY())
                .width(clipboard.getDimensions().getBlockX())
                .depth(clipboard.getDimensions().getBlockZ())
                .blockScanResult(scan(clipboard))
                .entities(clipboard.getEntities().stream().map(Entity::getLocation).map(blockVector3 -> new BlockPos(blockVector3.getBlockX(), blockVector3.getBlockY(), blockVector3.getBlockZ())).collect(Collectors.toList()))
                .build();
    }

    @Override
    public AutoCheckerResult sizeCheck(Clipboard clipboard, GameModeConfig<Material, String> type) {
        return AutoCheckerResult.builder()
                .type(type)
                .height(clipboard.getDimensions().getBlockY())
                .width(clipboard.getDimensions().getBlockX())
                .depth(clipboard.getDimensions().getBlockZ())
                .build();
    }
}
