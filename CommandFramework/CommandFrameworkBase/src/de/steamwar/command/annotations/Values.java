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
import de.steamwar.command.handler.ValuesHandler;
import de.steamwar.command.handler.ValuesReferenceHandler;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * This annotation is used to define static values for a parameter like an enum just without the enum.
 * You can use this annotation on a parameter of type {@link String} or {@link int}, {@link long} and
 * {@link boolean}. While using an int, the value will represent the index into the value array. While
 * using a boolean, the {@link #falseValues()} defines which indices are considered {@code false} or
 * {@code true}.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.PARAMETER})
@Handler.Implementation(ValuesHandler.Impl.class)
public @interface Values {
    String[] value();

    int[] falseValues() default {0};

    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.PARAMETER})
    @Handler.Implementation(ValuesReferenceHandler.Impl.class)
    @interface Reference {
        String value();
    }
}
