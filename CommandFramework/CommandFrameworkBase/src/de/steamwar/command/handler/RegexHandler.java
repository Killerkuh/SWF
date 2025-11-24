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

import de.steamwar.command.AbstractTypeValidator;
import de.steamwar.command.Handler;
import de.steamwar.command.annotations.Regex;

import java.lang.reflect.Parameter;
import java.util.regex.Pattern;

public final class RegexHandler {
    
    public static final class Impl implements Handler.HandlerParameter<Regex, Object, String> {

        @Override
        public void check(AnnotationWrapper<Regex> annotation, MethodWrapper methodWrapper, ParameterWrapper parameter, int index, DataCheckable dataCheckable) throws HandlerException {
            if (index == 0) {
                throw new HandlerException("Regex annotation cannot be used on first parameter", new CodePlace(parameter, annotation));
            }
            if (!parameter.getType().is(String.class)) {
                throw new HandlerException("Regex annotation cannot be used on String parameter", new CodePlace(parameter));
            }
        }

        @Override
        public int getValidatorPriority() {
            return 0;
        }

        @Override
        public AbstractTypeValidator<Object, String> getValidator(Regex annotation, Parameter parameter, int index, DataReadable dataReadable) {
            Pattern regex = Pattern.compile(annotation.value());
            String error = annotation.error();
            return (sender, value, messageSender) -> {
                if (value == null) return true;
                if (regex.matcher(value).matches()) return true;
                messageSender.send(error);
                return false;
            };
        }
    }
}
