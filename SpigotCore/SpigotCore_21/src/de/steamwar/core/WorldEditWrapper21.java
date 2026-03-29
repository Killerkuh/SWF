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

package de.steamwar.core;

import com.fastasyncworldedit.core.extent.clipboard.io.FastSchematicReaderV3;
import com.sk89q.worldedit.extension.platform.Actor;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.BuiltInClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardWriter;
import com.sk89q.worldedit.math.Vector3;
import com.sk89q.worldedit.math.transform.Transform;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.session.ClipboardHolder;
import de.steamwar.sql.NodeData;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

public class WorldEditWrapper21 implements WorldEditWrapper {

    @Override
    public InputStream getPlayerClipboard(Player player) {
        return WorldEditWrapper.getPlayerClipboard(player, (outputStream, clipboard, clipboardHolder) -> {
            ClipboardWriter writer = BuiltInClipboardFormat.FAST_V3.getWriter(outputStream);
            writer.write(clipboard);
            writer.close();
        });
    }

    @Override
    public void setPlayerClipboard(Player player, Clipboard clipboard) {
        Actor actor = WorldEditWrapper.getWorldEditPlugin().wrapCommandSender(player);
        WorldEditWrapper.getWorldEditPlugin().getWorldEdit().getSessionManager().get(actor).setClipboard(new ClipboardHolder(clipboard));
    }

    @Override
    public Clipboard getClipboard(NodeData data) throws IOException {
        ResetableInputStream is = new ResetableInputStream(data.schemData(false));
        for (ClipboardFormat clipboardFormat : ClipboardFormats.getAll()) {
            FilterInputStream fis = new FilterInputStream(is) {
                @Override
                public void close() throws IOException {
                    // Ignore close call!
                }
            };
            boolean canBeRead = clipboardFormat.isFormat(fis);
            is.reset();
            if (!canBeRead) continue;
            return clipboardFormat.load(is);
        }
        throw new IOException("No clipboard found");
    }

    @Override
    public Clipboard getClipboard(InputStream inputStream) throws IOException {
        // Only supports getNativeFormat() both with GZIP as well as without!
        ResetableInputStream is = new ResetableInputStream(inputStream);
        try {
            return new FastSchematicReaderV3(inputStream).read();
        } catch (Exception e) {
            is.reset();
        }
        try {
            return new FastSchematicReaderV3(new GZIPInputStream(is)).read();
        } catch (Exception e) {
            is.reset();
        }
        is.close();
        throw new IOException("No clipboard found");
    }

    private static class ResetableInputStream extends InputStream {

        private InputStream inputStream;
        private int pointer = 0;
        private List<Integer> list = new ArrayList<>();

        public ResetableInputStream(InputStream in) {
            this.inputStream = in;
        }

        @Override
        public int read() throws IOException {
            if (pointer >= list.size()) {
                int data = inputStream.read();
                list.add(data);
                pointer++;
                return data;
            }
            int data = list.get(pointer);
            pointer++;
            return data;
        }

        @Override
        public void reset() throws IOException {
            pointer = 0;
        }

        @Override
        public void close() throws IOException {
            list.clear();
            pointer = -1;
        }
    }

    @Override
    public org.bukkit.util.Vector getOrigin(Clipboard clipboard) {
        return new org.bukkit.util.Vector(clipboard.getOrigin().x(), clipboard.getOrigin().y(), clipboard.getOrigin().z());
    }

    @Override
    public Vector getMinimum(Region region) {
        return new Vector(region.getMinimumPoint().x(), region.getMinimumPoint().y(), region.getMinimumPoint().z());
    }

    @Override
    public Vector getMaximum(Region region) {
        return new Vector(region.getMaximumPoint().x(), region.getMaximumPoint().y(), region.getMaximumPoint().z());
    }

    @Override
    public Vector applyTransform(Vector vector, Transform transform) {
        Vector3 v = Vector3.at(vector.getX(), vector.getY(), vector.getZ());
        v = transform.apply(v);
        return new org.bukkit.util.Vector(v.x(), v.y(), v.z());
    }

    @Override
    public NodeData.SchematicFormat getNativeFormat() {
        return NodeData.SchematicFormat.SPONGE_V3;
    }
}
