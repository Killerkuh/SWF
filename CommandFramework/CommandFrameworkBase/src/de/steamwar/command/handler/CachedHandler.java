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

import de.steamwar.command.AbstractTypeMapper;
import de.steamwar.command.Handler;
import de.steamwar.command.TabCompletionCache;
import de.steamwar.command.annotations.Cached;

import java.lang.reflect.Method;

public final class CachedHandler {

    public static final class Impl implements Handler.HandlerMethod<Cached> {

        @Override
        public void check(AnnotationWrapper<Cached> annotation, MethodWrapper method, DataCheckable dataCheckable) throws HandlerException {
            if (method.getParameterCount() != 0) {
                throw new HandlerException("Cached method must have no parameters", new CodePlace(method));
            }
            if (!method.getReturnType().isAssignableTo(AbstractTypeMapper.class)) {
                throw new HandlerException("Cached method must return AbstractTypeMapper", new CodePlace(method));
            }
        }

        @Override
        public int getRunPriority() {
            return Integer.MIN_VALUE;
        }

        @Override
        public void run(Cached annotation, Method method, DataWritable dataWritable) {
            AbstractTypeMapper abstractTypeMapper = dataWritable.invoke(method);
            TabCompletionCache.add(abstractTypeMapper, annotation.global(), annotation.cacheDuration(), annotation.timeUnit());
        }
    }
}
