/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2023  SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.bausystem.features.region;

import de.steamwar.bausystem.Permission;
import de.steamwar.bausystem.region.GlobalRegion;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.region.RegionUtils;
import de.steamwar.bausystem.region.flags.Flag;
import de.steamwar.bausystem.region.flags.flagvalues.ItemMode;
import de.steamwar.command.SWCommand;
import de.steamwar.command.TypeValidator;
import de.steamwar.linkage.Linked;
import de.steamwar.linkage.MinVersion;
import org.bukkit.entity.Player;

@Linked
@MinVersion(19)
public class ItemsCommand extends SWCommand {

    public ItemsCommand() {
        super("items");
    }

    @Register(description = "REGION_ITEMS_HELP")
    public void toggleCommand(@Validator Player p) {
        Region region = Region.getRegion(p.getLocation());
        if (toggle(region)) {
            RegionUtils.actionBar(region, getEnableMessage());
        } else {
            RegionUtils.actionBar(region, getDisableMessage());
        }
    }

    private String getEnableMessage(){
        return "REGION_ITEMS_ENABLED";
    }

    private String getDisableMessage(){
        return "REGION_ITEMS_DISABLED";
    }

    private boolean toggle(Region region) {
        switch (region.getPlain(Flag.ITEMS, ItemMode.class)) {
            case ACTIVE:
                region.set(Flag.ITEMS, ItemMode.INACTIVE);
                return false;
            default:
            case INACTIVE:
                region.set(Flag.ITEMS, ItemMode.ACTIVE);
                return true;
        }
    }
}
