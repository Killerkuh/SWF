package de.steamwar.techhider;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import com.comphenix.tinyprotocol.TinyProtocol;

import de.steamwar.Reflection;
import de.steamwar.techhider.ChunkHider.SectionHider;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ClientboundCustomReportDetailsPacket;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.common.ClientboundResourcePackPopPacket;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import net.minecraft.network.protocol.common.ClientboundServerLinksPacket;
import net.minecraft.network.protocol.common.ClientboundStoreCookiePacket;
import net.minecraft.network.protocol.common.ClientboundTransferPacket;
import net.minecraft.network.protocol.configuration.ClientboundFinishConfigurationPacket;
import net.minecraft.network.protocol.configuration.ClientboundRegistryDataPacket;
import net.minecraft.network.protocol.configuration.ClientboundUpdateEnabledFeaturesPacket;
import net.minecraft.network.protocol.cookie.ClientboundCookieRequestPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBossEventPacket;
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundCommandSuggestionsPacket;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import net.minecraft.network.protocol.game.ClientboundDisguisedChatPacket;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundServerDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetDefaultSpawnPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.network.protocol.login.ClientboundCustomQueryPacket;
import net.minecraft.network.protocol.login.ClientboundHelloPacket;
import net.minecraft.network.protocol.login.ClientboundLoginCompressionPacket;
import net.minecraft.network.protocol.login.ClientboundLoginDisconnectPacket;
import net.minecraft.network.protocol.login.ClientboundLoginFinishedPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The TechHider follows the default-deny security principle,
 * any packet must be explicitly whitelisted or processed in a
 * way that is also compliant with the principle of default-deny.
 */
public class TechHider {
    private final Set<Class<? extends Packet<? extends PacketListener>>> bypassingPackets;
    private final Map<Class<? extends Packet<? extends PacketListener>>, BiFunction<Player, Packet<? extends PacketListener>, Packet<? extends PacketListener>>> packetProcessors;
    private final TinyProtocol interceptor;
    private final Set<Integer> blockIdsToObfuscate;
    private final Set<String> blockEntitiesToHide;
    private final BlockState blockToObfuscateTo;

    public TechHider(Plugin plugin, Set<Integer> blockIdsToObfuscate, BlockState blockToObfuscateTo, Set<String> blockEntitiesToHide) {
        this.blockIdsToObfuscate = blockIdsToObfuscate;
        this.blockToObfuscateTo = blockToObfuscateTo;
        this.blockEntitiesToHide = blockEntitiesToHide;
        this.bypassingPackets = Set.of(
                // --- 5.1.x Login Protocol ---
                ClientboundLoginDisconnectPacket.class, // 5.1.1 Disconnect
                ClientboundHelloPacket.class,           // 5.1.2 Encryption Request
                ClientboundLoginFinishedPacket.class,    // 5.1.3 Login Success
                ClientboundLoginCompressionPacket.class, // 5.1.4 Set Compression
                ClientboundCustomQueryPacket.class,      // 5.1.5 Login Plugin Request
                ClientboundCookieRequestPacket.class,   // 5.1.6 Cookie Request

                // --- 6.1.x Configuration Protocol ---            
                ClientboundCustomPayloadPacket.class, // 6.1.2 Clientbound Plugin Message
                ClientboundFinishConfigurationPacket.class, // 6.1.4 Finish Configuration
                ClientboundKeepAlivePacket.class, // 6.1.5 Clientbound Keep Alive
                ClientboundPingPacket.class,      // 6.1.6 Ping
                ClientboundRegistryDataPacket.class, // 6.1.8 Registry Data
                ClientboundResourcePackPopPacket.class, // 6.1.9 Remove Resource Pack
                ClientboundResourcePackPushPacket.class, // 6.1.10 Add Resource Pack
                ClientboundStoreCookiePacket.class, // 6.1.11 Store Cookie
                ClientboundTransferPacket.class,  // 6.1.12 Transfer
                ClientboundUpdateEnabledFeaturesPacket.class, // 6.1.13 Feature Flags
                ClientboundCustomReportDetailsPacket.class, // 6.1.16 Custom Report Details
                ClientboundServerLinksPacket.class, // 6.1.17 Server Links
                ClientboundSystemChatPacket.class, // 6.1.18/19 Dialogs are often handled via System Chat or Custom Payloads
                ClientboundServerDataPacket.class  // 6.1.20 Code of Conduct is usually in Server Data
        );

        BiFunction<Player, Packet<? extends PacketListener>, Packet<? extends PacketListener>> tossPacket = (p, packet) -> null;

        this.packetProcessors = Map.of(
                ClientboundBlockEventPacket.class,
                (p, packet) -> processBlockEventPacket(p, (ClientboundBlockEventPacket) packet),
                ClientboundBlockUpdatePacket.class,
                (p, packet) -> processBlockUpdatePacket(p, (ClientboundBlockUpdatePacket) packet),
                ClientboundBlockEntityDataPacket.class,
                (p, packet) -> processBlockEntityDataPacket(p, (ClientboundBlockEntityDataPacket) packet),
                ClientboundSectionBlocksUpdatePacket.class,
                (p, packet) -> processSectionUpdate(p, (ClientboundSectionBlocksUpdatePacket) packet),
                ClientboundLevelChunkWithLightPacket.class,
                (p, packet) -> processChunkWithLight(p, (ClientboundLevelChunkWithLightPacket) packet)
        );

        this.interceptor = new TinyProtocol(plugin) {
            @Override
            public Object onPacketOutAsync(Player receiver, Channel channel, Object packet) {
                if (bypassingPackets.stream().anyMatch(clazz -> clazz.isInstance(packet))) {
                    return packet;
                } else if (packetProcessors.containsKey(packet.getClass())) {
                    return packetProcessors.get(packet.getClass()).apply(receiver, (Packet<? extends PacketListener>) packet);
                } else {
                    return null;
                }

            }
        };
    }

    private ClientboundBlockEventPacket processBlockEventPacket(Player player, ClientboundBlockEventPacket packet) {
        BlockPos blockPos = packet.getPos();

        if (isPlayerPrivilegedToAccessBlockPos(player, blockPos.getX(), blockPos.getY(), blockPos.getZ())) {
            return packet;
        } else {
            return null;
        }
    }

    private ClientboundBlockUpdatePacket processBlockUpdatePacket(Player player, ClientboundBlockUpdatePacket packet) {
        BlockPos blockPos = packet.getPos();
        int id = BlockIds.impl.getCombinedId(packet.getBlockState());

        if(isPlayerPrivilegedToAccessBlockPos(player, blockPos.getX(), blockPos.getY(), blockPos.getZ())) {
            return packet;
        }
        else if (blockIdsToObfuscate.contains(id)) {
            ClientboundBlockUpdatePacket modifiedPacket = new ClientboundBlockUpdatePacket(packet.getPos(), blockToObfuscateTo);
            return modifiedPacket;
        } else {
            return packet;
        }
    }

    private ClientboundBlockEntityDataPacket processBlockEntityDataPacket(Player p, ClientboundBlockEntityDataPacket packet) {
        BlockPos blockPos = packet.getPos();

        if (isPlayerPrivilegedToAccessBlockPos(p, blockPos.getX(), blockPos.getY(), blockPos.getZ())) {
            return packet;
        } else if (ProtocolWrapper.impl.unfilteredTileEntityDataAction(packet)) {
            return packet;
        } else {
            return null;
        }
    }

    private final Reflection.Field<SectionPos> sectionPosField = Reflection.getField(ClientboundSectionBlocksUpdatePacket.class, SectionPos.class, 0);
    private final  Reflection.Field<short[]> oldPosField = Reflection.getField(ClientboundSectionBlocksUpdatePacket.class, short[].class, 0);
    private final  Reflection.Field<BlockState[]> oldStatesField = Reflection.getField(ClientboundSectionBlocksUpdatePacket.class, BlockState[].class, 0);
    private ClientboundSectionBlocksUpdatePacket processSectionUpdate(Player p, ClientboundSectionBlocksUpdatePacket packet) {
        SectionPos sectionPos = sectionPosField.get(packet);
        short[] oldPos = oldPosField.get(packet);
        BlockState[] oldStates = oldStatesField.get(packet);

        boolean modified = false;
        List<Short> filteredPos = new ArrayList<>(oldPos.length);
        List<BlockState> filteredStates = new ArrayList<>(oldStates.length);

        for (int i = 0; i < oldPos.length; i++) {
            short posShort = oldPos[i];
            BlockState state = oldStates[i];

            int worldX = sectionPos.relativeToBlockX(posShort);
            int worldY = sectionPos.relativeToBlockY(posShort);
            int worldZ = sectionPos.relativeToBlockZ(posShort);

            BlockPos pos = new BlockPos(worldX, worldY, worldZ);

            if (isPlayerPrivilegedToAccessBlockPos(p, pos.getX(), pos.getY(), pos.getZ())) {
                filteredPos.add(posShort);
                filteredStates.add(state);
            } else {
                int id = Block.getId(state);
                if (blockIdsToObfuscate.contains(id)) {
                    filteredPos.add(posShort);
                    filteredStates.add(blockToObfuscateTo);
                    modified = true;
                } else {
                    filteredPos.add(posShort);
                    filteredStates.add(state);
                }
            }
        }

        if (filteredStates.isEmpty()) {
            return null;
        }
        if (!modified) {
            return packet;
        }


        short[] newPos = new short[filteredPos.size()];
        for (int i = 0; i < newPos.length; i++) {
            newPos[i] = filteredPos.get(i);
        }

        BlockState[] newStates = filteredStates.toArray(new BlockState[0]);

        return new ClientboundSectionBlocksUpdatePacket(
                sectionPos,
                it.unimi.dsi.fastutil.shorts.ShortSets
                        .unmodifiable(new it.unimi.dsi.fastutil.shorts.ShortArraySet(newPos)),
                newStates);
    }

    private final ChunkHider chunkHider = new ChunkHider();
    private  ClientboundLevelChunkWithLightPacket  processChunkWithLight(Player p, ClientboundLevelChunkWithLightPacket packet) {
        return chunkHider.processLevelChunkWithLightPacket(p, blockEntitiesToHide,  this::isPlayerPrivilegedToAccessBlockPos,blockToObfuscateTo, blockIdsToObfuscate, packet);
    }

    private boolean isPlayerPrivilegedToAccessBlockPos(Player p, int blockX, int blockY, int blockZ) {
        return false;
    }

}
