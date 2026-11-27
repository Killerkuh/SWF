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

import de.steamwar.mixin.applier.MixinApplier;
import java.io.File;
import java.lang.instrument.Instrumentation;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Java agent entry point: applies the mixins of all plugins (see {@link de.steamwar.mixin the package docs}).
 * <p>
 * At JVM startup:  java -javaagent:Mixins.jar -jar server.jar
 * <ol>
 *     <li>Find all .jar files inside the plugins folder</li>
 *     <li>Read their mixins (steamwar-mixins/*.list)</li>
 *     <li>Apply them to their target classes while those load</li>
 * </ol>
 * The class name must not clash with other agents: all agent jars share the system classpath, so another
 * {@code de.steamwar.Agent} (the old AccessWidener agent) would make the JVM start this agent twice.
 */
public class MixinAgent {
    private MixinAgent() {
        throw new IllegalStateException("Utility class");
    }

    private static final Logger LOG = Logger.getLogger("MixinAgent");

    private static boolean started = false;

    // -javaagent: startup
    public static synchronized void premain(String args, Instrumentation inst) {
        // A second -javaagent for this jar would apply every mixin a second time onto already patched classes
        if (started) {
            LOG.warning("[Mixin] Agent started more than once, ignoring the repeated start.");
            return;
        }
        started = true;

        List<Path> pluginJars = new ArrayList<>();
        File[] files = new File(new File(".").getAbsoluteFile(), "plugins/").listFiles();
        if (files == null) files = new File[0];
        for (File jarFile : files) {
            if (jarFile.isFile() && jarFile.getName().endsWith(".jar")) pluginJars.add(jarFile.toPath());
        }

        MixinApplier mixins = MixinLoader.load(pluginJars);
        if (mixins == null) {
            LOG.info("[Mixin] No mixins found, nothing to transform.");
            return;
        }
        LOG.info("[Mixin] Loaded " + mixins.mixinNames().size() + " mixins for " + mixins.targets().size() + " classes.");

        String export = System.getProperty(MixinTransformer.EXPORT_PROPERTY);
        if (export != null) LOG.info("[Mixin] Exporting changed classes to " + Path.of(export).toAbsolutePath());

        inst.addTransformer(new MixinTransformer(mixins), false);
    }
}
