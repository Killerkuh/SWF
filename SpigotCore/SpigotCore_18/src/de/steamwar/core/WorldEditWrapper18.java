/*
 *    This file is a part of the SteamWar software.
 *
 *    Copyright (C) 2022  SteamWar.de-Serverteam
 *
 *    This program is free software: you can redistribute it and/or modify
 *    it under the terms of the GNU Affero General Public License as published by
 *    the Free Software Foundation, either version 3 of the License, or
 *    (at your option) any later version.
 *
 *    This program is distributed in the hope that it will be useful,
 *    but WITHOUT ANY WARRANTY; without even the implied warranty of
 *    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 *    GNU Affero General Public License for more details.
 *
 *    You should have received a copy of the GNU Affero General Public License
 *    along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.core;

import com.fastasyncworldedit.core.extent.clipboard.io.FastSchematicReader;
import com.sk89q.jnbt.NBTInputStream;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.*;
import de.steamwar.sql.NoClipboardException;
import de.steamwar.sql.NodeData;

import java.io.IOException;
import java.io.InputStream;

public class WorldEditWrapper18 extends WorldEditWrapper14 {

    @Override
    @SuppressWarnings("removal")
    public Clipboard getClipboard(InputStream is, NodeData.SchematicFormat schemFormat) throws IOException {
        NBTInputStream nbtStream = new NBTInputStream(is);
        //Use FAWE reader due to FAWE capability of reading corrupt FAWE schems
        try {
            switch (schemFormat) {
                case MCEDIT:
                    return new MCEditSchematicReader(nbtStream).read();
                case V2:
                    return new SpongeSchematicReader(nbtStream).read();
                default:
                    throw new IllegalArgumentException("Unsupported schematic format");
            }
        } catch (NullPointerException e) {
            throw new NoClipboardException();
        }
    }
}
