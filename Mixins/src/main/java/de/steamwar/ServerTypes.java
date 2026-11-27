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

import java.io.IOException;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Puts the {@link de.steamwar.mixin.ServerType}s of all plugins into the server class loader: they are written into a
 * temporary jar, which is added to the class path of the loader that loads the first server class. The types then
 * load by name like every other server class, when something first uses them.
 */
final class ServerTypes {

    private static final Logger LOG = Logger.getLogger("MixinAgent");

    private final Path jar;
    private final Instrumentation instrumentation;
    private final int count;
    private ClassLoader injectedInto;

    private ServerTypes(Path jar, Instrumentation instrumentation, int count) {
        this.jar = jar;
        this.instrumentation = instrumentation;
        this.count = count;
    }

    /**
     * @param types           internal name -> class file
     * @param instrumentation to open {@code URLClassLoader.addURL} to the agent, null if it is open already (tests)
     */
    static ServerTypes create(Map<String, byte[]> types, Instrumentation instrumentation) throws IOException {
        Path jar = Files.createTempFile("steamwar-server-types", ".jar");
        jar.toFile().deleteOnExit();
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(jar))) {
            for (Map.Entry<String, byte[]> type : types.entrySet()) {
                zip.putNextEntry(new ZipEntry(type.getKey() + ".class"));
                zip.write(type.getValue());
                zip.closeEntry();
            }
        }
        return new ServerTypes(jar, instrumentation, types.size());
    }

    /** Adds the server types to the loader, only the first loader gets them */
    synchronized void injectInto(ClassLoader loader) {
        if (injectedInto == loader) return;
        if (injectedInto != null) {
            LOG.warning("[Mixin] " + loader + " also loads mixin targets, but the server types are only in " + injectedInto);
            return;
        }
        if (!(loader instanceof URLClassLoader urlLoader)) {
            throw new MixinException("The server class loader " + loader + " is no URLClassLoader, cannot add the server types to it");
        }

        try {
            if (instrumentation != null) {
                instrumentation.redefineModule(URLClassLoader.class.getModule(), Set.of(), Map.of(),
                        Map.of("java.net", Set.of(ServerTypes.class.getModule())), Set.of(), Map.of());
            }
            Method addURL = URLClassLoader.class.getDeclaredMethod("addURL", URL.class);
            addURL.setAccessible(true);
            addURL.invoke(urlLoader, jar.toUri().toURL());
        } catch (ReflectiveOperationException | IOException e) {
            throw new MixinException("Failed to add the server types to " + loader + ": " + e);
        }
        injectedInto = loader;
        LOG.info("[Mixin] Added " + count + " server types to " + loader);
    }
}
