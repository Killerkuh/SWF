/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2023  SteamWar.de-Serverteam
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

package de.steamwar.command.graph;

import de.steamwar.command.AbstractTypeSupplier;
import de.steamwar.command.Handler;
import de.steamwar.command.PreviousArguments;
import de.steamwar.command.annotations.Supplier;
import de.steamwar.command.handler.AllowNullHandler;

import java.lang.reflect.Parameter;
import java.util.Collection;
import java.util.List;

public class SupplierNode<E> extends Node<E> {

    protected final AbstractTypeSupplier<E, Object> typeSupplier;
    protected final boolean allowNull;

    public SupplierNode(Parameter parameter, Handler.DataReadable dataReadable) {
        super(parameter);

        Supplier annotation = parameter.getAnnotation(Supplier.class);
        String s = annotation.value() != null && !annotation.value().isEmpty() ? annotation.value() : parameter.getType().getTypeName();
        typeSupplier = dataReadable.getSupplier(s);

        allowNull = AllowNullHandler.isPresent(parameter);
    }

    @Override
    public boolean execute(E executor, NodeData nodeData) {
        PreviousArguments previousArguments = nodeData.toPreviousArguments();
        Object value;
        try {
            value = typeSupplier.get(executor, previousArguments);
        } catch (Exception e) {
            return false;
        }

        if (!allowNull && value == null) {
            return false;
        }
        nodeData.add(name, value);

        for (Node<E> child : children) {
            if (child.execute(executor, nodeData)) return true;
        }

        nodeData.remove();
        return false;
    }

    @Override
    public void tabComplete(E executor, NodeData nodeData, List<Collection<String>> completions) {
        PreviousArguments previousArguments = nodeData.toPreviousArguments();
        Object value;
        try {
            value = typeSupplier.get(executor, previousArguments);
        } catch (Exception e) {
            return;
        }

        if (!allowNull && value == null) {
            return;
        }
        nodeData.add(name, value);

        for (Node<E> child : children) {
            child.tabComplete(executor, nodeData, completions);
        }

        nodeData.remove();
    }

    @Override
    public boolean equals(Parameter parameter, Node<E> children) {
        if (children instanceof SupplierNode) {
            SupplierNode<?> supplierNode = (SupplierNode<?>) children;
            return allowNull == supplierNode.allowNull && typeSupplier == supplierNode.typeSupplier;
        }
        return false;
    }
}
