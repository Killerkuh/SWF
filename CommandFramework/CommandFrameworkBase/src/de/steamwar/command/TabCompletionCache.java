/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2020  SteamWar.de-Serverteam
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

import de.steamwar.command.mapper.internal.DelegatingMapper;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.experimental.UtilityClass;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@UtilityClass
public class TabCompletionCache {

    private final Map<Key, TabCompletions> tabCompletionCache = new ConcurrentHashMap<>();

    Set<AbstractTypeMapper<?, ?>> cached = new HashSet<>();
    Set<AbstractTypeMapper<?, ?>> global = new HashSet<>();
    Map<AbstractTypeMapper<?, ?>, Long> cacheDuration = new HashMap<>();

    static {
        Thread thread = new Thread(() -> {
            while (true) {
                Set<Key> toRemove = new HashSet<>();
                for (Map.Entry<Key, TabCompletions> tabCompletionsEntry : tabCompletionCache.entrySet()) {
                    if (System.currentTimeMillis() - tabCompletionsEntry.getValue().timestamp > cacheDuration.get(tabCompletionsEntry.getKey().typeMapper)) {
                        toRemove.add(tabCompletionsEntry.getKey());
                    }
                }
                for (Key key : toRemove) {
                    tabCompletionCache.remove(key);
                }

                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });
        thread.setName("TabCompletionCache Invalidator");
        thread.setDaemon(true);
        thread.start();
    }

    public void add(AbstractTypeMapper<?, ?> typeMapper, boolean global, long cacheDuration, TimeUnit timeUnit) {
        TabCompletionCache.cached.add(typeMapper);
        if (global) TabCompletionCache.global.add(typeMapper);
        TabCompletionCache.cacheDuration.put(typeMapper, timeUnit.toMillis(cacheDuration));
    }

    public <A, B> AbstractTypeMapper<A, B> cached(AbstractTypeMapper<A, B> dataMapper, AbstractTypeMapper<A, B> toBeCached) {
        if (!cached.contains(dataMapper)) return toBeCached;
        boolean global = TabCompletionCache.global.contains(dataMapper);
        long cacheDuration = TabCompletionCache.cacheDuration.get(dataMapper);

        return new DelegatingMapper<>(toBeCached, null) {
            @Override
            public Collection<String> tabComplete(A sender, PreviousArguments previousArguments, String s) {
                String normalizedArg = dataMapper.normalize(global ? null : sender, s);
                if (normalizedArg == null) normalizedArg = "";
                Key key = new Key(global ? null : sender, normalizedArg, dataMapper);

                TabCompletions tabCompletions = tabCompletionCache.computeIfAbsent(key, ignore -> {
                    return new TabCompletions(System.currentTimeMillis(), toBeCached.tabComplete(sender, previousArguments, s));
                });

                if (System.currentTimeMillis() - tabCompletions.timestamp > cacheDuration) {
                    tabCompletions.tabCompletions = toBeCached.tabComplete(sender, previousArguments, s);
                }
                tabCompletions.timestamp = System.currentTimeMillis();
                return tabCompletions.tabCompletions;
            }
        };
    }

    @EqualsAndHashCode
    @AllArgsConstructor
    private static class Key {
        private Object sender;
        private String arg;
        private AbstractTypeMapper<?, ?> typeMapper;
    }

    @AllArgsConstructor
    private static class TabCompletions {
        private long timestamp;
        private Collection<String> tabCompletions;
    }
}
