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

import de.steamwar.command.*;
import de.steamwar.command.annotations.TabFilterType;
import de.steamwar.command.handler.TabFilterHandler;
import de.steamwar.command.mapper.EnumMapper;
import de.steamwar.command.mapper.OptionEnumMapper;
import de.steamwar.command.mapper.internal.ContainsFilter;
import de.steamwar.command.mapper.internal.StartsWithFilter;
import de.steamwar.command.utils.Pair;
import de.steamwar.command.utils.Triple;

import java.lang.annotation.Annotation;
import java.lang.reflect.Parameter;
import java.util.List;

public abstract class AbstractTypeNode<E> extends AbstractValidationNode<E> {

    protected Class<?> type;
    protected AbstractTypeMapper<E, Object> typeMapper;

    protected AbstractTypeNode(Parameter parameter, int index, Handler.DataReadable dataReadable) {
        super(parameter, index, dataReadable);

        type = parameter.getType();
        if (type.isArray()) type = type.getComponentType();

        initializeTypeMapper(handlerParameters, parameter, index, dataReadable);
    }

    private AbstractTypeMapper<E, Object> getTypeMapper(Handler.DataReadable dataReadable) {
        AbstractTypeMapper<E, Object> typeMapper = dataReadable.getMapper(type.getTypeName());
        if (typeMapper == null && type.isEnum()) {
            if (OptionEnum.class.isAssignableFrom(type)) {
                typeMapper = (AbstractTypeMapper) new OptionEnumMapper((Class) type);
            } else {
                typeMapper = (AbstractTypeMapper) new EnumMapper((Class) type);
            }
        }
        return typeMapper;
    }

    private void initializeTypeMapper(List<Pair<Annotation, Handler.HandlerParameter>> pairs, Parameter parameter, int index, Handler.DataReadable dataReadable) {
        AbstractTypeMapper<E, Object> typeMapper = getTypeMapper(dataReadable);
        boolean isStillDefault = true;
        for (Pair<Annotation, Handler.HandlerParameter> pair : pairs) {
            if (pair.b.needsParentTypeMapper()) {
                continue;
            }
            if (!isStillDefault) {
                throw new UnsupportedOperationException("Only one HandlerParameter can be used without a parent TypeMapper");
            }
            AbstractTypeMapper<E, Object> temp = pair.b.getTypeMapper(pair.a, parameter, index, dataReadable, null);
            if (temp != null) {
                typeMapper = temp;
                isStillDefault = false;
            }
        }

        AbstractTypeMapper<E, Object> current = typeMapper;
        for (Pair<Annotation, Handler.HandlerParameter> pair : pairs) {
            if (!pair.b.needsParentTypeMapper()) {
                continue;
            }
            AbstractTypeMapper<E, Object> temp = pair.b.getTypeMapper(pair.a, parameter, index, dataReadable, typeMapper);
            if (temp != null) {
                typeMapper = temp;
            }
        }

        current = TabCompletionCache.cached(current, typeMapper);

        TabFilterType tabFilterType = TabFilterHandler.getTabFilterType(parameter);
        switch (tabFilterType) {
            case NONE:
                this.typeMapper = current;
                break;
            case STARTS_WITH:
                this.typeMapper = new StartsWithFilter<>(current);
                break;
            case CONTAINS:
                this.typeMapper = new ContainsFilter<>(current);
                break;
        }
    }

    protected Triple<Object, Boolean, Boolean> argument(E executor, NodeData nodeData) {
        Object value;
        boolean usedOptional;
        try {
            PreviousArguments previousArguments = nodeData.toPreviousArguments();
            value = typeMapper.map(executor, previousArguments, nodeData.current());
            usedOptional = previousArguments.hasUsedOptionalValue();
        } catch (Exception e) {
            return new Triple<>(null, false, false);
        }
        if (validate(executor, value, nodeData)) {
            return new Triple<>(value, true, usedOptional);
        } else {
            return new Triple<>(null, false, false);
        }
    }

    protected boolean validate(E executor, Object value, NodeData nodeData) {
        for (AbstractTypeValidator<E, Object> validator : validators) {
            try {
                if (!validator.validate(executor, value, nodeData)) {
                    return false;
                }
            } catch (ClassCastException e) {
                // Ignore
            } catch (Throwable e) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean equals(Parameter parameter, Node<E> children) {
        if (!(children instanceof AbstractTypeNode)) {
            return false;
        }
        return super.equals(parameter, children);
    }
}
