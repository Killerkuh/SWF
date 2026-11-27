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

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.List;

import static de.steamwar.mixin.applier.Bytecode.*;

/** The static initializer of a mixin runs after the one of the target (needs no annotation) */
final class StaticInitializerApplier implements AnnotationApplier {

    /** Per target: static initializers in mixin order */
    private record Merge(MixinApplication app, MethodNode initializer) {
    }

    @Override
    public boolean mergeMethod(MixinApplication app, MethodNode source, MethodNode method) {
        if (!method.name.equals("<clinit>")) return false;
        app.mixinTarget.data(this, ArrayList<Merge>::new).add(new Merge(app, method));
        return true;
    }

    /** After the initializers of all mixins are injected */
    @Override
    public void finish(MixinTarget target) {
        for (Merge merge : target.data(this, ArrayList<Merge>::new)) merge(merge.app(), merge.initializer());
    }

    private void merge(MixinApplication app, MethodNode staticInitializer) {
        app.prepare(staticInitializer);

        int returns = 0;
        for (AbstractInsnNode insn : staticInitializer.instructions) {
            if (insn.getOpcode() == Opcodes.RETURN) returns++;
        }
        if (returns != 1 || !onlyReturnAfter(lastBefore(staticInitializer))) {
            throw app.error("static initializer has to end with its only return");
        }

        app.markClass("static initializer extended");
        MethodNode targetInitializer = findMethod(app.target, "<clinit>", "()V");
        if (targetInitializer == null) {
            app.target.methods.add(staticInitializer);
            return;
        }

        // Run after the static initializer of the target, i.e. before each of its returns
        List<AbstractInsnNode> targetReturns = new ArrayList<>();
        for (AbstractInsnNode insn : targetInitializer.instructions) {
            if (insn.getOpcode() == Opcodes.RETURN) targetReturns.add(insn);
        }
        for (AbstractInsnNode targetReturn : targetReturns) {
            InsnList code = copy(staticInitializer, targetInitializer);
            for (AbstractInsnNode insn : code.toArray()) {
                if (insn.getOpcode() == Opcodes.RETURN) code.remove(insn);
            }
            targetInitializer.instructions.insertBefore(targetReturn, code);
        }
    }

    /** The instruction before the last real instruction, so onlyReturnAfter checks that the method ends with return. */
    private static AbstractInsnNode lastBefore(MethodNode method) {
        AbstractInsnNode last = method.instructions.getLast();
        while (last != null && last.getOpcode() != Opcodes.RETURN) last = last.getPrevious();
        return last == null ? method.instructions.getFirst() : last.getPrevious();
    }
}
