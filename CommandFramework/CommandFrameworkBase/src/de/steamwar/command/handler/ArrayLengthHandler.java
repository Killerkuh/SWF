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
        public void check(AnnotationWrapper<ArrayLength> arrayLength, MethodWrapper methodWrapper, ParameterWrapper parameter, int index, DataCheckable dataCheckable) throws HandlerException {
            if (index == 0) {
                throw new HandlerException("ArrayLength annotation cannot be used on first parameter", new CodePlace(parameter, arrayLength));
            }
            if (!parameter.getType().isArray()) {
                throw new HandlerException("Parameter " + index + " of " + methodWrapper.getName() + " is not an array", new CodePlace(parameter));
            }
            if (arrayLength.getAnnotation().min() > arrayLength.getAnnotation().max()) {
                throw new HandlerException("Min ArrayLength cannot be smaller than Max ArrayLength", new CodePlace(parameter, arrayLength));
            }
        }
    }
}
