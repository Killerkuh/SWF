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

import com.velocitypowered.api.command.SimpleCommand;
import de.steamwar.command.SWCommand;
import de.steamwar.sql.SchematicNode;
import de.steamwar.sql.SchematicType;

import java.util.ArrayList;
import java.util.List;

public class CheckCommand2 extends SWCommand {

    public CheckCommand2() {
        super("check");
    }

    @Override
    protected boolean hasPermission(SimpleCommand.Invocation invocation) {
        return false; // TODO: Implement!
    }

    public static List<SchematicNode> getSchemsToCheck() {
        List<SchematicNode> schematicList = new ArrayList<>();

        for (SchematicType type : SchematicType.values()) {
            if (type.check()) {
                schematicList.addAll(SchematicNode.getAllSchematicsOfType(type));
            }
        }
        return schematicList;
    }
}
