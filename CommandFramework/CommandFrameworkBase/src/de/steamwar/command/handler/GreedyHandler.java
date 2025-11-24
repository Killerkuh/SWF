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
import de.steamwar.command.annotations.Greedy;

import java.lang.reflect.Parameter;

/**
 * This special Handler is just for validating the Greedy annotation.
 */
public final class GreedyHandler {

    public static boolean isGreedy(Parameter parameter) {
        return parameter.isAnnotationPresent(Greedy.class);
    }

    public static int getBackTrackingDepth(Parameter parameter) {
        Greedy greedy = parameter.getAnnotation(Greedy.class);
        if (greedy == null || parameter.isVarArgs()) {
            return 0;
        }
        return greedy.backTrackingDepth();
    }
    
    public static final class Impl implements Handler.HandlerParameter<Greedy, Object, Object> {

        @Override
        public void check(AnnotationWrapper<Greedy> annotation, MethodWrapper methodWrapper, ParameterWrapper parameter, int index, DataCheckable dataCheckable) throws HandlerException {
            if (!parameter.getType().isArray() || parameter.isVarArgs()) {
                throw new HandlerException("Greedy annotation cannot be used on non array parameters", new CodePlace(parameter));
            }
        }
    }
}
