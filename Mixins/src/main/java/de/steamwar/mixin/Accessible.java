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

package de.steamwar.mixin;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Makes a member or class of the target public. Plugin code compiles against the result.
 * <ul>
 *     <li>On a {@link Shadow}ed field, method or constructor: that member becomes public. Private instance methods
 *     also become final, so making them public does not let subclasses override them.</li>
 *     <li>On the mixin class: the target class becomes public, for nested classes in the outer class's
 *     InnerClasses entry as well. Name private targets with {@link Mixin#target()}.</li>
 * </ul>
 * Combine with {@link Mutable} to also assign a final field.
 * <pre>{@code
 * @Accessible
 * @Mixin(target = "net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData$BlockEntityInfo")
 * public abstract class BlockEntityInfoMixin {
 *     @Shadow @Accessible int y;
 *
 *     @Shadow @Accessible
 *     private BlockEntityInfoMixin(int packedXZ, int y, BlockEntityType<?> type, CompoundTag tag) {
 *         super();
 *     }
 * }
 * }</pre>
 */
@Retention(RetentionPolicy.CLASS)
@Target({ElementType.TYPE, ElementType.FIELD, ElementType.METHOD, ElementType.CONSTRUCTOR})
public @interface Accessible {}
