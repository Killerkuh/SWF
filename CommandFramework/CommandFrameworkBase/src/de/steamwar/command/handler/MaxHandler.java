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

public final class MaxHandler {
    
    public static final class Impl implements Handler.HandlerParameter<Max, Object, Number> {

        @Override
        public void check(AnnotationWrapper<Max> max, MethodWrapper methodWrapper, ParameterWrapper parameter, int index, DataCheckable dataCheckable) throws HandlerException {
            if (index == 0) {
                throw new HandlerException("Max annotation cannot be used on first parameter", new CodePlace(parameter, max));
            }
            TypeWrapper type = parameter.getType();
            if (parameter.isVarArgs()) type = type.getComponentType();

            if (!type.is(int.class) && !type.is(Integer.class) && !type.is(long.class) && !type.is(Long.class) && !type.is(float.class) && !type.is(Float.class) && !type.is(double.class) && !type.is(Double.class)) {
                throw new HandlerException("Parameter " + index + " of " + methodWrapper.getName() + " is not a number.", new CodePlace(parameter));
            }

            if (!parameter.isAnnotationPresent(Min.class)) {
                return;
            }

            AnnotationWrapper<Min> min = parameter.getAnnotation(Min.class);

            Number minValue;
            if (type.is(int.class) || type.is(Integer.class)) {
                minValue = min.getAnnotation().intValue();
            } else if (type.is(long.class) || type.is(Long.class)) {
                minValue = min.getAnnotation().longValue();
            } else if (type.is(float.class) || type.is(Float.class)) {
                minValue = min.getAnnotation().floatValue();
            } else if (type.is(double.class) || type.is(Double.class)) {
                minValue = min.getAnnotation().doubleValue();
            } else {
                throw new SecurityException();
            }

            ToIntFunction<Number> maxComparator = CommandUtils.createComparator("Max", type, max.getAnnotation().intValue(), max.getAnnotation().longValue(), max.getAnnotation().floatValue(), max.getAnnotation().doubleValue());
            if (!(min.getAnnotation().inclusive() && max.getAnnotation().inclusive()) && maxComparator.applyAsInt(minValue) == 0) {
                throw new HandlerException("Min and Max cannot be equal if not both are inclusive", new CodePlace(parameter, max, min));
            } else if (maxComparator.applyAsInt(minValue) > 0) {
                throw new HandlerException("Max must be bigger then Min", new CodePlace(parameter, max, min));
            }
        }

        @Override
        public boolean needsParentTypeMapper() {
            return true;
        }

        @Override
        public AbstractTypeMapper<Object, Number> getTypeMapper(Max max, Parameter parameter, int index, DataReadable dataReadable, AbstractTypeMapper<Object, Number> parentTypeMapper) {
            Class<?> type = parameter.getType();
            if (parameter.isVarArgs()) type = type.getComponentType();

            int compareValue = max.inclusive() ? 0 : -1;
            ToIntFunction<Number> comparator = CommandUtils.createComparator("Max", new TypeWrapper.ForClass(type), max.intValue(), max.longValue(), max.floatValue(), max.doubleValue());
            boolean onlyNegative = comparator.applyAsInt(0) >= 0;

            Min min = parameter.getAnnotation(Min.class);

            Number minValue;
            Number maxValue;
            if (type.equals(int.class) || type.equals(Integer.class)) {
                minValue = min != null ? min.intValue() : null;
                maxValue = max.intValue();
            } else if (type.equals(long.class) || type.equals(Long.class)) {
                minValue = min != null ? min.longValue() : null;
                maxValue = max.longValue();
            } else if (type.equals(float.class) || type.equals(Float.class)) {
                minValue = min != null ? min.floatValue() : null;
                maxValue = max.floatValue();
            } else if (type.equals(double.class) || type.equals(Double.class)) {
                minValue = min != null ? min.doubleValue() : null;
                maxValue = max.doubleValue();
            } else {
                throw new SecurityException();
            }

            return new DelegatingMapper<>(parentTypeMapper, max) {
                @Override
                public Collection<String> tabComplete(Object sender, PreviousArguments previousArguments, String s) {
                    Collection<String> tabCompletions = new ArrayList<>(super.tabComplete(sender, previousArguments, s));
                    tabCompletions.removeIf(tabCompletion -> {
                        if (onlyNegative && !tabCompletion.startsWith("-")) return true;
                        Number value = super.map(sender, previousArguments, tabCompletion);
                        if (value == null) {
                            return false;
                        }
                        return comparator.applyAsInt(value) > compareValue;
                    });
                    if (tabCompletions.isEmpty()) {
                        if (minValue != null && min.inclusive()) {
                            tabCompletions.add(minValue.toString());
                        }
                        if (max.inclusive()) {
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
        public AbstractTypeValidator<Object, Number> getValidator(Max max, Parameter parameter, int index, DataReadable dataReadable) {
            Class<?> type = parameter.getType();
            if (parameter.isVarArgs()) type = type.getComponentType();

            Number maxValue;
            if (type.equals(int.class) || type.equals(Integer.class)) {
                maxValue = max.intValue();
            } else if (type.equals(long.class) || type.equals(Long.class)) {
                maxValue = max.longValue();
            } else if (type.equals(float.class) || type.equals(Float.class)) {
                maxValue = max.floatValue();
            } else if (type.equals(double.class) || type.equals(Double.class)) {
                maxValue = max.doubleValue();
            } else {
                throw new SecurityException();
            }

            int compareValue = max.inclusive() ? 0 : -1;
            ToIntFunction<Number> comparator = CommandUtils.createComparator("Max", new TypeWrapper.ForClass(type), max.intValue(), max.longValue(), max.floatValue(), max.doubleValue());

            return (sender, value, messageSender) -> {
                if (value == null) return true;
                if (comparator.applyAsInt(value) <= compareValue) {
                    return true;
                } else {
                    String error = max.error();
                    if (error != null && !error.isEmpty()) messageSender.send(error, value, maxValue);
                    return false;
                }
            };
        }
    }
}
