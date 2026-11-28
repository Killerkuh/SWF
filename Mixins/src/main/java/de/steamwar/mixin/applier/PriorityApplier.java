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

import de.steamwar.mixin.Priority;
import org.objectweb.asm.tree.ClassNode;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static de.steamwar.mixin.applier.Bytecode.annotation;
import static de.steamwar.mixin.applier.Bytecode.value;

/** {@link Priority}: the order of the mixins of one target */
final class PriorityApplier {
    private PriorityApplier() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * Ascending priority, then ascending module level (see {@link MixinApplier#MixinApplier(java.util.Collection,
     * boolean, MixinApplier.Fingerprints, Map)}), mixins of the same priority and level keep their (name) order as
     * the sort is stable
     */
    static void sort(List<ClassNode> mixins, Map<String, Integer> levels) {
        mixins.sort(Comparator.comparingInt(PriorityApplier::priorityOf).thenComparingInt(mixin -> levels.getOrDefault(mixin.name, 0)));
    }

    private static int priorityOf(ClassNode mixin) {
        Object priority = value(annotation(mixin.invisibleAnnotations, mixin.visibleAnnotations, Priority.class), "value");
        return priority == null ? Priority.DEFAULT : (Integer) priority;
    }
}
