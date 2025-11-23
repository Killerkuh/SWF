/*
 * This file is a part of the SteamWar software.
 *
 * Copyright (C) 2023  SteamWar.de-Serverteam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package de.steamwar.command;

import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import de.steamwar.command.mapper.PlayerMapper;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.logging.Level;

public class VelocityCommand extends AbstractCommand<CommandSource> {

    static {
        CommandUtils.addMapper(Player.class, new PlayerMapper());
        addExecutorMapper(VelocityCommand.class, CommandSource.class, Function.identity());
    }

    private SimpleCommand command;
    private CommandMeta commandMeta;

    private List<String> defaultHelpMessages = new ArrayList<>();

    public VelocityCommand(String command, Consumer<CommandLoader<CommandSource>> initializer, String... aliases) {
        super(command, initializer, aliases);
    }

    public VelocityCommand(String command, String permission, Consumer<CommandLoader<CommandSource>> initializer, String... aliases) {
        super(command, permission, initializer, aliases);
    }

    @Override
    protected synchronized void initCommand() {
        if (command != null) return;
        command = new SimpleCommand() {
            @Override
            public void execute(Invocation invocation) {
                VelocityCommand.this.execute(invocation.source(), invocation.alias(), invocation.arguments());
            }

            @Override
            public List<String> suggest(Invocation invocation) {
                return VelocityCommand.this.tabComplete(invocation.source(), invocation.alias(), invocation.arguments());
            }

            @Override
            public boolean hasPermission(Invocation invocation) {
                if (permission == null) return true;
                return invocation.source().hasPermission(permission);
            }
        };
        commandMeta = VelocityCommandFrameworkPlugin.getProxy().getCommandManager().metaBuilder(super.command)
                .aliases(aliases)
                .plugin(VelocityCommandFrameworkPlugin.getInstance())
                .build();
    }

    @Override
    public void unregister() {
        VelocityCommandRegistering.unregister(commandMeta);
    }

    @Override
    public void register() {
        VelocityCommandRegistering.register(commandMeta, command);
    }

    @Override
    protected void commandSystemError(CommandSource sender, CommandFrameworkException e) {
        VelocityCommandFrameworkPlugin.getLogger().log(Level.SEVERE, e.getMessage(), e);
        // TODO: ChatSender.of(sender).prefixless("COMMAND_SYSTEM_ERROR");
    }

    public void addDefaultHelpMessage(String message) {
        defaultHelpMessages.add(message);
    }

    private static final LegacyComponentSerializer SERIALIZER = LegacyComponentSerializer.builder().extractUrls().build();

    @Override
    protected void sendMessage(CommandSource sender, String message, Object[] args) {
        // TODO: ChatSender.of(sender).system(message, args);
        Locale locale = null;
        if (sender instanceof Player) {
            locale = ((Player) sender).getEffectiveLocale();
        }
        if (locale == null) {
            locale = Locale.getDefault();
        }
        sender.sendMessage(SERIALIZER.deserialize(new MessageFormat(message, locale).format(args)));
    }

    /* TODO
    @Register(noTabComplete = true)
    public void internalHelp(ProxiedPlayer p, String... args) {
        ChatSender chatSender = ChatSender.of(p);
        try {
            chatSender.prefixless("COMMAND_HELP_HEAD", command.getName());
            defaultHelpMessages.forEach(chatSender::prefixless);
        } catch (Exception e) {
            BungeeCore.get().getLogger().log(Level.WARNING, "Failed to send help message", e);
            return;
        }
        AtomicInteger atomicInteger = new AtomicInteger();
        if (args.length != 0) {
            commandList.forEach(subCommand -> {
                List<String> tabCompletes = subCommand.tabComplete(p, args);
                if (tabCompletes == null || tabCompletes.isEmpty()) {
                    atomicInteger.incrementAndGet();
                    return;
                }
                boolean hasTabCompletes = tabCompletes.stream()
                        .anyMatch(s -> s.toLowerCase().startsWith(args[args.length - 1].toLowerCase()));
                if (hasTabCompletes) {
                    send(chatSender, subCommand);
                } else {
                    atomicInteger.incrementAndGet();
                }
            });
        }
        if (args.length == 0 || atomicInteger.get() == commandList.size()) {
            commandList.forEach(subCommand -> {
                if (subCommand.validator == null || subCommand.validator.validate(p, p, (s, args1) -> {})) {
                    send(chatSender, subCommand);
                }
            });
        }
    }

    private void send(ChatSender chatSender, SubCommand<CommandSender> subCommand) {
        try {
            for (String s : subCommand.description) {
                String hover = "§8/§e" + command.getName() + " " + String.join(" ", subCommand.subCommand);
                String suggest = "/" + command.getName() + " " + String.join(" ", subCommand.subCommand);
                chatSender.prefixless(s, new Message("PLAIN_STRING", hover), new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, suggest));
            }
        } catch (Exception e) {
            BungeeCore.get().getLogger().log(Level.WARNING, "Failed to send description of registered method '" + subCommand.method + "' with description '" + subCommand.description + "'", e);
        }
    }
     */
}
