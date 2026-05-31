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

import de.steamwar.command.PreviousArguments;
import de.steamwar.command.SWCommand;
import de.steamwar.command.TypeMapper;
import de.steamwar.command.TypeValidator;
import de.steamwar.data.BauLockState;
import de.steamwar.linkage.EventMode;
import de.steamwar.linkage.Linked;
import de.steamwar.linkage.LinkedInstance;
import de.steamwar.messages.Chatter;
import de.steamwar.messages.Message;
import de.steamwar.messages.PlayerChatter;
import de.steamwar.network.packets.server.BaumemberUpdatePacket;
import de.steamwar.persistent.Bauserver;
import de.steamwar.sql.BauweltMember;
import de.steamwar.sql.GameModeConfig;
import de.steamwar.sql.SteamwarUser;
import de.steamwar.sql.SteamwarWorld;
import de.steamwar.sql.UserPerm;
import de.steamwar.velocitycore.*;
import de.steamwar.velocitycore.inventory.SWInventory;
import de.steamwar.velocitycore.inventory.SWItem;
import de.steamwar.velocitycore.inventory.SWListInv;
import de.steamwar.velocitycore.network.NetworkSender;
import de.steamwar.velocitycore.util.BauLock;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

@Linked
@EventMode(false)
public class BauCommand extends SWCommand {

    @LinkedInstance
    private HelpCommand command;

    public BauCommand() {
        super("bau", "b", "build", "gs");
    }

    @Register(noTabComplete = true)
    public void genericHelp(Chatter sender, String... args) {
        this.command.sendBauHelp(sender);
    }

    @Register
    public void toBau(PlayerChatter sender, @Mapper("ownBauWorld") @OptionalValue(value = "", onlyUINIG = true) @AllowNull SteamwarWorld world) {
        startPersonalWorld(sender, world);
    }

    @Register(value = "addmember", description = "BAU_ADDMEMBER_USAGE")
    public void addmember(Chatter sender, @Mapper("bauWorldSelector") String world, @Validator("addMemberTarget") SteamwarUser target) {
        if (!forEachSelectedWorld(sender, world, bauworld -> BauweltMember.addMember(bauworld.getUuid(), target.getId()))) return;
        sender.system("BAU_ADDMEMBER_ADDED");
        Chatter.of(target.getUUID()).system("BAU_ADDMEMBER_ADDED_TARGET", sender);
    }

    @Validator(value = "addMemberTarget", local = true)
    public TypeValidator<SteamwarUser> addMemberTargetValidator() {
        return (sender, value, messageSender) -> {
            if (value == null) {
                messageSender.send("UNKNOWN_PLAYER");
                return false;
            }
            if (sender.user().getUUID().equals(value.getUUID())) {
                messageSender.send("BAU_ADDMEMBER_SELFADD");
                return false;
            }
            return true;
        };
    }

    @Register(value = "tp", description = "BAU_TP_USAGE")
    @Register("teleport")
    public void teleport(PlayerChatter sender, @Validator("teleportTarget") SteamwarUser worldOwner, @Mapper("targetBauWorld") @OptionalValue(value = "", onlyUINIG = true) @AllowNull SteamwarWorld world) {
        if (world == null) {
            world = defaultPersonalWorld(worldOwner);
        }
        if (world == null) {
            sender.system("BAU_WORLD_UNKNOWN");
            return;
        }
        if (sender.user().getId() != worldOwner.getId() && BauLock.isLocked(world, sender.user())) {
            sender.system("BAU_LOCKED_NOALLOWED");
            Chatter.of(worldOwner.getUUID()).system("BAU_LOCK_BLOCKED", sender);
            return;
        }
        if (sender.user().getId() != worldOwner.getId() && BauweltMember.getBauMember(world.getUuid(), sender.user().getId()) == null) {
            SubserverSystem.sendDeniedMessage(sender, worldOwner.getUUID());
            sender.system("BAU_TP_NOALLOWED");
            return;
        }
        new ServerStarter().build(ServerVersion.get(world.getVersion()), world).send(sender.getPlayer()).start();
    }

    @Validator(value = "teleportTarget", local = true)
    public TypeValidator<SteamwarUser> teleportTargetValidator() {
        return (sender, owner, messageSender) -> {
            if (owner == null) {
                messageSender.send("UNKNOWN_PLAYER");
                return false;
            }
            return true;
        };
    }

    @Register("info")
    public void info(PlayerChatter sender) {
        sender.getPlayer().spoofChatInput("/bauinfo");
    }

    @Register("setspectator")
    public void setSpectator(Chatter sender, @Mapper("bauWorldSelector") String world, @Mapper("addedUsers") @AllowNull @OptionalValue("") SteamwarUser user) {
        setPerms(sender, world, user, "setspectator", "BAU_MEMBER_SET_SPECTATOR", member -> {
            member.setBuild(false);
            member.setSupervisor(false);
        });
    }

    @Register("setbuilder")
    public void setBuilder(Chatter sender, @Mapper("bauWorldSelector") String world, @Mapper("addedUsers") @AllowNull @OptionalValue("") SteamwarUser user) {
        setPerms(sender, world, user, "setbuild", "BAU_MEMBER_SET_BUILDER", member -> {
            member.setBuild(true);
            member.setSupervisor(false);
        });
    }

    @Register("setsupervisor")
    public void setSupervisor(Chatter sender, @Mapper("bauWorldSelector") String world, @Mapper("addedUsers") @AllowNull @OptionalValue("") SteamwarUser user) {
        setPerms(sender, world, user, "setsupervisor", "BAU_MEMBER_SET_SUPERVISOR", member -> {
            member.setBuild(true);
            member.setSupervisor(true);
        });
    }

    private void setPerms(Chatter owner, String world, SteamwarUser user, String name, String permName, Consumer<BauweltMember> setter) {
        if (user == null) {
            owner.system("BAU_MEMBER_SET_USAGE", name);
            return;
        }

        withMembers(owner, world, user, target -> {
            setter.accept(target);

            Bauserver bauserver = Bauserver.getByWorld(target.getWorldID());
            if (bauserver != null) {
                bauserver.getRegisteredServer().getPlayersConnected().stream().findAny().ifPresent(player -> NetworkSender.send(player, new BaumemberUpdatePacket()));
            }

            Chatter.of(user.getUUID()).system("BAU_MEMBER_SET_TARGET", owner, new Message(permName));
            owner.system("BAU_MEMBER_SET", new Message(permName));
        });
    }

    @Register(value = "delmember", description = "BAU_DELMEMBER_USAGE")
    public void delmember(Chatter owner, @Mapper("bauWorldSelector") String world, @Mapper("addedUsers") SteamwarUser user) {
        withMembers(owner, world, user, target -> {
            target.remove();

            Bauserver bauserver = Bauserver.getByWorld(target.getWorldID());
            Chatter member = Chatter.of(user.getUUID());
            member.withPlayer(player -> {
                if (bauserver != null && bauserver.getRegisteredServer().getPlayersConnected().contains(player)) {
                    player.createConnectionRequest(VelocityCore.get().getConfig().lobbyserver()).fireAndForget();
                }
            });

            if (bauserver != null) {
                bauserver.getRegisteredServer().getPlayersConnected().stream().findAny().ifPresent(player -> NetworkSender.send(player, new BaumemberUpdatePacket()));
            }

            member.system("BAU_DELMEMBER_DELETED_TARGET", owner);
            owner.system("BAU_DELMEMBER_DELETED");
        });
    }

    @Mapper(value = "bauWorldSelector", local = true)
    public TypeMapper<String> bauWorldSelector() {
        return new TypeMapper<>() {
            @Override
            public String map(Chatter sender, PreviousArguments previousArguments, String s) {
                if ("all".equalsIgnoreCase(s)) return "all";
                return SteamwarWorld.getBauWorlds(sender.user()).stream()
                        .map(SteamwarWorld::getName)
                        .filter(name -> name.equalsIgnoreCase(s))
                        .findFirst()
                        .orElse(null);
            }

            @Override
            public Collection<String> tabCompletes(Chatter sender, PreviousArguments previousArguments, String s) {
                List<String> worlds = new ArrayList<>();
                worlds.add("all");
                SteamwarWorld.getBauWorlds(sender.user()).stream().map(SteamwarWorld::getName).forEach(worlds::add);
                return worlds;
            }
        };
    }

    @Mapper(value = "addedUsers", local = true)
    public TypeMapper<SteamwarUser> addedUsers() {
        return new TypeMapper<SteamwarUser>() {
            @Override
            public SteamwarUser map(Chatter sender, PreviousArguments previousArguments, String s) {
                return SteamwarUser.get(s);
            }

            @Override
            public Collection<String> tabCompletes(Chatter sender, PreviousArguments previousArguments, String s) {
                return selectedWorlds(sender, previousArguments.userArgs.length == 0 ? "all" : previousArguments.userArgs[previousArguments.userArgs.length - 1]).stream()
                        .flatMap(world -> BauweltMember.getWorldMembers(world.getUuid()).stream())
                        .map(bauweltMember -> SteamwarUser.byId(bauweltMember.getMemberID()).getUserName())
                        .distinct()
                        .toList();
            }
        };
    }

    @Register("stop")
    public void stop(PlayerChatter sender) {
        VelocityCore.schedule(() -> {
            sender.system("BAU_STOPPING");
            for (SteamwarWorld world : SteamwarWorld.getBauWorlds(sender.user())) {
                Bauserver subserver = Bauserver.getByWorld(world.getUuid());
                if (subserver != null) {
                    subserver.stop();
                }
            }

            sender.system("BAU_STOPPED");
        }).schedule();
    }

    @Register("resetall")
    @Register("delete")
    public void delete(PlayerChatter sender, @Mapper("ownBauWorld") SteamwarWorld world) {
        openDeleteWorld(sender, world);
    }

    @Register("worlds")
    @Register("world")
    public void worlds(PlayerChatter sender) {
        openWorldList(sender);
    }

    @Register(value = "world create", description = "BAU_WORLD_CREATE_USAGE")
    public void createWorld(PlayerChatter sender, String name, @ErrorMessage("BAU_WORLD_VERSION") ServerVersion version, @Mapper("templateWorld") SteamwarWorld template) {
        SteamwarWorld world = createPersonalWorld(sender, name, version, template);
        if (world != null) {
            sender.system("BAU_WORLD_CREATED");
        }
    }

    @Register(value = "world start", description = "BAU_WORLD_START_USAGE")
    public void startWorld(PlayerChatter sender, @Mapper("ownBauWorld") SteamwarWorld world) {
        new ServerStarter().build(ServerVersion.get(world.getVersion()), world).send(sender.getPlayer()).start();
    }

    @Register(value = "world rename", description = "BAU_WORLD_RENAME_USAGE")
    public void renameWorld(Chatter sender, @Mapper("ownBauWorld") SteamwarWorld world, String newName) {
        if (hasTooManyPersonalWorlds(sender)) return;
        if (SteamwarWorld.getBauWorld(sender.user(), newName, world.getVersion()) != null) {
            sender.system("BAU_WORLD_EXISTS");
            return;
        }
        world.rename(newName);
        sender.system("BAU_WORLD_RENAMED");
    }

    @Register(value = "world delete", description = "BAU_WORLD_DELETE_USAGE")
    public void deleteWorld(PlayerChatter sender, @Mapper("ownBauWorld") SteamwarWorld world) {
        openDeleteWorld(sender, world);
    }

    @Register(value = "world upgrade", description = "BAU_WORLD_UPGRADE_USAGE")
    public void upgradeWorld(Chatter sender, @Mapper("ownBauWorld") SteamwarWorld world, @ErrorMessage("BAU_WORLD_VERSION") ServerVersion version) {
        if (hasTooManyPersonalWorlds(sender)) return;
        world.changeVersion(version.getVersionSuffix());
        sender.system("BAU_WORLD_UPGRADED");
    }

    @Register("test")
    @Register("testarena")
    public void testarena(PlayerChatter sender, @Mapper("nonHistoricArenaMode") @OptionalValue("") @AllowNull GameModeConfig<String, String> arenaMode, @Mapper("arenaMap") @OptionalValue("") @AllowNull String map) {
        FightCommand.createArena(sender, "/bau testarena ", false, arenaMode, map, false, (chatter, mode, m) ->
                new ServerStarter().test(mode, m, sender.getPlayer()).start()
        );
    }

    @Register(value = "lock", description = "BAU_LOCKED_OPTIONS")
    public void lock(Chatter sender, @Mapper("ownBauWorld") SteamwarWorld world, BauLockState bauLockState) {
        BauLock.setLocked(sender, world, bauLockState);
    }

    @Register("unlock")
    public void unlock(Chatter sender, @Mapper("ownBauWorld") SteamwarWorld world) {
        BauLock.setLocked(sender, world, BauLockState.OPEN);
    }

    private static void withMembers(Chatter owner, String worldSelector, SteamwarUser member, Consumer<BauweltMember> function) {
        if (member == null) {
            owner.system("UNKNOWN_PLAYER");
            return;
        }

        List<SteamwarWorld> worlds = selectedWorlds(owner, worldSelector);
        if (worlds.isEmpty()) {
            owner.system("BAU_WORLD_UNKNOWN");
            return;
        }

        boolean found = false;
        for (SteamwarWorld world : worlds) {
            BauweltMember target = BauweltMember.getBauMember(world.getUuid(), member.getId());
            if (target == null) continue;
            found = true;
            function.accept(target);
        }

        if (!found) {
            owner.system("BAU_MEMBER_NOMEMBER");
        }
    }

    @Mapper(value = "ownBauWorld", local = true)
    private TypeMapper<SteamwarWorld> ownBauWorldMapper() {
        return new TypeMapper<SteamwarWorld>() {
            @Override
            public SteamwarWorld map(Chatter sender, PreviousArguments previousArguments, String s) {
                if (s == null || s.isEmpty()) return defaultPersonalWorld(sender);
                return SteamwarWorld.getBauWorlds(sender.user()).stream()
                        .filter(world -> world.getName().equalsIgnoreCase(s) || world.getUuid().toString().equalsIgnoreCase(s))
                        .findFirst()
                        .orElse(null);
            }

            @Override
            public Collection<String> tabCompletes(Chatter sender, PreviousArguments previousArguments, String s) {
                return SteamwarWorld.getBauWorlds(sender.user()).stream().map(SteamwarWorld::getName).toList();
            }
        };
    }

    @Mapper(value = "targetBauWorld", local = true)
    private TypeMapper<SteamwarWorld> targetBauWorldMapper() {
        return new TypeMapper<>() {
            @Override
            public SteamwarWorld map(Chatter sender, PreviousArguments previousArguments, String s) {
                SteamwarUser owner = previousArguments.getAll(SteamwarUser.class).stream().findFirst().orElse(null);
                if (owner == null) return null;
                if (s == null || s.isEmpty()) return defaultPersonalWorld(owner);
                return SteamwarWorld.getBauWorlds(owner).stream()
                        .filter(world -> world.getName().equalsIgnoreCase(s) || world.getUuid().toString().equalsIgnoreCase(s))
                        .findFirst()
                        .orElse(null);
            }

            @Override
            public Collection<String> tabCompletes(Chatter sender, PreviousArguments previousArguments, String s) {
                SteamwarUser owner = previousArguments.getAll(SteamwarUser.class).stream().findFirst().orElse(null);
                if (owner == null) return List.of();
                return SteamwarWorld.getBauWorlds(owner).stream().map(SteamwarWorld::getName).toList();
            }
        };
    }

    @Mapper(value = "templateWorld", local = true)
    private TypeMapper<SteamwarWorld> templateWorldMapper() {
        return new TypeMapper<>() {
            @Override
            public SteamwarWorld map(Chatter sender, PreviousArguments previousArguments, String s) {
                ServerVersion version = previousArguments.getAll(ServerVersion.class).stream().findFirst().orElse(null);
                if (version == null) return null;
                return SteamwarWorld.getTemplateWorld(s, version.getVersionSuffix());
            }

            @Override
            public Collection<String> tabCompletes(Chatter sender, PreviousArguments previousArguments, String s) {
                ServerVersion version = previousArguments.getAll(ServerVersion.class).stream().findFirst().orElse(null);
                if (version == null) return List.of();
                return SteamwarWorld.getTemplateWorlds(version.getVersionSuffix()).stream().map(SteamwarWorld::getName).toList();
            }
        };
    }

    private void openWorldList(PlayerChatter sender) {
        List<SWListInv.SWListEntry<SteamwarWorld>> entries = new ArrayList<>();
        for (SteamwarWorld world : SteamwarWorld.getBauWorlds(sender.user())) {
            SWItem item = new SWItem("GRASS_BLOCK", new Message("PLAIN_STRING", "§e" + world.getName()))
                    .addLore(new Message("PLAIN_STRING", "§7Version: §e" + world.getVersion()))
                    .addLore(new Message("PLAIN_STRING", "§7Left: start, right: manage"));
            entries.add(new SWListInv.SWListEntry<>(item, world));
        }
        SWListInv<SteamwarWorld> inventory = new SWListInv<>(sender, new Message("BAU_WORLD_GUI_TITLE"), entries, (click, world) -> {
            if (click.isRightClick()) {
                openWorldManagement(sender, world);
            } else {
                new ServerStarter().build(ServerVersion.get(world.getVersion()), world).send(sender.getPlayer()).start();
            }
        });
        inventory.open();
    }

    private void openWorldManagement(PlayerChatter sender, SteamwarWorld world) {
        SWInventory inventory = new SWInventory(sender, 9, new Message("PLAIN_STRING", "§e" + world.getName()));
        inventory.addItem(0, new SWItem("ENDER_PEARL", new Message("PLAIN_STRING", "§aStart")), click -> {
            inventory.close();
            new ServerStarter().build(ServerVersion.get(world.getVersion()), world).send(sender.getPlayer()).start();
        });
        inventory.addItem(3, new SWItem("EXPERIENCE_BOTTLE", new Message("PLAIN_STRING", "§eUpgrade to latest")), click -> {
            if (hasTooManyPersonalWorlds(sender)) {
                inventory.close();
                return;
            }
            world.changeVersion(ServerVersion.PAPER_21.getVersionSuffix());
            sender.system("BAU_WORLD_UPGRADED");
            inventory.close();
        });
        inventory.addItem(8, new SWItem("BARRIER", new Message("PLAIN_STRING", "§cDelete")), click -> openDeleteWorld(sender, world));
        inventory.open();
    }

    private void openDeleteWorld(PlayerChatter sender, SteamwarWorld world) {
        SWInventory inventory = new SWInventory(sender, 9, new Message("BAU_DELETE_GUI_NAME"));
        inventory.addItem(0, new SWItem("LIME_DYE", new Message("BAU_DELETE_GUI_DELETE")), click -> {
            VelocityCore.schedule(() -> {
                Bauserver subserver = Bauserver.getByWorld(world.getUuid());
                if (subserver != null) {
                    subserver.stop();
                }
                world.markDeleted();
                SubserverSystem.deleteFolder(VelocityCore.local, world.getStorageDirectory().getPath());
                sender.system("BAU_DELETE_DELETED");
            }).schedule();
            inventory.close();
        });
        inventory.addItem(8, new SWItem("RED_DYE", new Message("BAU_DELETE_GUI_CANCEL")), click -> inventory.close());
        inventory.open();
    }

    private void startPersonalWorld(PlayerChatter sender, SteamwarWorld world) {
        if (world == null) {
            world = defaultPersonalWorld(sender);
        }
        if (world == null) {
            sender.system("BAU_WORLD_UNKNOWN");
            return;
        }
        new ServerStarter().build(ServerVersion.get(world.getVersion()), world).send(sender.getPlayer()).start();
    }

    private static SteamwarWorld defaultPersonalWorld(Chatter sender) {
        return defaultPersonalWorld(sender.user());
    }

    private static SteamwarWorld defaultPersonalWorld(SteamwarUser user) {
        return SteamwarWorld.getBauWorlds(user).stream().findFirst().orElse(null);
    }

    private static List<SteamwarWorld> selectedWorlds(Chatter sender, String selector) {
        List<SteamwarWorld> worlds = SteamwarWorld.getBauWorlds(sender.user());
        if ("all".equalsIgnoreCase(selector)) {
            return worlds;
        }
        String normalized = selector.toLowerCase(Locale.ROOT);
        return worlds.stream()
                .filter(world -> world.getName().toLowerCase(Locale.ROOT).equals(normalized))
                .toList();
    }

    private static boolean forEachSelectedWorld(Chatter sender, String selector, Consumer<SteamwarWorld> consumer) {
        List<SteamwarWorld> worlds = selectedWorlds(sender, selector);
        if (worlds.isEmpty()) {
            sender.system("BAU_WORLD_UNKNOWN");
            return false;
        }
        worlds.forEach(consumer);
        return true;
    }

    private SteamwarWorld createPersonalWorld(Chatter sender, String name, ServerVersion version, SteamwarWorld template) {
        if (template == null || template.getVersion() != version.getVersionSuffix()) {
            sender.system("BAU_WORLD_UNKNOWN");
            return null;
        }

        if (sender.user().hasPerm(UserPerm.BUILD_UNLIMITED_WORLDS)) {
            if (SteamwarWorld.getBauWorld(sender.user(), name, version.getVersionSuffix()) != null) {
                sender.system("BAU_WORLD_EXISTS");
                return null;
            }
            return SteamwarWorld.getOrCreateBauWorld(sender.user(), name, version.getVersionSuffix(), template.getStorageDirectory());
        }

        long limit = personalWorldLimit(sender);
        long count = SteamwarWorld.countBauWorlds(sender.user());
        if (count > limit) {
            sender.system("BAU_WORLD_OVER_LIMIT_DELETE", limit);
            return null;
        }
        if (count >= limit) {
            sender.system("BAU_WORLD_LIMIT", limit);
            return null;
        }

        if (SteamwarWorld.getBauWorld(sender.user(), name, version.getVersionSuffix()) != null) {
            sender.system("BAU_WORLD_EXISTS");
            return null;
        }

        return SteamwarWorld.getOrCreateBauWorld(sender.user(), name, version.getVersionSuffix(), template.getStorageDirectory());
    }

    private boolean hasTooManyPersonalWorlds(Chatter sender) {
        if (sender.user().hasPerm(UserPerm.BUILD_UNLIMITED_WORLDS)) {
            return false;
        }

        long limit = personalWorldLimit(sender);
        if (SteamwarWorld.countBauWorlds(sender.user()) <= limit) {
            return false;
        }

        sender.system("BAU_WORLD_OVER_LIMIT_DELETE", limit);
        return true;
    }

    private long personalWorldLimit(Chatter sender) {
        return sender.user().hasPerm(UserPerm.BUILD_EXTRA_WORLDS) ? SteamwarWorld.EXTRA_BAU_WORLD_LIMIT : SteamwarWorld.DEFAULT_BAU_WORLD_LIMIT;
    }
}
