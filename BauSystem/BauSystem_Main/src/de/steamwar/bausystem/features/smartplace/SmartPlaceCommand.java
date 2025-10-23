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

package de.steamwar.bausystem.features.smartplace;

import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.SWUtils;
import de.steamwar.bausystem.configplayer.Config;
import de.steamwar.command.SWCommand;
import de.steamwar.linkage.Linked;
import org.bukkit.entity.Player;

@Linked
public class SmartPlaceCommand extends SWCommand {

    public SmartPlaceCommand() {
        super("smartplace", "sp");
    }

    @Register(description = {"SMART_PLACE_HELP", "SMART_PLACE_INFO"})
    public void genericToggle(Player p) {
        boolean smartPlace = Config.getInstance().get(p).getPlainValueOrDefault("smartPlace", false);
        Config.getInstance().get(p).put("smartPlace", !smartPlace);
        if (!smartPlace) {
            SWUtils.sendToActionbar(p, BauSystem.MESSAGE.parse("SMART_PLACE_ENABLE", p));
            BauSystem.MESSAGE.send("SMART_PLACE_INFO", p);
        } else {
            SWUtils.sendToActionbar(p, BauSystem.MESSAGE.parse("SMART_PLACE_DISABLE", p));
        }
    }
}
