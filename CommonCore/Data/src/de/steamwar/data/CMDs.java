/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2020  SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.data;

// Custom Model Data Constants
public interface CMDs {

    // Material.ARROW
    int BACK = 1;

    // Material.DYE (Color 10/8)
    int PREVIOUS_PAGE = 1;

    // Material.DYE (Color 10/8)
    int NEXT_PAGE = 2;

    // Material.BARRIER
    int SIMULATOR_DELETE = 1;

    // Material.REPEATER
    int SIMULATOR_SETTINGS = 1;

    // Material.ENDER_PEARL and Material.ENDER_EYE
    int SIMULATOR_ENABLED_OR_DISABLED = 1;

    // Material.DYE (Color 10/8)
    int SIMULATOR_INCREMENT_OR_DISABLED = 3;

    // Material.DYE (Color 1/8)
    int SIMULATOR_DECREMENT_OR_DISABLED = 3;

    // Material.LEAD
    int SIMULATOR_JOIN_GROUP = 1;

    // Material.ANVIL
    int SIMULATOR_EDIT_ACTIVATION = 1;

    // Material.QUARTZ, Material.REDSTONE, Material.GUNPOWDER
    int SIMULATOR_NEW_PHASE = 1;

    // Material.CALIBRATED_SCULK_SENSOR
    int SIMULATOR_CREATE_STAB = 1;

    // Material.CHEST
    int SIMULATOR_MAKE_GROUP = 1;

    // Material.LEAD
    int SCHEMATIC_GUI_BACK = 2;

    // Material.BUCKET
    int SCHEMATIC_GUI_OWN = 1;

    // Material.GLASS
    int SCHEMATIC_GUI_PUBLIC = 1;

    // Material.CHEST
    int SCHEMATIC_GUI_NEW_DIR = 2;

    // Material.NAME_TAG
    int SCHEMATIC_GUI_FILTER = 3;

    // Material.PAPER, Material.CAULDRON, Material.CLOCK
    int SCHEMATIC_SORT_ASCENDING = 3;

    // Material.PAPER, Material.CAULDRON, Material.CLOCK
    int SCHEMATIC_SORT_DESCENDING = 4;
}
