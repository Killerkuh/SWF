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
import de.steamwar.command.annotations.OptionalValue;
import de.steamwar.command.mapper.internal.DelegatingMapper;

import java.lang.reflect.Parameter;

/**
 * This special Handler is just for validating the OptionalValue annotation.
 */
public final class OptionalValueHandler {
    
    public static final class Impl implements Handler.HandlerParameter<OptionalValue, Object, Object> {

        @Override
        public void check(AnnotationWrapper<OptionalValue> annotation, MethodWrapper methodWrapper, ParameterWrapper parameter, int index, DataCheckable dataCheckable) throws HandlerException {
            if (index == 0) {
                throw new HandlerException("OptionalValue annotation cannot be used on the first parameter", new CodePlace(parameter, annotation));
            }
            if (parameter.isVarArgs() || parameter.getType().isArray()) {
                throw new HandlerException("OptionalValue annotation cannot be used on varargs or array parameters", new CodePlace(parameter));
            }
        }

        @Override
        public boolean needsParentTypeMapper() {
            return true;
        }

        @Override
        public AbstractTypeMapper<Object, Object> getTypeMapper(OptionalValue annotation, Parameter parameter, int index, DataReadable dataReadable, AbstractTypeMapper<Object, Object> parentTypeMapper) {
            String defaultValue = annotation.value();
            boolean onlyUseIfNoneIsGiven = annotation.onlyUINIG();

            return new DelegatingMapper<>(parentTypeMapper, annotation) {
                @Override
                public Object map(Object sender, PreviousArguments previousArguments, String s) {
                    if (s != null) {
                        Object value = delegate.map(sender, previousArguments, s);
                        if (value != null) {
                            return value;
                        }
                    }
                    if (previousArguments.hasMoreArguments && onlyUseIfNoneIsGiven) {
                        return null;
                    }
                    previousArguments.usedOptionalValue();
                    return delegate.map(sender, previousArguments, defaultValue);
                }

                @Override
                public boolean appendNextElementTabCompletions() {
                    return !onlyUseIfNoneIsGiven;
                }
            };
        }
    }
}
