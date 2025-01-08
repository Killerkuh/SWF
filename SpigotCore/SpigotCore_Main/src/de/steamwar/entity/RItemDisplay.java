package de.steamwar.entity;

import de.steamwar.Reflection;
import de.steamwar.core.BountifulWrapper;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

@Getter
public class RItemDisplay extends RDisplay {

    public static final ItemStack DEFAULT_ITEM_STACK = new ItemStack(Material.AIR);

    private ItemStack itemStack = DEFAULT_ITEM_STACK;

    private ItemDisplay.ItemDisplayTransform itemDisplayTransform = ItemDisplay.ItemDisplayTransform.NONE;

    public RItemDisplay(REntityServer server, Location location) {
        super(server, EntityType.ITEM_DISPLAY, location);
    }

    @Override
    protected void postSpawn(Consumer<Object> packetSink) {
        super.postSpawn(packetSink);
        sendPacket(packetSink, this::getItemStack, this::getItemDisplayTransform);
    }

    public void setItemStack(ItemStack itemStack) {
        this.itemStack = itemStack;
        sendPacket(updatePacketSink, this::getItemStack);
    }

    private static final Class<?> itemStackClass = Reflection.getClass("{nms.world}.item.ItemStack");
    private static final Reflection.Method asNMSCopy = Reflection.getTypedMethod(Reflection.getClass("{obc}.inventory.CraftItemStack"), "asNMSCopy", itemStackClass, ItemStack.class);
    private static final Object itemStackWatcher = BountifulWrapper.impl.getDataWatcherObject(22, itemStackClass);
    private void getItemStack(BiConsumer<Object, Object> packetSink) {
        packetSink.accept(itemStackWatcher, asNMSCopy.invoke(null, itemStack));
    }

    private static final Object itemDisplayTransformWatcher = BountifulWrapper.impl.getDataWatcherObject(23, Byte.class);
    public void setItemDisplayTransform(ItemDisplay.ItemDisplayTransform itemDisplayTransform) {
        this.itemDisplayTransform = itemDisplayTransform;
        sendPacket(updatePacketSink, this::getItemDisplayTransform);
    }

    private void getItemDisplayTransform(BiConsumer<Object, Object> packetSink) {
        packetSink.accept(itemDisplayTransformWatcher, (byte) itemDisplayTransform.ordinal());
    }
}
