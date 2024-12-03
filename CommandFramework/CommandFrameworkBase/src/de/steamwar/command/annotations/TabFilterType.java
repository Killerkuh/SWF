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

public enum TabFilterType {

    /**
     * This value defines that, the starts with tab-completion filter is used.<br>
     * see: {@link de.steamwar.command.mapper.internal.StartsWithFilter} for more.
     */
    STARTS_WITH,

    /**
     * This value defines that, the contains tab-completions filter is used.
     * see: {@link de.steamwar.command.mapper.internal.ContainsFilter} for more.
     */
    CONTAINS,

    /**
     * This value disables any tab-completion filters and just returns anything you
     * specified inside the TypeMapper.
     */
    NONE
}
