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

package de.steamwar.data;

import de.steamwar.sql.SchematicType;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class YMLWrapperImpl<M, ST, W> extends YMLWrapper<M, ST, W> {

    public static YMLWrapperImpl<Material, SchematicType, String> ofTyped(File file) {
        return new YMLWrapperImpl<>(file, ToMaterial, ToSchematicType, ToString);
    }

    public static <W> YMLWrapperImpl<Material, SchematicType, W> ofTyped(File file, Function<String, W> ToWincondtion) {
        return new YMLWrapperImpl<>(file, ToMaterial, ToSchematicType, ToWincondtion);
    }

    public static YMLWrapperImpl<String, String, String> ofRaw(File file) {
        return new YMLWrapperImpl<>(file, ToString, ToString, ToString);
    }

    public static final Function<String, Material> ToMaterial = material -> {
        Material mat = Material.getMaterial(material);
        if (mat == null) {
            try {
                mat = Material.valueOf(material);
            } catch (IllegalArgumentException e) {
                // Ignore
            }
        }
        return mat;
    };

    private final FileConfiguration config;
    private final String pathPrefix;

    private YMLWrapperImpl(File file, Function<String, M> materialMapper, Function<String, ST> schematicTypeMapper, Function<String, W> winconditionMapper) {
        super(file, materialMapper, schematicTypeMapper, winconditionMapper);
        if (file == null || !file.exists()) {
            config = null;
            pathPrefix = "";
        } else {
            config = YamlConfiguration.loadConfiguration(file);
            pathPrefix = "";
        }
    }

    private YMLWrapperImpl(FileConfiguration config, String pathPrefix, Function<String, M> materialMapper, Function<String, ST> schematicTypeMapper, Function<String, W> winconditionMapper) {
        super(null, materialMapper, schematicTypeMapper, winconditionMapper);
        this.config = config;
        this.pathPrefix = pathPrefix;
    }

    @Override
    public boolean canLoad() {
        return config != null;
    }

    @Override
    public YMLWrapper<M, ST, W> with(String path) {
        if (pathPrefix.isEmpty()) {
            path = path + ".";
        } else {
            path = pathPrefix + path + ".";
        }
        if (config != null && config.isConfigurationSection(path)) {
            return new YMLWrapperImpl<>(this.config, path, materialMapper, schematicTypeMapper, winconditionMapper);
        } else {
            return new YMLWrapperImpl<>(null, path, materialMapper, schematicTypeMapper, winconditionMapper);
        }
    }

    @Override
    public String getDefaultGameName() {
        return "WarGear";
    }

    @Override
    public String getString(String path, String defaultValue) {
        if (config == null) return defaultValue;
        return config.getString(pathPrefix + path, defaultValue);
    }

    @Override
    public int getInt(String path, int defaultValue) {
        if (config == null) return defaultValue;
        return config.getInt(pathPrefix + path, defaultValue);
    }

    @Override
    public double getDouble(String path, double defaultValue) {
        if (config == null) return defaultValue;
        return config.getDouble(pathPrefix + path, defaultValue);
    }

    @Override
    public boolean getBoolean(String path, boolean defaultValue) {
        if (config == null) return defaultValue;
        return config.getBoolean(pathPrefix + path, defaultValue);
    }

    @Override
    public List<String> getStringList(String path) {
        if (config == null) return Collections.emptyList();
        List<String> list = config.getStringList(pathPrefix + path);
        if (list.isEmpty()) {
            return Collections.emptyList();
        } else {
            return Collections.unmodifiableList(list);
        }
    }

    @Override
    public List<Integer> getIntList(String path) {
        if (config == null) return Collections.emptyList();
        List<Integer> list = config.getIntegerList(pathPrefix + path);
        if (list.isEmpty()) {
            return Collections.emptyList();
        } else {
            return Collections.unmodifiableList(list);
        }
    }

    @Override
    public List<Map<?, ?>> getMapList(String path) {
        if (config == null) return Collections.emptyList();
        return config.getMapList(pathPrefix + path);
    }
}
