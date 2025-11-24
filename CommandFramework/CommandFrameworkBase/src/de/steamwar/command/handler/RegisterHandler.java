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
import de.steamwar.command.annotations.Register;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

public final class RegisterHandler {
    
    public static final class Impl implements Handler.HandlerMethod<Register> {

        @Override
        public void check(AnnotationWrapper<Register> annotation, MethodWrapper method, DataCheckable dataCheckable) throws HandlerException {
            if (method.getParameterCount() == 0) {
                throw new HandlerException("Register method must have at least one parameter", new CodePlace(method));
            }
            if (!method.getReturnType().is(void.class)) {
                throw new HandlerException("Register method must return void", new CodePlace(method));
            }
            // TODO: Implement hasExecutorMapper!
            if (method instanceof MethodWrapper.ForMethod) {
                if (!dataCheckable.hasExecutorMapper(((MethodWrapper.ForMethod) method).getMethod().getParameterTypes()[0])) {
                    throw new HandlerException("Register method first parameter must have a executor mapper registered", new CodePlace(method));
                }
            }

            ParameterWrapper[] parameters = method.getParameters();
            for (int i = 0; i < parameters.length; i++) {
                ParameterWrapper parameter = parameters[i];
                List<AnnotationWrapper<?>> annotationList = parameter.getAnnotations();
                if (annotationList.isEmpty()) {
                    if (i == 0) {
                        continue;
                    }

                    TypeWrapper type = parameter.getType();
                    if (type.isArray()) {
                        type = type.getComponentType();
                    }
                    if (!type.isEnum() && !dataCheckable.hasMapper(type.getName())) {
                        throw new HandlerException("Register method parameter " + parameter.getName() + " must be annotated or have a type mapper", new CodePlace(parameter));
                    }
                } else {
                    for (AnnotationWrapper<?> annotation1 : annotationList) {
                        getParameterHandler(parameter, annotation1).check(annotation1, method, parameter, i, dataCheckable);
                    }
                }
            }
        }

        public static HandlerParameter getParameterHandler(ParameterWrapper parameter, AnnotationWrapper<?> annotation) throws HandlerException {
            Implementation handler = annotation.getAnnotation().annotationType().getAnnotation(Implementation.class);
            Handler handlerObject;
            try {
                handlerObject = handler.value().getConstructor().newInstance();
            } catch (NoSuchMethodException | InstantiationException | IllegalAccessException |
                     InvocationTargetException e) {
                throw new HandlerException("Handler " + handler.value().getName() + " cannot be used to check the argument validity", new CodePlace(parameter, annotation));
            }
            if (!(handlerObject instanceof HandlerParameter)) {
                throw new HandlerException("Handler " + handlerObject.getClass().getName() + " is not a HandlerParameter", new CodePlace(parameter, annotation));
            }
            return (HandlerParameter) handlerObject;
        }

        @Override
        public int getRunPriority() {
            return Integer.MAX_VALUE;
        }

        @Override
        public void run(de.steamwar.command.annotations.Register annotation, Method method, DataWritable dataWritable) {
            dataWritable.addCommand(method, annotation.value(), annotation.description(), annotation.noTabComplete());
        }
    }
}
