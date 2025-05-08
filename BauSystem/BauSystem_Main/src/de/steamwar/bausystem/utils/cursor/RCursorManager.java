package de.steamwar.bausystem.utils.cursor;

import com.comphenix.tinyprotocol.TinyProtocol;
import de.steamwar.Reflection;
import de.steamwar.bausystem.BauSystem;
import de.steamwar.linkage.Linked;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerInteractEvent;

import java.lang.ref.SoftReference;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;

@Linked
public class RCursorManager {
    @Getter
    private static RCursorManager instance;

    private final Set<Player> calculationActive = new HashSet<>();
    private final Map<Player, SoftReference<RCursor>> activeCursors = new HashMap<>();

    public RCursorManager() {
        if (instance == null) {
            instance = this;
        }

        BiFunction<Player, Object, Object> function = (player, object) -> {
            updateCursor(player);
            return object;
        };

        Bukkit.getScheduler().runTaskLater(BauSystem.getInstance(), () -> {
            Set<Player> playersWithActiveCursor = activeCursors.keySet();

            playersWithActiveCursor.forEach(this::updateCursor);
        }, 0);

        Class<?> positionPacketClass = Reflection.getClass("net.minecraft.network.protocol.game.ServerboundMovePlayerPacket$Pos");
        Class<?> lookPacketClass = Reflection.getClass("net.minecraft.network.protocol.game.ServerboundMovePlayerPacket$Rot");
        Class<?> positionLookPacketClass = Reflection.getClass("net.minecraft.network.protocol.game.ServerboundMovePlayerPacket$PosRot");

        TinyProtocol.instance.addFilter(positionPacketClass, function);
        TinyProtocol.instance.addFilter(lookPacketClass, function);
        TinyProtocol.instance.addFilter(positionLookPacketClass, function);
    }

    public void registerCursor(RCursor cursor) {
        activeCursors.put(cursor.getOwner(), new SoftReference<>(cursor));
    }

    private void updateCursor(Player player) {
        if (!activeCursors.containsKey(player)) {
            return;
        }

        synchronized (calculationActive) {
            if (calculationActive.contains(player)) {
                return;
            } else {
                calculationActive.add(player);
            }
        }

        SoftReference<RCursor> cursorRef = activeCursors.get(player);

        RCursor cursor = cursorRef.get();

        if (cursor == null) {
            activeCursors.remove(player);
        } else {
            cursor.render();
        }

        synchronized (calculationActive) {
            calculationActive.remove(player);
        }
    }

    @EventHandler
    private void handlePlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        RCursor cursorOfPlayer = activeCursors.get(player).get();

        if(cursorOfPlayer == null) return;

        cursorOfPlayer.handleClick(event.getAction());
    }
}
