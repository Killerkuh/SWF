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
import de.steamwar.inventory.ui.layout.Grid;
import de.steamwar.inventory.ui.util.RenderContext;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.DyeColor;
import org.bukkit.event.inventory.ClickType;

import java.util.*;
import java.util.function.Consumer;

@Getter
@Setter
public class PageLayout<T> extends UIFragment {

    private final List<UIListEntry<T>> items;
    private final UIListCallback<T> callback;
    private int page = 0;
    private Consumer<Integer> onPageChange = null;
    private Map<Integer, UIItem> itemsOnBar = Collections.emptyMap();

    public PageLayout(List<UIListEntry<T>> items, UIListCallback<T> callback) {
        System.out.println(items.size());
        this.items = items;
        this.callback = callback;
    }

    @Override
    public UIComponent build(RenderContext context) {

        int itemsOnPage = context.getContainerSize().getWidth() * (context.getContainerSize().getHeight() - 1);

        List<UIComponent> uiItems = context.useMemo(() -> {
            int i = page * itemsOnPage;

            int ipageLimit = items.size() - page * itemsOnPage;
            if (ipageLimit > itemsOnPage) {
                ipageLimit = itemsOnPage;
            }

            List<UIComponent> pageItems = new ArrayList<>();
            for (int ipage = 0; ipage < ipageLimit; ipage++) {
                UIListEntry<T> e = items.get(i);

                pageItems.add(new UIItem(e.item).onClickNoUpdate(inventoryClickEvent -> callback.clicked(inventoryClickEvent.getClick(), e.object)));
                i++;
            }

            return pageItems;
        }, Arrays.asList(page, items.size(), itemsOnPage));

        Map<Integer, UIComponent> uiBar = context.useMemo(() -> {
            Map<Integer, UIComponent> content = new HashMap<>(itemsOnBar);

            if (page != 0) {
                content.put(0, new UIItem(ItemBuilder.color(DyeColor.LIME).message(Core.MESSAGE).translateName("SWLISINV_PREVIOUS_PAGE_ACTIVE")).onClick(inventoryClickEvent -> page--));
            } else {
                content.put(0, new UIItem(ItemBuilder.color(DyeColor.GRAY).message(Core.MESSAGE).translateName("SWLISINV_PREVIOUS_PAGE_INACTIVE")).cancelOnClick());
            }
            if (page < items.size() / itemsOnPage - (items.size() % itemsOnPage == 0 ? 1 : 0)) {
                content.put(8, new UIItem(ItemBuilder.color(DyeColor.LIME).message(Core.MESSAGE).translateName("SWLISINV_NEXT_PAGE_ACTIVE")).onClick(inventoryClickEvent -> page++));
            } else {
                content.put(8, new UIItem(ItemBuilder.color(DyeColor.GRAY).message(Core.MESSAGE).translateName("SWLISINV_NEXT_PAGE_INACTIVE")).cancelOnClick());
            }

            return content;
        }, Arrays.asList(page, items.size(), itemsOnPage));

        return new Column(
                new FixedSizeContainer(context.getContainerSize().shrink(0, 1),
                        new Grid(uiItems)),
                new ActionBar(uiBar)
        );
    }


    public interface UIListCallback<T>{
        void clicked(ClickType click, T element);
    }

    @Data
    public static class UIListEntry<T>{
        final ItemBuilder item;
        final T object;
    }
}
