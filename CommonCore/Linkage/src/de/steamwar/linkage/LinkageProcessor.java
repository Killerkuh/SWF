/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2024 SteamWar.de-Serverteam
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

package de.steamwar.linkage;

import de.steamwar.linkage.plan.BuildPlan;
import de.steamwar.linkage.plan.FieldBuilder;
import de.steamwar.linkage.plan.MethodBuilder;
import de.steamwar.linkage.types.Plain_GENERIC;
import lombok.Cleanup;
import lombok.Getter;
import lombok.SneakyThrows;

import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeMirror;
import javax.tools.Diagnostic;
import javax.tools.FileObject;
import javax.tools.StandardLocation;
import java.io.*;
import java.lang.annotation.Annotation;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@SupportedAnnotationTypes("de.steamwar.linkage.Linked")
public class LinkageProcessor extends AbstractProcessor {

    private static Context context;

    @Getter
    private static String pluginMain;

    private String name;
    private String className;

    private Set<String> disabledFeatures = new HashSet<>();

    private Messager messager;
    private boolean processed = false;

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @SneakyThrows
    @Override
    public synchronized void init(ProcessingEnvironment processingEnv) {
        super.init(processingEnv);
        messager = processingEnv.getMessager();
        className = "LinkageUtils";
        disabledFeatures();
    }

    @SneakyThrows
    private void mainClass(File projectDir) {
        Optional<File> pluginYMLFile = Files.walk(projectDir.toPath())
                .map(Path::toFile)
                .filter(File::isFile)
                .filter(f -> f.getName().equals("plugin.yml") || f.getName().equals("bungee.yml"))
                .findFirst();
        if (!pluginYMLFile.isPresent()) {
            messager.printMessage(Diagnostic.Kind.ERROR, "Could not find plugin.yml or bungee.yml");
            return;
        }
        context = pluginYMLFile.get().getName().equals("bungee.yml") ? Context.BUNGEE : Context.SPIGOT;
        @Cleanup BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(pluginYMLFile.get())));
        Optional<String> mainName = reader.lines()
                .filter(line -> line.startsWith("main:"))
                .map(line -> line.substring(line.indexOf(':') + 1).trim())
                .findFirst();
        if (mainName.isPresent()) {
            pluginMain = mainName.get();
        } else {
            messager.printMessage(Diagnostic.Kind.ERROR, "Could not find main class in plugin.yml or bungee.yml");
        }
    }

    @SneakyThrows
    private void disabledFeatures() {
        File file = new File(System.getProperty("user.dir"), "disabled-features.txt");
        if (!file.exists()) return;
        @Cleanup BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file)));
        reader.lines()
                .map(String::trim)
                .filter(line -> !line.isEmpty())
                .filter(line -> !line.startsWith("#"))
                .forEach(disabledFeatures::add);
    }

    private File getFile(File file, Predicate<File> predicate) {
        while (file != null) {
            if (predicate.test(file)) return file;
            file = file.getParentFile();
        }
        return null;
    }

    @SneakyThrows
    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
        if (processed) return false;
        processed = true;

        URI uri = processingEnv.getFiler().createResource(StandardLocation.SOURCE_OUTPUT, "", ".ignore").toUri();
        File file = getFile(new File(uri.toString().substring(7)), f -> {
            return !f.getName().contains("_") && new File(f, "build.gradle.kts").exists();
        });

        name = file.getName().replaceAll("[^a-zA-Z]", "").toLowerCase();
        mainClass(file);

        FileObject fileObject = processingEnv.getFiler().createSourceFile("de.steamwar." + name + ".linkage.LinkageUtils");

        Writer writer = fileObject.openWriter();
        BuildPlan buildPlan = new BuildPlan("de.steamwar." + name + ".linkage", className);

        Set<TypeElement> disabledElements = new HashSet<>();

        Set<TypeElement> elements = roundEnv.getElementsAnnotatedWith(Linked.class).stream()
                .filter(element -> element.getKind() == ElementKind.CLASS)
                .map(TypeElement.class::cast)
                .peek(element -> {
                    String featureName = element.getAnnotation(Linked.class).feature();
                    if (featureName.isEmpty()) {
                        String tempName = element.getQualifiedName().toString();
                        if (tempName.contains(".features.")) {
                            tempName = tempName.substring(tempName.indexOf(".features.") + 10);
                            featureName = tempName.substring(0, tempName.indexOf('.'));
                        } else {
                            tempName = tempName.substring(0, tempName.lastIndexOf('.'));
                            featureName = tempName.substring(tempName.lastIndexOf('.') + 1);
                        }
                    }
                    if (disabledFeatures.contains(featureName) || disabledFeatures.contains("*")) {
                        disabledElements.add(element);
                    }
                })
                .peek(typeElement -> System.out.println("Found element: " + typeElement.getQualifiedName().toString()))
                .collect(Collectors.toSet());

        Map<Set<String>, List<TypeElement>> groupedByChecks = elements.stream()
                .collect(Collectors.groupingBy(element -> checks(element, buildPlan)));

        Map<String, TypeElement> neededFields = new HashMap<>();
        Set<Runnable> fieldInjections = new HashSet<>();
        for (TypeElement typeElement : elements) {
            if (getLinkagesOfType(typeElement).size() > 1) {
                neededFields.put(typeElement.getQualifiedName().toString(), typeElement);
            }

            List<VariableElement> variableElements = typeElement.getEnclosedElements().stream()
                    .filter(e -> e.getKind() == ElementKind.FIELD)
                    .map(VariableElement.class::cast)
                    .filter(e -> e.getAnnotation(LinkedInstance.class) != null)
                    .collect(Collectors.toList());
            if (variableElements.isEmpty()) continue;

            for (VariableElement variableElement : variableElements) {
                if (!variableElement.getModifiers().contains(Modifier.PUBLIC)) {
                    messager.printMessage(Diagnostic.Kind.ERROR, "Field " + variableElement.getSimpleName() + " must be public", variableElement);
                    continue;
                }
                if (variableElement.getModifiers().contains(Modifier.STATIC)) {
                    messager.printMessage(Diagnostic.Kind.ERROR, "Field " + variableElement.getSimpleName() + " must be non static", variableElement);
                    continue;
                }
                if (variableElement.getModifiers().contains(Modifier.FINAL)) {
                    messager.printMessage(Diagnostic.Kind.ERROR, "Field " + variableElement.getSimpleName() + " must be non final", variableElement);
                    continue;
                }
                TypeElement fieldType = (TypeElement) ((DeclaredType) variableElement.asType()).asElement();
                if (disabledElements.contains(fieldType)) {
                    continue;
                }
                if (disabledElements.contains(typeElement)) {
                    continue;
                }
                neededFields.put(typeElement.getQualifiedName().toString(), typeElement);
                neededFields.put(fieldType.getQualifiedName().toString(), fieldType);

                fieldInjections.add(() -> {
                    specialElements(typeElement, buildPlan, buildPlan::addStaticLine, () -> {
                        buildPlan.addStaticLine(getElement(typeElement, neededFields) + "." + variableElement.getSimpleName().toString() + " = " + getElement((TypeElement) ((DeclaredType) variableElement.asType()).asElement(), neededFields) + ";");
                    });
                });
            }
        }
        neededFields.forEach((s, typeElement) -> {
            if (disabledElements.contains(typeElement)) return;
            buildPlan.addImport(typeElement.getQualifiedName().toString());
            String t = typeElement.getSimpleName().toString();
            t = t.substring(0, 1).toLowerCase() + t.substring(1);
            buildPlan.addField(new FieldBuilder(typeElement.getSimpleName().toString(), t));

            String finalT = t;
            specialElements(typeElement, buildPlan, buildPlan::addStaticLine, () -> {
                buildPlan.addStaticLine(finalT + " = new " + typeElement.getSimpleName().toString() + "();");
            });
        });
        fieldInjections.forEach(Runnable::run);

        Map<String, MethodBuilder> methods = new HashMap<>();
        for (Map.Entry<Set<String>, List<TypeElement>> entry : groupedByChecks.entrySet()) {
            Map<String, Map<TypeElement, List<LinkageType>>> groupedByMethod = new HashMap<>();
            for (TypeElement typeElement : entry.getValue()) {
                for (Map.Entry<String, List<LinkageType>> linkages : getLinkagesOfType(typeElement).entrySet()) {
                    groupedByMethod.computeIfAbsent(linkages.getKey(), ignored -> new HashMap<>())
                            .put(typeElement, linkages.getValue());
                }
            }

            for (Map.Entry<String, Map<TypeElement, List<LinkageType>>> group : groupedByMethod.entrySet()) {
                MethodBuilder method = methods.computeIfAbsent(group.getKey(), s -> {
                    MethodBuilder methodBuilder = new MethodBuilder(s, "void");
                    buildPlan.addMethod(methodBuilder);
                    return methodBuilder;
                });

                boolean generated = false;
                for (Map.Entry<TypeElement, List<LinkageType>> toGenerate : group.getValue().entrySet()) {
                    if (disabledElements.contains(toGenerate.getKey())) continue;
                    if (!generated && !entry.getKey().isEmpty()) {
                        method.addLine("if (" + String.join(" && ", entry.getKey()) + ") {");
                        generated = true;
                    }
                    TypeElement typeElement = toGenerate.getKey();
                    String instance = getElement(typeElement, neededFields);
                    if (toGenerate.getValue().size() > 1 && instance.startsWith("new ")) {
                        method.addLine(typeElement.getSimpleName() + " local" + typeElement.getSimpleName().toString() + " = " + instance + ";");
                        instance = "local" + typeElement.getSimpleName().toString();
                    }
                    String finalInstance = instance;
                    toGenerate.getValue().forEach(linkageType -> {
                        buildPlan.addImport(typeElement.getQualifiedName().toString());
                        linkageType.generateCode(buildPlan, method, finalInstance, typeElement);
                    });
                }
                if (generated && !entry.getKey().isEmpty()) method.addLine("}");
            }
        }

        BufferedWriter bufferedWriter = new BufferedWriter(writer);
        buildPlan.write(bufferedWriter);
        bufferedWriter.close();
        return true;
    }

    private String getElement(TypeElement typeElement, Map<String, TypeElement> neededFields) {
        String s = typeElement.getSimpleName().toString();
        if (neededFields.containsKey(typeElement.getQualifiedName().toString())) {
            return s.substring(0, 1).toLowerCase() + s.substring(1);
        }
        return "new " + s + "()";
    }

    private Set<String> checks(TypeElement typeElement, BuildPlan buildPlan) {
        Set<String> checks = new HashSet<>();
        MinVersion minVersion = typeElement.getAnnotation(MinVersion.class);
        MaxVersion maxVersion = typeElement.getAnnotation(MaxVersion.class);
        EventMode eventMode = typeElement.getAnnotation(EventMode.class);
        PluginCheck[] pluginChecks = typeElement.getAnnotationsByType(PluginCheck.class);
        if (context == Context.SPIGOT) {
            errorOnNonNull(typeElement, eventMode);
            if (minVersion != null) {
                buildPlan.addImport("de.steamwar.core.Core");
                checks.add("Core.getVersion() >= " + minVersion.value());
            }
            if (maxVersion != null) {
                buildPlan.addImport("de.steamwar.core.Core");
                checks.add("Core.getVersion() <= " + maxVersion.value());
            }
            if (pluginChecks.length != 0) {
                buildPlan.addImport("org.bukkit.Bukkit");
                Arrays.stream(pluginChecks).map(pluginCheck -> {
                    return "Bukkit.getPluginManager().getPlugin(\"" + pluginCheck.value() + "\") " + (pluginCheck.has() == PluginCheck.Has.THIS ? "!" : "=") + "= null";
                }).forEach(checks::add);
            }
        } else {
            errorOnNonNull(typeElement, minVersion, maxVersion);
            if (eventMode != null) {
                buildPlan.addImport("de.steamwar.bungeecore.BungeeCore");
                checks.add(eventMode.value().getPrefix() + "BungeeCore.EVENT_MODE");
            }
            if (pluginChecks.length != 0) {
                buildPlan.addImport("net.md_5.bungee.BungeeCord");
                Arrays.stream(pluginChecks).map(pluginCheck -> {
                    return "BungeeCord.getPluginManager().getPlugin(\"" + pluginCheck.value() + "\") " + (pluginCheck.has() == PluginCheck.Has.THIS ? "!" : "=") + "= null";
                }).forEach(checks::add);
            }
        }
        return checks;
    }

    private void specialElements(TypeElement typeElement, BuildPlan buildPlan, Consumer<String> stringConsumer, Runnable inner) {
        Set<String> checks = checks(typeElement, buildPlan);
        if (!checks.isEmpty()) stringConsumer.accept("if (" + String.join(" && ", checks) + ") {");
        inner.run();
        if (!checks.isEmpty()) stringConsumer.accept("}");
    }

    private void errorOnNonNull(TypeElement typeElement, Annotation... annotations) {
        for (Annotation annotation : annotations) {
            if (annotation != null) {
                messager.printMessage(Diagnostic.Kind.ERROR, annotation.annotationType().getSimpleName() + " is not supported in " + context.name(), typeElement);
            }
        }
    }

    private Plain_GENERIC plain_GENERIC = new Plain_GENERIC();

    private Map<String, List<LinkageType>> getLinkagesOfType(TypeElement typeElement) {
        Map<String, List<LinkageType>> linkages = new HashMap<>();
        Stream.concat(Stream.of(typeElement.getSuperclass()), typeElement.getInterfaces().stream())
                .map(this::resolveSingle)
                .filter(Objects::nonNull)
                .forEach(linkageType -> linkages.computeIfAbsent(linkageType.method(), s -> new ArrayList<>()).add(linkageType));
        if (linkages.size() == 1 && linkages.containsKey("unlink")) {
            linkages.put(plain_GENERIC.method(), Collections.singletonList(plain_GENERIC));
        }
        return linkages;
    }

    private LinkageType resolveSingle(TypeMirror typeMirror) {
        String qualifier = typeMirror.toString();
        if (qualifier.contains("<")) qualifier = qualifier.substring(0, qualifier.indexOf('<'));
        qualifier = qualifier.substring(qualifier.lastIndexOf('.') + 1);
        try {
            return (LinkageType) Class.forName("de.steamwar.linkage.types." + qualifier + "_" + context.name()).getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            // Ignore
        }
        try {
            return (LinkageType) Class.forName("de.steamwar.linkage.types." + qualifier + "_GENERIC").getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            // Ignore
        }
        return null;
    }
}
