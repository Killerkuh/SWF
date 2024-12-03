/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2022  SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.command;

import java.util.function.BooleanSupplier;

@FunctionalInterface
public interface AbstractTypeValidator<K, T> {

    /**
     * Validates the given value.
     *
     * @param sender The sender of the command.
     * @param value The value to validate or null if mapping returned null.
     * @param messageSender The message sender to send messages to the player. Never send messages directly to the player.
     * @return The result of the validation.
     */
    boolean validate(K sender, T value, MessageSender messageSender);

    default AbstractTypeValidator<K, T> and(AbstractTypeValidator<K, T> other) {
        return (sender, value, messageSender) -> validate(sender, value, messageSender) && other.validate(sender, value, messageSender);
    }

    default AbstractTypeValidator<K, T> or(AbstractTypeValidator<K, T> other) {
        return (sender, value, messageSender) -> validate(sender, value, messageSender) || other.validate(sender, value, messageSender);
    }

    default AbstractTypeValidator<K, T> not() {
        return (sender, value, messageSender) -> !validate(sender, value, messageSender);
    }

    @FunctionalInterface
    interface MessageSender {
        void send(String s, Object... args);

        default boolean send(boolean condition, String s, Object... args) {
            if (condition) send(s, args);
            return condition;
        }

        default boolean send(BooleanSupplier condition, String s, Object... args) {
            return send(condition.getAsBoolean(), s, args);
        }
    }
}
