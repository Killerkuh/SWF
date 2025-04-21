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

package de.steamwar.inventory.ui.item;

import de.steamwar.inventory.ui.UIComponent;
import de.steamwar.inventory.ui.util.*;
import lombok.EqualsAndHashCode;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.Objects;

public class UIItem implements UIComponent {

    private final ItemBuilder itemStack;

    public UIItem(ItemStack itemStack) {
        this(ItemBuilder.of(itemStack));
    }

    public UIItem(ItemBuilder itemStack) {
        this.itemStack = itemStack;
    }

    @Override
    public ComponentRender render(RenderContext context) {
        return new ComponentRender(
                Arrays.asList(new RenderItem(0, 0, itemStack, null)),
                new Size(1, 1)
        );
    }

    @Override
    public String toString() {
        return "UIItem{" +
                "itemStack=" + itemStack +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;

        UIItem uiItem = (UIItem) o;
        return Objects.equals(itemStack, uiItem.itemStack);
    }
}
