/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2026 SteamWar.de-Serverteam
 *
 *   This program is free software: you can redistribute it and/or modify
 *   it under the terms of the GNU Affero General Public License as published by
 *   the Free Software Foundation, either version 3 of the License, or
 *   (at your option) any later version.
 *
 *   This program is distributed in the hope that it will be useful,
 *   but WITHOUT ANY WARRANTY; without even the implied warranty of
 *   MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *   GNU Affero General Public License for more details.
 *
 *   You should have received a copy of the GNU Affero General Public License
 *   along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.core.worldedit;

import de.steamwar.command.SWCommand;
import lombok.experimental.UtilityClass;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

@UtilityClass
public class SteamEdit {

    private static final AtomicBoolean INITIALIZED = new AtomicBoolean();

    public static void init() {
        INITIALIZED.set(true);
        new Command();
        new SteamEditWand();
        new WorldEditRendererCUIEditor();
    }

    public boolean isInitialized() {
        return INITIALIZED.get();
    }

    public static Function<Location, AdjacentFilter> ADJACENT_FILTERS = location -> AdjacentFilter.ALWAYS;

    public interface AdjacentFilter {
        AdjacentFilter ALWAYS = (x, y, z) -> true;

        boolean contains(int x, int y, int z);
    }

    public record BoxFilter(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) implements AdjacentFilter {
        @Override
        public boolean contains(int x, int y, int z) {
            return x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
        }
    }

    private static final class Command extends SWCommand {

        public Command() {
            super("steamwand", "steamedit", "steameditwand", "swwand", "sweditwand", "swedit");
        }

        @Register
        public void get(Player player) {
            if (player.getInventory().contains(SteamEditWand.ITEM)) {
                player.getInventory().remove(SteamEditWand.ITEM);
            }
            ItemStack handItem = player.getInventory().getItemInMainHand();
            player.getInventory().setItemInMainHand(SteamEditWand.ITEM);
            if (!handItem.isEmpty()) {
                player.getInventory().addItem(handItem);
            }
        }
    }
}
