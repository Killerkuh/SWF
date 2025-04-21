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

package de.steamwar.inventory.ui.layout;

import de.steamwar.inventory.ui.UIComponent;
import de.steamwar.inventory.ui.util.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Column implements UIComponent {

    private final List<UIComponent> components;

    private Alignment alignment;
    private boolean shrinkWrap = false;

    public Column(UIComponent... components) {
        this(Arrays.asList(components));
    }

    public Column(List<UIComponent> components) {
        this.components = components;
    }

    public Column centered() {
        this.alignment = Alignment.CENTER;
        return this;
    }

    public Column setShrinkWrap(boolean shrinkWrap) {
        this.shrinkWrap = shrinkWrap;
        return this;
    }

    @Override
    public ComponentRender render(RenderContext context) {
        List<RenderItem> renderItems = new ArrayList<>();

        int height = 0;
        int maxWidth = 0;

        for (UIComponent component : components) {
            ComponentRender render = component.render(context.withContainerSize(context.getContainerSize().withHeight(context.getContainerSize().getHeight() - height)));
            for(RenderItem item : render.getItems()){
                renderItems.add(item.shift(0, height));
            }
            maxWidth = Math.max(maxWidth, render.getSize().getWidth());
            height += render.getSize().getHeight();
        }

        if (alignment == Alignment.CENTER) {
            int shiftAmount = (context.getContainerSize().getHeight() - height) / 2;
            for (RenderItem item : renderItems) {
                item.shift(0, shiftAmount);
            }
        } else if (alignment == Alignment.BETWEEN) {
            int shiftAmount = (context.getContainerSize().getHeight() - height) / (components.size() - 1);
            for (int i = 0; i < components.size() - 1; i++) {
                RenderItem item = renderItems.get(i);
                item.shift(0, shiftAmount * i);
            }
        } else if (alignment == Alignment.END) {
            int shiftAmount = (context.getContainerSize().getHeight() - height);
            for (RenderItem item : renderItems) {
                item.shift(0, shiftAmount);
            }
        }

        return new ComponentRender(
                renderItems,
                new Size(maxWidth, shrinkWrap ? height : context.getContainerSize().getHeight())
        );
    }
}
