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

import de.steamwar.inventory.ui.UIInventory;
import lombok.Data;
import lombok.With;

import java.util.List;
import java.util.function.Supplier;

@Data
@With
public class RenderContext {
    private final Size inventorySize;
    private final Size containerSize;
    private final UIInventory inventory;

    public  <T> T useMemo(Supplier<T> supplier, List<Object> dependencies) {
        return inventory.useMemo(supplier, dependencies);
    }

    public <T> T useMemo(Supplier<T> supplier) {
        return inventory.useMemo(supplier);
    }
}
