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

package de.steamwar.inventory.ui;

import de.steamwar.inventory.ui.item.Enchanted;
import de.steamwar.inventory.ui.item.OnClick;
import de.steamwar.inventory.ui.layout.FixedSizeContainer;
import de.steamwar.inventory.ui.util.*;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.function.Consumer;
import java.util.function.Function;

public interface UIComponent {
    ComponentRender render(RenderContext context);

    default UIComponent onClick(Consumer<InventoryClickEvent> event) {
        return onClick(false, event);
    }

    default UIComponent onClick(boolean allowDoubleClick, Consumer<InventoryClickEvent> event) {
        return new OnClick(this, allowDoubleClick, inventoryClickEvent -> {
            event.accept(inventoryClickEvent);
            return true;
        });
    }

    default UIComponent onClickWithUpdate(Function<InventoryClickEvent, Boolean> event) {
        return onClickWithUpdate(false, event);
    }

    default UIComponent onClickWithUpdate(boolean allowDoubleClick, Function<InventoryClickEvent, Boolean> event) {
        return new OnClick(this, allowDoubleClick, event);
    }

    default UIComponent onClickNoUpdate(Consumer<InventoryClickEvent> event) {
        return onClickNoUpdate(false, event);
    }

    default UIComponent onClickNoUpdate(boolean allowDoubleClick, Consumer<InventoryClickEvent> event) {
        return new OnClick(this, allowDoubleClick, inventoryClickEvent -> {
            event.accept(inventoryClickEvent);
            return false;
        });
    }

    default UIComponent cancelOnClick() {
        return new OnClick(this, true, inventoryClickEvent -> false);
    }

    default UIComponent enchanted() {
        return new Enchanted(this);
    }

    default UIComponent enchanted(boolean enchanted) {
        if (enchanted)
            return enchanted();
        else
            return this;
    }

    default UIComponent size(Size size) {
        return new FixedSizeContainer(size, this);
    }
}
