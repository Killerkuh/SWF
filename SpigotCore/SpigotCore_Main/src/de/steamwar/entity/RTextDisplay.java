package de.steamwar.entity;

import de.steamwar.Reflection;
import de.steamwar.core.BountifulWrapper;
import de.steamwar.core.ChatWrapper;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.TextDisplay;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

@Getter
public class RTextDisplay extends RDisplay {

    private String text;

    private int lineWidth;

    private byte textOpacity;

    private boolean shadowed;

    private boolean seeThrough;

    private boolean defaultBackground;

    private TextDisplay.TextAlignment alignment;

    public RTextDisplay(REntityServer server, Location location) {
        super(server, EntityType.TEXT_DISPLAY, location);
        this.text = "";
        this.lineWidth = 200;
        this.textOpacity = (byte) -1;
        this.shadowed = false;
        this.seeThrough = false;
        this.defaultBackground = false;
        this.alignment = TextDisplay.TextAlignment.CENTER;
        server.addEntity(this);
    }

    @Override
    protected void postSpawn(Consumer<Object> packetSink) {
        super.postSpawn(packetSink);
        sendPacket(packetSink, this::getText, this::getLineWidth, this::getTextOpacity, this::getTextStatus);
    }

    public void setText(String text) {
        this.text = text;
        sendPacket(updatePacketSink, this::getText);
    }

    private static final Class<?> iChatBaseComponent = Reflection.getClass("net.minecraft.network.chat.Component");
    private static final Object textWatcher = BountifulWrapper.impl.getDataWatcherObject(22, iChatBaseComponent);
    private void getText(BiConsumer<Object, Object> packetSink) {
        if (text.isEmpty()) return;
        packetSink.accept(textWatcher, ChatWrapper.impl.stringToChatComponent(text));
    }

    public void setLineWidth(int lineWidth) {
        this.lineWidth = lineWidth;
        sendPacket(updatePacketSink, this::getLineWidth);
    }

    private static final Object lineWidthWatcher = BountifulWrapper.impl.getDataWatcherObject(23, Integer.class);
    private void getLineWidth(BiConsumer<Object, Object> packetSink) {
        if (lineWidth == 200) return;
        packetSink.accept(lineWidthWatcher, lineWidth);
    }

    public void setTextOpacity(byte textOpacity) {
        this.textOpacity = textOpacity;
        sendPacket(updatePacketSink, this::getTextOpacity);
    }

    private static final Object textOpacityWatcher = BountifulWrapper.impl.getDataWatcherObject(25, Byte.class);
    private void getTextOpacity(BiConsumer<Object, Object> packetSink) {
        if (textOpacity == (byte) -1) return;
        packetSink.accept(textOpacityWatcher, textOpacity);
    }

    public void setShadowed(boolean shadowed) {
        this.shadowed = shadowed;
        sendPacket(updatePacketSink, this::getTextStatus);
    }

    public void setSeeThrough(boolean seeThrough) {
        this.seeThrough = seeThrough;
        sendPacket(updatePacketSink, this::getTextStatus);
    }

    public void setDefaultBackground(boolean defaultBackground) {
        this.defaultBackground = defaultBackground;
        sendPacket(updatePacketSink, this::getTextStatus);
    }

    public void setAlignment(TextDisplay.TextAlignment alignment) {
        this.alignment = alignment;
        sendPacket(updatePacketSink, this::getTextStatus);
    }

    private static final Object textStatusWatcher = BountifulWrapper.impl.getDataWatcherObject(26, Byte.class);
    private void getTextStatus(BiConsumer<Object, Object> packetSink) {
        byte status = 0;

        if (shadowed) {
            status |= 0x01;
        }
        if (seeThrough) {
            status |= 0x02;
        }
        if (defaultBackground) {
            status |= 0x04;
        }
        if (alignment == TextDisplay.TextAlignment.CENTER) {
            // Do nothing
        } else if (alignment == TextDisplay.TextAlignment.LEFT) {
            status |= 0x08;
        } else if (alignment == TextDisplay.TextAlignment.RIGHT) {
            status |= 0x0F;
        }

        if (status == 0) return;
        packetSink.accept(textStatusWatcher, status);
    }
}
