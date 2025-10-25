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

import java.io.File;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

public abstract class YMLWrapper<M, ST, W> {

    public static final Function<String, String> ToString = Function.identity();
    public static final Function<String, SchematicType> ToSchematicType = SchematicType::fromDB;

    protected final File file;
    public final Function<String, M> materialMapper;
    public final Function<String, ST> schematicTypeMapper;
    public final Function<String, W> winconditionMapper;

    protected YMLWrapper(File file, Function<String, M> materialMapper, Function<String, ST> schematicTypeMapper, Function<String, W> winconditionMapper) {
        this.file = file;
        this.materialMapper = materialMapper;
        this.schematicTypeMapper = schematicTypeMapper;
        this.winconditionMapper = winconditionMapper;
    }

    public final File getFile() {
        return file;
    }

    public abstract boolean canLoad();

    public abstract YMLWrapper<M, ST, W> with(String path);

    public abstract String getDefaultGameName();

    public abstract <T> T get(String path, T defaultValue, Function<Object, T> mapper);

    public String getString(String path, String defaultValue) {
        return get(path, defaultValue, Objects::toString);
    }

    public int getInt(String path, int defaultValue) {
        return get(path, defaultValue, Integer.class::cast);
    }

    public double getDouble(String path, double defaultValue) {
        return get(path, defaultValue, Double.class::cast);
    }

    public boolean getBoolean(String path, boolean defaultValue) {
        return get(path, defaultValue, Boolean.class::cast);
    }

    public final ST getSchematicType(String path, String defaultValue) {
        String schematicType = getString(path, defaultValue);
        return schematicTypeMapper.apply(schematicType);
    }

    public final M getMaterial(String path, String defaultValue) {
        return materialMapper.apply(getString(path, defaultValue).toUpperCase());
    }

    public abstract <T> List<T> get(String path, Function<Object, List<T>> mapper);

    public List<String> getStringList(String path) {
        return get(path, o -> (List<String>) o);
    }

    public List<Integer> getIntList(String path) {
        return get(path, o -> (List<Integer>) o);
    }

    public final List<ST> getSchematicTypeList(String path) {
        List<String> list = getStringList(path);
        if (list.isEmpty()) {
            return Collections.emptyList();
        } else {
            return Collections.unmodifiableList(list.stream().map(schematicTypeMapper).collect(Collectors.toList()));
        }
    }

    public final List<M> getMaterialList(String path) {
        List<String> list = getStringList(path);
        if (list.isEmpty()) {
            return Collections.emptyList();
        } else {
            return Collections.unmodifiableList(list.stream().map(String::toUpperCase).map(materialMapper).collect(Collectors.toList()));
        }
    }

    public abstract List<Map<?, ?>> getMapList(String path);
}
