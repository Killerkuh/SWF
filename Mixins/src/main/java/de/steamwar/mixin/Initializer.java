/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2026 SteamWar.de-Serverteam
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

package de.steamwar.mixin;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Instance initializer for fields added by the mixin: a {@code void name()} method that is called right after the
 * {@code super(...)} call of every target constructor (including added and overwritten ones). The method itself is
 * added to the target as well, it needs no {@link Add}.
 * <p>
 * Field initializers ({@code private Foo foo = new Foo();}) of added instance fields are not supported, javac copies
 * them into the mixin constructors. Static field initializers and static blocks are supported, they run at the end
 * of the static initializer of the target.
 * <p>
 * Fields assigned in an initializer cannot be final.
 */
@Retention(RetentionPolicy.CLASS)
@Target({ElementType.METHOD})
public @interface Initializer {}
