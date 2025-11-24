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

import lombok.Getter;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import java.util.List;

public class HandlerForExecutableElement implements Handler.MethodWrapper {

    @Getter
    private final ExecutableElement method;
    private final Types types;
    private final Elements elements;

    public HandlerForExecutableElement(ExecutableElement method, Types types, Elements elements) {
        this.method = method;
        this.types = types;
        this.elements = elements;
    }

    @Override
    public String getName() {
        return method.getSimpleName().toString();
    }

    @Override
    public int getParameterCount() {
        return method.getParameters().size();
    }

    @Override
    public Handler.TypeWrapper getReturnType() {
        return new HandlerForTypeMirror(method.getReturnType(), types, elements);
    }

    @Override
    public Handler.ParameterWrapper[] getParameters() {
        Handler.ParameterWrapper[] parameters = new Handler.ParameterWrapper[method.getParameters().size()];
        List<? extends VariableElement> variableElements = method.getParameters();
        for (int i = 0; i < parameters.length; i++) {
            VariableElement variableElement = variableElements.get(i);
            parameters[i] = new HandlerForVariableElement(variableElement, types, elements, i == parameters.length - 1 && method.isVarArgs());
        }
        return parameters;
    }
}
