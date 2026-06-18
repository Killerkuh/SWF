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

package de.steamwar.kotlin.ui

import kotlin.properties.ReadOnlyProperty
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

abstract class Observable<T> {
    internal val listeners = mutableSetOf<ObserverListener>()

    open fun removeListener(render: ObserverListener) {
        listeners.remove(render)
    }

    internal fun notifyListeners() {
        listeners.forEach { it.update() }
    }

    context(render: ObserverListener)
    fun listen(): Observable<T> {
        listeners.add(render)
        render.observers.add(this)
        return this
    }

    fun listen(callback: (T) -> Unit): () -> Unit {
        val listener = object: ObserverListener() {
            override fun update() = callback(get())
        }
        listeners.add(listener)
        callback(get())
        return { removeListener(listener) }
    }

    abstract fun get(): T

    fun <R> map(mapper: (T) -> R): Observable<R> = Delegate(mapper, this)

    class Delegate<T, R>(val mapper: (T) -> R, val parent: Observable<T>): Observable<R>(), ReadOnlyProperty<Any?, R> {
        var value: R? = null
        var unsubParent = parent.listen {
            val old = value
            value = mapper(it)
            if (old != value) {
                notifyListeners()
            }
        }

        override fun removeListener(render: ObserverListener) {
            super.removeListener(render)
            if (listeners.isEmpty()) {
                unsubParent()
            }
        }

        override fun get(): R = value!!

        override fun getValue(thisRef: Any?, property: KProperty<*>): R = value!!
    }
}

class Observer<T>(private var value: T): ReadWriteProperty<Any?, T>, Observable<T>() {
    override fun getValue(thisRef: Any?, property: KProperty<*>): T {
        return value
    }

    override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
        this.value = value
        notifyListeners()
    }

    fun set(value: T) {
        this.value = value
        notifyListeners()
    }

    override fun get() = value

    fun update(update: (T) -> T) {
        this.value = update(value)
        notifyListeners()
    }
}
