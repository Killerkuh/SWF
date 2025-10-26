package de.steamwar.bausystem.features.simulator.display;

import java.util.List;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.features.simulator.SimulatorStorage;
import de.steamwar.bausystem.features.simulator.data.Simulator;
import de.steamwar.bausystem.features.simulator.data.SimulatorElement;
import de.steamwar.bausystem.features.simulator.data.SimulatorGroup;
import de.steamwar.bausystem.utils.cursor.Cursor;
import de.steamwar.entity.REntityServer;
import de.steamwar.inventory.SWAnvilInv;

public class EmptySimulatorCursor extends Cursor implements Listener {
  private final Player owner;

  private SimulatorCursorMode cursorMode;

  public EmptySimulatorCursor(Player owner) {
    super(new REntityServer(), owner, Material.GLASS, Material.TNT, List.of(Cursor.CursorMode.FREE, Cursor.CursorMode.BLOCK_ALIGNED));
    this.cursorMode = SimulatorCursorMode.TNT;
    this.owner = owner;
  }

  public void swapCursorMode() {
    cursorMode = cursorMode.switchType();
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

  @Override
  public void onClick(Optional<Location> clickedLocation, boolean clickedOnEntity, Action clickAction) {
    if (clickAction == Action.LEFT_CLICK_AIR) {
      SimulatorStorage.openSimulatorSelector(owner);
    } else if (clickAction == Action.LEFT_CLICK_BLOCK) {
      SWAnvilInv anvilInv = new SWAnvilInv(owner, "Name");
      anvilInv.setCallback(name -> {
        Simulator sim = SimulatorStorage.getSimulator(name);
        if (sim != null) {
          BauSystem.MESSAGE.send("SIMULATOR_NAME_ALREADY_EXISTS", owner);
          return;
        }
        if (!name.matches("[a-zA-Z_0-9-]+")) {
          BauSystem.MESSAGE.send("SIMULATOR_NAME_INVALID", owner);
          return;
        }
        sim = new Simulator(name);
        SimulatorStorage.addSimulator(name, sim);
        SimulatorElement<?> element = cursorMode.getElementFunction().apply(clickedLocation.get().toVector());
        SimulatorGroup group = new SimulatorGroup();
        group.add(element);
        sim.add(group);
        SimulatorStorage.setSimulator(owner, sim);
      });
      anvilInv.open();
    }
  }
}
