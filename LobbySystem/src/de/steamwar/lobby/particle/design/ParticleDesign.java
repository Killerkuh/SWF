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

import de.steamwar.lobby.particle.ParticleElement;
import de.steamwar.lobby.particle.ParticleRequirement;
import lombok.Getter;
import org.bukkit.Material;

import java.util.List;

@Getter
public abstract class ParticleDesign {

    private final String id;
    private final Material icon;
    private final String nameKey;
    private final DesignVisibility visibility;
    private final ParticleRequirement requirement;
    private final List<Parameter<?>> parameters;

    protected ParticleDesign(String id, Material icon, String nameKey, DesignVisibility visibility, ParticleRequirement requirement, Parameter<?>... parameters) {
        this.id = id;
        this.icon = icon;
        this.nameKey = nameKey;
        this.visibility = visibility;
        this.requirement = requirement;
        this.parameters = List.of(parameters);
    }

    protected ParticleDesign(String id, Material icon, String nameKey, Parameter<?>... parameters) {
        this(id, icon, nameKey, DesignVisibility.BASIC, ParticleRequirement.NO_REQUIRMENT, parameters);
    }

    // Wraps the entry's particle into this design's shape
    public abstract ParticleElement build(ParameterValues values, ParticleElement particle);

    // Number of particle positions this design spawns per tick
    public int points(ParameterValues values) {
        return 1;
    }

    // False for designs with a fixed look that ignore the entry's particle type, count, spread, speed and colours
    public boolean usesEntryParticle() {
        return true;
    }

    // Whether the entry editor shows this design setting; some only matter for some values of others
    public boolean showsSetting(Parameter<?> parameter, ParameterValues values) {
        return true;
    }

    // True when the design decides how many particles each point spawns, so the amount setting is hidden and counts as 1
    public boolean replacesAmount(ParameterValues values) {
        return false;
    }

    // Whether the design must be drawn every tick for a moment after a jump, whatever its interval; these extra
    // redraws do not count towards the budget
    public boolean redrawsAfterJump(ParameterValues values) {
        return false;
    }

    // Called after a setting changed, to adjust others that depend on it
    public void adjust(Parameter<?> changed, ParameterValues values) {
    }

    // Sets the conditions and timing a new entry of this design starts with
    public void applyDefaults(ParameterValues values) {
    }
}
