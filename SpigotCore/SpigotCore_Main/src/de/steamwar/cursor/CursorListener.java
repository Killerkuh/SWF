package de.steamwar.cursor;

import de.steamwar.core.SWPlayer;
import de.steamwar.linkage.Linked;
import de.steamwar.linkage.LinkedTimer;
import lombok.Getter;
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
        SWPlayer.allWithSingleComponent(Cursor.class)
                .map(SWPlayer.SWPlayerWithComponent::getComponent)
                .forEach(Cursor::renderDeduplicated);
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        SWPlayer.of(event.getPlayer()).getComponent(Cursor.class).ifPresent(cursor -> {
            event.setCancelled(true);
            cursor.handlePlayerClick(event.getAction());
        });
    }
}
