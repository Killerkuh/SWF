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


package de.steamwar.velocitycore.chat;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import de.steamwar.linkage.Linked;
import de.steamwar.messages.Chatter;
import de.steamwar.messages.Message;
import de.steamwar.messages.PlayerChatter;
import de.steamwar.network.packets.common.FightInfoPacket;
import de.steamwar.persistent.Subserver;
import de.steamwar.sql.Event;
import de.steamwar.sql.Referee;
import de.steamwar.sql.Team;
import de.steamwar.sql.SteamwarUser;
import de.steamwar.sql.UserConfig;
import de.steamwar.sql.UserPerm;
import de.steamwar.velocitycore.EventStarter;
import de.steamwar.velocitycore.VelocityCore;
import de.steamwar.velocitycore.listeners.BasicListener;
import de.steamwar.velocitycore.tablist.TablistManager;
import lombok.Getter;
import net.kyori.adventure.text.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * Keeps track of all chat channels and the default channel every player writes into.
 */
@Linked
public class ChatManager extends BasicListener {

    private static final String CONFIG_KEY = "chat.channel";
    private static final String HIDDEN_KEY = "chat.hidden";
    private static final String ARENAS_KEY = "chat.arenas";
    private static final long REFEREE_CACHE_MILLIS = 60_000;

    @Getter
    private static final GlobalChannel global = new GlobalChannel();
    @Getter
    private static final ServerTeamChannel serverTeam = new ServerTeamChannel();
    @Getter
    private static final AlertChannel alert = new AlertChannel();

    private static final Map<RegisteredServer, LocalChannel> locals = new ConcurrentHashMap<>();
    private static final Map<RegisteredServer, FightTeamChannel[]> fightTeams = new ConcurrentHashMap<>();
    private static final Map<Integer, TeamChannel> teams = new ConcurrentHashMap<>();
    private static final Set<DirectChannel> directs = ConcurrentHashMap.newKeySet();

    private static final Map<UUID, ChatChannel> defaults = new ConcurrentHashMap<>();
    private static final Map<UUID, String> persisted = new ConcurrentHashMap<>();
    private static final Set<UUID> globalOnArena = ConcurrentHashMap.newKeySet();
    // Players reading the global chat on their current fight server until they leave it (after /global <text> or /chat global join)
    private static final Set<UUID> globalOnServer = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> announced = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Set<RegisteredServer>> spies = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> allArenas = new ConcurrentHashMap<>();
    private static final Map<UUID, Set<RegisteredServer>> leftArenas = new ConcurrentHashMap<>();
    private static final Map<UUID, Set<String>> hidden = new ConcurrentHashMap<>();

    private static int refereeEvent = -1;
    private static long refereesLoaded = 0;
    private static Set<Integer> referees = Collections.emptySet();

    public static LocalChannel local(RegisteredServer server) {
        locals.keySet().removeIf(ChatManager::unregistered);
        return locals.computeIfAbsent(server, LocalChannel::new);
    }

    public static FightTeamChannel fightTeam(RegisteredServer server, boolean blue) {
        fightTeams.keySet().removeIf(ChatManager::unregistered);
        return fightTeams.computeIfAbsent(server, s -> new FightTeamChannel[]{new FightTeamChannel(s, true), new FightTeamChannel(s, false)})[blue ? 0 : 1];
    }

    public static TeamChannel team(int team) {
        return teams.computeIfAbsent(team, TeamChannel::new);
    }

    public static DirectChannel direct(UUID first, UUID second) {
        for (DirectChannel channel : directs) {
            if (channel.contains(first) && channel.partner(first).equals(second)) {
                return channel;
            }
        }

        DirectChannel channel = new DirectChannel(first, second);
        directs.add(channel);
        return channel;
    }

    private static boolean unregistered(RegisteredServer server) {
        return VelocityCore.getProxy().getServer(server.getServerInfo().getName()).orElse(null) != server;
    }

    /**
     * @return true for arenas and event spectate servers, which use a fight chat instead of the global chat
     */
    public static boolean isArena(RegisteredServer server) {
        return Subserver.isArena(Subserver.getSubserver(server.getServerInfo())) || EventStarter.isSpectateServer(server.getServerInfo().getName());
    }

    /**
     * @return all servers using a fight chat (arenas and event spectate servers)
     */
    public static Stream<RegisteredServer> fightServers() {
        return VelocityCore.getProxy().getAllServers().stream().filter(ChatManager::isArena);
    }

    /**
     * @return the local channel of the server the player is on, null while the player is on no server
     */
    public static LocalChannel currentLocal(Player player) {
        return currentServer(player).map(ChatManager::local).orElse(null);
    }

    static boolean onServer(Chatter chatter, RegisteredServer server) {
        Player player = chatter.getPlayer();
        return player != null && server.getPlayersConnected().contains(player);
    }

    /**
     * Sends the message into the channel or makes it the default channel of the player if there is no message.
     */
    public static void sendOrSwitch(Chatter sender, ChatChannel channel, String[] message, String usage) {
        if (message.length > 0) {
            channel.send(sender, String.join(" ", message));
        } else if (sender instanceof PlayerChatter player) {
            switchTo(player, channel);
        } else {
            sender.system(usage);
        }
    }

    private static Optional<RegisteredServer> currentServer(Player player) {
        return player.getCurrentServer().map(ServerConnection::getServer);
    }

    static boolean readsGlobal(Player player) {
        UUID uuid = player.getUniqueId();
        return !currentServer(player).map(ChatManager::isArena).orElse(false) || globalOnArena.contains(uuid) || globalOnServer.contains(uuid);
    }

    /**
     * Shows the global chat to a player who wrote into it on a fight server until they leave the server.
     */
    public static void readGlobalAfterWriting(PlayerChatter player) {
        if (!currentServer(player.getPlayer()).map(ChatManager::isArena).orElse(false)) return;
        if (!reads(player, global.persistId())) return;

        if (globalOnServer.add(player.user().getUUID())) {
            player.system("CHAT_GLOBAL_AFTER_WRITING", global.tag(player));
        }
    }

    /**
     * @return the moderators reading the fight chats of the server without being on it
     */
    static Stream<Chatter> spies(RegisteredServer server) {
        return Chatter.allPlayers()
                .map(Chatter::of)
                .filter(chatter -> !onServer(chatter, server))
                .filter(chatter -> chatter.user().hasPerm(UserPerm.MODERATION))
                .filter(chatter -> readsArena(chatter.user().getUUID(), server))
                .map(Chatter.class::cast);
    }

    private static boolean readsArena(UUID uuid, RegisteredServer server) {
        Set<RegisteredServer> joined = spies.get(uuid);
        if (joined != null && joined.contains(server)) return true;

        Set<RegisteredServer> left = leftArenas.get(uuid);
        return readsAllArenas(uuid) && (left == null || !left.contains(server));
    }

    private static boolean readsAllArenas(UUID uuid) {
        return allArenas.computeIfAbsent(uuid, u -> "true".equals(UserConfig.getConfig(u, ARENAS_KEY)));
    }

    /**
     * Lets a moderator read the fight chats of every fight server automatically, saved across relogs.
     */
    public static void setReadAllArenas(PlayerChatter player, boolean read) {
        UUID uuid = player.user().getUUID();
        allArenas.put(uuid, read);
        leftArenas.remove(uuid);
        UserConfig.updatePlayerConfig(uuid, ARENAS_KEY, read ? "true" : null);
        player.system(read ? "CHAT_ARENAS_JOINED" : "CHAT_ARENAS_LEFT");
    }

    /**
     * @return true if the user is a referee of the event fight running on the server
     */
    static boolean isReferee(RegisteredServer server, int userId) {
        Subserver subserver = Subserver.getSubserver(server.getServerInfo());
        if (subserver == null || !EventStarter.getEventServer().containsValue(subserver)) return false;

        Event event = Event.get();
        return event != null && referees(event.getEventID()).contains(userId);
    }

    private static synchronized Set<Integer> referees(int eventId) {
        if (eventId != refereeEvent || System.currentTimeMillis() - refereesLoaded > REFEREE_CACHE_MILLIS) {
            referees = Referee.get(eventId);
            refereeEvent = eventId;
            refereesLoaded = System.currentTimeMillis();
        }
        return referees;
    }

    private static Set<String> hidden(UUID uuid) {
        return hidden.computeIfAbsent(uuid, u -> {
            Set<String> channels = ConcurrentHashMap.newKeySet();
            String config = UserConfig.getConfig(u, HIDDEN_KEY);
            if (config != null && !config.isEmpty()) {
                channels.addAll(Arrays.asList(config.split(",")));
            }
            return channels;
        });
    }

    /**
     * @return false if the player left the channel with the given persist id as reader
     */
    static boolean reads(Chatter chatter, String persistId) {
        Player player = chatter.getPlayer();
        return player == null || !hidden(player.getUniqueId()).contains(persistId);
    }

    private static void saveHidden(UUID uuid) {
        Set<String> channels = hidden(uuid);
        UserConfig.updatePlayerConfig(uuid, HIDDEN_KEY, channels.isEmpty() ? null : String.join(",", channels));
    }

    /**
     * @return true if the channel is the fight chat of an arena the player is not on, which moderators can read without joining the arena
     */
    private static boolean isForeignArena(PlayerChatter player, ChatChannel channel) {
        return channel instanceof LocalChannel local && local.isArena() && !onServer(player, local.getServer());
    }

    public static void join(PlayerChatter player, ChatChannel channel) {
        UUID uuid = player.user().getUUID();
        if (isForeignArena(player, channel)) {
            RegisteredServer server = ((LocalChannel) channel).getServer();
            spies.computeIfAbsent(uuid, u -> ConcurrentHashMap.newKeySet()).add(server);
            Set<RegisteredServer> left = leftArenas.get(uuid);
            if (left != null) left.remove(server);
            player.system("CHAT_CHANNEL_JOINED", channel.tag(player));
            return;
        }

        if (hidden(uuid).remove(channel.persistId())) {
            saveHidden(uuid);
        }
        if (channel == global && currentServer(player.getPlayer()).map(ChatManager::isArena).orElse(false)) {
            globalOnServer.add(uuid);
        }
        player.system("CHAT_CHANNEL_JOINED", channel.tag(player));
    }

    public static void leave(PlayerChatter player, ChatChannel channel) {
        UUID uuid = player.user().getUUID();
        if (isForeignArena(player, channel)) {
            RegisteredServer server = ((LocalChannel) channel).getServer();
            Set<RegisteredServer> servers = spies.get(uuid);
            if (servers != null) servers.remove(server);
            // Excludes the arena for this session while reading all arenas
            leftArenas.computeIfAbsent(uuid, u -> ConcurrentHashMap.newKeySet()).add(server);
            player.system("CHAT_CHANNEL_LEFT", channel.tag(player));
            return;
        }

        String id = channel.persistId();
        if (id.equals(getDefault(player).persistId())) {
            player.system("CHAT_CHANNEL_LEAVE_DEFAULT");
            return;
        }

        // On fight servers leaving only stops reading the global chat on this server, it does not leave the global chat everywhere
        if (channel == global && globalOnServer.remove(uuid)) {
            player.system("CHAT_CHANNEL_LEFT", channel.tag(player));
            return;
        }

        if (hidden(uuid).add(id)) {
            saveHidden(uuid);
        }
        player.system("CHAT_CHANNEL_LEFT", channel.tag(player));
    }

    public static FightInfoPacket getFightInfo(RegisteredServer server) {
        return TablistManager.getFightInfo(server);
    }

    /**
     * @return the team of an event fight on the server whose colored name is shown, null if the server runs no event fight
     */
    static Team eventTeam(RegisteredServer server, String coloredTeamName) {
        Subserver subserver = Subserver.getSubserver(server.getServerInfo());
        if (subserver == null) return null;

        String kuerzel = coloredTeamName.replaceAll("§.", "");
        for (Map.Entry<Integer, Subserver> entry : new ArrayList<>(EventStarter.getEventServer().entrySet())) {
            if (entry.getValue() != subserver) continue;

            Team team = Team.byId(entry.getKey());
            if (team != null && team.getTeamKuerzel().equals(kuerzel)) return team;
        }
        return null;
    }

    /**
     * Updates the fight teams of an arena. Players who just joined a fight team write into the fight chat by default.
     */
    public static void updateFightInfo(RegisteredServer server, FightInfoPacket previous, FightInfoPacket packet) {

        Set<Integer> joined = new HashSet<>(packet.getBluePlayers());
        joined.addAll(packet.getRedPlayers());
        if (previous != null) {
            previous.getBluePlayers().forEach(joined::remove);
            previous.getRedPlayers().forEach(joined::remove);
        }

        for (Player player : server.getPlayersConnected()) {
            if (joined.contains(SteamwarUser.get(player.getUniqueId()).getId())) {
                setDefault(Chatter.of(player), local(server));
            }
        }
    }

    /**
     * @return the channel the receiver writes into by default; non-player chatters (console, Discord) use the global chat
     */
    public static ChatChannel getDefault(Chatter chatter) {
        Player player = chatter.getPlayer();
        if (player == null) return global;

        return defaults.computeIfAbsent(player.getUniqueId(), uuid -> initialDefault(player, currentServer(player).orElse(null)));
    }

    private static ChatChannel initialDefault(Player player, RegisteredServer server) {
        if (server != null && isArena(server)) return local(server);
        return resolvePersisted(player, server);
    }

    private static ChatChannel resolvePersisted(Player player, RegisteredServer server) {
        String id = persisted.computeIfAbsent(player.getUniqueId(), uuid -> Optional.ofNullable(UserConfig.getConfig(uuid, CONFIG_KEY)).orElse(global.persistId()));
        SteamwarUser user = SteamwarUser.get(player.getUniqueId());
        return switch (id) {
            case "local" -> server != null && !isArena(server) ? local(server) : global;
            case "team" -> user.getTeam() != 0 ? team(user.getTeam()) : global;
            case "serverteam" -> user.hasPerm(UserPerm.TEAM) ? serverTeam : global;
            default -> global;
        };
    }

    /**
     * Makes the channel the default channel of the player because the player chose it.
     */
    public static void switchTo(PlayerChatter player, ChatChannel channel) {
        if (!channel.switchable() || isForeignArena(player, channel)) {
            player.system("CHAT_CHANNEL_NOT_SWITCHABLE");
            return;
        }
        if (!channel.canWrite(player)) return;

        UUID uuid = player.user().getUUID();
        if (channel == global && currentServer(player.getPlayer()).map(ChatManager::isArena).orElse(false)) {
            globalOnArena.add(uuid);
        } else if (channel != global) {
            globalOnArena.remove(uuid);
        }

        String id = channel.persistId();
        if (id != null && !id.equals(persisted.get(uuid))) {
            persisted.put(uuid, id);
            UserConfig.updatePlayerConfig(uuid, CONFIG_KEY, id);
        }
        if (id != null && hidden(uuid).remove(id)) {
            saveHidden(uuid);
        }

        defaults.put(uuid, channel);
        notifyDefault(player, channel);
    }

    private static void setDefault(PlayerChatter player, ChatChannel channel) {
        UUID uuid = player.user().getUUID();
        if (channel != global) globalOnArena.remove(uuid);

        ChatChannel previous = defaults.put(uuid, channel);
        if (announced.add(uuid)) {
            notifyDefault(player, channel);
        } else if (previous != channel && !player.parseToPlain(previous.tag(player)).equals(player.parseToPlain(channel.tag(player)))) {
            notifyDefault(player, channel);
        }
    }

    /**
     * Tells the player which channel they write into, showing the channel icon with its name on hover.
     */
    public static void notifyDefault(PlayerChatter player, ChatChannel channel) {
        player.sendMessage(Component.text()
                .append(channel.iconComponent(player, "§a"))
                .append(Component.text(" "))
                .append(player.parse(new Message("CHAT_CHANNEL_DEFAULT")))
                .build());
    }

    /**
     * Handles a chat message the player typed without a command.
     */
    public static void chat(PlayerChatter sender, String message) {
        ChatChannel channel = getDefault(sender);
        if (channel instanceof TeamChannel team && team.getTeam() != sender.user().getTeam()) {
            channel = resolvePersisted(sender.getPlayer(), currentServer(sender.getPlayer()).orElse(null));
            setDefault(sender, channel);
        }

        if (message.startsWith("+")) {
            channel = quickChannel(sender, channel);
            message = message.substring(1);
        }

        channel.send(sender, message);
        channel.audit(sender.user(), message);
    }

    /**
     * The channel a message prefixed with '+' is sent to: the local chat when writing into the global chat,
     * the fight team chat when writing into the local/fight chat.
     */
    private static ChatChannel quickChannel(PlayerChatter sender, ChatChannel current) {
        RegisteredServer server = currentServer(sender.getPlayer()).orElse(null);
        if (server == null) return current;

        if (current instanceof LocalChannel local) {
            FightTeamChannel blue = fightTeam(server, true);
            if (blue.isMember(sender)) return blue;

            FightTeamChannel red = fightTeam(server, false);
            if (red.isMember(sender)) return red;

            // Spectators on fight servers stay in the fight chat
            return local.isArena() ? local : global;
        }

        return local(server);
    }

    @Subscribe
    public void onServerPostConnect(ServerPostConnectEvent event) {
        Player player = event.getPlayer();
        RegisteredServer server = currentServer(player).orElse(null);
        if (server == null) return;

        UUID uuid = player.getUniqueId();
        globalOnArena.remove(uuid);
        globalOnServer.remove(uuid);

        ChatChannel current = defaults.get(uuid);
        ChatChannel next;
        if (isArena(server)) {
            next = local(server);
        } else if (!announced.contains(uuid) || current instanceof LocalChannel || (event.getPreviousServer() != null && isArena(event.getPreviousServer()))) {
            next = resolvePersisted(player, server);
        } else {
            next = current;
        }

        setDefault(Chatter.of(player), next);
    }

    @Subscribe
    public void onDisconnect(DisconnectEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        defaults.remove(uuid);
        persisted.remove(uuid);
        globalOnArena.remove(uuid);
        globalOnServer.remove(uuid);
        announced.remove(uuid);
        spies.remove(uuid);
        allArenas.remove(uuid);
        leftArenas.remove(uuid);
        hidden.remove(uuid);

        directs.removeIf(channel -> channel.contains(uuid));
    }
}
