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

package de.steamwar.mixin.fixture.valid;

import de.steamwar.mixin.*;
import de.steamwar.mixin.fixture.target.Server;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

@Mixin(Server.class)
public abstract class ServerMixin {
    @Add
    public static UnaryOperator<String> steamwar$greetHook;
    @Add
    public static final String STEAMWAR_ID = String.valueOf(42);
    @Add
    public List<String> steamwar$log;
    @Shadow
    private String motd;

    @Initializer
    private void steamwar$init() {
        steamwar$log = new ArrayList<>();
        steamwar$log.add("init");
    }

    @Surround
    public ServerMixin() {
        super();
        steamwar$log.add("constructed");
    }

    @Add
    public String steamwar$motd() {
        return motd;
    }

    @Overwrite
    public int tickRate() {
        steamwar$log.add("tick");
        return 40;
    }

    @Surround
    public String greet(String name) {
        Supplier<String> base = () -> original(name);
        UnaryOperator<String> hook = steamwar$greetHook;
        return hook == null ? base.get() : hook.apply(base.get());
    }

    @Original("greet")
    private native String original(String name);

    @Surround
    public int compute(int x) {
        return originalCompute(x) + 1;
    }

    @Original("compute")
    private native int originalCompute(int x);
}
