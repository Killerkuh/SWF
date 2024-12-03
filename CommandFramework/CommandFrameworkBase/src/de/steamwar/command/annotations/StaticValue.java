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
import de.steamwar.command.handler.StaticValueHandler;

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
@Handler.Implementation(StaticValueHandler.Impl.class)
@Deprecated
@DeprecationInfo("Use @Values instead")
public @interface StaticValue {
    String[] value();

    /**
     * This is the short form for 'allowImplicitSwitchExpressions'
     * and can be set to true if you want to allow int as well as boolean as annotated parameter types.
     * The value array needs to be at least 2 long for this flag to be considered.
     * While using an int, the value will represent the index into the value array.
     * While using a boolean, the {@link #falseValues()} defines which indices are
     * considered {@code false} or {@code true}.
     */
    @Deprecated
    @DeprecationInfo("Dont need to set this to true")
    boolean allowISE() default false;

    int[] falseValues() default {0};
}
