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

package de.steamwar.command.tests.annotations.classvalidator;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.ClassValidator;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.annotations.Validator;
import de.steamwar.command.impl.ExecutionIdentifier;
import de.steamwar.command.impl.TestTypeValidator;
import org.junit.Test;

import java.math.BigInteger;

@Deprecated
public class GlobalTest {

    public static class FirstCommand {

        @ClassValidator(value = BigInteger.class, local = false)
        public TestTypeValidator<BigInteger> globalValidator() {
            return (sender, value, messageSender) -> {
                return false;
            };
        }
    }

    public static class SecondCommand {

        @Register
        public void genericCommand(String sender, @Validator BigInteger b) {
            throw new ExecutionIdentifier(b.toString());
        }
    }

    @Test
    public void testGlobalValidator() {
        AssertionUtils.with(new FirstCommand())
                .assertNoExecute("");

        AssertionUtils.with(new SecondCommand())
                .assertNoExecute("0");
    }
}
