/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2024 SteamWar.de-Serverteam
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

package de.steamwar.message;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public abstract class SubMessage {
    private final String message;

    @Getter
    public static class Translatable extends SubMessage {
        private final Object[] params;

        public Translatable(String message, Object... params) {
            super(message);
            this.params = params;
        }

        public Translatable(String message) {
            super(message);
            this.params = new Object[0];
        }
    }

    @Getter
    public static class Literal extends SubMessage {
        public Literal(String message) {
            super(message);
        }
    }
}
