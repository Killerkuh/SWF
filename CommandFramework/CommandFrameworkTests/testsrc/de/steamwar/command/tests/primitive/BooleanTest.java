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

package de.steamwar.command.tests.primitive;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.impl.ExecutionIdentifier;
import org.junit.Test;

public class BooleanTest {

    public static class PrimitiveCommand {

        @Register
        public void genericCommand(String sender, boolean value) {
            throw new ExecutionIdentifier(value + "");
        }
    }

    public static class ObjectCommand {

        @Register
        public void genericCommand(String sender, Boolean value) {
            throw new ExecutionIdentifier(value + "");
        }
    }

    @Test
    public void testPrimitiveExecuteValid() {
        AssertionUtils.with(new PrimitiveCommand())
                .assertExecute("true", "true")
                .assertExecute("false", "false");
    }

    @Test
    public void testPrimitiveExecuteInvalid() {
        AssertionUtils.with(new PrimitiveCommand())
                .assertNoExecute("invalid");
    }

    @Test
    public void testPrimitiveTabCompletionValid() {
        AssertionUtils.with(new PrimitiveCommand())
                .assertTabCompletion(new String[]{"true", "false"}, "")
                .assertTabCompletion(new String[]{"true"}, "t")
                .assertTabCompletion(new String[]{"true"}, "tr")
                .assertTabCompletion(new String[]{"true"}, "tru")
                .assertTabCompletion(new String[]{"true"}, "true")
                .assertTabCompletion(new String[]{"false"}, "f")
                .assertTabCompletion(new String[]{"false"}, "fa")
                .assertTabCompletion(new String[]{"false"}, "fal")
                .assertTabCompletion(new String[]{"false"}, "fals")
                .assertTabCompletion(new String[]{"false"}, "false");
    }

    @Test
    public void testPrimitiveTabCompletionInvalid() {
        AssertionUtils.with(new PrimitiveCommand())
                .assertTabCompletion(new String[]{}, "h")
                .assertTabCompletion(new String[]{}, "u")
                .assertTabCompletion(new String[]{}, "a");
    }

    @Test
    public void testObjectExecuteValid() {
        AssertionUtils.with(new ObjectCommand())
                .assertExecute("true", "true")
                .assertExecute("false", "false");
    }

    @Test
    public void testObjectExecuteInvalid() {
        AssertionUtils.with(new ObjectCommand())
                .assertNoExecute("invalid");
    }

    @Test
    public void testObjectTabCompletionValid() {
        AssertionUtils.with(new ObjectCommand())
                .assertTabCompletion(new String[]{"true", "false"}, "")
                .assertTabCompletion(new String[]{"true"}, "t")
                .assertTabCompletion(new String[]{"true"}, "tr")
                .assertTabCompletion(new String[]{"true"}, "tru")
                .assertTabCompletion(new String[]{"true"}, "true")
                .assertTabCompletion(new String[]{"false"}, "f")
                .assertTabCompletion(new String[]{"false"}, "fa")
                .assertTabCompletion(new String[]{"false"}, "fal")
                .assertTabCompletion(new String[]{"false"}, "fals")
                .assertTabCompletion(new String[]{"false"}, "false");
    }

    @Test
    public void testObjectTabCompletionInvalid() {
        AssertionUtils.with(new ObjectCommand())
                .assertTabCompletion(new String[]{}, "h")
                .assertTabCompletion(new String[]{}, "u")
                .assertTabCompletion(new String[]{}, "a");
    }
}
