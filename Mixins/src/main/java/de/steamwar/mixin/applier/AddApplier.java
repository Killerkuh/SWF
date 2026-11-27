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

import de.steamwar.mixin.Add;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import static de.steamwar.mixin.applier.Bytecode.annotation;
import static de.steamwar.mixin.applier.Bytecode.findMethod;
import static de.steamwar.mixin.applier.MixinApplication.describe;

/** {@link Add}: new fields, methods and constructors, also the synthetic members javac generated for the mixin */
final class AddApplier implements AnnotationApplier {

    private static boolean isSynthetic(int access) {
        return (access & Opcodes.ACC_SYNTHETIC) != 0;
    }

    @Override
    public boolean mergeField(MixinApplication app, FieldNode source, FieldNode field) {
        if (annotation(source, Add.class) == null && !isSynthetic(field.access)) return false;
        app.addField(field, "@Add");
        return true;
    }

    @Override
    public boolean mergeMethod(MixinApplication app, MethodNode source, MethodNode method) {
        boolean add = annotation(source, Add.class) != null;
        if (method.name.equals("<init>")) {
            if (!add) return false;
            if (findMethod(app.target, "<init>", method.desc) != null) {
                throw app.error("@Add " + describe(method) + ": target already has this constructor");
            }
            app.checkConstructorCall(method, "@Add");
            app.add(method);
            app.mark(method, "@Add");
            return true;
        }

        // Synthetic methods are lambdas and bridges javac generated for the mixin code
        if (!add && !isSynthetic(source.access)) return false;
        if ((method.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE)) != 0) {
            throw app.error("@Add " + describe(method) + ": needs a body, use @Shadow or @Original for declarations");
        }
        app.add(method);
        if (!isSynthetic(source.access)) app.mark(method, "@Add");
        return true;
    }
}
