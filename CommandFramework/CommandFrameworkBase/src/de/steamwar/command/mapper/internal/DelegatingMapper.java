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

import java.lang.annotation.Annotation;
import java.util.Collection;

public class DelegatingMapper<K, T> implements AbstractTypeMapper<K, T> {

    protected final AbstractTypeMapper<K, T> delegate;
    protected final Annotation annotation;

    public DelegatingMapper(AbstractTypeMapper<K, T> delegate, Annotation annotation) {
        this.delegate = delegate;
        this.annotation = annotation;
    }

    @Override
    public T map(K sender, PreviousArguments previousArguments, String s) {
        return delegate.map(sender, previousArguments, s);
    }

    @Override
    public Collection<String> tabComplete(K sender, PreviousArguments previousArguments, String s) {
        return delegate.tabComplete(sender, previousArguments, s);
    }

    @Override
    public boolean appendNextElementTabCompletions() {
        return delegate.appendNextElementTabCompletions();
    }

    @Override
    public String normalize(K sender, String s) {
        return delegate.normalize(sender, s);
    }
}
