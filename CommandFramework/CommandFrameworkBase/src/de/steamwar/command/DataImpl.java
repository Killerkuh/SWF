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

package de.steamwar.command;

import de.steamwar.command.annotations.Supplier;
import de.steamwar.command.graph.*;
import de.steamwar.command.handler.GreedyHandler;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

class DataImpl implements Handler.DataCheckable, Handler.DataReadable, Handler.DataWritable {

    private final AbstractCommand<?> container;
    private final Object self;
    private final RootNode<?> node;
    private final Map<Class<?>, Function<?, ?>> executorMapper;
    private final Map<String, AbstractTypeMapper<?, ?>> mapper;
    private final Map<String, AbstractTypeMapper<?, ?>> globalMapper;
    private final Map<String, AbstractTypeValidator<?, ?>> validator;
    private final Map<String, AbstractTypeValidator<?, ?>> globalValidator;
    private final Map<String, AbstractTypeSupplier<?, ?>> supplier;
    private final Map<String, AbstractTypeSupplier<?, ?>> globalSupplier;

    private final Map<Method, Object> cache = new HashMap<>();

    DataImpl(AbstractCommand<?> container, Object self, RootNode<?> node, Map<Class<?>, Function<?, ?>> executorMapper, Map<String, AbstractTypeMapper<?, ?>> mapper, Map<String, AbstractTypeMapper<?, ?>> globalMapper, Map<String, AbstractTypeValidator<?, ?>> validator, Map<String, AbstractTypeValidator<?, ?>> globalValidator, Map<String, AbstractTypeSupplier<?, ?>> supplier, Map<String, AbstractTypeSupplier<?, ?>> globalSupplier) {
        this.container = container;
        this.self = self;
        this.node = node;
        this.executorMapper = executorMapper;
        this.mapper = mapper;
        this.globalMapper = globalMapper;
        this.validator = validator;
        this.globalValidator = globalValidator;
        this.supplier = supplier;
        this.globalSupplier = globalSupplier;
    }

    @Override
    public boolean hasExecutorMapper(Class<?> clazz) {
        return getExecutorMapper(clazz) != null;
    }

    @Override
    public Function<?, ?> getExecutorMapper(Class<?> clazz) {
        for (Map.Entry<Class<?>, Function<?, ?>> entry : executorMapper.entrySet()) {
            if (entry.getKey().isAssignableFrom(clazz)) {
                return entry.getValue();
            }
        }
        return null;
    }

    @Override
    public boolean hasMapper(String key) {
        return mapper.containsKey(key) || globalMapper.containsKey(key);
    }

    @Override
    public <A, B> AbstractTypeMapper<A, B> getMapper(String key) {
        return (AbstractTypeMapper<A, B>) mapper.getOrDefault(key, globalMapper.get(key));
    }

    @Override
    public <A, B> void addMapper(String key, boolean local, AbstractTypeMapper<A, B> mapper) {
        if (local) {
            this.mapper.put(key, mapper);
        } else {
            this.globalMapper.putIfAbsent(key, mapper);
        }
    }

    @Override
    public boolean hasValidator(String key) {
        return validator.containsKey(key) || globalValidator.containsKey(key);
    }

    @Override
    public <A, B> AbstractTypeValidator<A, B> getValidator(String key) {
        return (AbstractTypeValidator<A, B>) validator.getOrDefault(key, globalValidator.get(key));
    }

    @Override
    public <A, B> void addValidator(String key, boolean local, AbstractTypeValidator<A, B> validator) {
        if (local) {
            this.validator.put(key, validator);
        } else {
            this.globalValidator.putIfAbsent(key, validator);
        }
    }

    @Override
    public boolean hasSupplier(String key) {
        return supplier.containsKey(key) || globalSupplier.containsKey(key);
    }

    @Override
    public <A, B> AbstractTypeSupplier<A, B> getSupplier(String key) {
        return (AbstractTypeSupplier<A, B>) supplier.getOrDefault(key, globalSupplier.get(key));
    }

    @Override
    public <A, B> void addSupplier(String key, boolean local, AbstractTypeSupplier<A, B> supplier) {
        if (local) {
            this.supplier.put(key, supplier);
        } else {
            this.globalSupplier.putIfAbsent(key, supplier);
        }
    }

    /**
     * Invoking the same method twice will result in the exact same result.
     */
    @Override
    public <T> T invoke(Method method) {
        return (T) cache.computeIfAbsent(method, m -> {
            try {
                return m.invoke(self);
            } catch (IllegalAccessException | InvocationTargetException e) {
                return null;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    @Override
    public void addCommand(Method method, String[] subCommand, String[] description, boolean noTabComplete) {
        Node<?> temp = node;
        container.descriptions.addAll(Arrays.asList(description));
        if (noTabComplete) {
            temp = temp.addChild(null, new NoTabCompleteNode<>());
        }
        for (int i = 0; i < subCommand.length; i++) {
            temp = temp.addChild(null, new LiteralNode<>(subCommand[i]));
        }
        Parameter[] parameters = method.getParameters();
        for (int i = 0; i < parameters.length; i++) {
            Parameter parameter = parameters[i];
            if (i == 0) {
                temp = temp.addChild(parameter, new ExecutorTypeNode<>(parameter, i, this));
                continue;
            }
            if (parameter.isAnnotationPresent(Supplier.class)) {
                temp = temp.addChild(parameter, new SupplierNode<>(parameter, this));
                continue;
            }
            Class<?> type = parameter.getType();
            boolean isArray = parameter.isVarArgs() || type.isArray();
            if (!isArray) {
                temp = temp.addChild(parameter, new TypeNode<>(parameter, i, this));
                continue;
            }
            boolean greedy = parameter.isVarArgs() || GreedyHandler.isGreedy(parameter);
            if (greedy) {
                temp = temp.addChild(parameter, new GreedyArrayNode<>(parameter, i, this));
            } else {
                temp = temp.addChild(parameter, new NonGreedyArrayNode<>(parameter, i, this));
            }
        }
        temp.addChild(null, new ExecuteNode<>(self, method));
    }
}
