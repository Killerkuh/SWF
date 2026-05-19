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
    private final int BLOCKS_PER_SECTION = 4096;

    private final byte BITS_PER_LONG = 64;

    private long[] readSectionDataFromBuffer(ByteBuf dataSource, byte bitsPerEntry, int entryCount) {
        int entriesPerLong =  BITS_PER_LONG / bitsPerEntry;
        int dataLengthAsLongCount = (entryCount + entriesPerLong - 1) / entriesPerLong;

        long[] dataArray = new long[dataLengthAsLongCount];

        for(int i = 0; i < dataLengthAsLongCount; i++){
            dataArray[i] = dataSource.readLong();
        }

        return dataArray;
    }

    public ClientboundLevelChunkWithLightPacket chunkHiderGenerator(Player player, ClientboundLevelChunkWithLightPacket packet) {
        int chunkX = packet.getX();
        int chunkZ = packet.getZ();
        ClientboundLevelChunkPacketData chunkData = packet.getChunkData();

        ByteBuf in = Unpooled.wrappedBuffer(chunkData.getReadBuffer());
        ByteBuf out = Unpooled.buffer(in.readableBytes() + 64);

        int worldMinHeight = player.getWorld().getMinHeight();
        int worldMaxHeight = player.getWorld().getMaxHeight();

        for (int yOffset = worldMinHeight; yOffset < worldMaxHeight; yOffset += SECTION_SPAN_SIZE) {
            // TODO make configurable
            int blockIdUsedForHiding = 121;

            short blockCount = in.readShort();

            byte bitsPerBlock = in.readByte();

            if(bitsPerBlock == 0) {
                int sectionBlockId = ProtocolUtils.readVarInt(in);
            }
            else if (bitsPerBlock <= BIT_PER_BLOCK_INDIRECTION_LIMIT) {
                int palletLength = ProtocolUtils.readVarInt(in);
                int[] pallet = ProtocolUtils.readVarIntArray(in, palletLength);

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
    private static final Reflection.Field<Integer> packedXZField = Reflection.getField(blockEntitiyInfoClass, Integer.class, 0);
    private static final Reflection.Field<Integer> yField = Reflection.getField(blockEntitiyInfoClass, Integer.class, 1);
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

    private void biomes(SectionHider section) {
        section.copyBitsPerBlock();
        if (section.getBitsPerBlock() == 0) {
            section.copyVarInt();
        } else if (section.getBitsPerBlock() < 6) {
            section.skipPalette();
            section.skipNewDataArray(64);
        } else {
            // Direct (global) biome IDs – no palette present
            section.skipNewDataArray(64);
        }
    }

    @Getter
    class SectionHider {
        private final Player player;
        private final ByteBuf in;
        private final ByteBuf out;

        private final int chunkX;
        private final int chunkY;
        private final int chunkZ;
        private final int offsetX;
        private final int offsetY;
        private final int offsetZ;


        private boolean paletted;
        private int bitsPerBlock;
        private int blockCount;
        private int air;
        private int target;
        private Set<Integer> blockIdsToObfuscate;
        private final int blockIdToObfuscateTo;

        public SectionHider(Player player, ByteBuf in, ByteBuf out, int chunkX, int chunkY, int chunkZ) {
            this.player = player;
            this.in = in;
            this.out = out;
            this.chunkX = chunkX;
            this.chunkY = chunkY;
            this.chunkZ = chunkZ;
            this.offsetX = 16 * chunkX;
            this.offsetY = 16 * chunkY;
            this.offsetZ = 16 * chunkZ;
            this.skipSection = techHider.getLocationEvaluator().skipChunkSection(player, chunkX, chunkY, chunkZ);

            this.paletted = false;
            this.bitsPerBlock = 0;
            this.air = TechHider.AIR_ID;
            this.target = techHider.getObfuscationTargetId();
            this.obfuscate = techHider.getObfuscateIds();
        }

        public boolean blockPrecise() {
            return techHider.getLocationEvaluator().blockPrecise(player, chunkX, chunkY, chunkZ);
        }

        public TechHider.State test(int x, int y, int z) {
            return techHider.getLocationEvaluator().check(player, offsetX + x, offsetY + y, offsetZ + z);
        }

        public void copyBlockCount() {
            this.blockCount = in.readShort();
            out.writeShort(blockCount);
        }

        public void copyBitsPerBlock() {
            bitsPerBlock = in.readByte();
            out.writeByte(bitsPerBlock);
        }

        public int copyVarInt() {
            int value = ProtocolUtils.readVarInt(in);
            ProtocolUtils.writeVarInt(out, value);
            return value;
        }

        public void skipPalette() {
            int paletteLength = copyVarInt();
            for (int i = 0; i < paletteLength; i++) {
                copyVarInt();
            }
        }

        public void processPalette() {
            int paletteLength = copyVarInt();
            if (paletteLength == 0) return;

            paletted = true;
            air = 0;
            target = 0;

            for (int i = 0; i < paletteLength; i++) {
                int entry = ProtocolUtils.readVarInt(in);
                if (obfuscate.contains(entry)) {
                    entry = techHider.getObfuscationTargetId();
                }

                if (entry == TechHider.AIR_ID) {
                    air = i;
                } else if (entry == techHider.getObfuscationTargetId()) {
                    target = i;
                }

                ProtocolUtils.writeVarInt(out, entry);
            }
            blockIdsToObfuscate = Collections.emptySet();
        }

        public void skipDataArray() {
            int dataArrayLength = copyVarInt();
            out.writeBytes(in, dataArrayLength * 8);
        }

        public void skipNewDataArray(int entries) {
            if (bitsPerBlock == 0) {
                return;
            }

            char valuesPerLong = (char) (64 / bitsPerBlock);
            int i1 = (entries + valuesPerLong - 1) / valuesPerLong;
            out.writeBytes(in, i1 * Long.BYTES);
        }

        public long[] readDataArray() {
            long[] array = new long[copyVarInt()];
            for (int i = 0; i < array.length; i++) {
                array[i] = in.readLong();
            }

            return array;
        }

        public long[] readNewDataArray(int entries) {
            if (bitsPerBlock == 0) {
                return new long[entries];
            }

            char valuesPerLong = (char) (64 / bitsPerBlock);
            int i1 = (entries + valuesPerLong - 1) / valuesPerLong;
            long[] array = new long[i1];
            for (int i = 0; i < i1; i++) {
                array[i] = in.readLong();
            }

            return array;
        }

        public void writeDataArray(long[] array) {
            for (long l : array) {
                out.writeLong(l);
            }
        }
    }
}
