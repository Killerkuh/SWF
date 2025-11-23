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
import java.util.ArrayList;
import java.util.Arrays;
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
            annotations.addAll(Arrays.asList(parameter.getAnnotationsByType((Class<? extends Annotation>) clazz)));
        }
        annotations.removeIf(annotation -> !annotation.annotationType().isAnnotationPresent(Handler.Implementation.class));
        return annotations;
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
