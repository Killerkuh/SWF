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

import de.steamwar.mixin.Accessible;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static de.steamwar.mixin.applier.Bytecode.*;
import static de.steamwar.mixin.applier.MixinApplication.describe;

/** {@link Accessible}: makes the target class or shadowed members public */
final class AccessibleApplier implements AnnotationApplier {

    /** Classes made public with @Accessible on the mixin class */
    private final Set<String> accessibleClasses = new HashSet<>();

    private static boolean isAccessible(ClassNode mixin) {
        return annotation(mixin.invisibleAnnotations, mixin.visibleAnnotations, Accessible.class) != null;
    }

    @Override
    public void register(MixinApplier applier, ClassNode mixin, List<String> targets) {
        if (!isAccessible(mixin)) return;
        for (String target : targets) {
            accessibleClasses.add(target);
            // javac also reads the access of a nested class from the InnerClasses entry of its outer class
            if (target.contains("$")) applier.transformAlso(target.substring(0, target.lastIndexOf('$')));
        }
    }

    @Override
    public boolean patchInnerClass(InnerClassNode inner) {
        if (!accessibleClasses.contains(inner.name)) return false;
        inner.access = makePublic(inner.access);
        return true;
    }

    @Override
    public void validate(MixinApplication app) {
        for (FieldNode field : app.mixin.fields) {
            if (annotation(field, Accessible.class) != null && !ShadowApplier.isShadow(field)) {
                throw app.error("@Accessible field " + field.name + ": only works together with @Shadow");
            }
        }
        for (int i = 0; i < app.mixin.methods.size(); i++) {
            MethodNode source = app.mixin.methods.get(i);
            if (annotation(source, Accessible.class) != null && !ShadowApplier.isShadow(source)) {
                throw app.error("@Accessible " + describe(app.remapped.methods.get(i)) + ": only works together with @Shadow");
            }
        }
    }

    @Override
    public void mergeClass(MixinApplication app) {
        if (!isAccessible(app.mixin)) return;
        app.target.access = makePublic(app.target.access);
        app.markClass("@Accessible");
    }

    @Override
    public void afterMerge(MixinApplication app) {
        for (FieldNode field : app.mixin.fields) {
            if (annotation(field, Accessible.class) == null) continue;
            FieldNode existing = findField(app.target, field.name);
            if ((existing.access & Opcodes.ACC_PUBLIC) != 0) continue;
            existing.access = makePublic(existing.access);
            app.markField(existing, "@Accessible");
        }
        for (int i = 0; i < app.mixin.methods.size(); i++) {
            if (annotation(app.mixin.methods.get(i), Accessible.class) == null) continue;
            MethodNode method = app.remapped.methods.get(i);
            makeAccessible(app, findMethod(app.target, method.name, method.desc));
        }
    }

    private static void makeAccessible(MixinApplication app, MethodNode method) {
        if ((method.access & Opcodes.ACC_PUBLIC) != 0) return;
        // A public non-final method could be overridden, calls of the formerly private method would dispatch to it
        if ((method.access & Opcodes.ACC_PRIVATE) != 0 && !isStatic(method.access) && !method.name.equals("<init>")) {
            method.access |= Opcodes.ACC_FINAL;
        }
        method.access = makePublic(method.access);
        app.mark(method, "@Accessible");
    }
}
