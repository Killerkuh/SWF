/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2023  SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.command.graph;

import de.steamwar.command.AbstractTypeValidator;
import de.steamwar.command.CommandUtils;
import de.steamwar.command.Handler;
import de.steamwar.command.handler.AllowNullHandler;
import de.steamwar.command.utils.Pair;

import java.lang.annotation.Annotation;
import java.lang.reflect.Parameter;
import java.util.*;

public abstract class AbstractValidationNode<E> extends Node<E> {

    private static final AbstractTypeValidator<?, ?> NON_NULL_VALIDATOR = (AbstractTypeValidator<Object, Object>) (sender, value, messageSender) -> value != null;

    protected final List<Annotation> annotations;
    protected final List<Pair<Annotation, Handler.HandlerParameter>> handlerParameters;
    protected final List<AbstractTypeValidator<E, Object>> validators = new ArrayList<>();

    protected AbstractValidationNode(Parameter parameter, int index, Handler.DataReadable dataReadable) {
        super(parameter);
        annotations = CommandUtils.getAnnotations(parameter, Handler.HandlerParameter.class);
        List<Pair<Annotation, Handler.HandlerParameter>> pairs = new ArrayList<>();
        for (Annotation annotation : annotations) {
            Handler.Implementation implementation = annotation.annotationType().getAnnotation(Handler.Implementation.class);
            try {
                pairs.add(new Pair<>(annotation, (Handler.HandlerParameter) implementation.value().getConstructor().newInstance()));
            } catch (Exception e) {
                throw new SecurityException(e);
            }
        }
        handlerParameters = pairs;

        initializeValidators(handlerParameters, parameter, index, dataReadable);
    }

    private void initializeValidators(List<Pair<Annotation, Handler.HandlerParameter>> pairs, Parameter parameter, int index, Handler.DataReadable dataReadable) {
        pairs.sort(Comparator.comparingInt(p -> p.b.getValidatorPriority()));
        for (Pair<Annotation, Handler.HandlerParameter> pair : pairs) {
            AbstractTypeValidator<E, Object> validator = pair.b.getValidator(pair.a, parameter, index, dataReadable);
            if (validator != null) {
                validators.add(validator);
            }
        }

        if (!AllowNullHandler.isPresent(parameter)) {
            validators.add((AbstractTypeValidator<E, Object>) NON_NULL_VALIDATOR);
        }
    }

    @Override
    public boolean equals(Parameter parameter, Node<E> children) {
        if (this.parameter.getType() != parameter.getType()) {
            return false;
        }

        Annotation[] annotations = this.parameter.getAnnotations();
        Annotation[] currentAnnotations = parameter.getAnnotations();

        if (annotations.length == 0 && currentAnnotations.length == 0) {
            return true;
        }

        if (annotations.length != currentAnnotations.length) {
            return false;
        }

        Map<Class<?>, Annotation> annotationMap = new HashMap<>();
        boolean duplicate = false;
        for (Annotation annotation : annotations) {
            if (annotationMap.put(annotation.annotationType(), annotation) != null) {
                duplicate = true;
                break;
            }
        }
        if (duplicate) {
            return false;
        }

        for (Annotation annotation : currentAnnotations) {
            Annotation other = annotationMap.get(annotation.annotationType());
            if (!annotation.equals(other)) {
                continue;
            }
            annotationMap.remove(annotation.annotationType());
        }
        return annotationMap.isEmpty();
    }
}
