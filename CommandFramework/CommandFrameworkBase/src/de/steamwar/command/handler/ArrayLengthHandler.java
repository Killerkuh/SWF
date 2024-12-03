/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2023  SteamWar.de-Serverteam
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

package de.steamwar.command.handler;

import de.steamwar.command.Handler;
import de.steamwar.command.annotations.ArrayLength;

import java.lang.reflect.Parameter;

public final class ArrayLengthHandler {

    public static int getMin(Parameter parameter) {
        ArrayLength arrayLength = parameter.getAnnotation(ArrayLength.class);
        if (arrayLength == null) return 0;
        return arrayLength.min();
    }

    public static int getMax(Parameter parameter) {
        ArrayLength arrayLength = parameter.getAnnotation(ArrayLength.class);
        if (arrayLength == null) return Integer.MAX_VALUE;
        return arrayLength.max();
    }

    public static String getError(Parameter parameter) {
        ArrayLength arrayLength = parameter.getAnnotation(ArrayLength.class);
        if (arrayLength == null) return "";
        return arrayLength.error();
    }

    public static final class Impl implements Handler.HandlerParameter<ArrayLength, Object, Object> {

        @Override
        public void check(ArrayLength arrayLength, Parameter parameter, int index, DataCheckable dataCheckable) throws Exception {
            if (index == 0) {
                throw new UnsupportedOperationException("ArrayLength annotation cannot be used on first parameter");
            }
            if (!parameter.getType().isArray()) {
                throw new UnsupportedOperationException("Parameter " + index + " of " + parameter.getDeclaringExecutable().getName() + " is not an array");
            }
            if (arrayLength.min() > arrayLength.max()) {
                throw new UnsupportedOperationException("Min ArrayLength cannot be smaller than Max ArrayLength");
            }
        }
    }
}
