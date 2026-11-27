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

import java.io.IOException;
import java.lang.instrument.ClassFileTransformer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.ProtectionDomain;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Transforms class bytecode while it is loaded: access widening first, then mixins.
 * <p>
 * With {@code -Dsteamwar.mixin.export=<directory>} every class the agent changed is written to that directory as
 * {@code <internal name>.class}, to inspect it with javap or a decompiler.
 */
public class WideningTransformer implements ClassFileTransformer {

    private static final Logger LOG = Logger.getLogger("AccessWidenerAgent");

    public static final String EXPORT_PROPERTY = "steamwar.mixin.export";
    private static final Path EXPORT = System.getProperty(EXPORT_PROPERTY) == null ? null : Path.of(System.getProperty(EXPORT_PROPERTY));

    private final ClassPatcher patcher;
    private final MixinApplier mixins;

    /**
     * @param mixins null if there are no mixins
     */
    public WideningTransformer(ClassPatcher patcher, MixinApplier mixins) {
        this.patcher = patcher;
        this.mixins = mixins;
    }

    @Override
    public byte[] transform(ClassLoader loader, String className, Class<?> classBeingRedefined, ProtectionDomain protectionDomain, byte[] classfileBuffer) {
        if (className == null) return null;

        byte[] widened = patcher.patch(className, classfileBuffer);
        if (mixins == null || !mixins.targets().contains(className)) return export(className, widened);

        try {
            byte[] mixed = mixins.apply(widened != null ? widened : classfileBuffer);
            LOG.info("[Mixin] Applied mixins to " + className);
            return export(className, mixed);
        } catch (Throwable t) {
            // The JVM ignores exceptions of a ClassFileTransformer and loads the class unpatched. Running without
            // the mixins (and with plugin code that relies on them) is worse than not running at all.
            LOG.log(Level.SEVERE, "[Mixin] Failed to apply mixins to " + className + ", halting.", t);
            Runtime.getRuntime().halt(1);
            return null;
        }
    }

    private static byte[] export(String className, byte[] bytes) {
        if (EXPORT == null || bytes == null) return bytes;
        try {
            Path file = EXPORT.resolve(className + ".class");
            Files.createDirectories(file.getParent());
            Files.write(file, bytes);
        } catch (IOException e) {
            LOG.warning("[Mixin] Failed to export " + className + " to " + EXPORT + ": " + e.getMessage());
        }
        return bytes;
    }
}
