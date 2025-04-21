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
import de.steamwar.inventory.ui.util.ComponentRender;
import de.steamwar.inventory.ui.util.RenderContext;
import de.steamwar.inventory.ui.util.RenderItem;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Grid implements UIComponent {
    private final List<UIComponent> children;

    public Grid(UIComponent... children) {
        this(Arrays.asList(children));
    }

    public Grid(List<UIComponent> children) {
        this.children = children;
    }

    @Override
    public ComponentRender render(RenderContext context) {
        List<RenderItem> renderItems = new ArrayList<>();
        int x = 0;
        int y = 0;
        int currentRowMaxHeight = 0;

        for (UIComponent child : children) {
            ComponentRender render = child.render(context.withContainerSize(
                    context.getContainerSize()
                            .withWidth(context.getContainerSize().getWidth() - x)
                            .withHeight(context.getContainerSize().getHeight() - y)));
            currentRowMaxHeight = Math.max(currentRowMaxHeight, render.getSize().getHeight());
            for (RenderItem item : render.getItems()) {
                renderItems.add(item.shift(x, y));
            }
            x += render.getSize().getWidth();
            if(x >= context.getContainerSize().getWidth()){
                x = 0;
                y += currentRowMaxHeight;
                currentRowMaxHeight = 0;
            }
        }

        return new ComponentRender(renderItems, context.getContainerSize());
    }
}
