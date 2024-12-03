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

package de.steamwar.command.mapper.internal;

import de.steamwar.command.AbstractTypeMapper;
import de.steamwar.command.PreviousArguments;

import java.util.Collection;
import java.util.Collections;
import java.util.stream.Collectors;

public class StartsWithFilter<T, K> extends DelegatingMapper<T, K> {

    public StartsWithFilter(AbstractTypeMapper<T, K> delegate) {
        super(delegate, null);
    }

    @Override
    public Collection<String> tabComplete(T sender, PreviousArguments previousArguments, String s) {
        Collection<String> tabCompletes = super.tabComplete(sender, previousArguments, s);
        if (tabCompletes == null) return Collections.emptyList();
        return tabCompletes.stream()
                .filter(tabComplete -> tabComplete.toLowerCase().startsWith(s.toLowerCase()) || s.toLowerCase().startsWith(tabComplete.toLowerCase()))
                .collect(Collectors.toList());
    }
}
