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
import java.util.Optional;

public final class SupplierHandler {

    public static final class Impl implements Handler.HandlerMethod<Supplier>, Handler.HandlerParameter<Supplier, Object, Object> {

        @Override
        public void check(AnnotationWrapper<Supplier> annotation, MethodWrapper method, DataCheckable dataCheckable) throws HandlerException {
            if (method.getParameterCount() != 0) {
                throw new HandlerException("Supplier method must have no parameters", new CodePlace(method));
            }
            if (!method.getReturnType().isAssignableTo(AbstractTypeSupplier.class)) {
                throw new HandlerException("Supplier method must return AbstractTypeSupplier", new CodePlace(method));
            }

            if (annotation.getAnnotation().value() != null && !annotation.getAnnotation().value().isEmpty()) {
                return;
            }

            // TODO: Implement! for AnnotationProcessor as well!
            if (method instanceof MethodWrapper.ForMethod) {
                Optional<Class<?>> genericType = getGenericTypeOfReturn(((MethodWrapper.ForMethod) method).getMethod());
                if (annotation.getAnnotation().type() == void.class) {
                    if (genericType.isEmpty()) {
                        throw new HandlerException("Please supply a class type to the Supplier", new CodePlace(method));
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
        public void check(AnnotationWrapper<Supplier> annotation, MethodWrapper methodWrapper, ParameterWrapper parameter, int index, DataCheckable dataCheckable) throws HandlerException {
            if (index == 0) {
                throw new HandlerException("Supplier annotation cannot be used on the first parameter", new CodePlace(parameter, annotation));
            }
            String s = annotation.getAnnotation().value() != null && !annotation.getAnnotation().value().isEmpty() ? annotation.getAnnotation().value() : parameter.getType().getTypeName();
            if (!dataCheckable.hasSupplier(s)) {
                throw new HandlerException("Supplier '" + annotation.getAnnotation().value() + "' not found", new CodePlace(parameter));
            }
            boolean hasDisallowedAnnotations = parameter.getAnnotations()
                    .stream()
                    .filter(anno -> !(anno.getAnnotation() instanceof Supplier))
                    .filter(anno -> !(anno.getAnnotation() instanceof AllowNull))
                    .filter(anno -> !(anno.getAnnotation() instanceof Name))
                    .anyMatch(anno -> anno.getAnnotation().annotationType().isAnnotationPresent(Implementation.class));
            if (hasDisallowedAnnotations) {
                // TODO: Improve annotation handling!
                throw new HandlerException("Only AllowNull or Name can be used in conjunction with Supplier annotation", new CodePlace(parameter));
            }
        }
    }
}
