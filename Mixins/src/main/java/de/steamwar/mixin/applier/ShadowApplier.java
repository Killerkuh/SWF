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

package de.steamwar.mixin.applier;

import de.steamwar.mixin.Shadow;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import static de.steamwar.mixin.applier.Bytecode.*;
import static de.steamwar.mixin.applier.MixinApplication.describe;

/**
 * {@link Shadow}: members that exist in the target, the mixin only declares them to use them. Checks that they exist,
 * {@link AccessibleApplier}, {@link MutableApplier} and {@link ExtendableApplier} change them.
 */
final class ShadowApplier implements AnnotationApplier {

    static boolean isShadow(FieldNode field) {
        return annotation(field, Shadow.class) != null;
    }

    static boolean isShadow(MethodNode method) {
        return annotation(method, Shadow.class) != null;
    }

    @Override
    public boolean mergeField(MixinApplication app, FieldNode source, FieldNode field) {
        if (!isShadow(source)) return false;
        FieldNode existing = findField(app.target, field.name);
        if (existing == null || !existing.desc.equals(field.desc)) {
            throw app.error("@Shadow field " + field.name + " " + field.desc + ": no such field in target");
        }
        if (isStatic(existing.access) != isStatic(field.access)) {
            throw app.error("@Shadow field " + field.name + ": static-ness differs from target");
        }
        return true;
    }

    @Override
    public boolean mergeMethod(MixinApplication app, MethodNode source, MethodNode method) {
        if (!isShadow(source)) return false;
        if (method.name.equals("<init>")) {
            if (findMethod(app.target, "<init>", method.desc) == null) throw app.error("@Shadow " + describe(method) + ": no such constructor in target");
        } else {
            app.targetMethod(method, "@Shadow");
        }
        return true;
    }
}
