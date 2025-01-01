package de.steamwar.entity;

import com.comphenix.tinyprotocol.Reflection;
import de.steamwar.core.BountifulWrapper;
import de.steamwar.core.Core;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.EntityType;

import java.util.function.Consumer;

@Getter
public class RBlockDisplay extends RDisplay {

    private BlockData block = Material.AIR.createBlockData();

    public RBlockDisplay(REntityServer server, Location location) {
        super(server, EntityType.BLOCK_DISPLAY, location);
    }

    @Override
    protected void postSpawn(Consumer<Object> packetSink) {
        super.postSpawn(packetSink);
        Bukkit.getScheduler().runTaskLater(Core.getInstance(), () -> {
            sendBlock(packetSink);
        }, 0);
    }

    public void setBlock(BlockData block) {
        this.block = block;
        if (Core.getVersion() >= 20) {
            sendBlock(o -> server.updateEntity(this, o));
        }
    }

    private static final Class<?> iBlockDataClass = Reflection.getClass("{nms.world}.level.block.state.IBlockData");
    private static final Reflection.MethodInvoker getState = Reflection.getTypedMethod(Reflection.getClass("{obc}.block.data.CraftBlockData"), "getState", iBlockDataClass);
    private static final Object blockWatcher = BountifulWrapper.impl.getDataWatcherObject(22, iBlockDataClass);
    private void sendBlock(Consumer<Object> packetSink) {
        packetSink.accept(getDataWatcherPacket(blockWatcher, getState.invoke(block)));
    }
}
