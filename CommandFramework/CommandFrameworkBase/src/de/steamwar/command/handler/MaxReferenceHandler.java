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

import de.steamwar.command.*;
import de.steamwar.command.annotations.Max;
import de.steamwar.command.annotations.Name;
import de.steamwar.command.graph.NodeData;
import de.steamwar.command.mapper.internal.DelegatingMapper;

import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.function.ToIntFunction;

public final class MaxReferenceHandler {

    public static final class Impl implements Handler.HandlerParameter<Max.Reference, Object, Number> {

        @Override
        public void check(AnnotationWrapper<Max.Reference> annotation, MethodWrapper methodWrapper, ParameterWrapper parameter, int index, DataCheckable dataCheckable) throws HandlerException {
            if (index == 0) {
                throw new HandlerException("Max.Reference annotation cannot be used on first parameter", new CodePlace(parameter, annotation));
            }

            TypeWrapper type = parameter.getType();
            if (type.isArray()) type = type.getComponentType();
            if (!type.is(int.class) && !type.is(Integer.class) && !type.is(long.class) && !type.is(Long.class) && !type.is(float.class) && !type.is(Float.class) && !type.is(double.class) && !type.is(Double.class)) {
                throw new HandlerException("Parameter " + index + " of " + methodWrapper.getName() + " is not a number.", new CodePlace(parameter));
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
                TypeWrapper parameterType = toCheck.getType();
                if (!parameterType.isAssignableTo(type)) {
                    throw new HandlerException("Parameter type being referenced cannot be assigned here!", new CodePlace(toCheck, name));
                } else {
                    return;
                }
            }
            throw new HandlerException("Parameter with name '" + annotation.getAnnotation().value() + "' does not exist.", new CodePlace(parameter, annotation));
        }

        @Override
        public boolean needsParentTypeMapper() {
            return true;
        }

        @Override
        public AbstractTypeMapper<Object, Number> getTypeMapper(Max.Reference maxReference, Parameter parameter, int index, DataReadable dataReadable, AbstractTypeMapper<Object, Number> parentTypeMapper) {
            Class<?> type = parameter.getType();
            if (type.isArray()) type = type.getComponentType();
            Handler.TypeWrapper finalType = new TypeWrapper.ForClass(type);

            String name = maxReference.value();
            int compareValue = maxReference.inclusive() ? 0 : -1;

            return new DelegatingMapper<>(parentTypeMapper, maxReference) {
                @Override
                public Collection<String> tabComplete(Object sender, PreviousArguments previousArguments, String s) {
                    Number number = previousArguments.getByName(name);
                    if (number == null) return Collections.emptyList();

                    ToIntFunction<Number> comparator = CommandUtils.createComparator("Max.Reference", finalType, number.intValue(), number.longValue(), number.floatValue(), number.doubleValue());
                    boolean onlyNegative = comparator.applyAsInt(0) >= 0;

                    Collection<String> tabCompletions = new ArrayList<>(super.tabComplete(sender, previousArguments, s));
                    tabCompletions.removeIf(tabCompletion -> {
                        if (onlyNegative && !tabCompletion.startsWith("-")) return true;
                        Number value = super.map(sender, previousArguments, tabCompletion);
                        if (value == null) {
                            return false;
                        }
                        return comparator.applyAsInt(value) > compareValue;
                    });
                    if (tabCompletions.isEmpty() && maxReference.inclusive()) {
                        tabCompletions.add(number + "");
                    }
                    return tabCompletions;
                }
            };
        }

        @Override
        public int getValidatorPriority() {
            return 2;
        }

        @Override
        public AbstractTypeValidator<Object, Number> getValidator(Max.Reference maxReference, Parameter parameter, int index, DataReadable dataReadable) {
            Class<?> type = parameter.getType();
            if (type.isArray()) type = type.getComponentType();
            Handler.TypeWrapper finalType = new TypeWrapper.ForClass(type);

            String name = maxReference.value();
            int compareValue = maxReference.inclusive() ? 0 : -1;

            return (sender, value, messageSender) -> {
                Number number = (Number)((NodeData) messageSender).getByName(name);
                if (number == null) return false;

                ToIntFunction<Number> comparator = CommandUtils.createComparator("Max.Reference", finalType, number.intValue(), number.longValue(), number.floatValue(), number.doubleValue());
                if (value == null) return true;
                if (comparator.applyAsInt(value) <= compareValue) {
                    return true;
                } else {
                    String error = maxReference.error();
                    if (error != null && !error.isEmpty()) messageSender.send(error, value, number);
                    return false;
                }
            };
        }
    }
}
