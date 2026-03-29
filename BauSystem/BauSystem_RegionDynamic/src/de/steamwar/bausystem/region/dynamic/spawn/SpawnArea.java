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

package de.steamwar.bausystem.region.dynamic.spawn;

import de.steamwar.bausystem.region.Point;
import de.steamwar.bausystem.region.Region;
import de.steamwar.bausystem.utils.PasteBuilder;
import lombok.NonNull;

public class SpawnArea extends Region.Area {

    @Override
    public @NonNull Point getMinPoint(boolean extension) {
        return null;
    }

    @Override
    public @NonNull Point getMaxPoint(boolean extension) {
        return null;
    }

    @Override
    public @NonNull Point getCopyPoint(boolean extension) {
        return null;
    }

    @Override
    public void reset(PasteBuilder pasteBuilder, boolean extension) {
        // TODO: Implement!
        super.reset(pasteBuilder, extension);
    }

    @Override
    public void place(PasteBuilder pasteBuilder, boolean extension) {

    }
}
