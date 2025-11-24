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

import de.steamwar.command.*;
import de.steamwar.command.annotations.Max;
import de.steamwar.command.annotations.Min;
import de.steamwar.command.mapper.internal.DelegatingMapper;

import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.function.ToIntFunction;

public final class MinHandler {
    
    public static final class Impl implements Handler.HandlerParameter<Min, Object, Number> {
        @Override
        public void check(AnnotationWrapper<Min> annotation, MethodWrapper methodWrapper, ParameterWrapper parameter, int index, DataCheckable dataCheckable) throws HandlerException {
            if (index == 0) {
                throw new HandlerException("Min annotation cannot be used on first parameter", new CodePlace(parameter, annotation));
            }
            TypeWrapper type = parameter.getType();
            if (parameter.isVarArgs()) type = type.getComponentType();
            if (type.is(int.class) || type.is(Integer.class)) return;
            if (type.is(long.class) || type.is(Long.class)) return;
            if (type.is(float.class) || type.is(Float.class)) return;
            if (type.is(double.class) || type.is(Double.class)) return;
            throw new HandlerException("Parameter " + index + " of " + methodWrapper.getName() + " is not a number.", new CodePlace(parameter));
        }

        @Override
        public boolean needsParentTypeMapper() {
            return true;
        }

        @Override
        public AbstractTypeMapper<Object, Number> getTypeMapper(Min min, Parameter parameter, int index, DataReadable dataReadable, AbstractTypeMapper<Object, Number> parentTypeMapper) {
            Class<?> type = parameter.getType();
            if (parameter.isVarArgs()) type = type.getComponentType();

            int compareValue = min.inclusive() ? 0 : 1;
            ToIntFunction<Number> comparator = CommandUtils.createComparator("Min", new TypeWrapper.ForClass(type), min.intValue(), min.longValue(), min.floatValue(), min.doubleValue());
            boolean onlyPositive = comparator.applyAsInt(0) < 0;

            Max max = parameter.getAnnotation(Max.class);

            Number minValue;
            Number maxValue;
            if (type.equals(int.class) || type.equals(Integer.class)) {
                minValue = min.intValue();
                maxValue = max != null ? max.intValue() : null;
            } else if (type.equals(long.class) || type.equals(Long.class)) {
                minValue = min.longValue();
                maxValue = max != null ? max.longValue() : null;
            } else if (type.equals(float.class) || type.equals(Float.class)) {
                minValue = min.floatValue();
                maxValue = max != null ? max.floatValue() : null;
            } else if (type.equals(double.class) || type.equals(Double.class)) {
                minValue = min.doubleValue();
                maxValue = max != null ? max.doubleValue() : null;
            } else {
                throw new SecurityException();
            }

            return new DelegatingMapper<>(parentTypeMapper, min) {
                @Override
                public Collection<String> tabComplete(Object sender, PreviousArguments previousArguments, String s) {
                    Collection<String> tabCompletions = new ArrayList<>(super.tabComplete(sender, previousArguments, s));
                    tabCompletions.removeIf(tabCompletion -> {
                        if (onlyPositive && tabCompletion.startsWith("-")) return true;
                        Number value = super.map(sender, previousArguments, tabCompletion);
                        if (value == null) {
                            return false;
                        }
                        return comparator.applyAsInt(value) < compareValue;
                    });
                    if (tabCompletions.isEmpty()) {
                        if (min.inclusive()) {
                            tabCompletions.add(minValue.toString());
                        }
                        if (maxValue != null && max.inclusive()) {
                            tabCompletions.add(maxValue.toString());
                        }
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
        public AbstractTypeValidator<Object, Number> getValidator(Min min, Parameter parameter, int index, DataReadable dataReadable) {
            Class<?> type = parameter.getType();
            if (parameter.isVarArgs()) type = type.getComponentType();

            Number minValue;
            if (type.equals(int.class) || type.equals(Integer.class)) {
                minValue = min.intValue();
            } else if (type.equals(long.class) || type.equals(Long.class)) {
                minValue = min.longValue();
            } else if (type.equals(float.class) || type.equals(Float.class)) {
                minValue = min.floatValue();
            } else if (type.equals(double.class) || type.equals(Double.class)) {
                minValue = min.doubleValue();
            } else {
                throw new SecurityException();
            }

            int compareValue = min.inclusive() ? 0 : 1;
            ToIntFunction<Number> comparator = CommandUtils.createComparator("Min", new TypeWrapper.ForClass(type), min.intValue(), min.longValue(), min.floatValue(), min.doubleValue());

            return (sender, value, messageSender) -> {
                if (value == null) return true;
                if (comparator.applyAsInt(value) >= compareValue) {
                    return true;
                } else {
                    String error = min.error();
                    if (error != null && !error.isEmpty()) messageSender.send(error, value, minValue);
                    return false;
                }
            };
        }
    }
}
