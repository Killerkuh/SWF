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

import io.netty.buffer.ByteBuf;

public class ProtocolUtils {
    private ProtocolUtils() {
    }

    public static int posToChunk(int c) {
        int chunk = c / 16;
        if (c < 0) chunk--;
        return chunk;
    }

    public static int readVarInt(ByteBuf buf) {
        int numRead = 0;
        int result = 0;
        byte read;
        do {
            read = buf.readByte();
            int value = (read & 0b01111111);
            result |= (value << (7 * numRead));

            if (++numRead > 5) throw new SecurityException("VarInt too long");
        } while ((read & 0b10000000) != 0);

        return result;
    }

    public static int[] readVarIntArray(ByteBuf buffer, int length) {
        int[] array = new int[length];

        for (int i = 0; i < length; i++) {
            array[i] = readVarInt(buffer);
        }

        return array;
    }

    public static void writeVarInt(ByteBuf buf, int value) {
        do {
            int temp = value & 0b01111111;
            // Note: >>> means that the sign bit is shifted with the rest of the number rather than being left alone
            value >>>= 7;
            if (value != 0) {
                temp |= 0b10000000;
            }
            buf.writeByte(temp);
        } while (value != 0);
    }

    public static void writeVarIntArray(ByteBuf buf, int[] values) {
        for (int varInt : values) {
            writeVarInt(buf, varInt);
        }
    }
}
