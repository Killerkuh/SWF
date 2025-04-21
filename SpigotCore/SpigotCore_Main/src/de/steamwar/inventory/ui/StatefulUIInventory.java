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

package de.steamwar.inventory.ui;

import de.steamwar.inventory.ui.util.UpdateStream;
import org.bukkit.entity.Player;

public abstract class StatefulUIInventory<T> extends UIInventory implements UpdateStream.Subscriber<T> {

    private T state;
    private final UpdateStream<T> stream;
    private UpdateStream.Unsubscriber unsubscriber;

    protected abstract UIComponent render(T state);
    protected abstract void update(T state);

    public StatefulUIInventory(UpdateStream<T> stateObservable, int playerSlots) {
        super(playerSlots);
        this.stream = stateObservable;
    }

    public StatefulUIInventory(UpdateStream<T> stateObservable) {
        super();
        this.stream = stateObservable;
    }

    public void dispose() {
        unsubscriber.unsubscribe();
        this.unsubscriber = null;
    }

    @Override
    public UIComponent render() {
        return render(state);
    }

    @Override
    public void onUpdate(T current) {
        state = current;
        update(current);
        updateUI();
    }

    @Override
    void onClose() {
        if (viewers.isEmpty()) {
            dispose();
        }
    }

    @Override
    public void addViewer(Player... players) {
        if (viewers.isEmpty()) {
            unsubscriber = stream.subscribe(this);
        }

        super.addViewer(players);
    }
}
