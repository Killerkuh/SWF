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
import de.steamwar.command.handler.GreedyHandler;
import de.steamwar.command.utils.Triple;

import java.lang.reflect.Array;
import java.lang.reflect.Parameter;
import java.util.HashSet;
import java.util.Set;

public class GreedyArrayNode<E> extends AbstractArrayNode<E> {

    protected final int backTrackingDepth;

    public GreedyArrayNode(Parameter parameter, int index, Handler.DataReadable dataReadable) {
        super(parameter, index, dataReadable);
        this.backTrackingDepth = GreedyHandler.getBackTrackingDepth(parameter);
    }

    @Override
    public boolean execute(E executor, NodeData nodeData) {
        int min = Math.min(nodeData.unparsedArgumentsSize(), minArrayLength);
        int max = Math.min(nodeData.unparsedArgumentsSize(), maxArrayLength);
        if (max < minArrayLength) {
            nodeData.send(error, 0, minArrayLength);
            return false;
        }

        Object array = Array.newInstance(type, max);
        Set<Object> seen = new HashSet<>();

        int i = 0;
        for (; i < max; i++) {
            nodeData.add(name, arrayCopy(array, i));
            Triple<Object, Boolean, Boolean> argument = argument(executor, nodeData);
            nodeData.remove();

            if (!argument.b || (unique && !seen.add(argument.a))) {
                if (i < minArrayLength) {
                    nodeData.send(error, i, minArrayLength);
                    for (; i > 0; i--) nodeData.unconsume();
                    return false;
                }
                break;
            }
            Array.set(array, i, argument.a);
            nodeData.consume();
        }

        int backTrackingDepth = i - this.backTrackingDepth;
        for (; i >= min; i--) {
            Object copiedArray = arrayCopy(array, i);
            nodeData.add(name, copiedArray);
            if (validate(executor, copiedArray, nodeData)) {
                for (Node<E> child : children) {
                    if (child.execute(executor, nodeData)) {
                        return true;
                    }
                }
            }
            nodeData.remove();
            if (i <= backTrackingDepth) {
                break;
            }
            if (i > 0) {
                nodeData.unconsume();
            }
        }
        if (i < minArrayLength) nodeData.send(error, i, minArrayLength);
        for (; i > 0; i--) nodeData.unconsume();
        return false;
    }

    @Override
    public int nodeCost() {
        return -1;
    }
}
