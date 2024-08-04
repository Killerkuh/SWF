/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2024  SteamWar.de-Serverteam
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

package de.steamwar.persistent;

import lombok.Getter;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

@Getter
public class Builderserver extends Subserver {

    private static final Map<String, Builderserver> servers = new HashMap<>();
    public static Builderserver get(String map) {
        synchronized (servers) {
            return servers.get(map);
        }
    }

    private final String map;
    public Builderserver(String serverName, String map, int port, ProcessBuilder processBuilder, Runnable shutdownCallback){
        this(serverName, map, port, processBuilder, shutdownCallback, null);
    }

    public Builderserver(String serverName, String map, int port, ProcessBuilder processBuilder, Runnable shutdownCallback, Consumer<Exception> failureCallback){
        super(Servertype.BUILDER, serverName, port, processBuilder, shutdownCallback, failureCallback);
        this.map = map;

        synchronized (servers) {
            servers.put(map, this);
        }
    }

    @Override
    protected void unregister() {
        synchronized (servers) {
            servers.remove(map);
        }
        super.unregister();
    }
}
