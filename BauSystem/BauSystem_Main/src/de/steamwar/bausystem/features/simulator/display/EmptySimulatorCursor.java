package de.steamwar.bausystem.features.simulator.display;

import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.features.simulator.SimulatorStorage;
import de.steamwar.bausystem.features.simulator.data.Simulator;
import de.steamwar.bausystem.features.simulator.data.SimulatorElement;
import de.steamwar.bausystem.features.simulator.data.SimulatorGroup;
import de.steamwar.entity.REntityServer;
import de.steamwar.inventory.SWAnvilInv;

public class EmptySimulatorCursor extends ASimulatorCursor {
  public EmptySimulatorCursor(Player owner, SimulatorCursorMode cursorMode) {
    super(owner, new REntityServer(), cursorMode);
  }

  @Override
  public void onClick(Optional<Location> clickedLocation, boolean clickedOnEntity, Action clickAction) {
    if (clickAction == Action.RIGHT_CLICK_AIR) {
      SimulatorStorage.openSimulatorSelector(owner);
    } else if (clickAction == Action.RIGHT_CLICK_BLOCK) {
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
