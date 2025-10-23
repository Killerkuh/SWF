/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2025 SteamWar.de-Serverteam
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

package de.steamwar.bausystem;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import de.steamwar.bausystem.world.regions.PasteOptions;
import de.steamwar.bausystem.world.regions.Point;
import de.steamwar.core.VersionDependent;
import org.bukkit.entity.Player;

import java.io.File;

public class WorldeditWrapper {
    private WorldeditWrapper() {}

    public static final IWorldeditWrapper impl = VersionDependent.getVersionImpl(BauSystem.getPlugin());

    public interface IWorldeditWrapper {
        void setSelection(Player p, Point minPoint, Point maxPoint);

        EditSession paste(File file, int x, int y, int z, PasteOptions pasteOptions);
        EditSession paste(Clipboard clipboard, int x, int y, int z, PasteOptions pasteOptions);

        boolean isWorldEditCommand(String command);
    }
}
