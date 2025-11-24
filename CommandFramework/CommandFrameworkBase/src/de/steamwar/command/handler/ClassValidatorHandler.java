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

import de.steamwar.command.AbstractTypeValidator;
import de.steamwar.command.Handler;
import de.steamwar.command.annotations.ClassValidator;

import java.lang.reflect.Method;

@Deprecated
public final class ClassValidatorHandler {

    public static final class Impl implements Handler.HandlerMethod<ClassValidator> {

        @Override
        public void check(AnnotationWrapper<ClassValidator> annotation, MethodWrapper method, DataCheckable dataCheckable) throws HandlerException {
            if (method.getParameterCount() != 0) {
                throw new HandlerException("ClassValidator method must have no parameters", new CodePlace(method));
            }
            if (!method.getReturnType().isAssignableTo(AbstractTypeValidator.class)) {
                throw new HandlerException("ClassValidator method must return AbstractValidator", new CodePlace(method));
            }
        }

        @Override
        public int getRunPriority() {
            return Integer.MIN_VALUE;
        }

        @Override
        public void run(ClassValidator annotation, Method method, DataWritable dataWritable) {
            AbstractTypeValidator<Object, Object> abstractTypeValidator = dataWritable.invoke(method);
            dataWritable.addValidator(annotation.value().getName(), annotation.local(), abstractTypeValidator);
        }
    }
}
