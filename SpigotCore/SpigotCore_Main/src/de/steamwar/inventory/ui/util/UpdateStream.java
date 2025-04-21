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

package de.steamwar.inventory.ui.util;

import java.util.ArrayList;
import java.util.List;

public class UpdateStream<T> {

    private T current;

    private final List<Subscriber<T>> subscribers = new ArrayList<>();

    public UpdateStream(T current) {
        this.current = current;
    }

    public Unsubscriber subscribe(Subscriber<T> subscriber) {
        subscribers.add(subscriber);
        subscriber.onUpdate(current);
        return () -> subscribers.remove(subscriber);
    }

    public T get() {
        return current;
    }

    public void emit(T newCurrent) {
        current = newCurrent;
        subscribers.forEach(subscriber -> subscriber.onUpdate(newCurrent));
    }

    public void update(Updater<T> updater) {
        current = updater.update(current);
        subscribers.forEach(subscriber -> subscriber.onUpdate(current));
    }

    public interface Subscriber<T> {
        void onUpdate(T current);
    }

    public interface Unsubscriber {
        void unsubscribe();
    }

    public interface Updater<T> {
        T update(T current);
    }
}
