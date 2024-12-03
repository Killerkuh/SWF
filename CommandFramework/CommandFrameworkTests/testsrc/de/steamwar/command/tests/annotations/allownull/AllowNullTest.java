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

package de.steamwar.command.tests.annotations.allownull;

import de.steamwar.AssertionUtils;
import de.steamwar.command.annotations.AllowNull;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.impl.ExecutionIdentifier;
import org.junit.Test;

public class AllowNullTest {

    public static class ObjectCommand {

        @Register
        public void genericCommand(String sender, @AllowNull Integer value) {
            throw new ExecutionIdentifier(value + "");
        }
    }

    public static class PrimitiveCommand {

        @Register
        public void genericCommand(String sender, @AllowNull int value) {
        }
    }

    @Test
    public void testExecuteObject() {
        AssertionUtils.with(new ObjectCommand())
                .assertExecute("0", "0")
                .assertExecute("null", "a");
    }

    @Test
    public void testInitializePrimitive() {
        AssertionUtils.with(new PrimitiveCommand())
                .assertNoInitialize("AllowNull annotation cannot be used on primitive types");
    }
}
