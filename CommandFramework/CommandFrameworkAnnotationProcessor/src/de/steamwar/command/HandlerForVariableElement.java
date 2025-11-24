/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2025 SteamWar.de-Serverteam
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

package de.steamwar.command;

import de.steamwar.command.utils.Pair;
import lombok.Getter;

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.VariableElement;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import java.lang.annotation.Annotation;
import java.lang.annotation.Repeatable;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class HandlerForVariableElement implements Handler.ParameterWrapper {

    @Getter
    private final VariableElement parameter;
    private final Types types;
    private final Elements elements;
    private final boolean varArgs;

    public HandlerForVariableElement(VariableElement variableElement, Types types, Elements elements, boolean varArgs) {
        this.parameter = variableElement;
        this.types = types;
        this.elements = elements;
        this.varArgs = varArgs;
    }

    @Override
    public Handler.TypeWrapper getType() {
        return new HandlerForTypeMirror(parameter.asType(), types, elements);
    }

    @Override
    public boolean isVarArgs() {
        return varArgs;
    }

    @Override
    public boolean isAnnotationPresent(Class<? extends Annotation> annotation) {
        return parameter.getAnnotation(annotation) != null;
    }

    @Override
    public <A extends Annotation> Handler.AnnotationWrapper<A> getAnnotation(Class<A> annotation) {
        A ann = parameter.getAnnotation(annotation);
        AnnotationMirror annMirror = parameter.getAnnotationMirrors()
                .stream()
                .filter(am -> new HandlerForTypeMirror(am.getAnnotationType(), types, elements).is(annotation))
                .findFirst()
                .orElse(null);
        return new HandlerForAnnotationMirror<>(ann, annMirror);
    }

    @Override
    public String getName() {
        return parameter.getSimpleName().toString();
    }

    @Override
    public List<Handler.AnnotationWrapper<?>> getAnnotations() {
        return parameter.getAnnotationMirrors()
                .stream()
                .collect(Collectors.toMap(Function.identity(), annotationMirror -> {
                    Class<?> clazz = getClass(annotationMirror.getAnnotationType().toString());
                    if (clazz == null) return null;
                    return parameter.getAnnotation((Class<? extends Annotation>) clazz);
                }))
                .entrySet()
                .stream()
                .filter(entry -> entry.getValue() != null)
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> {
                    Annotation annotation = entry.getValue();
                    try {
                        Method method = annotation.annotationType().getMethod("value");
                        Class<?> returnType = method.getReturnType();
                        if (!returnType.isArray()) {
                            return List.of(annotation);
                        }
                        Class<?> innerReturnType = returnType.getComponentType();
                        if (!(innerReturnType.isAnnotation() && innerReturnType.isAnnotationPresent(Repeatable.class))) {
                            return List.of(annotation);
                        }
                        Repeatable repeatable = innerReturnType.getAnnotation(Repeatable.class);
                        Class<? extends Annotation> containerType = repeatable.value();
                        if (containerType == returnType) {
                            throw new UnsupportedOperationException("Repeatable annotation must have a container annotation");
                        }
                        try {
                            return Arrays.asList((Annotation[]) method.invoke(annotation));
                        } catch (Exception e) {
                            return List.of(annotation);
                        }
                    } catch (NoSuchMethodException e) {
                        return List.of(annotation);
                    }
                }))
                .entrySet()
                .stream()
                .flatMap(entry -> {
                    return entry.getValue()
                            .stream()
                            .map(annotation -> new Pair<AnnotationMirror, Annotation>(entry.getKey(), annotation));
                })
                .filter(pair -> pair.b.annotationType().isAnnotationPresent(Handler.Implementation.class))
                .map(pair -> new HandlerForAnnotationMirror<>(pair.b, pair.a))
                .collect(Collectors.toList());
    }

    private Class<?> getClass(String name) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            // Ignore
        }
        if (!name.contains(".")) return null;
        Class<?> outerClass = getClass(name.substring(0, name.lastIndexOf('.')));
        if (outerClass == null) return null;
        name = name.substring(name.lastIndexOf('.') + 1);
        for (Class<?> declaredClass : outerClass.getDeclaredClasses()) {
            if (declaredClass.getSimpleName().equals(name)) {
                return declaredClass;
            }
        }
        return null;
    }
}
