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

package de.steamwar.lobby.portal;

import java.util.Map;

public class StackPortal extends TeleportPortal {

    private final String text;

    public StackPortal(Map<String, Object> section, Portal portal) {
        super(section, portal);
        this.text = (String) section.get("text");
    }

    public StackPortal(Portal portal, String target, String text) {
        super(portal, target);
        this.text = text;
    }

    @Override
    public void serialize(Map<String, Object> map) {
        super.serialize(map);
        map.put("text", text);
    }

    @Override
    public PortalType type() {
        return PortalType.STACK;
    }

    public String getText() {
        return text;
    }

    @Override
    public String toString() {
        return "Stack: " + text;
    }
}
