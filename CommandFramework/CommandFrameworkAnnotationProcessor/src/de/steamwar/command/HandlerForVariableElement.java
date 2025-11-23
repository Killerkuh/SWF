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

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.VariableElement;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import java.lang.annotation.Annotation;
import java.lang.annotation.Repeatable;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class HandlerForVariableElement implements Handler.ParameterWrapper {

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
    public <A extends Annotation> A getAnnotation(Class<A> annotation) {
        return parameter.getAnnotation(annotation);
    }

    @Override
    public String getName() {
        return parameter.getSimpleName().toString();
    }

    @Override
    public List<Annotation> getAnnotations() {
        List<Annotation> annotations = new ArrayList<>();
        for (AnnotationMirror annotationMirror : parameter.getAnnotationMirrors()) {
            Class<?> clazz = getClass(annotationMirror.getAnnotationType().toString());
            if (clazz == null) continue;
            annotations.add(parameter.getAnnotation((Class<? extends Annotation>) clazz));
        }
        List<Annotation> annotationList = new ArrayList<>();
        for (Annotation annotation : annotations) {
            try {
                Method method = annotation.annotationType().getMethod("value");
                Class<?> returnType = method.getReturnType();
                if (!returnType.isArray()) {
                    annotationList.add(annotation);
                    continue;
                }
                Class<?> innerReturnType = returnType.getComponentType();
                if (!(innerReturnType.isAnnotation() && innerReturnType.isAnnotationPresent(Repeatable.class))) {
                    annotationList.add(annotation);
                    continue;
                }
                Repeatable repeatable = innerReturnType.getAnnotation(Repeatable.class);
                Class<? extends Annotation> containerType = repeatable.value();
                if (containerType == returnType) {
                    throw new UnsupportedOperationException("Repeatable annotation must have a container annotation");
                }
                try {
                    Annotation[] innerAnnotations = (Annotation[]) method.invoke(annotation);
                    Collections.addAll(annotationList, innerAnnotations);
                } catch (Exception e) {
                    annotationList.add(annotation);
                }
            } catch (NoSuchMethodException e) {
                annotationList.add(annotation);
            }
        }
        annotationList.removeIf(annotation -> !annotation.annotationType().isAnnotationPresent(Handler.Implementation.class));
        return annotationList;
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
