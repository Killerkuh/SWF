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
import de.steamwar.command.AbstractTypeValidator;
import de.steamwar.command.Handler;
import de.steamwar.command.PreviousArguments;
import de.steamwar.command.annotations.StartsWith;
import de.steamwar.command.mapper.internal.DelegatingMapper;

import java.lang.reflect.Parameter;
import java.util.Collection;
import java.util.stream.Collectors;

public final class StartsWithHandler {
    
    public static final class Impl implements Handler.HandlerParameter<StartsWith, Object, String> {

        @Override
        public void check(AnnotationWrapper<StartsWith> annotation, MethodWrapper methodWrapper, ParameterWrapper parameter, int index, DataCheckable dataCheckable) throws HandlerException {
            if (index == 0) {
                throw new HandlerException("StartsWith annotation cannot be used on first parameter", new CodePlace(parameter, annotation));
            }
            if (!parameter.getType().is(String.class)) {
                throw new HandlerException("StartsWith annotation cannot be used on String parameter", new CodePlace(parameter));
            }
        }

        @Override
        public boolean needsParentTypeMapper() {
            return true;
        }

        @Override
        public AbstractTypeMapper<Object, String> getTypeMapper(StartsWith annotation, Parameter parameter, int index, DataReadable dataReadable, AbstractTypeMapper<Object, String> parentTypeMapper) {
            String startsWith = annotation.value();

            return new DelegatingMapper<>(parentTypeMapper, annotation) {
                @Override
                public Collection<String> tabComplete(Object sender, PreviousArguments previousArguments, String s) {
                    return super.tabComplete(sender, previousArguments, s).stream().map(s1 -> {
                        if (s1.startsWith(startsWith)) return s1;
                        return startsWith + s1;
                    }).collect(Collectors.toList());
                }
            };
        }

        @Override
        public int getValidatorPriority() {
            return 0;
        }

        @Override
        public AbstractTypeValidator<Object, String> getValidator(StartsWith annotation, Parameter parameter, int index, DataReadable dataReadable) {
            String startsWith = annotation.value();
            String error = annotation.error();
            return (sender, value, messageSender) -> {
                if (value == null) return true;
                if (value.startsWith(startsWith)) return true;
                messageSender.send(error);
                return false;
            };
        }
    }
}
