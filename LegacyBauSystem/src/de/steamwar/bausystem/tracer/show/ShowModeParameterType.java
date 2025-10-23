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

package de.steamwar.bausystem.tracer.show;

import java.util.function.Consumer;

public enum ShowModeParameterType {

    WATER(showModeParameter -> showModeParameter.setWater(true)),
    INTERPOLATE_Y(showModeParameter -> showModeParameter.setInterpolate_Y(true)),
    INTERPOLATE_XZ(showModeParameter -> showModeParameter.setInterpolate_XZ(true)),
    ADVANCED(showModeParameter -> {
        showModeParameter.setInterpolate_Y(true);
        showModeParameter.setInterpolate_XZ(true);
    });

    private final Consumer<ShowModeParameter> showModeParameterConsumer;

    public Consumer<ShowModeParameter> getShowModeParameterConsumer() {
        return showModeParameterConsumer;
    }

    ShowModeParameterType(Consumer<ShowModeParameter> showModeParameterConsumer) {
        this.showModeParameterConsumer = showModeParameterConsumer;
    }

}
