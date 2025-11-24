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

import de.steamwar.command.AbstractTypeMapper;
import de.steamwar.command.Handler;
import de.steamwar.command.PreviousArguments;
import de.steamwar.command.annotations.Name;
import de.steamwar.command.annotations.Values;
import de.steamwar.command.mapper.internal.DelegatingMapper;

import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;

public class ValuesReferenceHandler {

    public static final class Impl implements Handler.HandlerParameter<Values.Reference, Object, Object> {

        @Override
        public void check(AnnotationWrapper<Values.Reference> annotation, MethodWrapper methodWrapper, ParameterWrapper parameter, int index, DataCheckable dataCheckable) throws HandlerException {
            if (index == 0) {
                throw new HandlerException("Values.Reference annotation cannot be used on first parameter", new CodePlace(parameter, annotation));
            }

            TypeWrapper type = parameter.getType();
            if (type.isArray()) type = type.getComponentType();
            if (!type.is(int.class) && !type.is(Integer.class) && !type.is(long.class) && !type.is(Long.class) && !type.is(String.class)) {
                throw new HandlerException("Parameter " + index + " of " + methodWrapper.getName() + " is not a String or Int or Long.", new CodePlace(parameter));
            }

            ParameterWrapper[] parameters = methodWrapper.getParameters();
            for (int i = index - 1; i >= 1; i--) {
                ParameterWrapper toCheck = parameters[i];
                AnnotationWrapper<Name> name = toCheck.getAnnotation(Name.class);
                String parameterName;
                if (name.getAnnotation() == null) {
                    parameterName = toCheck.getName();
                } else {
                    parameterName = name.getAnnotation().value();
                }
                if (!parameterName.equals(annotation.getAnnotation().value())) {
                    continue;
                }
                TypeWrapper toCheckType = toCheck.getType();
                if (toCheckType.isArray()) toCheckType = toCheckType.getComponentType();
                if (!toCheckType.is(type)) {
                    throw new HandlerException("Parameter type being referenced cannot be assigned here!", new CodePlace(toCheck, name));
                } else {
                    return;
                }
            }
            throw new HandlerException("Parameter with name '" + annotation.getAnnotation().value() + "' does not exist.", new CodePlace(parameter, annotation));
        }

        @Override
        public AbstractTypeMapper<Object, Object> getTypeMapper(Values.Reference annotation, Parameter parameter, int index, DataReadable dataReadable, AbstractTypeMapper<Object, Object> parentTypeMapper) {
            Class<?> type = parameter.getType();
            if (type.isArray()) type = type.getComponentType();

            String name = annotation.value();

            AbstractTypeMapper<Object, Object> tabCompleter = new AbstractTypeMapper<>() {
                @Override
                public Object map(Object sender, PreviousArguments previousArguments, String s) {
                    return null; // This is not implemented since the delegators will override it
                }

                @Override
                public Collection<String> tabComplete(Object sender, PreviousArguments previousArguments, String s) {
                    Object valueOrValues = previousArguments.getByName(name);
                    if (valueOrValues instanceof String) {
                        return Collections.singleton((String) valueOrValues);
                    }
                    if (valueOrValues instanceof String[]) {
                        return Arrays.asList((String[]) valueOrValues);
                    }
                    return null;
                }
            };

            if (type == String.class) {
                return new DelegatingMapper<>(tabCompleter, null) {
                    @Override
                    public Object map(Object sender, PreviousArguments previousArguments, String s) {
                        Object valueOrValues = previousArguments.getByName(name);
                        if (valueOrValues instanceof String) {
                            if (s.equalsIgnoreCase((String) valueOrValues)) return s;
                            else return null;
                        }

                        if (!(valueOrValues instanceof String[])) return null;
                        for (String t : (String[]) valueOrValues) {
                            if (s.equalsIgnoreCase(t)) return s;
                        }
                        return null;
                    }
                };
            }

            if (type == long.class || type == Long.class) {
                return new DelegatingMapper<>(tabCompleter, null) {
                    @Override
                    public Object map(Object sender, PreviousArguments previousArguments, String s) {
                        Object valueOrValues = previousArguments.getByName(name);
                        if (valueOrValues instanceof String) {
                            if (s.equalsIgnoreCase((String) valueOrValues)) return 0L;
                            else return null;
                        }

                        if (!(valueOrValues instanceof String[])) return null;
                        String[] strings = (String[]) valueOrValues;
                        for (int i = 0; i < strings.length; i++) {
                            if (s.equalsIgnoreCase(strings[i])) return (long) i;
                        }
                        return null;
                    }
                };
            }

            return new DelegatingMapper<>(tabCompleter, null) {
                @Override
                public Object map(Object sender, PreviousArguments previousArguments, String s) {
                    Object valueOrValues = previousArguments.getByName(name);
                    if (valueOrValues instanceof String) {
                        if (s.equalsIgnoreCase((String) valueOrValues)) return 0;
                        else return null;
                    }

                    if (!(valueOrValues instanceof String[])) return null;
                    String[] strings = (String[]) valueOrValues;
                    for (int i = 0; i < strings.length; i++) {
                        if (s.equalsIgnoreCase(strings[i])) return i;
                    }
                    return null;
                }
            };
        }
    }
}
