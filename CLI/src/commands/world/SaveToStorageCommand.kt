package de.steamwar.commands.world

import com.github.ajalt.clikt.core.CliktCommand
import de.steamwar.db.Database
import de.steamwar.sql.SteamwarWorld
import java.time.LocalTime

class SaveToStorageCommand : CliktCommand(name = "saveToStorage") {
    override fun run() {
        Database.ensureConnected()

        var archived = 0
        for (world in SteamwarWorld.getWorldsToArchive()) {
            if (!beforeCutoff()) {
                echo("Stopping before 04:00. Archived $archived worlds.")
                return
            }

            if (world.archiveIfNeeded()) {
                archived++
                echo("Archived ${world.uuid} (${world.type}/${world.name}).")
            }
        }

        echo("Storage save completed. Archived $archived worlds.")
    }

    private fun beforeCutoff(): Boolean =
        LocalTime.now().isBefore(LocalTime.of(4, 0))
}
