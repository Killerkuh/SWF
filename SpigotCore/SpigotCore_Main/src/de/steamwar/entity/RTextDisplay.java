package de.steamwar.entity;

import com.comphenix.tinyprotocol.Reflection;
import de.steamwar.core.BountifulWrapper;
import de.steamwar.core.ChatWrapper;
import de.steamwar.core.Core;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.TextDisplay;

import java.util.function.Consumer;

@Getter
public class RTextDisplay extends RDisplay {

    private String text = "";

    private int lineWidth = 200;

    private byte textOpacity = (byte) -1;

    private boolean shadowed = false;

    private boolean seeThrough = false;

    private boolean defaultBackground = false;

    private TextDisplay.TextAlignment alignment = TextDisplay.TextAlignment.CENTER;

    public RTextDisplay(REntityServer server, Location location) {
        super(server, EntityType.TEXT_DISPLAY, location);
    }

    @Override
    protected void postSpawn(Consumer<Object> packetSink) {
        super.postSpawn(packetSink);
        Bukkit.getScheduler().runTaskLater(Core.getInstance(), () -> {
            sendText(packetSink);
            sendLineWidth(packetSink);
            sendTextOpacity(packetSink);
            sendTextStatus(packetSink);
        }, 0);
    }

    public void setText(String text) {
        this.text = text;
        if (Core.getVersion() >= 20) {
            sendText(o -> server.updateEntity(this, o));
        }
    }

    private static final Class<?> iChatBaseComponent = Reflection.getClass("{nms.network.chat}.IChatBaseComponent");
    private static final Object textWatcher = BountifulWrapper.impl.getDataWatcherObject(22, iChatBaseComponent);
    private void sendText(Consumer<Object> packetSink) {
        packetSink.accept(getDataWatcherPacket(textWatcher, ChatWrapper.impl.stringToChatComponent(text)));
    }

    public void setLineWidth(int lineWidth) {
        this.lineWidth = lineWidth;
        if (Core.getVersion() >= 20) {
            sendLineWidth(o -> server.updateEntity(this, o));
        }
    }

    private static final Object lineWidthWatcher = BountifulWrapper.impl.getDataWatcherObject(23, Integer.class);
    private void sendLineWidth(Consumer<Object> packetSink) {
        packetSink.accept(getDataWatcherPacket(lineWidthWatcher, lineWidth));
    }

    public void setTextOpacity(byte textOpacity) {
        this.textOpacity = textOpacity;
        if (Core.getVersion() >= 20) {
            sendTextOpacity(o -> server.updateEntity(this, o));
        }
    }

    private static final Object textOpacityWatcher = BountifulWrapper.impl.getDataWatcherObject(25, Byte.class);
    private void sendTextOpacity(Consumer<Object> packetSink) {
        packetSink.accept(getDataWatcherPacket(textOpacityWatcher, textOpacity));
    }

    public void setShadowed(boolean shadowed) {
        this.shadowed = shadowed;
        if (Core.getVersion() >= 20) {
            sendTextStatus(o -> server.updateEntity(this, o));
        }
    }

    public void setSeeThrough(boolean seeThrough) {
        this.seeThrough = seeThrough;
        if (Core.getVersion() >= 20) {
            sendTextStatus(o -> server.updateEntity(this, o));
        }
    }

    public void setDefaultBackground(boolean defaultBackground) {
        this.defaultBackground = defaultBackground;
        if (Core.getVersion() >= 20) {
            sendTextStatus(o -> server.updateEntity(this, o));
        }
    }

    public void setAlignment(TextDisplay.TextAlignment alignment) {
        this.alignment = alignment;
        if (Core.getVersion() >= 20) {
            sendTextStatus(o -> server.updateEntity(this, o));
        }
    }

    private static final Object textStatusWatcher = BountifulWrapper.impl.getDataWatcherObject(26, Byte.class);
    private void sendTextStatus(Consumer<Object> packetSink) {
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

        packetSink.accept(getDataWatcherPacket(textStatusWatcher, status));
    }
}
