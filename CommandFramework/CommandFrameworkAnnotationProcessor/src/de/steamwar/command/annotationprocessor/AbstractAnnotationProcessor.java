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

package de.steamwar.command.annotationprocessor;

import de.steamwar.command.Handler;
import de.steamwar.command.HandlerForAnnotationMirror;
import de.steamwar.command.HandlerForExecutableElement;
import de.steamwar.command.HandlerForVariableElement;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.Messager;
import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import javax.tools.Diagnostic;
import java.lang.annotation.Annotation;
import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public abstract class AbstractAnnotationProcessor extends AbstractProcessor {

    private Messager messager;
    private Types types;
    private Elements elements;

    public abstract Class<? extends Annotation> getAnnotationClass();

    @Override
    public synchronized void init(ProcessingEnvironment processingEnv) {
        super.init(processingEnv);
        this.messager = processingEnv.getMessager();
        this.types = processingEnv.getTypeUtils();
        this.elements = processingEnv.getElementUtils();
    }

    @Override
    public Set<String> getSupportedAnnotationTypes() {
        return Collections.singleton(this.getAnnotationClass().getCanonicalName());
    }

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        List<ExecutableElement> elements = roundEnv.getElementsAnnotatedWith(getAnnotationClass())
                .stream()
                .filter(element -> element.getKind() == ElementKind.METHOD)
                .map(ExecutableElement.class::cast)
                .collect(Collectors.toList());
        if (elements.isEmpty()) return false;
        elements.forEach(element -> {
            checkMethodAnnotation(element, element.getAnnotation(getAnnotationClass()));
        });
        return false;
    }

    private Handler getHandler(Annotation annotation, Element element) {
        Handler.Implementation implementation = annotation.annotationType().getAnnotation(Handler.Implementation.class);
        if (implementation == null) return null;
        try {
            return implementation.value().getConstructor().newInstance();
        } catch (NoSuchMethodException | InstantiationException | IllegalAccessException |
                 InvocationTargetException e) {
            messager.printMessage(Diagnostic.Kind.ERROR, "Handler " + implementation.value().getName() + " cannot be used to check the argument validity", element);
            return null;
        }
    }

    private void checkMethodAnnotation(ExecutableElement method, Annotation annotation) {
        Handler handler = getHandler(annotation, method);
        if (handler == null) return;
        if (!(handler instanceof Handler.HandlerMethod)) {
            messager.printMessage(Diagnostic.Kind.ERROR, "Handler " + handler.getClass().getName() + " is not a HandlerMethod", method);
            return;
        }
        Handler.HandlerMethod handlerMethod = (Handler.HandlerMethod) handler;
        try {
            handlerMethod.check(new HandlerForAnnotationMirror(annotation, null), new HandlerForExecutableElement(method, types, elements), DataCheckableImpl.INSTANCE);
        } catch (Handler.HandlerException e) {
            Handler.CodePlace codePlace = e.getCodePlace();
            AnnotationMirror[] annotationMirrors = new AnnotationMirror[0];
            if (codePlace.getAnnotations().length > 0) {
                annotationMirrors = Arrays.stream(codePlace.getAnnotations())
                        .map(annotationWrapper -> (HandlerForAnnotationMirror) annotationWrapper)
                        .map(HandlerForAnnotationMirror::getAnnotationMirror)
                        .toArray(AnnotationMirror[]::new);
            }
            Element element = null;
            if (codePlace.getMethod() != null) {
                element = ((HandlerForExecutableElement) codePlace.getMethod()).getMethod();
            } else if (codePlace.getParameter() != null) {
                element = ((HandlerForVariableElement) codePlace.getParameter()).getParameter();
            }

            if (annotationMirrors.length > 0) {
                for  (int i = 0; i < annotationMirrors.length; i++) {
                    messager.printMessage(Diagnostic.Kind.ERROR, e.getMessage(), element, annotationMirrors[i]);
                }
            } else {
                messager.printMessage(Diagnostic.Kind.ERROR, e.getMessage(), element);
            }
        }
    }

    private static final class DataCheckableImpl implements Handler.DataCheckable {

        private static final DataCheckableImpl INSTANCE = new DataCheckableImpl();

        @Override
        public boolean hasExecutorMapper(Class<?> clazz) {
            return true;
        }

        @Override
        public boolean hasMapper(String key) {
            return true;
        }

        @Override
        public boolean hasValidator(String key) {
            return true;
        }

        @Override
        public boolean hasSupplier(String key) {
            return true;
        }
    }
}
