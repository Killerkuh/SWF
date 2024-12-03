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

package de.steamwar.command.annotations;

import de.steamwar.command.Handler;
import de.steamwar.command.handler.RegisterHandler;

import java.lang.annotation.*;

/**
 * Annotation for registering a method as a command.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD})
@Repeatable(Register.Registers.class)
@Handler.Implementation(RegisterHandler.Impl.class)
public @interface Register {

    /**
     * Identifier of subcommand.
     */
    String[] value() default {};

    /**
     * Description of subcommand.
     */
    String[] description() default {};

    /**
     * If {@code true}, the command will not be tab completed.
     */
    boolean noTabComplete() default false;

    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.METHOD})
    @Handler.Implementation(RegisterHandler.Impl.class)
    @interface Registers {
        Register[] value();
    }
}
