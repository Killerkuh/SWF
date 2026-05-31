package de.steamwar.commands.world

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.path
import de.steamwar.db.Database
import de.steamwar.sql.SteamwarWorld

class TemplateCommand : CliktCommand(name = "template") {
    override fun run() = Unit
}

class TemplateCreateCommand : CliktCommand(name = "create") {
    private val name by argument()
    private val version by argument().int()
    private val source by argument().path(canBeFile = false, mustExist = true)

    override fun run() {
        Database.ensureConnected()
        SteamwarWorld.getOrCreateTemplateWorld(name, version, source.toFile())
        echo("Template world '$name' created.")
    }
}
