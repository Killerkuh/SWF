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

package de.steamwar.command.tests.annotations.partof;

import de.steamwar.AssertionUtils;
import de.steamwar.command.PreviousArguments;
import de.steamwar.command.annotations.Mapper;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.impl.ExecutionIdentifier;
import de.steamwar.command.impl.TestTypeMapper;
import org.junit.Test;

import java.math.BigInteger;
import java.util.Collection;
import java.util.Collections;

public class PartOfTest {

    public static class Command1 {

        @Mapper(type = BigInteger.class)
        public TestTypeMapper<BigInteger> bigInteger() {
            return new TestTypeMapper<>() {
                @Override
                public BigInteger map(String sender, PreviousArguments previousArguments, String s) {
                    return new BigInteger(s);
                }

                @Override
                public Collection<String> tabComplete(String sender, PreviousArguments previousArguments, String s) {
                    return Collections.singletonList(s);
                }
            };
        }
    }

    public static class Command2 {

        @Register
        public void test(String sender) {
            throw new ExecutionIdentifier("Running");
        }

        @Register
        public void test2(String sender, BigInteger bigInteger) {
            throw new ExecutionIdentifier("Running " + bigInteger);
        }
    }

    @Test
    public void testCommand() {
        AssertionUtils.with(new Command1(), new Command2())
                .assertExecute("Running");
    }

    @Test
    public void testCommandWithArguments() {
        AssertionUtils.with(new Command1(), new Command2())
                .assertExecute("Running 0", "0");
    }
}
