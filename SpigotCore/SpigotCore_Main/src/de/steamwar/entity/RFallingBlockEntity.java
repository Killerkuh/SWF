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

package de.steamwar.entity;

import de.steamwar.techhider.BlockIds;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;

@Getter
public class RFallingBlockEntity extends REntity implements RInteractableEntity<RFallingBlockEntity> {

    private final Material material;

    @Setter
    @Getter(AccessLevel.PRIVATE)
    private REntityActionListener<RFallingBlockEntity> callback = null;

    public RFallingBlockEntity(REntityServer server, Location location, Material material) {
        super(server, EntityType.FALLING_BLOCK, location, BlockIds.impl.materialToId(material));
        this.material = material;
        server.addEntity(this);
    }
}
