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

package de.steamwar.command.handler;

import de.steamwar.command.Handler;
import de.steamwar.command.annotations.Unique;

import java.lang.reflect.Parameter;

/**
 * This special Handler is just for validating the Unique annotation.
 */
public final class UniqueHandler {

    public static boolean isPresent(Parameter parameter) {
        return parameter.isAnnotationPresent(Unique.class);
    }

    public static final class Impl implements Handler.HandlerParameter<Unique, Object, Object> {

        @Override
        public void check(AnnotationWrapper<Unique> annotation, MethodWrapper methodWrapper, ParameterWrapper parameter, int index, DataCheckable dataCheckable) throws HandlerException {
            if (index == 0) {
                throw new HandlerException("Unique annotation cannot be used on the first parameter", new CodePlace(parameter, annotation));
            }
            if (!parameter.getType().isArray() && !parameter.isVarArgs()) {
                throw new HandlerException("Unique annotation cannot be used on non array types", new CodePlace(parameter));
            }
        }
    }
}
