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

package de.steamwar.sql.internal

import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.io.File
import java.util.Properties

object KotlinDatabase {
    lateinit var db: Database

    fun ensureConnected() {
        if(KotlinDatabase::db.isInitialized) return

        val file = File(System.getProperty("user.home"), "mysql.properties")

        val properties = Properties()
        properties.load(file.inputStream())

        val host = properties.getProperty("host")
        val port = properties.getProperty("port")
        val database = properties.getProperty("database")
        val username = properties.getProperty("user")
        val password = properties.getProperty("password")

        db = Database.connect(
            "jdbc:mysql://$host:$port/$database",
            driver = "com.mysql.cj.jdbc.Driver",
            user = username,
            password = password
        )
    }
}

fun <T: Any?> useDb(statement: JdbcTransaction.() -> T): T {
    KotlinDatabase.ensureConnected()
    return TransactionManager.currentOrNull()?.statement() ?: transaction(KotlinDatabase.db, statement)
}