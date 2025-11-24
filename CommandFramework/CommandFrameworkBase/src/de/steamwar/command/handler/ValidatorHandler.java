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

import de.steamwar.command.AbstractTypeValidator;
import de.steamwar.command.Handler;
import de.steamwar.command.annotations.Validator;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Optional;

public final class ValidatorHandler {
    
    public static final class Impl implements Handler.HandlerMethod<Validator>, Handler.HandlerParameter<Validator, Object, Object> {

        @Override
        public void check(AnnotationWrapper<Validator> annotation, MethodWrapper method, DataCheckable dataCheckable) throws HandlerException {
            if (method.getParameterCount() != 0) {
                throw new HandlerException("Validator method must have no parameters", new CodePlace(method));
            }
            if (!method.getReturnType().isAssignableTo(AbstractTypeValidator.class)) {
                throw new HandlerException("Validator method must return AbstractValidator", new CodePlace(method));
            }

            if (annotation.getAnnotation().value() != null && !annotation.getAnnotation().value().isEmpty()) {
                return;
            }

            // TODO: Implement! for AnnotationProcessor as well!
            if (method instanceof MethodWrapper.ForMethod) {
                Optional<Class<?>> genericType = getGenericTypeOfReturn(((MethodWrapper.ForMethod) method).getMethod());
                if (annotation.getAnnotation().type() == void.class) {
                    if (genericType.isEmpty()) {
                        throw new HandlerException("Please supply a class type to the Validator", new CodePlace(method));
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
        public void run(Validator annotation, Method method, DataWritable dataWritable) {
            AbstractTypeValidator<Object, Object> abstractTypeValidator = dataWritable.invoke(method);
            if (annotation.value() != null && !annotation.value().isEmpty()) {
                dataWritable.addValidator(annotation.value(), annotation.local(), abstractTypeValidator);
            } else {
                Class<?> type = annotation.type();
                if (type == void.class) type = getGenericTypeOfReturn(method).get();
                dataWritable.addValidator(type.getName(), annotation.local(), abstractTypeValidator);
            }
        }

        @Override
        public void check(AnnotationWrapper<Validator> annotation, MethodWrapper methodWrapper, ParameterWrapper parameter, int index, DataCheckable dataCheckable) throws HandlerException {
            String s = annotation.getAnnotation().value() != null && !annotation.getAnnotation().value().isEmpty() ? annotation.getAnnotation().value() : parameter.getType().getTypeName();
            if (!dataCheckable.hasValidator(s)) {
                throw new HandlerException("Validator '" + annotation.getAnnotation().value() + "' not found", new CodePlace(parameter, annotation));
            }
        }

        @Override
        public AbstractTypeValidator<Object, Object> getValidator(Validator annotation, Parameter parameter, int index, DataReadable dataReadable) {
            String s = annotation.value() != null && !annotation.value().isEmpty() ? annotation.value() : parameter.getType().getTypeName();
            AbstractTypeValidator<Object, Object> abstractTypeValidator = dataReadable.getValidator(s);
            if (abstractTypeValidator == null) {
                throw new IllegalArgumentException("No validator found for '" + s + "'");
            }
            return annotation.invert() ? abstractTypeValidator.not() : abstractTypeValidator;
        }
    }
}
