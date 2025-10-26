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
import de.steamwar.data.GameModeConfigUtils;
import de.steamwar.linkage.AbstractLinker;
import de.steamwar.linkage.SpigotLinker;
import de.steamwar.message.Message;
import de.steamwar.sql.SchematicType;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class SchematicSystem extends JavaPlugin {
    public static final Message MESSAGE = new Message("SchematicSystem", SchematicSystem.class.getClassLoader());

    private static SchematicSystem instance;

    private static final Map<SchematicType, GameModeConfig<Material, SchematicType, String>> types = new HashMap<>();

    public static GameModeConfig<Material, SchematicType, String> getGameModeConfig(SchematicType type){
        return types.get(type);
    }

    @Override
    public void onEnable() {
        instance = this;

        File folder = new File(this.getDataFolder().getParentFile(), "FightSystem");
        if(folder.exists()) {
            for(File configFile : folder.listFiles((file, name) -> name.endsWith(".yml") && !name.endsWith(".kits.yml"))) {
                GameModeConfig<Material, SchematicType, String> gameModeConfig = new GameModeConfig<>(configFile, GameModeConfigUtils.ToMaterial, GameModeConfig.ToSchematicType, GameModeConfig.ToString, GameModeConfig.ToStaticWarGear);
                if (gameModeConfig.CheckQuestions.isEmpty() && gameModeConfig.Schematic.ManualCheck)
                    continue;
                types.put(gameModeConfig.Schematic.Type, gameModeConfig);
                if (gameModeConfig.Schematic.Type.checkType() != null) {
                    types.put(gameModeConfig.Schematic.Type.checkType(), gameModeConfig);
                }
            }
        }

        SpigotLinker spigotLinker = new SpigotLinker(this, MESSAGE);
        try {
            spigotLinker.link();
        } catch (AbstractLinker.LinkException e) {
            e.printStackTrace();
            Bukkit.shutdown();
        }
    }

    public static SchematicSystem getInstance() {
        return instance;
    }
}
