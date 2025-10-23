package de.steamwar.bausystem.utils.cursor;

import com.comphenix.tinyprotocol.TinyProtocol;
import de.steamwar.Reflection;
import de.steamwar.bausystem.BauSystem;
import de.steamwar.linkage.Linked;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;

@Linked
public class RCursorManager implements Listener {
    @Getter
    private static RCursorManager instance;

    private final Set<Player> calculationActive = new HashSet<>();
    private final Map<Player, List<RCursor>> activeCursors = new HashMap<>();

    public RCursorManager() {
        if (instance == null) {
            instance = this;
        }

        BiFunction<Player, Object, Object> function = (player, object) -> {
            updateCursors(player);
            return object;
        };

        Bukkit.getScheduler().runTaskLater(BauSystem.getInstance(), () -> {
            Set<Player> playersWithActiveCursor = activeCursors.keySet();

            playersWithActiveCursor.forEach(this::updateCursors);
        }, 0);

        Class<?> positionPacketClass = Reflection.getClass("net.minecraft.network.protocol.game.ServerboundMovePlayerPacket$Pos");
        Class<?> lookPacketClass = Reflection.getClass("net.minecraft.network.protocol.game.ServerboundMovePlayerPacket$Rot");
        Class<?> positionLookPacketClass = Reflection.getClass("net.minecraft.network.protocol.game.ServerboundMovePlayerPacket$PosRot");

        TinyProtocol.instance.addFilter(positionPacketClass, function);
        TinyProtocol.instance.addFilter(lookPacketClass, function);
        TinyProtocol.instance.addFilter(positionLookPacketClass, function);
    }

    void registerCursor(RCursor cursor) {
        List<RCursor> cursorsOfPlayer = activeCursors.getOrDefault(cursor.getOwner(), new ArrayList<>());
        cursorsOfPlayer.add(cursor);
        activeCursors.put(cursor.getOwner(), cursorsOfPlayer);
    }

    void unregisterCursor(RCursor cursor) {
        List<RCursor> cursorsOfPlayer = activeCursors.get(cursor.getOwner());
        if (cursorsOfPlayer != null) {
            cursorsOfPlayer.remove(cursor);
            if (cursorsOfPlayer.isEmpty()) {
                activeCursors.remove(cursor.getOwner());
            }
        }
    }

    private void closeCursorsOf(Player player) {
        List<RCursor> cursorsOfPlayer = activeCursors.remove(player);
        if (cursorsOfPlayer != null) {
            new ArrayList<>(cursorsOfPlayer).forEach(RCursor::close);
        }

    }


    private void updateCursors(Player player) {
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

        List<RCursor> cursors = activeCursors.get(player);

        if (cursors != null) {
            cursors.forEach(RCursor::render);
        }

        synchronized (calculationActive) {
            calculationActive.remove(player);
        }
    }

    @EventHandler
    private void handlePlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();

        List<RCursor> cursorsOfPlayer = activeCursors.get(player);
        if (cursorsOfPlayer != null) {
            cursorsOfPlayer.forEach(cursor -> cursor.handleClick(event.getAction()));
        }
    }

    @EventHandler
    private void handlePlayerQuit(PlayerQuitEvent event) {
        closeCursorsOf(event.getPlayer());
    }
}
