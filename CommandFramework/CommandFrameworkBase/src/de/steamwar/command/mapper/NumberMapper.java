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

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

public class NumberMapper implements AbstractTypeMapper<Object, Number> {

    private Function<String, Number> function;
    private boolean comma;

    public NumberMapper(Function<String, Number> function, boolean comma) {
        this.function = function;
        this.comma = comma;
    }

    @Override
    public Number map(Object sender, PreviousArguments previousArguments, String s) {
        if (s.equalsIgnoreCase("nan")) return null;
        try {
            return function.apply(s);
        } catch (NumberFormatException e) {
            // Ignored
        }
        if (!comma) return null;
        try {
            return function.apply(s.replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Override
    public Collection<String> tabComplete(Object sender, PreviousArguments previousArguments, String s) {
        List<String> strings = new ArrayList<>();
        strings.add(s);
        for (int i = 0; i < 10; i++) {
            strings.add(s + i);
        }
        strings = strings.stream()
                .map(t -> {
                    Number number = map(sender, previousArguments, t);
                    if (number == null) return null;
                    String value = number + "";
                    if (value.endsWith(".0")) return value.substring(0, value.length() - 2);
                    return value;
                })
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        if (comma) {
            Number number = map(sender, previousArguments, s + ".");
            if (number != null) {
                String value = number + "";
                if (value.endsWith(".0")) {
                    strings.add(value.substring(0, value.length() - 1));
                } else {
                    strings.add(value);
                }
            }
        }
        if (s.isEmpty()) {
            strings.add("-");
        }
        strings = strings.stream()
                .distinct()
                .collect(Collectors.toList());
        strings.remove("-0");
        return strings;
    }
}
