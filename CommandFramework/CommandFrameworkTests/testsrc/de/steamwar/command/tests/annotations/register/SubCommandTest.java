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

package de.steamwar.command.tests.annotations.register;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.impl.ExecutionIdentifier;
import org.junit.Test;

public class SubCommandTest {

    public static class SingleCommand {

        @Register("test")
        public void genericCommand(String s) {
            throw new ExecutionIdentifier("test");
        }
    }

    public static class MultiCommand {

        @Register({"test1", "test2"})
        public void genericCommand(String s) {
            throw new ExecutionIdentifier("test1->test2");
        }
    }

    @Test
    public void testExecuteSingleValid() {
        AssertionUtils.with(new SingleCommand())
                .assertExecute("test", "test");
    }

    @Test
    public void testExecuteSingleInvalid() {
        AssertionUtils.with(new SingleCommand())
                .assertNoExecute("t");
    }

    @Test
    public void testTabCompletionsSingleValid() {
        AssertionUtils.with(new SingleCommand())
                .assertTabCompletion(new String[]{"test"}, "")
                .assertTabCompletion(new String[]{"test"}, "t");
    }

    @Test
    public void testTabCompletionsSingleInvalid() {
        AssertionUtils.with(new SingleCommand())
                .assertTabCompletion(new String[]{}, "a");
    }

    @Test
    public void testExecuteMultiValid() {
        AssertionUtils.with(new MultiCommand())
                .assertExecute("test1->test2", "test1", "test2");
    }

    @Test
    public void testExecuteMultiInvalid() {
        AssertionUtils.with(new MultiCommand())
                .assertNoExecute("test")
                .assertNoExecute("test1", "test");
    }

    @Test
    public void testTabCompletionsMultiValid() {
        AssertionUtils.with(new MultiCommand())
                .assertTabCompletion(new String[]{"test1"}, "")
                .assertTabCompletion(new String[]{"test1"}, "t")
                .assertTabCompletion(new String[]{"test1"}, "te")
                .assertTabCompletion(new String[]{"test1"}, "tes")
                .assertTabCompletion(new String[]{"test1"}, "test")
                .assertTabCompletion(new String[]{"test1"}, "test1")
                .assertTabCompletion(new String[]{"test2"}, "test1", "")
                .assertTabCompletion(new String[]{"test2"}, "test1", "t")
                .assertTabCompletion(new String[]{"test2"}, "test1", "te")
                .assertTabCompletion(new String[]{"test2"}, "test1", "tes")
                .assertTabCompletion(new String[]{"test2"}, "test1", "test")
                .assertTabCompletion(new String[]{"test2"}, "test1", "test2");
    }

    @Test
    public void testTabCompletionsMultiInvalid() {
        AssertionUtils.with(new MultiCommand())
                .assertTabCompletion(new String[]{}, "test2")
                .assertTabCompletion(new String[]{}, "test1", "test1");
    }
}
