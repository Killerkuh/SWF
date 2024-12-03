/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2024  SteamWar.de-Serverteam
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

package de.steamwar.command.utils;

public class ClassEquality {

    public static boolean classEquals(Class<?> first, Class<?> second) {
        if (first.isPrimitive() && second.isPrimitive()) return first == second;
        if (!first.isPrimitive() && !second.isPrimitive()) return first.isAssignableFrom(second);
        first = toPrimitive(first);
        second = toPrimitive(second);
        if (first.isPrimitive() && second.isPrimitive()) return first == second;
        return false;
    }

    public static Class<?> toPrimitive(Class<?> clazz) {
        if (clazz == Boolean.class) {
            return boolean.class;
        } else if (clazz == Integer.class) {
            return int.class;
        } else if (clazz == Long.class) {
            return long.class;
        } else if (clazz == Float.class) {
            return float.class;
        } else if (clazz == Double.class) {
            return double.class;
        }
        return clazz;
    }
}
