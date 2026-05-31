package de.steamwar.cursor;

import com.comphenix.tinyprotocol.TinyProtocol;
import de.steamwar.core.SWPlayer;
import de.steamwar.linkage.Linked;
import lombok.Getter;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

import java.util.*;


@Linked
public class CursorUpdater implements Listener {
    @Getter
    private static CursorUpdater instance;

    public CursorUpdater() {
        if (instance == null) {
            instance = this;
        }

        TinyProtocol.instance.addFilter(ServerboundMovePlayerPacket.Pos.class, this::updateCursorFromPacket);
        TinyProtocol.instance.addFilter(ServerboundMovePlayerPacket.Rot.class, this::updateCursorFromPacket);
        TinyProtocol.instance.addFilter(ServerboundMovePlayerPacket.PosRot.class, this::updateCursorFromPacket);
    }

    public Packet<?> updateCursorFromPacket(Player player, Packet<?> packet) {
        SWPlayer swPlayer = SWPlayer.of(player);
        Optional<Cursor> activeCursor = swPlayer.getComponent(Cursor.class);

        activeCursor.ifPresent(Cursor::renderDeduplicated);

        return packet;
    }
}
