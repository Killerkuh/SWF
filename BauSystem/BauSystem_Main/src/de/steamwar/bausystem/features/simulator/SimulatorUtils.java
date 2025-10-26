package de.steamwar.bausystem.features.simulator;

import org.bukkit.inventory.ItemStack;
import de.steamwar.bausystem.utils.ItemUtils;
import lombok.experimental.UtilityClass;

@UtilityClass
public class SimulatorUtils {
  public static boolean isSimulatorItem(ItemStack itemStack) {
    return ItemUtils.isItem(itemStack, "simulator");
  }
}
