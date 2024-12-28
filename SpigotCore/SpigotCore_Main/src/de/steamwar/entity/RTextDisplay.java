package de.steamwar.entity;

import com.comphenix.tinyprotocol.Reflection;
import de.steamwar.core.BountifulWrapper;
import de.steamwar.core.ChatWrapper;
import de.steamwar.core.Core;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.TextDisplay;

public class RTextDisplay extends RDisplay {

    @Getter
    private String text = "";

    @Getter
    private int lineWidth = 200;

    @Getter
    private byte textOpacity = (byte) -1;

    @Getter
    private boolean shadowed = false;

    @Getter
    private boolean seeThrough = false;

    @Getter
    private boolean defaultBackground = false;

    @Getter
    private TextDisplay.TextAlignment alignment = TextDisplay.TextAlignment.CENTER;

    public RTextDisplay(REntityServer server, Location location) {
        super(server, EntityType.TEXT_DISPLAY, location);
    }

    private static final Class<?> iChatBaseComponent = Reflection.getClass("{nms.network.chat}.IChatBaseComponent");
    private static final Object textWatcher = BountifulWrapper.impl.getDataWatcherObject(23, iChatBaseComponent);
    public void setText(String text) {
        this.text = text;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(textWatcher, ChatWrapper.impl.stringToChatComponent(text)));
        }
    }

    private static final Object lineWidthWatcher = BountifulWrapper.impl.getDataWatcherObject(24, Integer.class);
    public void setLineWidth(int lineWidth) {
        this.lineWidth = lineWidth;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(lineWidthWatcher, lineWidth));
        }
    }

    private static final Object textOpacityWatcher = BountifulWrapper.impl.getDataWatcherObject(26, Byte.class);
    public void setTextOpacity(byte textOpacity) {
        this.textOpacity = textOpacity;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(textOpacityWatcher, textOpacity));
        }
    }

    private static final Object textStatusWatcher = BountifulWrapper.impl.getDataWatcherObject(27, Byte.class);

    public void setShadowed(boolean shadowed) {
        this.shadowed = shadowed;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(textStatusWatcher, getTextStatus()));
        }
    }

    public void setSeeThrough(boolean seeThrough) {
        this.seeThrough = seeThrough;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(textStatusWatcher, getTextStatus()));
        }
    }

    public void setDefaultBackground(boolean defaultBackground) {
        this.defaultBackground = defaultBackground;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(textStatusWatcher, getTextStatus()));
        }
    }

    public void setAlignment(TextDisplay.TextAlignment alignment) {
        this.alignment = alignment;
        if (Core.getVersion() >= 20) {
            server.updateEntity(this, getDataWatcherPacket(textStatusWatcher, getTextStatus()));
        }
    }

    private byte getTextStatus() {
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

        return status;
    }
}
