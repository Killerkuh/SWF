package de.steamwar.tntleague

import de.steamwar.message.Message
import de.steamwar.tntleague.command.AcceptCommand
import de.steamwar.tntleague.command.InviteCommand
import de.steamwar.tntleague.command.LeaveCommand
import de.steamwar.tntleague.command.RemoveCommand
import de.steamwar.tntleague.events.GlobalListener
import de.steamwar.tntleague.events.LobbyListener
import net.kyori.adventure.key.Key
import net.kyori.adventure.translation.GlobalTranslator
import net.kyori.adventure.translation.TranslationRegistry
import net.kyori.adventure.translation.Translator
import net.kyori.adventure.util.UTF8ResourceBundleControl
import org.bukkit.plugin.java.JavaPlugin
import java.text.MessageFormat
import java.util.*

lateinit var plugin: TNTLeague
lateinit var message: Message

class TNTLeague : JavaPlugin() {
    init {
        plugin = this
    }

    override fun onEnable() {
        saveResource("config.yml", false)

        message = Message("de.steamwar.tntleague.TNTLeague", classLoader)

        server.pluginManager.registerEvents(LobbyListener, this)
        server.pluginManager.registerEvents(GlobalListener, this)

        logger.info("TNTLeague enabled")

        InviteCommand.register()
        AcceptCommand.register()
        RemoveCommand.register()
        LeaveCommand.register()
    }
}
