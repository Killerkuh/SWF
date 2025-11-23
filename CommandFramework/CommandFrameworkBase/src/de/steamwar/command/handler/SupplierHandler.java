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

import de.steamwar.command.AbstractTypeSupplier;
import de.steamwar.command.Handler;
import de.steamwar.command.annotations.AllowNull;
import de.steamwar.command.annotations.Name;
import de.steamwar.command.annotations.Supplier;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.Optional;

public final class SupplierHandler {

    public static final class Impl implements Handler.HandlerMethod<Supplier>, Handler.HandlerParameter<Supplier, Object, Object> {

        @Override
        public void check(Supplier annotation, MethodWrapper method, DataCheckable dataCheckable) throws HandlerException {
            if (method.getParameterCount() != 0) {
                throw new HandlerException("Supplier method must have no parameters");
            }
            if (!method.getReturnType().isAssignableTo(AbstractTypeSupplier.class)) {
                throw new HandlerException("Supplier method must return AbstractTypeSupplier");
            }

            if (annotation.value() != null && !annotation.value().isEmpty()) {
                return;
            }

            // TODO: Implement! for AnnotationProcessor as well!
            if (method instanceof MethodWrapper.ForMethod) {
                Optional<Class<?>> genericType = getGenericTypeOfReturn(((MethodWrapper.ForMethod) method).getMethod());
                if (annotation.type() == void.class) {
                    if (genericType.isEmpty()) {
                        throw new UnsupportedOperationException("Please supply a class type to the Supplier");
                    }
                } else {
                    if (genericType.isPresent() && !annotation.type().isAssignableFrom(genericType.get())) {
                        throw new UnsupportedOperationException("Supplied type does not conform to actual type");
                    }
                }
            }
        }

        @Override
        public int getRunPriority() {
            return Integer.MIN_VALUE;
        }

        @Override
        public void run(Supplier annotation, Method method, DataWritable dataWritable) {
            AbstractTypeSupplier abstractTypeSupplier = dataWritable.invoke(method);
            if (annotation.value() != null && !annotation.value().isEmpty()) {
                dataWritable.addSupplier(annotation.value(), annotation.local(), abstractTypeSupplier);
            } else {
                Class<?> type = annotation.type();
                if (type == void.class) type = getGenericTypeOfReturn(method).get();
                dataWritable.addSupplier(type.getName(), annotation.local(), abstractTypeSupplier);
            }
        }

        @Override
        public void check(Supplier annotation, Parameter parameter, int index, DataCheckable dataCheckable) throws Exception {
            if (index == 0) {
                throw new UnsupportedOperationException("Supplier annotation cannot be used on the first parameter");
            }
            String s = annotation.value() != null && !annotation.value().isEmpty() ? annotation.value() : parameter.getType().getTypeName();
            if (!dataCheckable.hasSupplier(s)) {
                throw new UnsupportedOperationException("Supplier '" + annotation.value() + "' not found");
            }
            boolean hasDisallowedAnnotations = Arrays.stream(parameter.getAnnotations())
                    .filter(anno -> !(anno instanceof Supplier))
                    .filter(anno -> !(anno instanceof AllowNull))
                    .filter(anno -> !(anno instanceof Name))
                    .anyMatch(anno -> anno.getClass().isAnnotationPresent(Implementation.class));
            if (hasDisallowedAnnotations) {
                throw new UnsupportedOperationException("Only AllowNull or Name can be used in conjunction with Supplier annotation");
            }
        }
    }
}
