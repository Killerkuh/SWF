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
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.ints.Int2IntArrayMap;
import it.unimi.dsi.fastutil.ints.Int2IntMap;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import lombok.Getter;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.SimpleBitStorage;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.bukkit.craftbukkit.util.CraftMagicNumbers;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.function.BiFunction;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;


public abstract class ChunkHider {
    private static final UnaryOperator<Object> chunkPacketShallowCloner = ProtocolUtils.shallowCloneGenerator(ClientboundLevelChunkWithLightPacket.class);
    private static final UnaryOperator<Object> chunkDataShallowCloner = ProtocolUtils.shallowCloneGenerator(ClientboundLevelChunkPacketData.class);

    private static final Reflection.Field<ClientboundLevelChunkPacketData> levelChunkPacketDataField = Reflection.getField(ClientboundLevelChunkWithLightPacket.class, ClientboundLevelChunkPacketData.class, 0);

    private static final Reflection.Field<byte[]> chunkBlockDataField = Reflection.getField(ClientboundLevelChunkPacketData.class, byte[].class, 0);
    private static final Reflection.Field<List> chunkBlockEntitiesDataField = Reflection.getField(ClientboundLevelChunkPacketData.class, List.class, 0);

    private final int SECTION_SPAN_SIZE = 16;
    private final byte BIT_PER_BLOCK_INDIRECTION_LIMIT = 8;
    private final byte BIT_PER_BIOME_INDIRECTION_LIMIT = 3;

    private final int BLOCKS_PER_SECTION = 4096;
    private final int BIOMES_PER_SECTION = 64;

    private final byte BITS_PER_LONG = 64;

    private final int blockIdUsedForHiding = 121;

    public ChunkHider(Block blockUsedForObfuscation) {
        // blockIdUsedForHiding =  Block.BLOCK_STATE_REGISTRY.getId(blockUsedForObfuscation.defaultBlockState());
    }

    private long[] readSectionDataFromBuffer(ByteBuf dataSource, short bitsPerEntry, int entryCount) {
        int entriesPerLong =  BITS_PER_LONG / bitsPerEntry;
        int dataLengthAsLongCount = (entryCount + entriesPerLong - 1) / entriesPerLong;

        long[] dataArray = new long[dataLengthAsLongCount];

        for(int i = 0; i < dataLengthAsLongCount; i++){
            dataArray[i] = dataSource.readLong();
        }

        return dataArray;
    }

    public ClientboundLevelChunkWithLightPacket processLevelChunkWithLightPacket(Player player, ClientboundLevelChunkWithLightPacket packet) {
        int chunkX = packet.getX();
        int chunkZ = packet.getZ();
        ClientboundLevelChunkPacketData chunkData = packet.getChunkData();

        ByteBuf in = Unpooled.wrappedBuffer(chunkData.getReadBuffer());
        ByteBuf out = Unpooled.buffer(in.readableBytes() + 64);

        int worldMinHeight = player.getWorld().getMinHeight();
        int worldMaxHeight = player.getWorld().getMaxHeight();

        for (int yOffset = worldMinHeight; yOffset < worldMaxHeight; yOffset += SECTION_SPAN_SIZE) {
            short blockCount = in.readShort();

            byte bitsPerBlock = in.readByte();

            if(bitsPerBlock == 0) {
                int sectionBlockId = ProtocolUtils.readVarInt(in);

                out.writeShort(blockCount);
                out.writeByte(bitsPerBlock);
                ProtocolUtils.writeVarInt(out, sectionBlockId);
            }
            else if (bitsPerBlock <= BIT_PER_BLOCK_INDIRECTION_LIMIT) {
                int palletLength = ProtocolUtils.readVarInt(in);
                int[] pallet = ProtocolUtils.readVarIntArray(in, palletLength);

                System.out.println(Arrays.toString(pallet));

                long[] rawData = readSectionDataFromBuffer(in, bitsPerBlock,  BLOCKS_PER_SECTION);
                SimpleBitStorage data = new SimpleBitStorage(bitsPerBlock, BLOCKS_PER_SECTION, rawData);

                int[] resolvedData = new int[BLOCKS_PER_SECTION];
                for(int i = 0; i < BLOCKS_PER_SECTION; i++){
                    int palletReference = data.get(i);
                    resolvedData[i] = pallet[palletReference];
                }

                int[] obfuscatedData = new int[BLOCKS_PER_SECTION];
                for (int sectionY = 0; sectionY < 16; sectionY++) {
                    for (int sectionZ = 0; sectionZ < 16; sectionZ++) {
                        for (int sectionX = 0; sectionX < 16; sectionX++) {
                            int blockDataIndex = (((sectionY * 16) + sectionZ) * 16) + sectionX;

                            int worldX = sectionX * chunkX;
                            int worldY = sectionY * yOffset;
                            int worldZ = sectionZ * chunkZ;

                            int blockId = resolvedData[blockDataIndex];
                            System.out.println("DEV - " + blockId);
                            Block block =  BuiltInRegistries.BLOCK.get(blockId).get().value();

                            if(isPlayerPrivilegedToAccessPosition(player, worldX, worldY, worldZ) && isPlayerPrivilegedToAccessBlock(player, worldX, worldY, worldZ, block)) {
                                obfuscatedData[blockDataIndex] = blockId;
                            }
                            else {
                                obfuscatedData[blockDataIndex] = blockIdUsedForHiding;
                            }
                        }
                    }
                }

                Int2IntMap blockIdToPalletIndex = new Int2IntOpenHashMap();
                int[] newPallet = new int[palletLength];
                int runningIndex = 0;

                for(int blockId : obfuscatedData) {
                    if(!blockIdToPalletIndex.containsKey(blockId)) {
                        newPallet[runningIndex] = blockId;
                        blockIdToPalletIndex.put(blockId, runningIndex);
                        runningIndex++;
                    }
                }

                SimpleBitStorage reEncodedData = new SimpleBitStorage(bitsPerBlock, BLOCKS_PER_SECTION, new long[rawData.length]);
                for(int i = 0; i < obfuscatedData.length; i++) {
                    int blockId = obfuscatedData[i];
                    int palletReference = blockIdToPalletIndex.get(blockId);

                    reEncodedData.set(i, palletReference);
                }

                out.writeByte(blockCount);
                out.writeByte(bitsPerBlock);
                ProtocolUtils.writeVarInt(out, palletLength);
                ProtocolUtils.writeVarIntArray(out, pallet);
                for(long rawDataSegment : reEncodedData.getRaw()) {
                    out.writeLong(rawDataSegment);
                }
            }
            else {
                long[] rawData = readSectionDataFromBuffer(in, bitsPerBlock,  BLOCKS_PER_SECTION);
                SimpleBitStorage data = new SimpleBitStorage(bitsPerBlock, BLOCKS_PER_SECTION, rawData);

                int[] resolvedData = new int[BLOCKS_PER_SECTION];
                for(int i = 0; i < BLOCKS_PER_SECTION; i++){
                    resolvedData[i] = data.get(i);
                }

                int[] obfuscatedData = new int[BLOCKS_PER_SECTION];
                for (int sectionY = 0; sectionY < 16; sectionY++) {
                    for (int sectionZ = 0; sectionZ < 16; sectionZ++) {
                        for (int sectionX = 0; sectionX < 16; sectionX++) {
                            int blockDataIndex = (((sectionY * 16) + sectionZ) * 16) + sectionX;

                            int worldX = sectionX * chunkX;
                            int worldY = sectionY * yOffset;
                            int worldZ = sectionZ * chunkZ;

                            int blockId = resolvedData[blockDataIndex];
                            Block block =  BuiltInRegistries.BLOCK.get(blockId).get().value();

                            if(isPlayerPrivilegedToAccessPosition(player, worldX, worldY, worldZ) && isPlayerPrivilegedToAccessBlock(player, worldX, worldY, worldZ, block)) {
                                obfuscatedData[blockDataIndex] = blockId;
                            }
                            else {
                                obfuscatedData[blockDataIndex] = blockIdUsedForHiding;
                            }
                        }
                    }
                }

                SimpleBitStorage reEncodedData = new SimpleBitStorage(bitsPerBlock, BLOCKS_PER_SECTION, new long[rawData.length]);
                for(int i = 0; i < obfuscatedData.length; i++) {
                    int blockId = obfuscatedData[i];

                    reEncodedData.set(i, blockId);
                }

                out.writeByte(blockCount);
                out.writeByte(bitsPerBlock);
                for(long rawDataSegment : reEncodedData.getRaw()) {
                    out.writeLong(rawDataSegment);
                }
            }

            copyOverSectionBiomeData(in, out);
        }

        if (in.readableBytes() != 0) {
            return null;
        }

        byte[] data = new byte[out.readableBytes()];
        out.readBytes(data);

        List<Object> blockEntities = chunkBlockEntitiesDataField.get(chunkData);
        List<Object> filteredBlockEntities = filterBlockEntities(player, blockEntities);

        return buildNewChunkPacket(packet, data, filteredBlockEntities);

    }

    public abstract boolean isPlayerPrivilegedToAccessPosition(Player p, int blockX, int blockY, int blockZ);
    public abstract boolean isPlayerPrivilegedToAccessBlock(Player p, int blockX, int blockY, int blockZ, Block block);
    public abstract boolean isPlayerPrivilegedToAccessBlockEntity(Player p, int blockX, int blockY, int blockZ, BlockEntityType<?> type);

    private ClientboundLevelChunkWithLightPacket buildNewChunkPacket(ClientboundLevelChunkWithLightPacket originalPacket, byte[] newBlockDataBuffer, List<Object> newBlockEntities) {
        ClientboundLevelChunkWithLightPacket clonedPacket = (ClientboundLevelChunkWithLightPacket) chunkPacketShallowCloner.apply(originalPacket);
        ClientboundLevelChunkPacketData clonedPacketChunkData = (ClientboundLevelChunkPacketData) chunkDataShallowCloner.apply(originalPacket.getChunkData());

        chunkBlockDataField.set(clonedPacketChunkData, newBlockDataBuffer);
        chunkBlockEntitiesDataField.set(clonedPacketChunkData, newBlockEntities);

        levelChunkPacketDataField.set(clonedPacket, clonedPacketChunkData);

        return  clonedPacket;
    }


    private static final Class<?> blockEntitiyInfoClass = Reflection.getClass("net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData$BlockEntityInfo");

    private static final Reflection.Field<BlockEntityType> blockEntityInfoTypeField = Reflection.getField(blockEntitiyInfoClass, BlockEntityType.class, 0);
    private static final Reflection.Field<Integer> packedXZField = Reflection.getField(blockEntitiyInfoClass, int.class, 0);
    private static final Reflection.Field<Integer> yField = Reflection.getField(blockEntitiyInfoClass, int.class, 1);
    private List<Object> filterBlockEntities(Player player, List<Object> blockEntities) {
        return blockEntities.stream()
                .filter((blockEntityInfo) -> {
                    BlockEntityType<?> type = blockEntityInfoTypeField.get(blockEntityInfo);

                    int packedXZ = packedXZField.get(blockEntityInfo);

                    int y = yField.get(blockEntityInfo);
                    int x = SectionPos.sectionRelativeX((short) packedXZ);
                    int z = SectionPos.sectionRelativeZ((short) packedXZ);

                    return isPlayerPrivilegedToAccessPosition(player, x, y, z) && isPlayerPrivilegedToAccessBlockEntity(player, x, y, z, type);
                }).toList();
    }

    private void copyOverSectionBiomeData(ByteBuf oldData, ByteBuf newData){
        short bitsPerBiome = oldData.readShort();
        newData.writeShort(bitsPerBiome);
        System.out.println(bitsPerBiome);
        if(bitsPerBiome == 0) {
            int sectionBiomeId = ProtocolUtils.readVarInt(oldData);
            ProtocolUtils.writeVarInt(newData, sectionBiomeId);
        }
        else if(bitsPerBiome <= BIT_PER_BIOME_INDIRECTION_LIMIT) {
            int palletLength = ProtocolUtils.readVarInt(oldData);
            ProtocolUtils.writeVarInt(newData, palletLength);

            for(int i = 0; i < palletLength; i++) {
                int palletEntry = ProtocolUtils.readVarInt(oldData);
                ProtocolUtils.writeVarInt(newData, palletEntry);
            }

            long[] rawData = readSectionDataFromBuffer(oldData, bitsPerBiome,  BIOMES_PER_SECTION);
            for(long rawDataSegment : rawData ) {
                newData.writeLong(rawDataSegment);
            }
        }
        else {
            long[] rawData = readSectionDataFromBuffer(oldData, bitsPerBiome,  BIOMES_PER_SECTION);
            for(long rawDataSegment : rawData ) {
                newData.writeLong(rawDataSegment);
            }
        }

    }
}
