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

import de.steamwar.command.AbstractTypeMapper;
import de.steamwar.command.Handler;
import de.steamwar.command.handler.MapperHandler;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Annotation for registering a method as a mapper. The annotated method will
 * be executed while {@link #initialize()} is evaluated. The result of this
 * method will be cached under either {@link Mapper#value()} or {@link Mapper#value()}.
 * If {@link Mapper#type()} is used any parameter using that type will be using
 * this {@link AbstractTypeMapper} implicitly. While using this annotation on
 * a method it can be possible to not supply any type. On a parameter you can
 * only use this annotation using the {@link Mapper#value()} value.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.PARAMETER, ElementType.METHOD})
@Handler.Implementation(MapperHandler.Impl.class)
public @interface Mapper {
    /**
     * The name this mapper is registered for.
     */
    String value() default "";

    /**
     * The type this mapper is registered for.
     */
    Class<?> type() default void.class;

    /**
     * If {@code true}, the mapper will only be used in the current command class.
     */
    boolean local() default true;
}
