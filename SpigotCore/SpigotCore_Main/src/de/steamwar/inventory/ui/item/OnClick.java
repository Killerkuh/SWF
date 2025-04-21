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
import de.steamwar.inventory.ui.util.ComponentRender;
import de.steamwar.inventory.ui.util.RenderContext;
import de.steamwar.inventory.ui.util.RenderItem;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.function.Function;

public class OnClick implements UIComponent {
    private final UIComponent children;
    private final boolean allowDoubleClick;
    private final Function<InventoryClickEvent, Boolean> event;

    public OnClick(UIComponent children, boolean allowDoubleClick, Function<InventoryClickEvent, Boolean> event) {
        this.children = children;
        this.allowDoubleClick = allowDoubleClick;
        this.event = event;
    }

    @Override
    public ComponentRender render(RenderContext context) {
        ComponentRender render = children.render(context);

        for (RenderItem item : render.getItems()) {
            item.setClickEvent(ev -> {
                if (ev.getClick() != ClickType.DOUBLE_CLICK || allowDoubleClick) {
                    return event.apply(ev);
                }

                return false;
            });
        }

        return render;
    }

    @Override
    public String toString() {
        return "OnClick{" +
                "children=" + children +
                ", allowDoubleClick=" + allowDoubleClick +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;

        OnClick onClick = (OnClick) o;
        return allowDoubleClick == onClick.allowDoubleClick && children.equals(onClick.children);
    }
}
