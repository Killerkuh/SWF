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
import de.steamwar.command.PreviousArguments;
import de.steamwar.command.annotations.StaticValue;
import de.steamwar.command.mapper.SimpleMapper;

import java.lang.reflect.Parameter;
import java.util.*;

@Deprecated
public final class StaticValueHandler {
    
    public static final class Impl implements Handler.HandlerParameter<StaticValue, Object, Object> {

        @Override
        public void check(AnnotationWrapper<StaticValue> annotation, MethodWrapper methodWrapper, ParameterWrapper parameter, int index, DataCheckable dataCheckable) throws HandlerException {
            if (index == 0) {
                throw new HandlerException("StaticValue annotation cannot be used on first parameter", new CodePlace(parameter, annotation));
            }
            TypeWrapper type = parameter.getType();
            if (type.is(String.class)) return;
            if (type.is(int.class) || type.is(Integer.class)) return;
            if (type.is(long.class) || type.is(Long.class)) return;
            if (type.is(boolean.class) || type.is(Boolean.class)) return;
            throw new HandlerException("StaticValue parameter must be String, int, long or boolean", new CodePlace(parameter));
        }

        @Override
        public AbstractTypeMapper<Object, Object> getTypeMapper(StaticValue annotation, Parameter parameter, int index, DataReadable dataReadable, AbstractTypeMapper<Object, Object> parentTypeMapper) {
            Class<?> type = parameter.getType();
            if (type == String.class) {
                return (AbstractTypeMapper) new SimpleMapper(annotation.value());
            }

            List<String> tabCompletes = new ArrayList<>(Arrays.asList(annotation.value()));
            if (type == boolean.class || type == Boolean.class) {
                Set<Integer> falseValues = new HashSet<>();
                for (int i : annotation.falseValues()) {
                    falseValues.add(i);
                }
                return new AbstractTypeMapper<>() {
                    @Override
                    public Object map(Object sender, PreviousArguments previousArguments, String s) {
                        int index = tabCompletes.indexOf(s);
                        return index == -1 ? null : !falseValues.contains(index);
                    }

                    @Override
                    public Collection<String> tabComplete(Object sender, PreviousArguments previousArguments, String s) {
                        return tabCompletes;
                    }
                };
            }

            if (type == long.class || type == Long.class) {
                return new AbstractTypeMapper<>() {
                    @Override
                    public Object map(Object sender, PreviousArguments previousArguments, String s) {
                        long index = tabCompletes.indexOf(s);
                        return index == -1L ? null : index;
                    }

                    @Override
                    public Collection<String> tabComplete(Object sender, PreviousArguments previousArguments, String s) {
                        return tabCompletes;
                    }
                };
            }

            return new AbstractTypeMapper<>() {
                @Override
                public Object map(Object sender, PreviousArguments previousArguments, String s) {
                    int index = tabCompletes.indexOf(s);
                    return index == -1 ? null : index;
                }

                @Override
                public Collection<String> tabComplete(Object sender, PreviousArguments previousArguments, String s) {
                    return tabCompletes;
                }
            };
        }
    }
}
