package de.steamwar.bausystem.features.simulator.display;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import de.steamwar.bausystem.utils.cursor.Cursor;
import de.steamwar.entity.REntityServer;
import lombok.Getter;

public abstract class ASimulatorCursor extends Cursor implements Listener {
  protected final Player owner;

  @Getter
  protected SimulatorCursorMode cursorMode;

  protected ASimulatorCursor(Player owner, REntityServer targetServer, SimulatorCursorMode cursorMode) {
    super(targetServer, owner, Material.GLASS, Material.TNT, List.of(Cursor.CursorMode.FREE, Cursor.CursorMode.BLOCK_ALIGNED));
    this.cursorMode = cursorMode;
    this.owner = owner;
  }

  public void swapCursorMode() {
    cursorMode = cursorMode.switchType();
    setCursorMaterial(cursorMode.getMaterial());
    setAllowedCursorModes(cursorMode.getAllowedCursorModes());
  }

  public void setCursorMode(SimulatorCursorMode mode) {
    this.cursorMode = mode;
    setCursorMaterial(cursorMode.getMaterial());
    setAllowedCursorModes(cursorMode.getAllowedCursorModes());
  }

  public void hide() {
    super.hide();
    super.getTargetServer().removePlayer(owner);
  }

  public void show() {
    super.show();
    super.getTargetServer().addPlayer(owner);
  }

  @EventHandler
  public void onPlayerShift(PlayerToggleSneakEvent event) {
    if (event.getPlayer() != owner) {
      return;
    }
    swapCursorMode();
  }
}
