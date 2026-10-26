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

package de.steamwar.lobby.particle;

import de.steamwar.linkage.Linked;
import de.steamwar.lobby.LobbySystem;
import de.steamwar.lobby.jumpandrun.JumpAndRun;
import de.steamwar.lobby.listener.PlayerSpawn;
import de.steamwar.lobby.particle.gui.ParticleMenu;
import de.steamwar.lobby.util.LobbyPlayer;
import de.steamwar.sql.SteamwarUser;
import de.steamwar.sql.UserPerm;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Linked
public class ParticleListener implements Listener {

    private static final int PLAYER_MAX_SIZE = 20;
    private static final int SERVER_TEAM_MAX_SIZE = 40;

    private static double deg = 0;

    private static Map<Player, Integer> movingPlayers = new HashMap<>();

    public ParticleListener() {
        Bukkit.getScheduler().runTaskTimer(LobbySystem.getInstance(), () -> {
            movingPlayers.replaceAll((player, integer) -> integer - 1);
            movingPlayers.entrySet().removeIf(entry -> entry.getValue() <= 0);
            deg += 0.1;
            if (deg > 360) deg = 0;
            BodyMotion.nextTick();
            Bukkit.getOnlinePlayers().forEach(BodyMotion::tick);
            Bukkit.getOnlinePlayers().forEach(player -> {
                if (disabled(player)) return;
                if (JumpAndRun.isPlayerInJumpAndRun(player)) return;
                CompiledSet compiledSet = LobbyPlayer.getLobbyPlayer(player.getUniqueId()).getCompiledSet();
                if (compiledSet == null || !compiledSet.hasAlways()) return;
                compiledSet.tickAlways(new ParticleTickData(player.getWorld(), player, deg, movingPlayers.containsKey(player), viewers(player)));
            });
        }, 0, 1);
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void handlePlayerInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (JumpAndRun.isPlayerInJumpAndRun(player)) return;
        if (!PlayerSpawn.PARTICLE.equals(event.getItem())) return;
        event.setCancelled(true);

        ParticleMenu.open(player);
    }

    @EventHandler
    public void handlePlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (disabled(player)) return;
        if (JumpAndRun.isPlayerInJumpAndRun(player)) return;
        CompiledSet compiledSet = LobbyPlayer.getLobbyPlayer(player.getUniqueId()).getCompiledSet();
        if (compiledSet == null) return;

        if (compiledSet.hasMove()) {
            compiledSet.tickMove(new ParticleTickData(player.getWorld(), player, deg, true, viewers(player)));
        }
        if (event.getFrom().getX() != event.getTo().getX() || event.getFrom().getY() != event.getTo().getY() || event.getFrom().getZ() != event.getTo().getZ()) {
            movingPlayers.put(player, 5);
        }
    }

    // Ranks may have changed since the last session, which can lock or unlock the active slot
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        LobbyPlayer.getLobbyPlayer(event.getPlayer()).recompile();
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerQuit(PlayerQuitEvent event) {
        movingPlayers.remove(event.getPlayer());
    }

    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        if (PlayerSpawn.PARTICLE.equals(event.getPlayer().getInventory().getItemInMainHand())) {
            event.setCancelled(true);
        }
    }

    private static List<Player> viewers(Player root) {
        Location location = root.getLocation();
        List<Player> viewers = new ArrayList<>();
        for (Player player : root.getWorld().getPlayers()) {
            int viewDistance = player.getClientViewDistance() * 16;
            if (location.distanceSquared(player.getLocation()) <= viewDistance * viewDistance) {
                viewers.add(player);
            }
        }
        return viewers;
    }

    public static boolean disabled(Player player) {
        SteamwarUser user = SteamwarUser.get(player.getUniqueId());
        if (Bukkit.getOnlinePlayers().size() > SERVER_TEAM_MAX_SIZE) return true;
        return Bukkit.getOnlinePlayers().size() > PLAYER_MAX_SIZE && !user.hasPerm(UserPerm.TEAM);
    }
}
