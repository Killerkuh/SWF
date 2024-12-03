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

package de.steamwar.command.mapper;

import de.steamwar.command.AbstractTypeMapper;
import de.steamwar.command.PreviousArguments;

import java.util.*;

public class EnumMapper implements AbstractTypeMapper<Object, Enum<?>> {

    private Map<String, Enum<?>> enumMap;
    private Set<String> tabCompletions = new HashSet<>();

    public EnumMapper(Class<Enum<?>> enumClass) {
        Map<String, Enum<?>> enumMap = new HashMap<>();
        for (Enum<?> e : enumClass.getEnumConstants()) {
            enumMap.put(e.name().toLowerCase(), e);
            tabCompletions.add(e.name());
        }
        this.enumMap = enumMap;
    }

    @Override
    public Enum<?> map(Object sender, PreviousArguments previousArguments, String s) {
        return enumMap.get(s.toLowerCase());
    }

    @Override
    public Collection<String> tabComplete(Object sender, PreviousArguments previousArguments, String s) {
        return tabCompletions;
    }
}
