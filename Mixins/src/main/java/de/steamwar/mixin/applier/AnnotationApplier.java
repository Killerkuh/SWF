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

import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InnerClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.List;

/**
 * The applier code of one mixin annotation. {@link MixinApplier} calls the hooks in this order, each one for all
 * mixins of a target before the next:
 * <ol>
 *     <li>{@link #validate}, {@link #overwrite}, {@link #modifyCode}</li>
 *     <li>merging one mixin after the other: {@link #mergeClass}, {@link #mergeField} and {@link #mergeMethod} for
 *     each member, {@link #afterMerge}</li>
 *     <li>{@link #finish} once per target</li>
 * </ol>
 * One instance exists per {@link MixinApplier}, state of a target or a mixin goes into
 * {@link MixinTarget#data} or {@link MixinApplication#data}.
 */
interface AnnotationApplier {

    /** Once per mixin when the applier is created */
    default void register(MixinApplier applier, ClassNode mixin, List<String> targets) {
    }

    /** For InnerClasses entries of every transformed class, also of classes without mixins */
    default boolean patchInnerClass(InnerClassNode inner) {
        return false;
    }

    /** Renames for the copy of the mixin that is merged: mixin member (owner.name + desc) -> name in the target */
    default void remap(MixinApplication application, java.util.Map<String, String> mapping) {
    }

    /** Checks of annotation combinations, before anything changes */
    default void validate(MixinApplication application) {
    }

    /** Replaces target method bodies */
    default void overwrite(MixinApplication application) {
    }

    /** Changes code inside the original target methods, before surrounds rename them */
    default void modifyCode(MixinApplication application) {
    }

    /** Changes of the target class itself */
    default void mergeClass(MixinApplication application) {
    }

    /**
     * @param source the field as declared in the mixin, with its annotations
     * @param field  the remapped copy that may be added to the target
     * @return whether this applier took care of the field
     */
    default boolean mergeField(MixinApplication application, FieldNode source, FieldNode field) {
        return false;
    }

    /**
     * Also called for constructors and the static initializer, and for methods {@link #overwrite} or
     * {@link #modifyCode} already used.
     *
     * @param source the method as declared in the mixin, with its annotations
     * @param method the remapped copy that may be added to the target
     * @return whether this applier took care of the method
     */
    default boolean mergeMethod(MixinApplication application, MethodNode source, MethodNode method) {
        return false;
    }

    /** After all members of the mixin are merged */
    default void afterMerge(MixinApplication application) {
    }

    /** After all mixins of the target are merged */
    default void finish(MixinTarget target) {
    }
}
