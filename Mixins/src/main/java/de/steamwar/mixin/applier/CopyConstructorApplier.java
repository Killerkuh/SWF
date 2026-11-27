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

import de.steamwar.mixin.CopyConstructor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

import java.util.ArrayList;
import java.util.List;

import static de.steamwar.mixin.applier.Bytecode.*;
import static de.steamwar.mixin.applier.MixinApplication.describe;

/** {@link CopyConstructor}: a constructor copying every field, generated once all mixins added their fields */
final class CopyConstructorApplier implements AnnotationApplier {

    @Override
    public boolean mergeMethod(MixinApplication app, MethodNode source, MethodNode constructor) {
        if (!constructor.name.equals("<init>") || annotation(source, CopyConstructor.class) == null) return false;
        ClassNode target = app.target;
        String desc = "(L" + target.name + ";)V";
        if (!constructor.desc.equals(desc)) {
            throw app.error("@CopyConstructor " + describe(constructor) + ": has to take exactly one parameter of type " + target.name.replace('/', '.'));
        }
        if (!target.superName.equals("java/lang/Object")) {
            throw app.error("@CopyConstructor: the target extends " + target.superName.replace('/', '.') + ", fields of superclasses cannot be copied");
        }
        if (findMethod(target, "<init>", desc) != null) throw app.error("@CopyConstructor: target already has a constructor " + desc);

        MethodNode copy = new MethodNode(constructor.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED | Opcodes.ACC_PRIVATE), "<init>", desc, null, null);
        target.methods.add(copy);
        app.mixinTarget.copyConstructors.add(copy);
        app.mixinTarget.data(this, ArrayList<MethodNode>::new).add(copy);
        app.mark(copy, "@CopyConstructor");
        return true;
    }

    /** super(), then this.field = original.field for every instance field of the target */
    @Override
    public void finish(MixinTarget mixinTarget) {
        ClassNode target = mixinTarget.node;
        List<MethodNode> copies = mixinTarget.data(this, ArrayList<MethodNode>::new);
        for (MethodNode copy : copies) {
            copy.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            copy.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, target.superName, "<init>", "()V", false));
            for (FieldNode field : target.fields) {
                if (isStatic(field.access)) continue;
                copy.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                copy.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
                copy.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, target.name, field.name, field.desc));
                copy.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, target.name, field.name, field.desc));
            }
            copy.instructions.add(new InsnNode(Opcodes.RETURN));
            copy.maxLocals = 2;
            copy.maxStack = 3;
        }
    }
}
