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

import de.steamwar.command.CommandFrameworkException;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

public class ExecuteNode<E> extends Node<E> {

    private final Object self;
    private final Method method;

    public ExecuteNode(Object self, Method method) {
        super(null);
        this.self = self;
        this.method = method;
    }

    @Override
    public boolean execute(E executor, NodeData nodeData) {
        for (Node<E> child : children) {
            if (child.execute(executor, nodeData)) {
                return true;
            }
        }

        if (nodeData.hasMore()) {
            return false;
        }

        try {
            method.invoke(self, nodeData.mapped());
            return true;
        } catch (InvocationTargetException e) {
            throw new CommandFrameworkException(e, nodeData.alias(), nodeData.args());
        } catch (IllegalAccessException | RuntimeException e) {
            return false;
        }
    }

    @Override
    public void tabComplete(E executor, NodeData nodeData, List<Collection<String>> completions) {
        for (Node<E> child : children) {
            child.tabComplete(executor, nodeData, completions);
        }
    }

    @Override
    public boolean equals(Parameter parameter, Node<E> children) {
        if (children instanceof ExecuteNode) {
            String parameters = Arrays.stream(method.getParameters()).map(par -> {
                String annotations = Arrays.stream(par.getAnnotations())
                        .map(annotation -> "@" + annotation.getClass().getSimpleName())
                        .collect(Collectors.joining(" "));
                if (par.isVarArgs()) {
                    return annotations + (annotations.isEmpty() ? "" : " ") + par.getType().componentType().getSimpleName() + "...";
                } else {
                    return annotations + (annotations.isEmpty() ? "" : " ") + par.getType().getSimpleName();
                }
            }).collect(Collectors.joining(", "));
            throw new UnsupportedOperationException("Command with parameters " + parameters + " is already defined in " + self.getClass().getName());
        }
        return children instanceof ExecuteNode;
    }
}
