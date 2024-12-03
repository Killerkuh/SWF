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

package de.steamwar.command.impl;

import de.steamwar.command.AbstractCommand;
import de.steamwar.command.CommandFrameworkException;
import de.steamwar.command.CommandLoader;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.function.Consumer;
import java.util.function.Function;

public class TestCommand extends AbstractCommand<String> {

    static {
        addExecutorMapper(TestCommand.class, String.class, Function.identity());
    }

    public TestCommand(Consumer<CommandLoader<String>> initializer) {
        super("", initializer);
    }

    public void initialize() {
        try {
            Method method = AbstractCommand.class.getDeclaredMethod("initialize");
            method.setAccessible(true);
            method.invoke(this);
        } catch (NoSuchMethodException | IllegalAccessException e) {
            throw new SecurityException(e.getMessage());
        } catch (InvocationTargetException e) {
            Throwable throwable = e.getTargetException();
            if (throwable instanceof RuntimeException) {
                throw (RuntimeException) throwable;
            } else {
                throw new SecurityException(throwable);
            }
        }
    }


    @Override
    protected void sendMessage(String sender, String message, Object[] args) {
        throw new ExecutionIdentifier(message);
    }

    @Override
    public void unregister() {
    }

    @Override
    public void register() {
    }

    @Override
    protected void commandSystemError(String sender, CommandFrameworkException e) {
        throw e;
    }
}
