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

import de.steamwar.mixin.Initializer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

import java.util.ArrayList;
import java.util.List;

import static de.steamwar.mixin.applier.Bytecode.*;
import static de.steamwar.mixin.applier.MixinApplication.describe;
import static de.steamwar.mixin.applier.MixinApplication.makePrivate;

/** {@link Initializer}: called after the super call of every constructor, to initialize added fields */
final class InitializerApplier implements AnnotationApplier {

    /** Per target: an initializer method and the mixin that added it */
    private record Call(MethodNode method, String mixin) {
    }

    @Override
    public boolean mergeMethod(MixinApplication app, MethodNode source, MethodNode method) {
        if (annotation(source, Initializer.class) == null) return false;
        if (isStatic(method.access) || !method.desc.equals("()V")) {
            throw app.error("@Initializer " + describe(method) + ": has to be an instance method void " + method.name + "()");
        }
        // Fields are merged before the methods
        for (AbstractInsnNode insn : method.instructions) {
            if (insn instanceof FieldInsnNode field && insn.getOpcode() == Opcodes.PUTFIELD && field.owner.equals(app.target.name) && app.addedFinalFields.contains(field.name)) {
                throw app.error("@Initializer " + describe(method) + ": assigns final field " + field.name + ", remove final");
            }
        }
        method.access = makePrivate(method.access);
        app.add(method);
        app.mark(method, "@Initializer");
        app.mixinTarget.data(this, ArrayList<Call>::new).add(new Call(method, app.mixinName()));
        return true;
    }

    @Override
    public void finish(MixinTarget mixinTarget) {
        List<Call> initializers = mixinTarget.data(this, ArrayList<Call>::new);
        if (initializers.isEmpty()) return;
        ClassNode target = mixinTarget.node;

        for (MethodNode method : target.methods) {
            if (!method.name.equals("<init>")) continue;
            // A copy takes the initialized fields of its original
            if (mixinTarget.copyConstructors.contains(method)) continue;
            MethodInsnNode call = findInitCall(method);
            if (call == null) {
                throw new MixinException(mixinTarget.name() + ".<init>" + method.desc + ": no super(...) call found");
            }
            // Constructors delegating with this(...) get initialized by the constructor they call
            if (!call.owner.equals(target.superName)) continue;

            InsnList calls = new InsnList();
            for (Call initializer : initializers) {
                calls.add(new VarInsnNode(Opcodes.ALOAD, 0));
                calls.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, target.name, initializer.method().name, "()V", false));
                mixinTarget.mark(method, "calls @Initializer " + initializer.method().name + " by " + initializer.mixin());
            }
            method.instructions.insert(call, calls);
        }
    }
}
