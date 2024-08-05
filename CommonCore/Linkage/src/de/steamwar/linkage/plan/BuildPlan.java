/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2022  SteamWar.de-Serverteam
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

package de.steamwar.linkage.plan;

import lombok.RequiredArgsConstructor;

import java.io.BufferedWriter;
import java.io.IOException;
import java.util.*;

@RequiredArgsConstructor
public class BuildPlan {

    private final String packageName;
    private Set<String> imports = new HashSet<>();
    private final String className;

    private List<FieldBuilder> fieldBuilders = new ArrayList<>();
    private Map<String, MethodBuilder> methodBuilderMap = new HashMap<>();
    private List<String> staticLines = new ArrayList<>();

    public void addImport(String importName) {
        imports.add(importName);
    }

    public void addField(FieldBuilder fieldBuilder) {
        fieldBuilders.add(fieldBuilder);
    }

    public void addMethod(MethodBuilder methodBuilder) {
        methodBuilderMap.put(methodBuilder.getMethodName(), methodBuilder);
    }

    public boolean hasMethod(String methodName) {
        return methodBuilderMap.containsKey(methodName);
    }

    public void addStaticLine(String line) {
        staticLines.add(line);
    }

    public void write(BufferedWriter writer) throws IOException {
        writer.write("package " + packageName + ";\n");
        if (!imports.isEmpty()) {
            writer.write("\n");
            for (String importName : imports) {
                writer.write("import " + importName + ";\n");
            }
        }
        writer.write("\n");
        writer.write("public class " + className + " {\n");
        if (!fieldBuilders.isEmpty()) {
            for (FieldBuilder fieldBuilder : fieldBuilders) {
                fieldBuilder.write(writer);
            }
            writer.write("\n");
        }
        if (!staticLines.isEmpty()) {
            writer.write("    static {\n");
            for (String line : staticLines) {
                writer.write("        " + line + "\n");
            }
            writer.write("    }\n");
            writer.write("\n");
        }
        for (MethodBuilder methodBuilder : methodBuilderMap.values()) {
            methodBuilder.write(writer);
            writer.write("\n");
        }
        writer.write("}\n");
    }
}
