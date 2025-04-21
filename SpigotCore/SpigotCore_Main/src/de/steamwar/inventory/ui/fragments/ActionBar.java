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

import de.steamwar.inventory.ui.UIComponent;
import de.steamwar.inventory.ui.UIFragment;
import de.steamwar.inventory.ui.item.ItemBuilder;
import de.steamwar.inventory.ui.item.UIItem;
import de.steamwar.inventory.ui.layout.Row;
import de.steamwar.inventory.ui.util.RenderContext;
import de.steamwar.inventory.ui.util.Size;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Material;

import java.util.Arrays;
import java.util.Map;

@Getter
@Setter
public class ActionBar extends UIFragment {
    private static final UIComponent DEFAULT_FILLER = new UIItem(ItemBuilder.of(Material.GRAY_STAINED_GLASS_PANE).displayName("§e")).cancelOnClick();

    private final Map<Integer, UIComponent> actionBar;
    private UIComponent filler = DEFAULT_FILLER;

    public ActionBar(Map<Integer, UIComponent> actionBar) {
        this.actionBar = actionBar;
    }

    public ActionBar filler(UIComponent filler) {
        this.filler = filler;
        return this;
    }

    @Override
    public UIComponent build(RenderContext context) {
        UIComponent[] components = context.useMemo(() -> {
            UIComponent[] cmp = new UIComponent[context.getContainerSize().getWidth()];
            for (int i = 0; i < cmp.length; i++) {
                cmp[i] = actionBar.getOrDefault(i, filler);
            }

            return cmp;
        }, Arrays.asList(actionBar));

        return new Row(Arrays.asList(components)).size(new Size(context.getContainerSize().getWidth(), 1));
    }
}
