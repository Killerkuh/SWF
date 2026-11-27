/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2026 SteamWar.de-Serverteam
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

package de.steamwar;

import de.steamwar.mixin.applier.MixinException;
import de.steamwar.mixin.fixture.servertype.PushListener;
import org.junit.Test;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.Map;

import static de.steamwar.mixin.Fixtures.bytes;
import static org.junit.Assert.*;

public class ServerTypesTest {

    private static final String PUSH_LISTENER = PushListener.class.getName();

    private static ServerTypes types() throws IOException {
        return ServerTypes.create(Map.of(
                PUSH_LISTENER.replace('.', '/'), bytes(PushListener.class),
                PushListener.Result.class.getName().replace('.', '/'), bytes(PushListener.Result.class)), null);
    }

    @Test
    public void typesLoadFromTheServerLoader() throws Exception {
        // Like Paperclip: the server loader does not delegate to the application class path
        try (URLClassLoader server = new URLClassLoader(new URL[0], null)) {
            assertThrows(ClassNotFoundException.class, () -> server.loadClass(PUSH_LISTENER));
            types().injectInto(server);

            Class<?> type = server.loadClass(PUSH_LISTENER);
            assertSame(server, type.getClassLoader());
            assertSame(server, server.loadClass(PushListener.Result.class.getName()).getClassLoader());
        }
    }

    @Test
    public void pluginLoadersGetTheServerCopy() throws Exception {
        try (URLClassLoader server = new URLClassLoader(new URL[0], null);
             // The plugin jar contains the type as well, its loader asks the parent first
             URLClassLoader plugin = new URLClassLoader(new URL[]{PushListener.class.getProtectionDomain().getCodeSource().getLocation()}, server)) {
            types().injectInto(server);
            assertSame(server.loadClass(PUSH_LISTENER), plugin.loadClass(PUSH_LISTENER));
        }
    }

    @Test
    public void onlyTheFirstLoaderGetsTheTypes() throws Exception {
        try (URLClassLoader first = new URLClassLoader(new URL[0], null); URLClassLoader second = new URLClassLoader(new URL[0], null)) {
            ServerTypes types = types();
            types.injectInto(first);
            types.injectInto(first);
            types.injectInto(second);
            assertNotNull(first.loadClass(PUSH_LISTENER));
            assertThrows(ClassNotFoundException.class, () -> second.loadClass(PUSH_LISTENER));
        }
    }

    @Test
    public void otherLoadersFail() throws IOException {
        ClassLoader notUrl = new ClassLoader(null) {
        };
        ServerTypes types = types();
        MixinException e = assertThrows(MixinException.class, () -> types.injectInto(notUrl));
        assertTrue(e.getMessage(), e.getMessage().contains("is no URLClassLoader"));
    }
}
