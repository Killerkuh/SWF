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

package de.steamwar.techhider;

import de.steamwar.Reflection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.function.BiFunction;

public class ProtocolWrapper21 implements ProtocolWrapper {

    private static final Reflection.Field<SectionPos> multiBlockChangeChunk = Reflection.getField(TechHider.multiBlockChangePacket, SectionPos.class, 0);
    private static final Reflection.Field<short[]> multiBlockChangePos = Reflection.getField(TechHider.multiBlockChangePacket, short[].class, 0);
    private static final Reflection.Field<BlockState[]> multiBlockChangeBlocks = Reflection.getField(TechHider.multiBlockChangePacket, BlockState[].class, 0);

    @Override
    public BiFunction<Player, Object, Object> multiBlockChangeGenerator(TechHider techHider) {
        return (p, packet) -> {
            TechHider.LocationEvaluator locationEvaluator = techHider.getLocationEvaluator();
            SectionPos sectionPos = multiBlockChangeChunk.get(packet);
            int chunkX = sectionPos.x();
            int chunkY = sectionPos.y();
            int chunkZ = sectionPos.z();
            if(locationEvaluator.skipChunkSection(p, chunkX, chunkY, chunkZ))
                return packet;

            packet = TechHider.multiBlockChangeCloner.apply(packet);
            final short[] oldPos = multiBlockChangePos.get(packet);
            final BlockState[] oldBlocks = multiBlockChangeBlocks.get(packet);
            ArrayList<Short> poss = new ArrayList<>(oldPos.length);
            ArrayList<BlockState> blocks = new ArrayList<>(oldPos.length);
            for(int i = 0; i < oldPos.length; i++) {
                short pos = oldPos[i];
                BlockState block = oldBlocks[i];
                switch(locationEvaluator.check(p, 16*chunkX + SectionPos.sectionRelativeX(pos), 16*chunkY + SectionPos.sectionRelativeY(pos), 16*chunkZ + SectionPos.sectionRelativeZ(pos))) {
                    case SKIP:
                        poss.add(pos);
                        blocks.add(block);
                        break;
                    case CHECK:
                        poss.add(pos);
                        blocks.add(techHider.iBlockDataHidden(block) ? (BlockState) techHider.getObfuscationTarget() : block);
                        break;
                    default:
                        break;
                }
            }

            if(blocks.isEmpty())
                return null;

            short[] newPos = new short[poss.size()];
            for(int i = 0; i < newPos.length; i++)
                newPos[i] = poss.get(i);

            multiBlockChangePos.set(packet, newPos);
            multiBlockChangeBlocks.set(packet, blocks.toArray(new BlockState[0]));
            return packet;
        };
    }

    private static final Reflection.Field<BlockEntityType> tileEntityType = Reflection.getField(TechHider.tileEntityDataPacket, BlockEntityType.class, 0);

    @Override
    public boolean unfilteredTileEntityDataAction(Object packet) {
        BlockEntityType type = tileEntityType.get(packet);
        return type != BlockEntityType.SIGN && type != BlockEntityType.HANGING_SIGN;
    }

    @Override
    public String tileEntityDataType(Object packet) {
        return BlockEntityType.getKey(tileEntityType.get(packet)).getPath();
    }

    private static final Reflection.Field<BlockPos> blockBreakPosition = Reflection.getField(ClientboundBlockDestructionPacket.class, BlockPos.class, 0);

    @Override
    public BiFunction<Player, Object, Object> blockBreakHiderGenerator(Class<?> blockBreakPacket, TechHider techHider) {
        return (p, packet) -> techHider.getLocationEvaluator().checkBlockPos(p, blockBreakPosition.get(packet)) == TechHider.State.SKIP ? packet : null;
    }
}
