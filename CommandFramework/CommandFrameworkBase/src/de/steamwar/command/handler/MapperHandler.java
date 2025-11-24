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
import de.steamwar.command.annotations.Mapper;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Optional;

public final class MapperHandler {
    
    public static final class Impl implements Handler.HandlerMethod<Mapper>, Handler.HandlerParameter<Mapper, Object, Object> {

        @Override
        public void check(AnnotationWrapper<Mapper> annotation, MethodWrapper method, DataCheckable dataCheckable) throws HandlerException {
            if (method.getParameterCount() != 0) {
                throw new HandlerException("Mapper method must have no parameters", new CodePlace(method));
            }
            if (!method.getReturnType().isAssignableTo(AbstractTypeMapper.class)) {
                throw new HandlerException("Mapper method must return AbstractTypeMapper", new CodePlace(method));
            }

            if (annotation.getAnnotation().value() != null && !annotation.getAnnotation().value().isEmpty()) {
                return;
            }

            // TODO: Implement! for AnnotationProcessor as well!
            if (method instanceof MethodWrapper.ForMethod) {
                Optional<Class<?>> genericType = getGenericTypeOfReturn(((MethodWrapper.ForMethod) method).getMethod());
                if (annotation.getAnnotation().type() == void.class) {
                    if (genericType.isEmpty()) {
                        throw new HandlerException("Please supply a class type to the Mapper", new CodePlace(method));
                    }
                } else {
                    if (genericType.isPresent() && !annotation.getAnnotation().type().isAssignableFrom(genericType.get())) {
                        throw new HandlerException("Supplied type does not conform to actual type", new CodePlace(method));
                    }
                }
            }
        }

        @Override
        public int getRunPriority() {
            return Integer.MIN_VALUE;
        }

        @Override
        public void run(Mapper annotation, Method method, DataWritable dataWritable) {
            AbstractTypeMapper abstractTypeMapper = dataWritable.invoke(method);
            if (annotation.value() != null && !annotation.value().isEmpty()) {
                dataWritable.addMapper(annotation.value(), annotation.local(), abstractTypeMapper);
            } else {
                Class<?> type = annotation.type();
                if (type == void.class) type = getGenericTypeOfReturn(method).get();
                dataWritable.addMapper(type.getName(), annotation.local(), abstractTypeMapper);
            }
        }

        @Override
        public void check(AnnotationWrapper<Mapper> annotation, MethodWrapper methodWrapper, ParameterWrapper parameter, int index, DataCheckable dataCheckable) throws HandlerException {
            if (index == 0) {
                throw new HandlerException("Mapper annotation cannot be used on first parameter", new CodePlace(parameter, annotation));
            }
            if (!dataCheckable.hasMapper(annotation.getAnnotation().value())) {
                throw new HandlerException("Mapper '" + annotation.getAnnotation().value() + "' not found", new CodePlace(parameter));
            }
        }

        @Override
        public AbstractTypeMapper<Object, Object> getTypeMapper(Mapper annotation, Parameter parameter, int index, DataReadable dataReadable, AbstractTypeMapper<Object, Object> parentTypeMapper) {
            String s = annotation.value();
            AbstractTypeMapper<Object, Object> abstractTypeMapper = dataReadable.getMapper(s);
            if (abstractTypeMapper == null) {
                throw new IllegalArgumentException("No mapper found for " + s);
            }
            return abstractTypeMapper;
        }
    }
}
