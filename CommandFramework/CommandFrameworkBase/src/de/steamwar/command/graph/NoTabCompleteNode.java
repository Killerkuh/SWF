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

import java.lang.reflect.Parameter;
import java.util.Collection;
import java.util.List;

public class NoTabCompleteNode<E> extends Node<E> {

    public NoTabCompleteNode() {
        super(null);
    }

    @Override
    public boolean execute(E executor, NodeData nodeData) {
        for (Node<E> child : children) {
            if (child.execute(executor, nodeData)) return true;
        }
        return false;
    }

    @Override
    public void tabComplete(E executor, NodeData nodeData, List<Collection<String>> completions) {
        // Do nothing
    }

    @Override
    public boolean equals(Parameter parameter, Node<E> children) {
        return children instanceof NoTabCompleteNode;
    }
}
