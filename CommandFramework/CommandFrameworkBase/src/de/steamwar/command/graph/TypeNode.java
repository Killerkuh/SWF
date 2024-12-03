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

import de.steamwar.command.Handler;
import de.steamwar.command.PreviousArguments;
import de.steamwar.command.utils.Triple;

import java.lang.reflect.Parameter;
import java.util.Collection;
import java.util.List;

public class TypeNode<E> extends AbstractTypeNode<E> {

    public TypeNode(Parameter parameter, int index, Handler.DataReadable dataReadable) {
        super(parameter, index, dataReadable);
    }

    @Override
    public boolean execute(E executor, NodeData nodeData) {
        Triple<Object, Boolean, Boolean> argument = argument(executor, nodeData);
        if (!argument.b) return false;
        nodeData.add(name, argument.a);
        if (!argument.c) nodeData.consume();

        for (Node<E> child : children) {
            if (child.execute(executor, nodeData)) return true;
        }

        nodeData.remove();
        if (!argument.c) nodeData.unconsume();
        return false;
    }

    @Override
    public void tabComplete(E executor, NodeData nodeData, List<Collection<String>> completions) {
        if (nodeData.hasOneLeft()) {
            PreviousArguments previousArguments = nodeData.toPreviousArguments();
            Collection<String> tabCompletions = typeMapper.tabComplete(executor, previousArguments, nodeData.current());
            completions.add(tabCompletions);

            if (typeMapper.appendNextElementTabCompletions()) {
                for (Node<E> child : children) {
                    child.tabComplete(executor, nodeData, completions);
                }
            }
            return;
        }

        Triple<Object, Boolean, Boolean> argument = argument(executor, nodeData);
        if (!argument.b) return;
        nodeData.add(name, argument.a);
        if (!argument.c) nodeData.consume();

        for (Node<E> child : children) {
            child.tabComplete(executor, nodeData, completions);
        }

        nodeData.remove();
        if (!argument.c) nodeData.unconsume();
    }

    @Override
    public int nodeCost() {
        return type == String.class ? 1 : 2;
    }
}
