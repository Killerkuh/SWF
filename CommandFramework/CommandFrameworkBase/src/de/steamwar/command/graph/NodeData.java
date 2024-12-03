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
import de.steamwar.command.PreviousArguments;
import lombok.NonNull;

import java.util.Arrays;
import java.util.LinkedList;

public class NodeData implements AbstractTypeValidator.MessageSender {

    private final String alias;
    private final LinkedList<String> parsedArguments = new LinkedList<>();
    private final LinkedList<String> unparsedArguments;
    private final LinkedList<Object> mapped = new LinkedList<>();
    private final LinkedList<String> names = new LinkedList<>();
    private final AbstractTypeValidator.MessageSender messageSender;

    public NodeData(String alias, String[] args, AbstractTypeValidator.MessageSender messageSender) {
        this.alias = alias;
        this.unparsedArguments = new LinkedList<>(Arrays.asList(args));
        this.messageSender = messageSender;
    }

    public String[] args() {
        return parsedArguments.toArray(String[]::new);
    }

    public String alias() {
        return alias;
    }

    public String current() {
        if (unparsedArguments.isEmpty()) return null;
        return unparsedArguments.getFirst();
    }

    public boolean hasMore() {
        return !unparsedArguments.isEmpty();
    }

    public boolean hasOneLeft() {
        return unparsedArguments.size() == 1;
    }

    void consume() {
        parsedArguments.addLast(unparsedArguments.removeFirst());
    }

    void unconsume() {
        unparsedArguments.addFirst(parsedArguments.removeLast());
    }

    void add(String name, Object mapped) {
        this.names.addLast(name);
        this.mapped.addLast(mapped);
    }

    void remove() {
        this.names.removeLast();
        this.mapped.removeLast();
    }

    public Object getByName(@NonNull String name) {
        for (int i = mapped.size() - 1; i >= 0; i--) {
            if (name.equals(names.get(i))) {
                return mapped.get(i);
            }
        }
        return null;
    }

    public Object[] mapped() {
        return mapped.toArray();
    }

    public int unparsedArgumentsSize() {
        return unparsedArguments.size();
    }

    @Override
    public void send(String s, Object... args) {
        if (s == null || s.isEmpty()) return;
        messageSender.send(s, args);
    }

    PreviousArguments toPreviousArguments() {
        return new PreviousArguments(args(), mapped(), hasMore(), this::getByName);
    }

    @Override
    public String toString() {
        return "NodeData{" +
                "alias='" + alias + '\'' +
                ", parsedArguments=" + parsedArguments + " (" + parsedArguments.size() + ")" +
                ", unparsedArguments=" + unparsedArguments + " (" + unparsedArguments.size() + ")" +
                ", mapped=" + mapped + " (" + mapped.size() + ")" +
                ", names=" + names + " (" + names.size() + ")" +
                '}';
    }
}
