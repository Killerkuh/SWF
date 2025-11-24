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

package de.steamwar.command.handler;

import de.steamwar.command.AbstractTypeMapper;
import de.steamwar.command.Handler;
import de.steamwar.command.PreviousArguments;
import de.steamwar.command.annotations.Length;
import de.steamwar.command.mapper.internal.DelegatingMapper;

import java.lang.reflect.Parameter;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

public final class LengthHandler {
    
    public static final class Impl implements Handler.HandlerParameter<Length, Object, Object> {

        @Override
        public void check(AnnotationWrapper<Length> annotation, MethodWrapper methodWrapper, ParameterWrapper parameter, int index, DataCheckable dataCheckable) throws HandlerException {
            if (index == 0) {
                throw new HandlerException("Length annotation cannot be used on first parameter", new CodePlace(parameter, annotation));
            }
        }

        @Override
        public boolean needsParentTypeMapper() {
            return true;
        }

        @Override
        public AbstractTypeMapper<Object, Object> getTypeMapper(Length length, Parameter parameter, int index, DataReadable dataReadable, AbstractTypeMapper<Object, Object> parentTypeMapper) {
            int min = length.min();
            int max = length.max();

            return new DelegatingMapper<>(parentTypeMapper, length) {
                @Override
                public Object map(Object sender, PreviousArguments previousArguments, String s) {
                    if (s.length() < min || s.length() > max) return null;
                    return delegate.map(sender, previousArguments, s);
                }

                @Override
                public Collection<String> tabComplete(Object sender, PreviousArguments previousArguments, String s) {
                    List<String> tabCompletes = delegate.tabComplete(sender, previousArguments, s)
                            .stream()
                            .filter(str -> str.length() >= min)
                            .map(str -> str.substring(0, Math.min(str.length(), max)))
                            .collect(Collectors.toList());
                    if (s.length() < min) {
                        tabCompletes.add(0, s);
                    }
                    return tabCompletes;
                }
            };
        }
    }
}
