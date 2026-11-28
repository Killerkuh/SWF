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
import de.steamwar.mixin.Mixin;
import de.steamwar.mixin.Shadow;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static de.steamwar.mixin.applier.Bytecode.ANNOTATION_PACKAGE;
import static de.steamwar.mixin.applier.MixinApplication.describe;

/**
 * Mixins into interfaces (see {@link Mixin}): the mixin is an interface itself, so calls keep their invokeinterface,
 * and it may only {@link Add} methods with a body (default, static or private ones) and {@link Shadow} methods.
 * Interfaces have no instance state, and abstract methods would break every implementation that does not know them.
 * <p>
 * The mixin may extend its target, so it can use the target's methods and pass {@code this} as the target type. That
 * superinterface is not added to the target.
 */
final class InterfaceApplier implements AnnotationApplier {

    private static final Set<String> ALLOWED = Set.of(Type.getDescriptor(Add.class), Type.getDescriptor(Shadow.class));

    static boolean isInterface(int access) {
        return (access & Opcodes.ACC_INTERFACE) != 0;
    }

    @Override
    public void validate(MixinApplication app) {
        boolean targetInterface = isInterface(app.target.access);
        if (isInterface(app.mixin.access) != targetInterface) {
            throw app.error(targetInterface ? "the target is an interface, the mixin has to be an interface too" : "the mixin is an interface, the target is not");
        }
        if (!targetInterface) return;

        for (FieldNode field : app.mixin.fields) {
            if ((field.access & Opcodes.ACC_SYNTHETIC) == 0) throw app.error("field " + field.name + ": interface mixins cannot have fields");
        }
        for (MethodNode method : app.mixin.methods) {
            if (method.name.equals("<clinit>")) throw app.error("interface mixins cannot have a static initializer");
            if ((method.access & Opcodes.ACC_SYNTHETIC) != 0) continue;
            for (AnnotationNode annotation : annotations(method)) {
                if (annotation.desc.startsWith(ANNOTATION_PACKAGE) && !ALLOWED.contains(annotation.desc)) {
                    String name = annotation.desc.substring(ANNOTATION_PACKAGE.length(), annotation.desc.length() - 1).replace('/', '.').replace('$', '.');
                    throw app.error("@" + name + " " + describe(method) + ": interface mixins only support @Add and @Shadow");
                }
            }
        }
    }

    private static List<AnnotationNode> annotations(MethodNode method) {
        List<AnnotationNode> all = new ArrayList<>();
        if (method.invisibleAnnotations != null) all.addAll(method.invisibleAnnotations);
        if (method.visibleAnnotations != null) all.addAll(method.visibleAnnotations);
        return all;
    }
}
