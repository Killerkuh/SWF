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
import de.steamwar.command.handler.ValidatorHandler;

import java.lang.annotation.*;

/**
 * Annotation for registering a method as a validator.
 * The annotated method will be executed while {@link #initialize()}
 * is evaluated. The result of this method will be cached under the
 * name {@link ClassValidator#value()} converted to a {@link String} using
 * {@link Class#getTypeName()}.
 * This annotation can also be used on parameters to apply a validator to them.
 * You can leave the {@link #value()} empty here to use the type of the parameter.
 * For registering you should never leave {@link #value()} empty.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.PARAMETER, ElementType.METHOD})
@Handler.Implementation(ValidatorHandler.Impl.class)
@Repeatable(Validator.Validators.class)
public @interface Validator {
    /**
     * The name this validator is registered for.
     */
    String value() default "";

    /**
     * The type this validator is registered for.
     */
    Class<?> type() default void.class;

    /**
     * If {@code true}, the validator will only be used in the current command class.
     */
    boolean local() default true;

    /**
     * If {@code true}, the validator will be inverted for parameter usage.
     */
    boolean invert() default false;

    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.PARAMETER})
    @Handler.Implementation(ValidatorHandler.Impl.class)
    @interface Validators {
        Validator[] value();
    }
}
