/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2020  SteamWar.de-Serverteam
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

package de.steamwar.linkage.types;

import de.steamwar.linkage.LinkageType;
import de.steamwar.linkage.plan.BuildPlan;
import de.steamwar.linkage.plan.FieldBuilder;
import de.steamwar.linkage.plan.MethodBuilder;
import de.steamwar.linkage.plan.ParameterBuilder;

import javax.lang.model.element.*;
import javax.lang.model.type.DeclaredType;
import java.util.HashMap;
import java.util.Map;

public class Listener_SPIGOT implements LinkageType {

    @Override
    public String method() {
        return "link";
    }

    @Override
    public void generateCode(BuildPlan buildPlan, MethodBuilder method, String instance, TypeElement typeElement) {
        Map<String, TypeElement> eventClasses = new HashMap<>();
        Map<TypeElement, ExecutableElement> eventMethods = new HashMap<>();

        typeElement.getEnclosedElements().stream().filter(e -> e.getKind() == ElementKind.METHOD).map(ExecutableElement.class::cast).filter(e -> {
            return e.getAnnotationMirrors().stream().anyMatch(annotationMirror -> {
                return annotationMirror.getAnnotationType().asElement().getSimpleName().toString().equals("EventHandler");
            });
        }).forEach(e -> {
            TypeElement current = ((TypeElement)((DeclaredType) e.getParameters().get(0).asType()).asElement());
            eventClasses.put(current.getQualifiedName().toString(), current);
            eventMethods.put(current, e);
        });

        eventClasses.forEach((s, eventType) -> {
            if (buildPlan.hasMethod(eventType.getSimpleName().toString())) return;
            buildPlan.addImport("org.bukkit.event.HandlerList");
            buildPlan.addImport("org.bukkit.event.Listener");
            buildPlan.addImport("java.util.function.Consumer");
            buildPlan.addImport("org.bukkit.event.EventPriority");
            buildPlan.addImport("org.bukkit.plugin.RegisteredListener");
            buildPlan.addImport("org.bukkit.plugin.EventExecutor");
            buildPlan.addImport(s);
            buildPlan.addField(new FieldBuilder("HandlerList", "handlerList" + eventType.getSimpleName()));
            MethodBuilder methodBuilder = new MethodBuilder(eventType.getSimpleName().toString(), "void");
            methodBuilder.addParameter(new ParameterBuilder("Listener", "listener"));
            methodBuilder.addParameter(new ParameterBuilder("Consumer<" + eventType.getSimpleName() + ">", "consumer"));
            methodBuilder.addParameter(new ParameterBuilder("EventPriority", "eventPriority"));
            methodBuilder.addParameter(new ParameterBuilder("boolean", "ignoreCancelled"));
            methodBuilder.setPrivate(true);
            methodBuilder.addLine("EventExecutor eventExecutor = (l, event) -> {");
            methodBuilder.addLine("    if (event instanceof " + eventType.getSimpleName() + ") {");
            methodBuilder.addLine("        consumer.accept((" + eventType.getSimpleName() + ") event);");
            methodBuilder.addLine("    }");
            methodBuilder.addLine("};");
            methodBuilder.addLine("handlerList" + eventType.getSimpleName() + ".register(new RegisteredListener(listener, eventExecutor, eventPriority, " + getPluginMain() + ".getInstance(), ignoreCancelled));");
            buildPlan.addMethod(methodBuilder);
            method.addLine("handlerList" + eventType.getSimpleName() + " = " + eventType.getSimpleName() + ".getHandlerList();");
        });

        String localInstance = "local" + typeElement.getSimpleName().toString();
        if (!instance.startsWith("new ")) {
            localInstance = instance;
        } else {
            method.addLine(typeElement.getSimpleName() + " " + localInstance + " = " + instance + ";");
        }
        String finalLocalInstance = localInstance;
        eventMethods.forEach((type, executableElement) -> {
            AnnotationMirror eventHandler = executableElement.getAnnotationMirrors().stream().filter(annotationMirror -> annotationMirror.getAnnotationType().asElement().getSimpleName().toString().equals("EventHandler")).findFirst().orElse(null);
            if (eventHandler == null) {
                return;
            }
            String priority = "NORMAL";
            String ignoreCancelled = "false";
            for (Map.Entry<? extends ExecutableElement, ? extends AnnotationValue> entry : eventHandler.getElementValues().entrySet()) {
                if (entry.getKey().getSimpleName().toString().equals("priority")) {
                    priority = entry.getValue().getValue().toString();
                } else if (entry.getKey().getSimpleName().toString().equals("ignoreCancelled")) {
                    ignoreCancelled = entry.getValue().getValue().toString();
                }
            }
            method.addLine(type.getSimpleName().toString() + "(" + finalLocalInstance + ", " + finalLocalInstance + "::" + executableElement.getSimpleName().toString() + ", EventPriority." + priority + ", " + ignoreCancelled + ");");
        });
    }
}
