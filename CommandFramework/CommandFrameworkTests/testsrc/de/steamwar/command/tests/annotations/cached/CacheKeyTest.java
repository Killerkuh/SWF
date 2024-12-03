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

package de.steamwar.command.tests.annotations.cached;

import de.steamwar.AssertionUtils;
import de.steamwar.command.PreviousArguments;
import de.steamwar.command.annotations.Cached;
import de.steamwar.command.annotations.Mapper;
import de.steamwar.command.annotations.Register;
import de.steamwar.command.impl.ExecutionIdentifier;
import de.steamwar.command.impl.TestTypeMapper;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collection;

public class CacheKeyTest {

    public static class Command {

        @Register
        public void genericCommand(String sender, @Mapper("cacheKey") String b) {
            throw new ExecutionIdentifier(b);
        }

        @Mapper("cacheKey")
        @Cached(global = true)
        public TestTypeMapper<String> typeMapper() {
            return new TestTypeMapper<>() {
                @Override
                public String map(String sender, PreviousArguments previousArguments, String s) {
                    return s;
                }

                @Override
                public Collection<String> tabComplete(String sender, PreviousArguments previousArguments, String s) {
                    return Arrays.asList("Hello", "Hallo", "Hugo", "Help", "World", "Welt", "Welp", s);
                }

                @Override
                public String normalize(String sender, String s) {
                    if (s.isEmpty()) return null;
                    return s.substring(0, 1);
                }
            };
        }
    }

    @Test
    public void testCacheKey() {
        AssertionUtils.with(new Command())
                .assertTabCompletion(new String[]{"Hello", "Hallo", "Hugo", "Help", "H"}, "H")
                .assertTabCompletion(new String[]{"Hello", "Help", "H"}, "He")
                .assertTabCompletion(new String[]{"World", "Welt", "Welp", "W"}, "W")
                .assertTabCompletion(new String[]{"Welt", "Welp", "W"}, "We")
                .assertTabCompletion(new String[]{"Hello", "Hallo", "Hugo", "Help", "World", "Welt", "Welp"}, "");
    }
}
