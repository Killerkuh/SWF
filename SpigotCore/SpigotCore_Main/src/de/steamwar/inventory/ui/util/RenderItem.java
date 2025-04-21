/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2025 SteamWar.de-Serverteam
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

package de.steamwar.inventory.ui.util;

import de.steamwar.inventory.ui.item.ItemBuilder;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.With;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.function.Function;

@Data
@With
@AllArgsConstructor
public class RenderItem {
    private int x;
    private int y;
    private ItemBuilder itemStack;
    private Function<InventoryClickEvent, Boolean> clickEvent;

    public RenderItem shift(int deltaX, int deltaY) {
        return withX(x + deltaX).withY(y + deltaY);
    }
}
