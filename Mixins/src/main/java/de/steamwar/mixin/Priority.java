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
 * Order of the mixins of one target: they are applied in ascending priority. Of equal priorities the mixins of the
 * modules other modules build on go first (SpigotCore before BauSystem), then they are sorted by class name.
 * A later mixin builds on the earlier ones: its {@link Surround} wraps theirs, so a higher priority means the outer
 * wrapper, and it can {@link Shadow} what they {@link Add}. Without this annotation a mixin has priority
 * {@value #DEFAULT}.
 */
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.TYPE)
public @interface Priority {
    int DEFAULT = 1000;

    int value();
}
