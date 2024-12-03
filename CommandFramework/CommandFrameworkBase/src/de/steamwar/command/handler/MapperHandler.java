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
        public void check(Mapper annotation, Method method, DataCheckable dataCheckable) throws Exception {
            if (method.getParameterCount() != 0) {
                throw new UnsupportedOperationException("Mapper method must have no parameters");
            }
            if (!AbstractTypeMapper.class.isAssignableFrom(method.getReturnType())) {
                throw new UnsupportedOperationException("Mapper method must return AbstractTypeMapper");
            }

            if (annotation.value() != null && !annotation.value().isEmpty()) {
                return;
            }

            Optional<Class<?>> genericType = getGenericTypeOfReturn(method);
            if (annotation.type() == void.class) {
                if (genericType.isEmpty()) {
                    throw new UnsupportedOperationException("Please supply a class type to the Mapper");
                }
            } else {
                if (genericType.isPresent() && !annotation.type().isAssignableFrom(genericType.get())) {
                    throw new UnsupportedOperationException("Supplied type does not conform to actual type");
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
        public void check(Mapper annotation, Parameter parameter, int index, DataCheckable dataCheckable) throws Exception {
            if (index == 0) {
                throw new UnsupportedOperationException("Mapper annotation cannot be used on first parameter");
            }
            if (!dataCheckable.hasMapper(annotation.value())) {
                throw new UnsupportedOperationException("Mapper '" + annotation.value() + "' not found");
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
