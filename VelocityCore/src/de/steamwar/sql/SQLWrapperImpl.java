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

package de.steamwar.sql;

import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import de.steamwar.data.GameModeConfig;
import de.steamwar.data.YMLWrapper;
import de.steamwar.velocitycore.VelocityCore;
import de.steamwar.velocitycore.commands.CheckCommand;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

public class SQLWrapperImpl implements SQLWrapper {

    @Override
    public void loadSchemTypes(List<SchematicType> tmpTypes, Map<String, SchematicType> tmpFromDB) {
        File folder = new File(VelocityCore.get().getDataDirectory().getParent().toFile(), "FightSystem");
        if(!folder.exists())
            return;

        for(File file : Arrays.stream(folder.listFiles((file, name) -> name.endsWith(".yml") && !name.endsWith(".kits.yml"))).sorted().toList()) {
            GameModeConfig<String, String, String> gameModeConfig = new GameModeConfig<>(file, YMLWrapper.ToString, YMLWrapper.ToString, YMLWrapper.ToString, YMLWrapper.ToInternalName);
            if (!gameModeConfig.Schematic.loaded) continue;
            if (tmpFromDB.containsKey(gameModeConfig.Schematic.Type.toLowerCase())) continue;

            String shortcut = gameModeConfig.Schematic.Shortcut;
            String material = gameModeConfig.Schematic.Material;

            SchematicType checktype = null;
            if (!gameModeConfig.CheckQuestions.isEmpty()) {
                checktype = new SchematicType("C" + gameModeConfig.Schematic.Type, "C" + shortcut, SchematicType.Type.CHECK_TYPE, null, material, true);
                tmpTypes.add(checktype);
                tmpFromDB.put(checktype.toDB(), checktype);
                CheckCommand.setCheckQuestions(checktype, gameModeConfig.CheckQuestions);
            }

            SchematicType current = new SchematicType(gameModeConfig.Schematic.Type, shortcut, gameModeConfig.Server.loaded ? SchematicType.Type.FIGHT_TYPE : SchematicType.Type.NORMAL, checktype, material, gameModeConfig.Deadline, gameModeConfig.Schematic.ManualCheck);
            tmpTypes.add(current);
            tmpFromDB.put(gameModeConfig.Schematic.Type.toLowerCase(), current);
            if(checktype != null)
                CheckCommand.addFightType(checktype, current);
        }
    }

    @Override
    public void additionalExceptionMetadata(StringBuilder builder) {
        builder.append("\nServers: ");
        for(RegisteredServer server : VelocityCore.getProxy().getAllServers()) {
            builder.append(server.getServerInfo().getName()).append("(");
            for(Player player : server.getPlayersConnected()) {
                builder.append(player.getUsername()).append(" ");
            }
            builder.append(") ");
        }
    }
}
