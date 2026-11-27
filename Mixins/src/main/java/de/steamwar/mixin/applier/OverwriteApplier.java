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

import de.steamwar.mixin.Overwrite;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.MethodNode;

import static de.steamwar.mixin.applier.Bytecode.annotation;
import static de.steamwar.mixin.applier.MixinApplication.describe;

/** {@link Overwrite}: replaces the body of a target method or constructor */
final class OverwriteApplier implements AnnotationApplier {

    @Override
    public void overwrite(MixinApplication app) {
        for (int i = 0; i < app.mixin.methods.size(); i++) {
            AnnotationNode overwrite = annotation(app.mixin.methods.get(i), Overwrite.class);
            if (overwrite == null) continue;
            MethodNode method = app.remapped.methods.get(i);

            MethodNode original = app.targetMethod(method, "@Overwrite");
            app.checkFingerprint("@Overwrite " + describe(method), original, overwrite);
            if (!app.mixinTarget.overwritten.add(method.name + method.desc)) {
                throw app.error("@Overwrite " + describe(method) + ": overwritten by more than one mixin");
            }
            if (method.name.equals("<init>")) app.checkConstructorCall(method, "@Overwrite");

            app.prepare(method);
            original.instructions = method.instructions;
            original.tryCatchBlocks = method.tryCatchBlocks;
            original.localVariables = method.localVariables;
            original.visibleLocalVariableAnnotations = null;
            original.invisibleLocalVariableAnnotations = null;
            original.maxStack = method.maxStack;
            original.maxLocals = method.maxLocals;
            app.mark(original, "@Overwrite");
        }
    }

    /** Applied in overwrite() already */
    @Override
    public boolean mergeMethod(MixinApplication app, MethodNode source, MethodNode method) {
        return annotation(source, Overwrite.class) != null;
    }
}
