package de.steamwar.entity;

import com.comphenix.tinyprotocol.Reflection;
import de.steamwar.core.BountifulWrapper;
import de.steamwar.core.Core;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;

import java.util.function.Consumer;

@Getter
public class RItemDisplay extends RDisplay {

    private ItemStack itemStack;

    private ItemDisplay.ItemDisplayTransform itemDisplayTransform;

    public RItemDisplay(REntityServer server, Location location) {
        super(server, EntityType.ITEM_DISPLAY, location);
    }

    @Override
    protected void postSpawn(Consumer<Object> packetSink) {
        super.postSpawn(packetSink);
        Bukkit.getScheduler().runTaskLater(Core.getInstance(), () -> {
            sendItemStack(packetSink);
            sendItemDisplayTransform(packetSink);
        }, 0);
    }

    public void setItemStack(ItemStack itemStack) {
        this.itemStack = itemStack;
        if (Core.getVersion() >= 20) {
            sendItemStack(o -> server.updateEntity(this, o));
        }
    }

    private static final Class<?> itemStackClass = Reflection.getClass("{nms.world}.item.ItemStack");
    private static final Reflection.MethodInvoker asNMSCopy = Reflection.getTypedMethod(Reflection.getClass("{obc}.inventory.CraftItemStack"), "asNMSCopy", itemStackClass, ItemStack.class);
    private static final Object itemStackWatcher = BountifulWrapper.impl.getDataWatcherObject(22, itemStackClass);
    private void sendItemStack(Consumer<Object> packetSink) {
        packetSink.accept(getDataWatcherPacket(itemStackWatcher, asNMSCopy.invoke(null, itemStack)));
    }

    private static final Object itemDisplayTransformWatcher = BountifulWrapper.impl.getDataWatcherObject(23, Byte.class);
    public void setItemDisplayTransform(ItemDisplay.ItemDisplayTransform itemDisplayTransform) {
        this.itemDisplayTransform = itemDisplayTransform;
        if (Core.getVersion() >= 20) {
            sendItemDisplayTransform(o -> server.updateEntity(this, o));
        }
    }

    private void sendItemDisplayTransform(Consumer<Object> packetSink) {
        packetSink.accept(getDataWatcherPacket(itemDisplayTransformWatcher, (byte) itemDisplayTransform.ordinal()));
    }
}
