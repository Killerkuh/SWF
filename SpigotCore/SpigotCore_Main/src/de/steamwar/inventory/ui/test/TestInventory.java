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

package de.steamwar.inventory.ui.test;

import de.steamwar.core.Core;
import de.steamwar.inventory.ui.StatefulUIInventory;
import de.steamwar.inventory.ui.UIComponent;
import de.steamwar.inventory.ui.fragments.HorizontalScrollLayout;
import de.steamwar.inventory.ui.item.ItemBuilder;
import de.steamwar.inventory.ui.item.UIItem;
import de.steamwar.inventory.ui.util.UpdateStream;
import de.steamwar.message.Message;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static de.steamwar.inventory.ui.test.TestInvCommand.STREAM;

public class TestInventory extends StatefulUIInventory<List<Integer>> {

    private HorizontalScrollLayout scrollLayout;
    private static int counter = 1;

    public TestInventory(UpdateStream<List<Integer>> stateObservable) {
        super(stateObservable);
        scrollLayout = new HorizontalScrollLayout(new ArrayList<>());
    }

    @Override
    protected UIComponent render(List<Integer> state) {
        return scrollLayout;
    }

    @Override
    protected void update(List<Integer> state) {
        System.out.println("Update");
        List<UIComponent> items = state.stream().map(integer -> new UIItem(ItemBuilder.of(Material.ACACIA_PLANKS).displayName(String.valueOf(integer))).onClickNoUpdate(inventoryClickEvent -> STREAM.update(current -> {
            current.remove(integer);
            return current;
        }))).collect(Collectors.toList());
        items.add(new UIItem(ItemBuilder.of(Material.BUCKET).displayName("Add")).onClickNoUpdate(inventoryClickEvent -> STREAM.update(current -> {
            current.add(counter++);
            return current;
        })));
        scrollLayout = scrollLayout.data(items);
    }

    @Override
    public Inventory createInventory(Player player) {
        return Bukkit.createInventory(null, 9 * 6, "Test Inventory");
    }

    @Override
    public Message getMessages() {
        return Core.MESSAGE;
    }
}
