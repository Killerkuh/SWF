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

package de.steamwar.lobby.particle.gui;

import de.steamwar.inventory.SWInventory;
import de.steamwar.inventory.SWItem;
import lombok.experimental.UtilityClass;
import org.bukkit.Material;

// Every particle menu puts the same button in the same column of its last row
@UtilityClass
class BottomBar {

    // Taken by the page arrows of list menus
    final int PREVIOUS_PAGE = 0;
    final int BACK = 1;
    // Shows why a locked slot cannot be edited
    final int STATUS = 2;
    final int ADD = 3;
    final int RENAME = 4;
    final int ICON = 5;
    final int COST = 6;
    // Delete in editors, reset in value screens; no menu has both
    final int DELETE = 7;
    final int RESET = 7;
    final int NEXT_PAGE = 8;

    int position(int inventorySize, int column) {
        return inventorySize - 9 + column;
    }

    // Fills the columns this menu does not use, so the buttons it does use stay recognisable by position.
    // List menus keep the outer columns free for the page arrows they add when opened.
    void fillUnused(SWInventory inventory, int inventorySize, boolean listMenu) {
        for (int column = listMenu ? 1 : 0; column < (listMenu ? 8 : 9); column++) {
            int position = position(inventorySize, column);
            if (!inventory.hasItem(position)) {
                inventory.setItem(position, new SWItem(Material.BLACK_STAINED_GLASS_PANE, " ", clickType -> {
                }));
            }
        }
    }
}
