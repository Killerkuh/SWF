package de.steamwar.entity;

import de.steamwar.Reflection;
import de.steamwar.core.BountifulWrapper;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.EntityType;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

@Getter
public class RBlockDisplay extends RDisplay {

    public static final BlockData DEFAULT_BLOCK = Material.AIR.createBlockData();

    private BlockData block;

    public RBlockDisplay(REntityServer server, Location location) {
        super(server, EntityType.BLOCK_DISPLAY, location);
        this.block = DEFAULT_BLOCK;
        server.addEntity(this);
    }

    @Override
    protected void postSpawn(Consumer<Object> packetSink) {
        super.postSpawn(packetSink);
        sendPacket(packetSink, this::getBlock);
    }

    public void setBlock(BlockData block) {
        this.block = block;
        sendPacket(updatePacketSink, this::getBlock);
    }

    private static final Class<?> iBlockDataClass = Reflection.getClass("net.minecraft.world.level.block.state.BlockState");
    private static final Reflection.Method getState = Reflection.getTypedMethod(Reflection.getClass("org.bukkit.craftbukkit.block.data.CraftBlockData"), "getState", iBlockDataClass);
    private static final Object blockWatcher = BountifulWrapper.impl.getDataWatcherObject(22, iBlockDataClass);
    private void getBlock(boolean ignoreDefault, BiConsumer<Object, Object> packetSink) {
        if (ignoreDefault || !block.getAsString(true).equals(DEFAULT_BLOCK.getAsString(true))) {
            packetSink.accept(blockWatcher, getState.invoke(block));
        }
    }
}
