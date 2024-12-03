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
import de.steamwar.command.handler.ArrayLengthHandler;
import de.steamwar.command.handler.UniqueHandler;
import de.steamwar.command.utils.Triple;

import java.lang.reflect.Array;
import java.lang.reflect.Parameter;
import java.util.*;

public abstract class AbstractArrayNode<E> extends AbstractTypeNode<E> {

    protected final boolean unique;
    protected final int minArrayLength;
    protected final int maxArrayLength;
    protected final String error;

    protected AbstractArrayNode(Parameter parameter, int index, Handler.DataReadable dataReadable) {
        super(parameter, index, dataReadable);

        this.unique = UniqueHandler.isPresent(parameter);
        this.minArrayLength = ArrayLengthHandler.getMin(parameter);
        this.maxArrayLength = ArrayLengthHandler.getMax(parameter);
        this.error = ArrayLengthHandler.getError(parameter);
    }

    @Override
    public void tabComplete(E executor, NodeData nodeData, List<Collection<String>> completions) {
        Object array = Array.newInstance(type, Math.min(nodeData.unparsedArgumentsSize(), maxArrayLength));

        int i = 0;
        while (!nodeData.hasOneLeft()) {
            if (i >= minArrayLength) {
                for (Node<E> child : children) {
                    child.tabComplete(executor, nodeData, completions);
                }
            }

            nodeData.add(name, arrayCopy(array, i));
            Triple<Object, Boolean, Boolean> argument = argument(executor, nodeData);
            nodeData.remove();

            if (!argument.b) {
                for (; i > 0; i--) nodeData.unconsume();
                return;
            }
            nodeData.consume();
            Array.set(array, i, argument.a);
            i++;
        }
        nodeData.add(name, arrayCopy(array, i));
        if (i < maxArrayLength) {
            PreviousArguments previousArguments = nodeData.toPreviousArguments();
            if (unique) {
                Map<Object, List<String>> mapped = new HashMap<>();
                for (String s : typeMapper.tabComplete(executor, previousArguments, nodeData.current())) {
                    mapped.computeIfAbsent(typeMapper.map(executor, previousArguments, s), object -> new ArrayList<>())
                            .add(s);
                }
                for (int j = 0; j < i; j++) {
                    mapped.remove(Array.get(array, j));
                }
                mapped.forEach((object, strings) -> {
                    completions.add(strings);
                });
            } else {
                completions.add(typeMapper.tabComplete(executor, previousArguments, nodeData.current()));
            }
        }
        if (i >= minArrayLength) {
            for (Node<E> child : children) {
                child.tabComplete(executor, nodeData, completions);
            }
        }
        nodeData.remove();
        for (; i > 0; i--) nodeData.unconsume();
    }

    protected Object arrayCopy(Object array, int newLength) {
        Object newArray = Array.newInstance(type, newLength);
        System.arraycopy(array, 0, newArray, 0, Math.min(Array.getLength(array), newLength));
        return newArray;
    }

    @Override
    public int nodeCost() {
        return minArrayLength * 2 + super.nodeCost();
    }
}
