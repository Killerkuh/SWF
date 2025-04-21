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

package de.steamwar.inventory.ui.fragments;

import de.steamwar.core.Core;
import de.steamwar.inventory.ui.UIComponent;
import de.steamwar.inventory.ui.UIFragment;
import de.steamwar.inventory.ui.item.ItemBuilder;
import de.steamwar.inventory.ui.item.UIItem;
import de.steamwar.inventory.ui.layout.Column;
import de.steamwar.inventory.ui.layout.FixedSizeContainer;
import de.steamwar.inventory.ui.layout.Row;
import de.steamwar.inventory.ui.util.RenderContext;
import lombok.Setter;
import org.bukkit.DyeColor;

import java.util.*;

@Setter
public class HorizontalScrollLayout extends UIFragment {
    private List<UIComponent> data;
    private int scroll = 0;
    private final Map<Integer, UIComponent> actionBar = new HashMap<>();

    public HorizontalScrollLayout(List<UIComponent> data) {
        this.data = data;
    }

    private int maxScroll() {
        return Math.max(0, Math.min(scroll, data.size() - 9 + 1));
    }

    public HorizontalScrollLayout actionBar(Map<Integer, UIComponent> actionBar) {
        this.actionBar.clear();
        this.actionBar.putAll(actionBar);
        return this;
    }

    public HorizontalScrollLayout data(List<UIComponent> data) {
        this.data = data;
        return this;
    }

    @Override
    public UIComponent build(RenderContext context) {
        scroll = maxScroll();
        boolean hasPrev = scroll > 0;
        boolean hasNext = data.size() - scroll > 9;

        Map<Integer, UIComponent> actionBar = context.useMemo(() -> {
            Map<Integer, UIComponent> content = new HashMap<>(this.actionBar);

            content.put(0, new UIItem(ItemBuilder.color(hasPrev ? DyeColor.LIME : DyeColor.GRAY).message(Core.MESSAGE).translateName(hasPrev ? "SWLISINV_PREVIOUS_PAGE_ACTIVE" : "SWLISINV_PREVIOUS_PAGE_INACTIVE")).onClickWithUpdate(inventoryClickEvent -> {
                if (scroll > 0) {
                    scroll = Math.max(0, scroll - 9);
                    return true;
                } else {
                    return false;
                }
            }));
            content.put(8, new UIItem(ItemBuilder.color(hasNext ? DyeColor.LIME : DyeColor.GRAY).message(Core.MESSAGE).translateName(hasNext ? "SWLISINV_NEXT_PAGE_ACTIVE" : "SWLISINV_NEXT_PAGE_INACTIVE")).onClickWithUpdate(inventoryClickEvent -> {
                if (hasNext) {
                    scroll = Math.min(scroll + 9, data.size() - 9);
                    return true;
                } else {
                    return false;
                }
            }));

            return content;
        }, Arrays.asList(hasPrev, hasNext));

        return new Column(
                new FixedSizeContainer(context.getContainerSize().shrink(0, 1),
                        new Row(data.subList(scroll, Math.min(data.size(), scroll + 9)))
                ),
                new ActionBar(actionBar)
        );
    }
}
