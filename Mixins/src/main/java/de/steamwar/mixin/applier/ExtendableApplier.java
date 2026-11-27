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

import de.steamwar.mixin.Extendable;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InnerClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static de.steamwar.mixin.applier.Bytecode.*;
import static de.steamwar.mixin.applier.MixinApplication.describe;

/** {@link Extendable}: removes final from the target class or shadowed methods */
final class ExtendableApplier implements AnnotationApplier {

    /** Classes made non-final with @Extendable on the mixin class */
    private final Set<String> extendableClasses = new HashSet<>();

    private static boolean isExtendable(ClassNode mixin) {
        return annotation(mixin.invisibleAnnotations, mixin.visibleAnnotations, Extendable.class) != null;
    }

    @Override
    public void register(MixinApplier applier, ClassNode mixin, List<String> targets) {
        if (!isExtendable(mixin)) return;
        for (String target : targets) {
            extendableClasses.add(target);
            // javac also reads the access of a nested class from the InnerClasses entry of its outer class
            if (target.contains("$")) applier.transformAlso(target.substring(0, target.lastIndexOf('$')));
        }
    }

    @Override
    public boolean patchInnerClass(InnerClassNode inner) {
        if (!extendableClasses.contains(inner.name)) return false;
        inner.access &= ~Opcodes.ACC_FINAL;
        return true;
    }

    @Override
    public void validate(MixinApplication app) {
        for (int i = 0; i < app.mixin.methods.size(); i++) {
            MethodNode source = app.mixin.methods.get(i);
            if (annotation(source, Extendable.class) != null && (!ShadowApplier.isShadow(source) || source.name.startsWith("<"))) {
                throw app.error("@Extendable " + describe(app.remapped.methods.get(i)) + ": only works on @Shadow methods");
            }
        }
    }

    @Override
    public void mergeClass(MixinApplication app) {
        if (!isExtendable(app.mixin)) return;
        if ((app.target.access & Opcodes.ACC_INTERFACE) != 0) throw app.error("@Extendable: interfaces are not final");
        app.target.access &= ~Opcodes.ACC_FINAL;
        app.markClass("@Extendable");
    }

    /** After {@link AccessibleApplier}, which may make a private method overridable first */
    @Override
    public void afterMerge(MixinApplication app) {
        for (int i = 0; i < app.mixin.methods.size(); i++) {
            if (annotation(app.mixin.methods.get(i), Extendable.class) == null) continue;
            MethodNode method = app.remapped.methods.get(i);
            makeExtendable(app, findMethod(app.target, method.name, method.desc));
        }
    }

    private static void makeExtendable(MixinApplication app, MethodNode method) {
        if ((method.access & Opcodes.ACC_PRIVATE) != 0) {
            throw app.error("@Extendable " + describe(method) + ": private methods cannot be overridden, add @Accessible");
        }
        if (isStatic(method.access)) throw app.error("@Extendable " + describe(method) + ": static methods cannot be overridden");
        if ((method.access & Opcodes.ACC_FINAL) == 0) return;
        method.access &= ~Opcodes.ACC_FINAL;
        app.mark(method, "@Extendable");
    }
}
