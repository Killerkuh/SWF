/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2024 SteamWar.de-Serverteam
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

package de.steamwar.kotlin.message

import net.kyori.adventure.key.Key
import net.kyori.adventure.translation.GlobalTranslator
import net.kyori.adventure.translation.Translator
import java.text.MessageFormat
import java.util.*

class ComponentMessage(private val resourceBundleName: String, private val classLoader: ClassLoader) : Translator {
    init {
        GlobalTranslator.translator().addSource(this)
    }

    override fun name(): Key = Key.key("steamwar", resourceBundleName)

    override fun translate(key: String, locale: Locale): MessageFormat? {
        val rb = ResourceBundle.getBundle(resourceBundleName, locale, classLoader)

        return if (rb.containsKey(key)) {
            MessageFormat(rb.getString(key), locale)
        } else {
            null
        }
    }
}
