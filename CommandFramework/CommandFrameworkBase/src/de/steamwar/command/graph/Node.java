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

import de.steamwar.command.annotations.Name;

import java.lang.reflect.Parameter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public abstract class Node<E> {

    protected final Parameter parameter;
    protected final String name;
    protected final List<Node<E>> children = new ArrayList<>();

    protected Node(Parameter parameter) {
        this.parameter = parameter;
        if (parameter == null) {
            this.name = null;
            return;
        }

        Name name = parameter.getAnnotation(Name.class);
        if (name == null) {
            this.name = parameter.getName();
        } else {
            this.name = name.value();
        }
    }

    public abstract boolean execute(E executor, NodeData nodeData);
    public abstract void tabComplete(E executor, NodeData nodeData, List<Collection<String>> completions);

    public final Node<E> addChild(Parameter parameter, Node<E> child) {
        for (Node<E> currentChild : children) {
            if (currentChild.equals(parameter, child)) {
                return currentChild;
            }
        }
        children.add(child);
        return child;
    }

    public abstract boolean equals(Parameter parameter, Node<E> children);

    public int nodeCost() {
        return 2;
    }

    public final int sort() {
        AtomicInteger max = new AtomicInteger(0);
        if (children.size() == 1) {
            return children.get(0).sort() + nodeCost();
        }
        children.sort(Comparator.comparingInt(value -> {
            int sort = value.sort();
            if (sort > max.get()) max.set(sort);
            return -sort;
        }));
        return max.get() + nodeCost();
    }
}
