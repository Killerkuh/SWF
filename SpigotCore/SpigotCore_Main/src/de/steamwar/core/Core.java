/* 
    This file is a part of the SteamWar software.
    
    Copyright (C) 2020  SteamWar.de-Serverteam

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

package de.steamwar.core;

import com.comphenix.tinyprotocol.TinyProtocol;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import de.steamwar.Reflection;
import de.steamwar.command.*;
import de.steamwar.core.authlib.AuthlibInjector;
import de.steamwar.core.events.AntiNocom;
import de.steamwar.core.events.ChattingEvent;
import de.steamwar.core.events.PlayerJoinedEvent;
import de.steamwar.core.events.WorldLoadEvent;
import de.steamwar.message.Message;
import de.steamwar.network.NetworkReceiver;
import de.steamwar.network.handlers.ServerDataHandler;
import de.steamwar.sql.SchematicNode;
import de.steamwar.sql.SteamwarUser;
import de.steamwar.sql.internal.Statement;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

public class Core extends JavaPlugin implements PluginMessageListener, Listener {

	public static final Message MESSAGE = new Message("SpigotCore", Core.class.getClassLoader());

	private static final String CHANNEL = "vv:proxy_details";
	private static final Gson GSON = new Gson();
	private static final Map<Player, Integer> playerVersions = new HashMap<>();

	public static int getVersion(){
		return Reflection.MAJOR_VERSION;
	}

	public static int getPlayerVersion(Player player) {
		return playerVersions.getOrDefault(player, -1);
	}

	public static boolean isBedrockPlayer(Player player) {
		return player.getName().startsWith(".");
	}

	private static JavaPlugin instance;
	public static JavaPlugin getInstance() {
		return instance;
	}
	public static void setInstance(JavaPlugin instance) {
		Core.instance = instance;
	}

	private ErrorHandler errorHandler;
	private CrashDetector crashDetector;

	@Override
	public void onLoad() {
		setInstance(this);
	}
	
	@Override
	public void onEnable() {
		this.getServer().getMessenger().registerIncomingPluginChannel(this, CHANNEL, this);
		Bukkit.getPluginManager().registerEvents(this, this);

		errorHandler = new ErrorHandler();
		crashDetector = new CrashDetector();

		SWCommandUtils.init((SWTypeMapperCreator<TypeMapper<Object>, CommandSender, Object>) (mapper, tabCompleter) -> new TypeMapper<Object>() {
			@Override
			public Object map(CommandSender commandSender, String[] previousArguments, String s) {
				return mapper.apply(s);
			}

			@Override
			public Collection<String> tabCompletes(CommandSender sender, String[] previousArguments, String s) {
				return tabCompleter.apply(sender, s);
			}
		});

		for(Listener listener : new Listener[]{new CaseInsensitiveCommandsListener(), new PlayerJoinedEvent(), new ChattingEvent(), new WorldLoadEvent(), RecipeDiscoverWrapper.impl}) {
			getServer().getPluginManager().registerEvents(listener, this);
		}
		if(!Statement.productionDatabase()) {
			getServer().getPluginManager().registerEvents(LocaleChangeWrapper.impl, this);
		}

		getServer().getMessenger().registerIncomingPluginChannel(this, "sw:bridge", new NetworkReceiver());
		getServer().getMessenger().registerOutgoingPluginChannel(this, "sw:bridge");

		if(Core.getVersion() < 19)
			AuthlibInjector.inject();

		TinyProtocol.init();
		CheckpointUtils.signalHandler();
		new AntiNocom();

		if(Core.getVersion() >= 19)
			new ServerDataHandler();

 		if(Bukkit.getPluginManager().getPlugin("WorldEdit") != null)
			new WorldEditRenderer();

		Bukkit.getScheduler().runTaskTimer(this, TabCompletionCache::invalidateOldEntries, 20, 20);
		Bukkit.getScheduler().runTaskTimer(Core.getInstance(), SteamwarUser::clear, 72000, 72000);
		Bukkit.getScheduler().runTaskTimer(Core.getInstance(), SchematicNode::clear, 20L * 30, 20L * 30);

		try {
			getLogger().log(Level.INFO, "Running on: " + new BufferedReader(new InputStreamReader(Runtime.getRuntime().exec("hostname").getInputStream())).readLine());
		} catch (IOException e) {
			throw new SecurityException("Could not load Hostname", e);
		}
	}

	@Override
	public void onDisable() {
		TinyProtocol.instance.close();
		errorHandler.unregister();
		if(crashDetector.onMainThread())
			Statement.closeAll();
		this.getServer().getMessenger().unregisterIncomingPluginChannel(this);
	}

	@Override
	public void onPluginMessageReceived(String channel, Player player, byte[] bytes) {
		if (!channel.equals(CHANNEL)) {
			return;
		}

		final JsonObject payload = GSON.fromJson(new String(bytes), JsonObject.class);
		final String version = payload.get("versionName").getAsString();
		playerVersions.put(player, Integer.parseInt(version.split("-")[0].split("\\.")[1]));
	}

	@EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
	public void onPlayerQuit(PlayerQuitEvent event) {
		playerVersions.remove(event.getPlayer());
	}
}
