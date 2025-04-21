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

public class Row implements UIComponent {

    private final List<UIComponent> components;

    private Alignment alignment;
    private boolean shrinkWrap = false;

    public Row(UIComponent... components) {
        this(Arrays.asList(components));
    }

    public Row(List<UIComponent> components) {
        this.components = components;
    }

    public Row centered() {
        this.alignment = Alignment.CENTER;
        return this;
    }

    public Row alignment(Alignment alignment) {
        this.alignment = alignment;
        return this;
    }

    public Row setShrinkWrap(boolean shrinkWrap) {
        this.shrinkWrap = shrinkWrap;
        return this;
    }

    @Override
    public ComponentRender render(RenderContext context) {
        List<RenderItem> renderItems = new ArrayList<>();

        int width = 0;
        int maxHeight = 0;

        for (UIComponent component : components) {
            ComponentRender render = component.render(context.withContainerSize(context.getContainerSize().withWidth(context.getContainerSize().getWidth() - width)));
            for(RenderItem item : render.getItems()){
                renderItems.add(item.shift(width, 0));
            }
            maxHeight = Math.max(maxHeight, render.getSize().getHeight());
            width += render.getSize().getWidth();
        }

        if (alignment == Alignment.CENTER) {
            int shiftAmount = (context.getContainerSize().getWidth() - width) / 2;
            for (RenderItem item : renderItems) {
                item.shift(shiftAmount, 0);
            }
        } else if (alignment == Alignment.BETWEEN) {
            int shiftAmount = (context.getContainerSize().getWidth() - width) / (components.size() - 1);
            for (int i = 0; i < components.size() - 1; i++) {
                RenderItem item = renderItems.get(i);
                item.shift(shiftAmount * i, 0);
            }
        } else if (alignment == Alignment.END) {
            int shiftAmount = (context.getContainerSize().getWidth() - width);
            for (RenderItem item : renderItems) {
                item.shift(shiftAmount, 0);
            }
        }

        return new ComponentRender(
                renderItems,
                new Size(shrinkWrap ? width : context.getContainerSize().getWidth(), maxHeight)
        );
    }
}
