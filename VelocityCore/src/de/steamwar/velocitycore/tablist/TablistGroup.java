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

package de.steamwar.velocitycore.tablist;

import com.velocitypowered.api.proxy.Player;
import de.steamwar.messages.Chatter;

import java.util.List;

public class TablistGroup implements TablistPart {
    private final List<TablistPart> sublists;

    public TablistGroup(List<TablistPart> sublists) {
        this.sublists = sublists;
    }

    @Override
    public String sortKey() {
        return "";
    }

    @Override
    public void print(Chatter viewer, Player player, List<Item> tablist, List<Item> direct) {
        for (TablistPart sublist : sublists) {
            sublist.print(viewer, player, tablist, direct);
        }
    }
}
