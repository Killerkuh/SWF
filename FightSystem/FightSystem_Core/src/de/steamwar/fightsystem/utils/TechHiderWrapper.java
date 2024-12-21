/*
    This file is a part of the SteamWar software.

    Copyright (C) 2021  SteamWar.de-Serverteam

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU Affero General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
    GNU Affero General Public License for more details.

    You should have received a copy of the GNU Affero General Public License
    along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.fightsystem.utils;

import de.steamwar.core.CraftbukkitWrapper;
import de.steamwar.fightsystem.Config;
import de.steamwar.fightsystem.FightSystem;
import de.steamwar.fightsystem.events.BoardingEvent;
import de.steamwar.fightsystem.events.TeamLeaveEvent;
import de.steamwar.fightsystem.events.TeamSpawnEvent;
import de.steamwar.fightsystem.fight.Fight;
import de.steamwar.fightsystem.fight.FightTeam;
import de.steamwar.fightsystem.states.FightState;
import de.steamwar.fightsystem.states.StateDependent;
import de.steamwar.fightsystem.states.StateDependentListener;
import de.steamwar.sql.SteamwarUser;
import de.steamwar.techhider.TechHider;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.spec.SecretKeySpec;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.BitSet;
import java.util.concurrent.ConcurrentHashMap;

public class TechHiderWrapper extends StateDependent implements TechHider.LocationEvaluator, Listener {

    public static final boolean ENABLED = !Config.OnlyPublicSchematics && !Config.test() && Config.TechhiderActive;

    private final ConcurrentHashMap<Player, Region> hiddenRegion = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Player, Long> patterns = new ConcurrentHashMap<>();
    private final TechHider techHider;
    private final Cipher cipher;

    public TechHiderWrapper() {
        super(ENABLED, FightState.Schem);
        techHider = new TechHider(this, Config.ObfuscateWith, Config.HiddenBlocks, Config.HiddenBlockEntities);

        try {
            cipher = Cipher.getInstance("AES_256/CFB/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(Files.readAllBytes(new File(System.getProperty("user.home"), "hullhider.key").toPath()), "AES"));
        } catch (NoSuchAlgorithmException | NoSuchPaddingException | InvalidKeyException | IOException e) {
            throw new SecurityException(e);
        }

        new StateDependentListener(ENABLED, FightState.Schem, this);
        register();
    }

    @Override
    public void enable() {
        techHider.enable();
    }

    @Override
    public void disable() {
        techHider.disable();
        hiddenRegion.clear();
    }

    @EventHandler
    public void teamJoin(TeamSpawnEvent e) {
        e.getFightPlayer().ifPlayer(player -> hiddenRegion.put(player, getHiddenRegion(player)));
    }

    @EventHandler
    public void boarding(BoardingEvent e) {
        e.getFightPlayer().ifPlayer(player -> hiddenRegion.put(player, getHiddenRegion(player)));
    }

    @EventHandler
    public void teamLeave(TeamLeaveEvent e) {
        e.getFightPlayer().ifPlayer(player -> {
            if(player.isOnline())
                hiddenRegion.put(player, getHiddenRegion(player));
        });
    }

    @EventHandler
    public void playerQuit(PlayerQuitEvent e) {
        Player player = e.getPlayer();
        hiddenRegion.remove(player);
    }

    public void reloadChunks(Player player, Region region, Region exclusion) {
        if(!ENABLED || !FightState.Schem.contains(FightState.getFightState()) || !player.isOnline())
            return;

        region.forEachChunk((chunkX, chunkZ) -> {
            if(exclusion.chunkOutside(chunkX, chunkZ))
                CraftbukkitWrapper.impl.sendChunk(player, chunkX, chunkZ);
        });
    }

    @Override
    public boolean skipChunk(Player player, int chunkX, int chunkZ) {
        return getHiddenRegion(player).chunkOutside(chunkX, chunkZ);
    }

    @Override
    public boolean skipChunkSection(Player player, int chunkX, int chunkY, int chunkZ) {
        return getHiddenRegion(player).chunkSectionOutside(chunkX, chunkY, chunkZ);
    }

    @Override
    public TechHider.State check(Player player, int x, int y, int z) {
        if(hiddenRegion.computeIfAbsent(player, this::getHiddenRegion).inRegion(x, y, z)) {
            if(FightSystem.getHullHider().isBlockHidden(player, x, y, z)) {
                int id = ((y&3) << 4) + ((z&3) << 2) + (x&3);
                return (patterns.computeIfAbsent(player, this::getPattern) & (1L << id)) == 0 ? TechHider.State.HIDE : TechHider.State.HIDE_AIR;
            } else {
                return TechHider.State.CHECK;
            }
        } else {
            return TechHider.State.SKIP;
        }
    }

    public long getPattern(Player player) {
        try {
            byte[] bytes = new byte[6];
            long id = SteamwarUser.get(player.getUniqueId()).getId();

            bytes[0] = (byte) (id & 0xFF);
            bytes[1] = (byte) ((id >>> 8) & 0xFF);
            bytes[2] = (byte) ((id >>> 16) & 0xFF);
            bytes[3] = (byte) ((id >>> 24) & 0xFF);
            bytes[4] = (byte) ((id >>> 32) & 0xFF);
            bytes[5] = (byte) ((id >>> 40) & 0xFF);

            bytes = cipher.doFinal(bytes);

            id = bytes[0] & 0xFFL |
                    ((bytes[1] & 0xFFL) << 8) |
                    ((bytes[2] & 0xFFL) << 16) |
                    ((bytes[3] & 0xFFL) << 24) |
                    ((bytes[4] & 0xFFL) << 32) |
                    ((bytes[5] & 0xFFL) << 40);

            long result = 0b0000000000000000000000000001001100000001000101110000001101110111L;
            for (int i = 0; i < 64; i++) {
                int mask = 1 << i;
                if ((result & mask) != 0) continue;
                if ((id & 1) == 1) {
                    result |= mask;
                }
                id = id >>> 1;
            }

            return result;
        } catch (IllegalBlockSizeException | BadPaddingException e) {
            throw new SecurityException(e);
        }
    }

    @Override
    public boolean blockPrecise(Player player, int chunkX, int chunkY, int chunkZ) {
        return FightSystem.getHullHider().blockPrecise(player, chunkX, chunkY, chunkZ);
    }

    private Region getHiddenRegion(Player player) {
        if(Config.isReferee(player))
            return Region.EMPTY;

        FightTeam team = Fight.getPlayerTeam(player);
        if(team == null)
            return Config.ArenaRegion;

        if(team.canPlayerEntern(player))
            return Region.EMPTY;

        return Fight.getOpposite(team).getExtendRegion();
    }
}
