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

package de.steamwar.lobby.particle.design;

import de.steamwar.lobby.particle.DrawnWings;
import de.steamwar.lobby.particle.WingDesign;
import lombok.Getter;
import org.bukkit.Material;

// A wing shape of the wings design: either a fixed image or a shape drawn with a chosen number of points
public class WingShape {

    private final WingDesign image;
    private final DrawnWings drawn;
    @Getter
    private final Material icon;

    private WingShape(WingDesign image, DrawnWings drawn, Material icon) {
        this.image = image;
        this.drawn = drawn;
        this.icon = icon;
    }

    public static WingShape image(WingDesign image, Material icon) {
        return new WingShape(image, null, icon);
    }

    // Shapes only presets use, never shown in the builder
    public static WingShape image(WingDesign image) {
        return image(image, Material.PHANTOM_MEMBRANE);
    }

    public static WingShape drawn(DrawnWings drawn, Material icon) {
        return new WingShape(null, drawn, icon);
    }

    public boolean isDrawn() {
        return drawn != null;
    }

    public boolean shows(WingDesign image) {
        return this.image == image;
    }

    public WingDesign design(int pointsPerWing) {
        return isDrawn() ? drawn.withDetail(pointsPerWing) : image;
    }

    public int points(int pointsPerWing) {
        return isDrawn() ? 2 * pointsPerWing : image.getVectors().length;
    }
}
