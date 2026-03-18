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

package de.steamwar.bausystem.region.dynamic.modes;

import de.steamwar.bausystem.region.Point;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.region.dynamic.VariantSelector;
import de.steamwar.bausystem.utils.PasteBuilder;
import lombok.NonNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.UUID;

public class AreaBlock implements Region.Area {

    private final UUID regionIdentifier;
    private final Point minPoint;
    private final Point maxPoint;
    private final Point copyPoint;
    private VariantSelector selector = null;

    public AreaBlock(@NonNull Region region, @NonNull Point minPoint, @NonNull Point maxPoint, @NonNull Point copyPoint) {
        this.regionIdentifier = region.getID();
        this.minPoint = minPoint;
        this.maxPoint = maxPoint;
        this.copyPoint = copyPoint;
    }

    public AreaBlock withSelector(VariantSelector selector) {
        this.selector = selector;
        return this;
    }

    @Override
    public @NonNull Point getMinPoint(boolean extension) {
        return minPoint;
    }

    @Override
    public @NonNull Point getMaxPoint(boolean extension) {
        return maxPoint;
    }

    @Override
    public @NonNull Point getCopyPoint() {
        return copyPoint;
    }

    @Override
    public @Nullable File getResetFile() {
        if (selector == null) return null;
        return selector.select(regionIdentifier, 0).orElse(null);
    }

    @Override
    public void place(PasteBuilder pasteBuilder, boolean extension) {
        // TODO: Implement placing!
    }
}
