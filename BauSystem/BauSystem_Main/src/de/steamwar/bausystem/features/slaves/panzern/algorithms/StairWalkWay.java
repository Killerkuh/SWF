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
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Stairs;

import java.util.Map;
import java.util.Set;

@Linked
public class StairWalkWay implements PanzernAlgorithm {

    @Override
    public PanzernResult check(Block source, Map<BlockFace, Block> adjacent, Set<Material> adjacentMaterials) {
        if (adjacent.containsKey(BlockFace.DOWN) && stairCheck(adjacent.get(BlockFace.DOWN))) {
            return PanzernResult.EMPTY;
        }
        if (stairCheck(source.getRelative(0, -2, 0))) {
            return PanzernResult.EMPTY;
        }
        for (BlockFace blockFace : HORIZONTAL_FACES) {
            Block current = source.getRelative(blockFace.getModX(), -2, blockFace.getModZ());
            if (stairCheck(current)) {
                if (((Stairs) current.getBlockData()).getFacing() == blockFace) {
                    return PanzernResult.EMPTY;
                }
            }
        }
        return PanzernResult.DEFAULT;
    }

    private boolean stairCheck(Block block) {
        if (block.getBlockData() instanceof Stairs) {
            return ((Stairs) block.getBlockData()).getHalf() == Bisected.Half.BOTTOM;
        }
        return false;
    }
}
