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

package de.steamwar.schematicsystem;

import de.steamwar.data.GameModeConfig;
import de.steamwar.data.YMLWrapper;
import de.steamwar.data.YMLWrapperUtils;
import de.steamwar.sql.SchematicType;
import lombok.experimental.UtilityClass;
import org.bukkit.Material;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

@UtilityClass
public class CheckSchemTypeManager {

    private static final Map<SchematicType, GameModeConfig<Material, SchematicType, String>> types = new HashMap<>();

    static {
        File folder = new File(SchematicSystem.getInstance().getDataFolder().getParentFile(), "FightSystem");
        if(folder.exists()) {
            for(File configFile : folder.listFiles((file, name) -> name.endsWith(".yml") && !name.endsWith(".kits.yml"))) {
                GameModeConfig<Material, SchematicType, String> gameModeConfig = new GameModeConfig<>(configFile, YMLWrapperUtils.ToMaterial, YMLWrapper.ToSchematicType, YMLWrapper.ToString, YMLWrapper.ToStaticWarGear);
                if (gameModeConfig.CheckQuestions.isEmpty() && gameModeConfig.Schematic.ManualCheck)
                    continue;
                types.put(gameModeConfig.Schematic.Type, gameModeConfig);
                if (gameModeConfig.Schematic.Type.checkType() != null) {
                    types.put(gameModeConfig.Schematic.Type.checkType(), gameModeConfig);
                }
            }
        }
    }

    public static GameModeConfig<Material, SchematicType, String> get(SchematicType type){
        return types.get(type);
    }
}
