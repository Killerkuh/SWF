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

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marker the build puts on everything mixins changed in the mixed jars (build/mixed-repo/ of the root project), so the patched Minecraft
 * classes show in the IDE what a mixin added or replaced, and which mixin did it. Never present at runtime.
 * <p>
 * Only MixinTool writes it into class files: the empty {@link Target} makes javac reject it on every declaration.
 */
@Retention(RetentionPolicy.CLASS)
@Target({})
public @interface Patched {
    /** One entry per change, e.g. "@Surround by de.steamwar.core.mixin.FooMixin" */
    String[] value();
}
