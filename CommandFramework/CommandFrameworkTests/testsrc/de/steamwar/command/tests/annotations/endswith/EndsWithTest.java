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

package de.steamwar.command.tests.annotations.endswith;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.EndsWith;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.impl.ExecutionIdentifier;
import org.junit.Test;

public class EndsWithTest {

    public static final class CommandWithoutError {

        @Register
        public void genericCommand(String sender, @EndsWith("Hello") String t) {
            throw new ExecutionIdentifier(t);
        }
    }

    public static final class CommandWithError {

        @Register
        public void genericCommand(String sender, @EndsWith(value = "Hello", error = "Hello must be the suffix") String t) {
            throw new ExecutionIdentifier(t);
        }
    }

    @Test
    public void testExecuteWithoutError() {
        AssertionUtils.with(new CommandWithoutError())
                .assertExecute("Hello", "Hello")
                .assertExecute("TestHello", "TestHello");
    }

    @Test
    public void testNoExecuteWithoutError() {
        AssertionUtils.with(new CommandWithoutError())
                .assertNoExecute("Test")
                .assertNoExecute("Hugo");
    }

    @Test
    public void testTabCompleteWithoutError() {
        AssertionUtils.with(new CommandWithoutError())
                .assertTabCompletion(new String[]{"Hello"}, "Hello")
                .assertTabCompletion(new String[]{"TestHello"}, "Test");
    }

    @Test
    public void testExecuteWithError() {
        AssertionUtils.with(new CommandWithError())
                .assertExecute("Hello", "Hello")
                .assertExecute("TestHello", "TestHello");
    }

    @Test
    public void testNoExecuteWithError() {
        AssertionUtils.with(new CommandWithError())
                .assertExecute("Hello must be the suffix", "Test")
                .assertExecute("Hello must be the suffix", "Hugo");
    }

    @Test
    public void testTabCompleteWithError() {
        AssertionUtils.with(new CommandWithError())
                .assertTabCompletion(new String[]{"Hello"}, "Hello")
                .assertTabCompletion(new String[]{"TestHello"}, "Test");
    }
}
