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

package de.steamwar.lobby.particle.slot;

import de.steamwar.lobby.particle.ParticleRequirement;
import lombok.Getter;
import org.bukkit.Material;

import java.util.List;

// A read-only particle for a specific team or user, selectable without using a slot
@Getter
public class ParticlePreset implements ParticleSet {

    private final String id;
    private final Material icon;
    private final String nameKey;
    private final ParticleRequirement requirement;
    private final List<ParticleEntry> entries;

    public ParticlePreset(String id, Material icon, String nameKey, ParticleRequirement requirement, List<ParticleEntry> entries) {
        this.id = id;
        this.icon = icon;
        this.nameKey = nameKey;
        this.requirement = requirement;
        this.entries = List.copyOf(entries);
    }

    public ParticlePreset(String id, Material icon, String nameKey, ParticleRequirement requirement, ParticleEntry... entries) {
        this(id, icon, nameKey, requirement, List.of(entries));
    }
}
