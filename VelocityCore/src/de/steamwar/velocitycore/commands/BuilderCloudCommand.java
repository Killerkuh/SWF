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

package de.steamwar.velocitycore.commands;

import de.steamwar.sql.GameModeConfig;
import de.steamwar.linkage.Linked;
import de.steamwar.sql.SteamwarWorld;
import de.steamwar.velocitycore.ArenaMode;
import de.steamwar.velocitycore.ServerStarter;
import de.steamwar.velocitycore.ServerVersion;
import de.steamwar.velocitycore.VelocityCore;
import de.steamwar.command.PreviousArguments;
import de.steamwar.command.SWCommand;
import de.steamwar.command.TypeMapper;
import de.steamwar.linkage.Linked;
import de.steamwar.messages.Chatter;
import de.steamwar.messages.PlayerChatter;
import de.steamwar.sql.GameModeConfig;
import de.steamwar.sql.UserPerm;
import de.steamwar.velocitycore.ArenaMode;
import de.steamwar.velocitycore.ServerStarter;
import de.steamwar.velocitycore.ServerVersion;
import de.steamwar.velocitycore.VelocityCore;

import java.io.File;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

@Linked
public class BuilderCloudCommand extends SWCommand {

    public BuilderCloudCommand() {
        super("buildercloud", UserPerm.BUILD, "builder");
    }

    @Register(value = "create", description = "BUILDERCLOUD_CREATE_USAGE")
    public void create(Chatter sender, @ErrorMessage("BUILDERCLOUD_VERSION") ServerVersion version, @Mapper("map") String map, @OptionalValue("") @Mapper("generator") @AllowNull File generator) {
        if(mapExists(version, map)) {
            sender.system("BUILDERCLOUD_EXISTING_MAP");
            return;
        }

        SteamwarWorld.getOrCreateBuilderWorld(map, version.getVersionSuffix()).setupAndGetStoragePath();
        sender.withPlayer(p -> new ServerStarter().builder(version, map, generator).send(p).start());
    }

    @Register(description = "BUILDERCLOUD_USAGE")
    public void start(PlayerChatter sender, @ErrorMessage("BUILDERCLOUD_VERSION") ServerVersion version, @Mapper("map") String map) {
        if (!mapExists(version, map)) {
            sender.system("BUILDERCLOUD_UNKNOWN_MAP");
            return;
        }

        new ServerStarter().builder(version, map, null).send(sender.getPlayer()).start();
    }

    @Register(value = "rename", description = "BUILDERCLOUD_RENAME_USAGE")
    public void rename(Chatter sender, @ErrorMessage("BUILDERCLOUD_VERSION") ServerVersion version, @Mapper("map") String oldName, String newName) {
        SteamwarWorld oldMap = builderWorld(version, oldName);
        if (oldMap == null) {
            sender.system("BUILDERCLOUD_UNKNOWN_MAP");
            return;
        }

        if (mapExists(version, newName)) {
            sender.system("BUILDERCLOUD_EXISTING_MAP");
            return;
        }

        oldMap.rename(newName);

        sender.system("BUILDERCLOUD_RENAMED");
    }

    @Register(value = "deploy", description = "BUILDERCLOUD_DEPLOY_USAGE")
    public void deploy(Chatter sender, @Mapper("nonHistoricArenaMode") GameModeConfig<String, String> arenaMode, @ErrorMessage("BUILDERCLOUD_VERSION") ServerVersion version, @Mapper("map") String map) {
        SteamwarWorld builderWorld = builderWorld(version, map);
        if (builderWorld == null) {
            sender.system("BUILDERCLOUD_UNKNOWN_MAP");
            return;
        }

        VelocityCore.schedule(() -> {
            VelocityCore.local.execute("deployarena.py", arenaMode.configFile.getName(), Integer.toString(version.getVersionSuffix()), map, builderWorld.setupAndGetStoragePath());
            ArenaMode.init();
            sender.system("BUILDERCLOUD_DEPLOY_FINISHED");
        }).schedule();
    }

    @Cached(global = true)
    @Mapper(value = "map", local = true)
    private TypeMapper<String> mapTypeMapper() {

        return new TypeMapper<String>() {
            @Override
            public String map(Chatter sender, PreviousArguments previousArguments, String s) {
                return s;
            }

            @Override
            public Collection<String> tabCompletes(Chatter sender, PreviousArguments previousArguments, String s) {
                ServerVersion version = getVersion(previousArguments, 1);
                if (version == null)
                    return Collections.emptyList();
                }

                Set<String> maps = new LinkedHashSet<>();
                SteamwarWorld.getBuilderWorlds(version.getVersionSuffix()).stream()
                        .map(SteamwarWorld::getName)
                        .forEach(maps::add);

                File legacyFolder = new File(version.getWorldFolder(ServerStarter.LEGACY_BUILDER_BASE_PATH));
                String[] files = legacyFolder.list();
                if(files != null)
                    Arrays.stream(files).filter(file -> new File(legacyFolder, file).isDirectory()).forEach(maps::add);

                return maps.stream()
                        .filter(file -> s.startsWith(".") || !file.startsWith("."))
                        .toList();
            }
        };
    }

    @Cached(global = true)
    @Mapper(value = "generator", local = true)
    private TypeMapper<File> generatorTypeMapper() {

        return new TypeMapper<File>() {
            @Override
            public File map(Chatter sender, PreviousArguments previousArguments, String s) {
                if (s.isEmpty()) return null;

                File folder = getLegacyWorldFolder(previousArguments, 2);

                if (folder == null) throw new SecurityException();

                File generator = new File(folder, s + ".dat");
                if (!generator.exists() || !generator.isFile()) {
                    throw new SecurityException();
                }

                return generator;
            }

            @Override
            public Collection<String> tabCompletes(Chatter sender, PreviousArguments previousArguments, String s) {
                File folder = getLegacyWorldFolder(previousArguments, 2);

                String[] files;
                if (folder == null || (files = folder.list()) == null) {
                    return Collections.emptyList();
                }

                return Arrays.stream(files).filter(file -> new File(folder, file).isFile()).filter(file -> file.endsWith(".dat")).map(file -> file.substring(0, file.length() - 4)).toList();
            }
        };
    }

    private SteamwarWorld builderWorld(ServerVersion version, String map) {
        SteamwarWorld world = SteamwarWorld.getBuilderWorld(map, version.getVersionSuffix());
        if(world != null)
            return world;

        File legacyWorld = mapFile(version, map);
        if(!legacyWorld.exists())
            return null;

        return SteamwarWorld.getOrCreateBuilderWorld(map, version.getVersionSuffix(), legacyWorld);
    }

    private boolean mapExists(ServerVersion version, String map) {
        return SteamwarWorld.getBuilderWorld(map, version.getVersionSuffix()) != null || mapFile(version, map).exists();
    }

    private File mapFile(ServerVersion version, String map) {
        return new File(version.getWorldFolder(ServerStarter.LEGACY_BUILDER_BASE_PATH), map);
    }

    private File getLegacyWorldFolder(PreviousArguments previousArguments, int offset) {
        ServerVersion v = getVersion(previousArguments, offset);
        if (v == null) {
            return null;
        }
        return new File(v.getWorldFolder(ServerStarter.LEGACY_BUILDER_BASE_PATH));
    }

    private ServerVersion getVersion(PreviousArguments previousArguments, int offset) {
        if (previousArguments.userArgs.length < offset) {
            return null;
        }
        return ServerVersion.get(previousArguments.userArgs[previousArguments.userArgs.length - offset]);
    }
}
