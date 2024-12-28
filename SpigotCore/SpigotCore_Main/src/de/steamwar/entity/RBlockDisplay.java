package de.steamwar.entity;

import com.comphenix.tinyprotocol.Reflection;
import de.steamwar.core.BountifulWrapper;
import de.steamwar.core.Core;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.EntityType;

public class RBlockDisplay extends RDisplay {

    @Getter
    private BlockData block = Material.AIR.createBlockData();

    public RBlockDisplay(REntityServer server, Location location) {
        super(server, EntityType.BLOCK_DISPLAY, location);
    }

    private static final Class<?> iBlockDataClass = Reflection.getClass("{nms.world}.level.block.state.IBlockData");
    private static final Reflection.MethodInvoker getState = Reflection.getTypedMethod(Reflection.getClass("{obc}.block.data.CraftBlockData"), "getState", iBlockDataClass);
    private static final Object blockWatcher = BountifulWrapper.impl.getDataWatcherObject(23, iBlockDataClass);
    public void setBlock(BlockData block) {
        this.block = block;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(blockWatcher, getState.invoke(block)));
        }
    }
}
