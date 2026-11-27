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

import de.steamwar.mixin.Mutable;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.FieldNode;

import static de.steamwar.mixin.applier.Bytecode.annotation;
import static de.steamwar.mixin.applier.Bytecode.findField;

/** {@link Mutable}: removes final from shadowed fields */
final class MutableApplier implements AnnotationApplier {

    @Override
    public void validate(MixinApplication app) {
        for (FieldNode field : app.mixin.fields) {
            if (annotation(field, Mutable.class) != null && !ShadowApplier.isShadow(field)) {
                throw app.error("@Mutable field " + field.name + ": only works together with @Shadow");
            }
        }
    }

    @Override
    public void afterMerge(MixinApplication app) {
        for (FieldNode field : app.mixin.fields) {
            if (annotation(field, Mutable.class) == null) continue;
            FieldNode existing = findField(app.target, field.name);
            if ((existing.access & Opcodes.ACC_FINAL) == 0) continue;
            existing.access &= ~Opcodes.ACC_FINAL;
            app.markField(existing, "@Mutable");
        }
    }
}
