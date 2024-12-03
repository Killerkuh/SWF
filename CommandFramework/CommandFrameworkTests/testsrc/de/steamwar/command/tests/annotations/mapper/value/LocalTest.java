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

package de.steamwar.command.tests.annotations.mapper.value;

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

public class LocalTest {

    public static class Command {

        @Register
        public void genericCommand(String sender, @Mapper("localMapper") String b) {
            throw new ExecutionIdentifier(b);
        }

        @Mapper("localMapper")
        public TestTypeMapper<String> typeMapper() {
            return new TestTypeMapper<>() {
                @Override
                public String map(String sender, PreviousArguments previousArguments, String s) {
                    return "#" + s;
                }

                @Override
                public Collection<String> tabComplete(String sender, PreviousArguments previousArguments, String s) {
                    return Collections.singletonList(s);
                }
            };
        }
    }

    public static class SecondCommand {

        @Register
        public void genericCommand(String sender, @Mapper("bigInteger") BigInteger b) {
            throw new ExecutionIdentifier(b.toString());
        }

        @Mapper("bigInteger")
        public TestTypeMapper<BigInteger> typeMapper() {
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

    public static class ThirdCommand {

        @Register
        public void genericCommand(String sender, @Mapper("bigInteger") BigInteger b) {
            throw new ExecutionIdentifier(b.toString());
        }
    }

    @Test
    public void testLocalMapper() {
        AssertionUtils.with(new Command())
                .assertExecute("#Hello", "Hello");
    }

    @Test
    public void testLocalMapperOutside() {
        AssertionUtils.with(new SecondCommand())
                .assertExecute("0", "0");
        AssertionUtils.with(new ThirdCommand())
                .assertNoInitialize("Mapper 'bigInteger' not found");
    }
}
