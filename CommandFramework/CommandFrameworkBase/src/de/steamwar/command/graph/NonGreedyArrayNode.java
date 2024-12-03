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
import de.steamwar.command.utils.Triple;

import java.lang.reflect.Array;
import java.lang.reflect.Parameter;
import java.util.HashSet;
import java.util.Set;

public class NonGreedyArrayNode<E> extends AbstractArrayNode<E> {

    public NonGreedyArrayNode(Parameter parameter, int index, Handler.DataReadable dataReadable) {
        super(parameter, index, dataReadable);
    }

    @Override
    public boolean execute(E executor, NodeData nodeData) {
        int min = Math.max(nodeData.unparsedArgumentsSize(), minArrayLength);
        int max = Math.min(nodeData.unparsedArgumentsSize(), maxArrayLength);
        if (max < minArrayLength) {
            nodeData.send(error, 0, minArrayLength);
            return false;
        }
        Object array = Array.newInstance(type, max);
        Set<Object> seen = new HashSet<>();

        int i = 0;
        do {
            Object copiedArray = arrayCopy(array, i);
            nodeData.add(name, copiedArray);
            if (i >= min && validate(executor, copiedArray, nodeData)) {
                for (Node<E> child : children) {
                    if (child.execute(executor, nodeData)) return true;
                }
            }

            Triple<Object, Boolean, Boolean> argument = argument(executor, nodeData);
            nodeData.remove();
            if (!argument.b || (unique && !seen.add(argument.a))) {
                if (i < minArrayLength) nodeData.send(error, i, minArrayLength);
                for (; i > 0; i--) nodeData.unconsume();
                return false;
            }
            nodeData.consume();
            Array.set(array, i, argument.a);
            i++;
        } while (i < max);

        if (i >= min) {
            Object copiedArray = arrayCopy(array, i);
            nodeData.add(name, copiedArray);
            if (validate(executor, copiedArray, nodeData)) {
                for (Node<E> child : children) {
                    if (child.execute(executor, nodeData)) return true;
                }
            }
            nodeData.remove();
        }
        if (i < minArrayLength) nodeData.send(error, i, minArrayLength);
        for (; i > 0; i--) nodeData.unconsume();
        return false;
    }
}
