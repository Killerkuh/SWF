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

import de.steamwar.command.AbstractTypeValidator;
import de.steamwar.command.Handler;

import java.lang.reflect.Parameter;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;

public class ExecutorTypeNode<E> extends AbstractValidationNode<E> {

    protected final Function<E, ?> executorMapper;

    public ExecutorTypeNode(Parameter parameter, int index, Handler.DataReadable dataReadable) {
        super(parameter, index, dataReadable);
        this.executorMapper = (Function<E, ?>) dataReadable.getExecutorMapper(parameter.getType());
    }

    @Override
    public boolean execute(E executor, NodeData nodeData) {
        Object mappedExecutor = executorMapper.apply(executor);
        if (mappedExecutor == null) return false;
        for (AbstractTypeValidator<E, Object> validator : validators) {
            try {
                if (!validator.validate(executor, executor, nodeData)) {
                    return false;
                }
            } catch (ClassCastException e) {
                // Ignore
            } catch (Throwable e) {
                return false;
            }
        }
        nodeData.add(name, mappedExecutor);
        for (Node<E> child : children) {
            if (child.execute(executor, nodeData)) return true;
        }
        nodeData.remove();
        return false;
    }

    @Override
    public void tabComplete(E executor, NodeData nodeData, List<Collection<String>> completions) {
        Object mappedExecutor = executorMapper.apply(executor);
        if (mappedExecutor == null) return;
        for (AbstractTypeValidator<E, Object> validator : validators) {
            try {
                if (!validator.validate(executor, executor, nodeData)) {
                    return;
                }
            } catch (ClassCastException e) {
                // Ignore
            } catch (Throwable e) {
                return;
            }
        }
        nodeData.add(name, mappedExecutor);
        for (Node<E> child : children) {
            child.tabComplete(executor, nodeData, completions);
        }
        nodeData.remove();
    }

    @Override
    public boolean equals(Parameter parameter, Node<E> children) {
        if (!(children instanceof ExecutorTypeNode)) {
            return false;
        }
        ExecutorTypeNode other = (ExecutorTypeNode) children;
        if (executorMapper != other.executorMapper) {
            return false;
        }
        return super.equals(parameter, children);
    }
}
