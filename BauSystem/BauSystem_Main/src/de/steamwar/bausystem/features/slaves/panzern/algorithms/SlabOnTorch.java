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

package de.steamwar.bausystem.features.slaves.panzern.algorithms;

import de.steamwar.bausystem.features.slaves.panzern.PanzernAlgorithm;
import de.steamwar.bausystem.features.slaves.panzern.PanzernResult;
import de.steamwar.linkage.Linked;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.AnaloguePowerable;
import org.bukkit.block.data.Powerable;

import java.util.Map;
import java.util.Set;

@Linked
public class SlabOnTorch implements PanzernAlgorithm {

    @Override
    public PanzernResult check(Block source, Map<BlockFace, Block> adjacent, Set<Material> adjacentMaterials) {
        boolean hasRedstone = false;
        for (BlockFace blockFace : HORIZONTAL_FACES) {
            if (!adjacent.containsKey(blockFace)) {
                continue;
            }
            Block block = adjacent.get(blockFace);
            if (block.getType() == Material.OBSERVER) {
                continue;
            }
            if (block.getBlockData() instanceof Powerable) {
                hasRedstone = true;
            }
            if (block.getBlockData() instanceof AnaloguePowerable) {
                hasRedstone = true;
            }
            if (block.getType() == Material.TNT) {
                hasRedstone = true;
            }
        }
        if (hasRedstone && adjacent.containsKey(BlockFace.DOWN) && (adjacent.get(BlockFace.DOWN).getType() == Material.REDSTONE_WALL_TORCH || adjacent.get(BlockFace.DOWN).getType() == Material.REDSTONE_TORCH)) {
            return PanzernResult.SLAB;
        }
        return PanzernResult.DEFAULT;
    }
}
