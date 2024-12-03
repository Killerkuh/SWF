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
import de.steamwar.command.OptionEnum;
import de.steamwar.command.PreviousArguments;

import java.util.*;

public class OptionEnumMapper implements AbstractTypeMapper<Object, Enum<?>> {

    private Class<OptionEnum<?>> enumClass;
    private List<OptionEnum<?>> optionEnums = new ArrayList<>();

    public <T extends Enum<T> & OptionEnum<T>> OptionEnumMapper(Class<T> enumClass) {
        this.enumClass = (Class) enumClass;

        for (Enum<?> enumConstant : enumClass.getEnumConstants()) {
            optionEnums.add((OptionEnum<?>) enumConstant);
        }
    }

    private Set<OptionEnum<?>> getRemoved(PreviousArguments previousArguments) {
        Set<OptionEnum<?>> removed = new HashSet<>();
        for (OptionEnum<?> optionEnum : previousArguments.getAll(enumClass)) {
            removed.add(optionEnum);
            Collections.addAll(removed, (OptionEnum<?>[]) optionEnum.getRemoved());
        }
        return removed;
    }

    @Override
    public Enum<?> map(Object sender, PreviousArguments previousArguments, String s) {
        Set<OptionEnum<?>> removed = getRemoved(previousArguments);

        for (OptionEnum<?> optionEnum : optionEnums) {
            if (removed.contains(optionEnum)) {
                continue;
            }
            List<String> strings = optionEnum.getTabCompletes();
            for (String string : strings) {
                if (string.equalsIgnoreCase(s)) {
                    return (Enum<?>) optionEnum;
                }
            }
        }
        return null;
    }

    @Override
    public Collection<String> tabComplete(Object sender, PreviousArguments previousArguments, String s) {
        Set<OptionEnum<?>> removed = getRemoved(previousArguments);

        List<String> tabCompletes = new ArrayList<>();
        for (OptionEnum<?> optionEnum : optionEnums) {
            if (!removed.contains(optionEnum)) {
                tabCompletes.addAll(optionEnum.getTabCompletes());
            }
        }
        return tabCompletes;
    }
}
