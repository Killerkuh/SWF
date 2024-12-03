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

package de.steamwar.command.tests.annotations.validator.value;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.annotations.Validator;
import de.steamwar.command.impl.ExecutionIdentifier;
import de.steamwar.command.impl.TestTypeValidator;
import org.junit.Test;

public class MultiTest {

    public static class Command {

        private boolean validator_1;
        private boolean validator_2;

        public Command(boolean validator_1, boolean validator_2) {
            this.validator_1 = validator_1;
            this.validator_2 = validator_2;
        }

        @Register
        public void genericCommand(String sender, @Validator("validator_1") @Validator("validator_2") String s) {
            throw new ExecutionIdentifier(s);
        }

        @Validator(value = "validator_1")
        public TestTypeValidator<String> validator_1() {
            return (sender, value, messageSender) -> {
                return validator_1;
            };
        }

        @Validator(value = "validator_2")
        public TestTypeValidator<String> validator_2() {
            return (sender, value, messageSender) -> {
                return validator_2;
            };
        }
    }

    @Test
    public void testMultiValidatorTrueTrue() {
        AssertionUtils.with(new Command(true, true))
                .assertExecute("Hello", "Hello");
    }

    @Test
    public void testMultiValidatorTrueFalse() {
        AssertionUtils.with(new Command(true, false))
                .assertNoExecute("Hello");
    }

    @Test
    public void testMultiValidatorFalseTrue() {
        AssertionUtils.with(new Command(false, true))
                .assertNoExecute("Hello");
    }

    @Test
    public void testMultiValidatorFalseFalse() {
        AssertionUtils.with(new Command(false, false))
                .assertNoExecute("Hello");
    }
}
