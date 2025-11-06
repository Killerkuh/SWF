package de.steamwar.bausystem.features.simulator.display;

import java.util.List;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.block.Action;
import org.bukkit.util.Vector;
import de.steamwar.bausystem.features.simulator.data.Simulator;
import de.steamwar.bausystem.features.simulator.data.SimulatorElement;
import de.steamwar.bausystem.features.simulator.data.SimulatorGroup;
import de.steamwar.bausystem.features.simulator.execute.SimulatorExecutor;
import de.steamwar.bausystem.features.simulator.gui.SimulatorGroupGui;
import de.steamwar.bausystem.features.simulator.gui.SimulatorGui;
import de.steamwar.bausystem.features.simulator.gui.base.SimulatorBaseGui;

public class SimulatorCursor extends ASimulatorCursor {
  private final Simulator simulator;

  public SimulatorCursor(Simulator simulator, Player owner, SimulatorCursorMode cursorMode) {
    super(owner, SimulatorRenderer.renderSimulator(simulator), cursorMode);

    this.simulator = simulator;
  }


  @Override
  public void onClick(Optional<Location> clickedLocation, boolean clickedOnEntity, Action clickAction) {
    if (clickAction == Action.RIGHT_CLICK_AIR || clickAction == Action.RIGHT_CLICK_BLOCK) {
      SimulatorExecutor.run(owner, simulator, null);
    } else if (!clickedOnEntity || clickedLocation.isEmpty()) {
      new SimulatorGui(owner, simulator);
    } else {
      Vector vector = clickedLocation.get().toVector();
      List<SimulatorElement<?>> elements = simulator.getGroups().stream().map(SimulatorGroup::getElements).flatMap(List::stream)
          .filter(element -> element.getWorldPos().distanceSquared(vector) < (1 / 16.0) * (1 / 16.0)).toList();

      switch (elements.size()) {
        case 0:
          return;
        case 1:
          // Open single element present in Simulator
          SimulatorElement<?> element = elements.get(0);
          SimulatorGroup group1 = element.getGroup(simulator);
          SimulatorBaseGui back = new SimulatorGui(owner, simulator);
          if (group1.getElements().size() > 1) {
            back = new SimulatorGroupGui(owner, simulator, group1, back);
          }
          element.open(owner, simulator, group1, back);
          break;
        default:
          List<SimulatorGroup> parents = elements.stream().map(e -> e.getGroup(simulator)).distinct().toList();
          if (parents.size() == 1) {
            // Open multi element present in Simulator in existing group
            SimulatorGui simulatorGui = new SimulatorGui(owner, simulator);
            new SimulatorGroupGui(owner, simulator, parents.get(0), simulatorGui).open();
          } else {
            // Open multi element present in Simulator in implicit group
            SimulatorGroup group2 = new SimulatorGroup();
            group2.setMaterial(null);
            group2.getElements().addAll(elements);
            SimulatorGui simulatorGui = new SimulatorGui(owner, simulator);
            new SimulatorGroupGui(owner, simulator, group2, simulatorGui).open();
          }
          break;
      }
    }
  }
}
