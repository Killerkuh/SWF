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
import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public class MethodBuilder {

    private final String name;
    private final String returnType;
    private List<ParameterBuilder> parameters = new ArrayList<>();
    private List<String> lines = new ArrayList<>();
    private boolean isPrivate = false;

    public void addParameter(ParameterBuilder parameterBuilder) {
        parameters.add(parameterBuilder);
    }

    public void addLine(String line) {
        lines.add(line);
    }

    public String getMethodName() {
        return name;
    }

    public void setPrivate(boolean isPrivate) {
        this.isPrivate = isPrivate;
    }

    public void write(BufferedWriter writer) throws IOException {
        writer.write("    " + (isPrivate ? "private" : "public") + " static " + returnType + " " + getMethodName() + "(");
        for (int i = 0; i < parameters.size(); i++) {
            parameters.get(i).write(writer);
            if (i < parameters.size() - 1) {
                writer.write(", ");
            }
        }
        writer.write(") {");
        for (String line : lines) {
            writer.write("\n");
            writer.write("        " + line);
        }
        writer.write("\n");
        writer.write("    }\n");
    }
}
