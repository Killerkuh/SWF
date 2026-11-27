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

import de.steamwar.mixin.MixinApplier;
import de.steamwar.mixin.MixinLoader;

import java.io.File;
import java.io.IOException;
import java.lang.instrument.Instrumentation;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Java agent entry point.
 * <p>
 * At JVM startup:  java -javaagent:AccessWidener.jar -jar server.jar
 * <p>
 * On attach the agent:
 * <ol>
 *     <li>Find all .jar files inside the plugins folder</li>
 *     <li>Scan all found jars for *.accesswidener files and mixins (steamwar-mixins/*.list)</li>
 *     <li>Transform any class during loading: access widening first, then mixins</li>
 * </ol>
 */
public class Agent {
    private Agent() {
        throw new IllegalStateException("Utility class");
    }

    private static final Logger LOG = Logger.getLogger("AccessWidenerAgent");

    // -javaagent: startup
    public static void premain(String args, Instrumentation inst) {
        init(inst);
    }

    private static void init(Instrumentation inst) {
        LOG.info("[AccessWidener] Agent initialising.");

        List<Path> pluginJars = new ArrayList<>();
        File[] files = new File(new File(".").getAbsoluteFile(), "plugins/").listFiles();
        if (files == null) files = new File[0];
        for (File jarFile : files) {
            if (jarFile.isFile() && jarFile.getName().endsWith(".jar")) pluginJars.add(jarFile.toPath());
        }

        List<AccessWidenerEntry> entries = new ArrayList<>();
        for (Path jar : pluginJars) {
            try {
                entries.addAll(Utils.findAndParseAccessWideners(jar));
            } catch (IOException e) {
                LOG.warning("Failed to parse access wideners from " + jar.toAbsolutePath());
            }
        }
        LOG.info("[AccessWidener] Loaded " + entries.size() + " access wideners.");

        ClassPatcher patcher = new ClassPatcher(entries);
        MixinApplier mixins = MixinLoader.load(pluginJars);
        if (mixins == null) {
            LOG.info("[Mixin] No mixins found.");
        } else {
            LOG.info("[Mixin] Loaded " + mixins.mixinNames().size() + " mixins for " + mixins.targets().size() + " classes.");
        }

        String export = System.getProperty(WideningTransformer.EXPORT_PROPERTY);
        if (export != null) LOG.info("[Mixin] Exporting changed classes to " + Path.of(export).toAbsolutePath());

        inst.addTransformer(new WideningTransformer(patcher, mixins), false);
        LOG.info("[AccessWidener] Agent ready.");
    }
}
