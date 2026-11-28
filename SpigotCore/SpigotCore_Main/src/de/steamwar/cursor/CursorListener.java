package de.steamwar.cursor;

import de.steamwar.linkage.Linked;
import de.steamwar.linkage.LinkedTimer;
import lombok.Getter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;


@Linked
public class CursorListener implements Listener {
    @Getter
    private static CursorListener instance;

    public CursorListener() {
        if (instance == null) {
            instance = this;
        }
    }

    @LinkedTimer(delay = 1, period = 1)
    private void renderCursors() {
        Player.steamwar$allComponents(Cursor.class)
                .forEach(Cursor::renderDeduplicated);
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        event.getPlayer().steamwar$getComponent(Cursor.class).ifPresent(cursor -> {
            event.setCancelled(true);
            cursor.handlePlayerClick(event.getAction());
        });
    }
}
