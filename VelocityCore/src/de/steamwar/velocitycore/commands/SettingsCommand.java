/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2026 SteamWar.de-Serverteam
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

package de.steamwar.velocitycore.commands;

import de.steamwar.command.SWCommand;
import de.steamwar.linkage.Linked;
import de.steamwar.messages.Message;
import de.steamwar.messages.PlayerChatter;
import de.steamwar.sql.SteamwarUser;
import de.steamwar.sql.Team;
import de.steamwar.sql.UserPerm;
import de.steamwar.velocitycore.inventory.SWInventory;
import de.steamwar.velocitycore.inventory.SWItem;

@Linked
public class SettingsCommand extends SWCommand {

    public SettingsCommand() {
        super("settings");
    }

    @Register
    public void genericCommand(PlayerChatter sender) {
        SWInventory inventory = new SWInventory(sender, 9, new Message("SETTINGS_TITLE"));
        SteamwarUser user = sender.user();
        String localeItem = user.getManualLocale() ? "BOOK" : "BOOK_AND_QUILL";
        SWItem localeSwItem = new SWItem(localeItem, new Message("SETTINGS_LOCALE_ITEM"));
        localeSwItem.addLore(new Message("SETTINGS_LOCALE_CURRENT", new Message("LOCALE")));
        if (user.getManualLocale()) {
            localeSwItem.addLore(new Message("SETTINGS_LOCALE_LOCKED"));
        } else {
            localeSwItem.addLore(new Message("SETTINGS_LOCALE_UNLOCKED"));
        }
        inventory.addItem(2, localeSwItem, click -> {
            if (user.getManualLocale()) {
                user.unlockLocale();
            } else {
                user.lockLocale();
            }
            genericCommand(sender);
        });

        Team team = Team.byId(user.getTeam());
        String chatPrefixItem = !user.hasPerm(UserPerm.TEAM) ? "BARRIER" : "NAME_TAG";
        SWItem swItem = new SWItem(chatPrefixItem, new Message("SETTINGS_PREFIX_ITEM"));
        if (user.hasPerm(UserPerm.TEAM)) {
            swItem.addLore(new Message("SETTINGS_PREFIX_SELECTED", new Message("SETTINGS_PREFIX_SW")));
        }
        if (user.getTeam() != Team.PUBLIC) {
            swItem.addLore(new Message("SETTINGS_PREFIX_UNSELECTED", new Message("SETTINGS_PREFIX_TEAM", team.getTeamColor(), team.getTeamKuerzel())));
        }
        inventory.addItem(6, swItem, click -> {
        });

        inventory.open();
    }
}
