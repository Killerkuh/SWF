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

package de.steamwar.bausystem.features.slaves.laufbau;

import de.steamwar.bausystem.config.ConfigStore;
import de.steamwar.bausystem.config.VersionedConfig;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Material;

import java.util.HashSet;
import java.util.Set;

/**
 * The current laufbau config of a player. It is stored as JSON, fields missing
 * in the stored JSON keep the default value of their initializer, so adding a
 * new field does not need a new version.
 * <p>
 * When a field gets removed, renamed or its meaning changes, copy this class
 * to LaufbauConfigV{@link #VERSION} (without the {@link #STORE}), increase {@link #VERSION}, write a
 * {@link de.steamwar.bausystem.config.ConfigConverter} from the copy to
 * this class and register it in the {@link #STORE}.
 */
@Getter
@Setter
public class LaufbauConfig implements VersionedConfig {

    public static final int VERSION = 3;

    public static final ConfigStore<LaufbauConfig> STORE = new ConfigStore<>(LaufbauConfig.class, VERSION, LaufbauConfig::new)
            .userConfig("bausystem-laufbau")
            .removeIf(config -> config.getDeactivated().isEmpty());

    @Setter(AccessLevel.NONE)
    protected int version = VERSION;

    /**
     * Materials of the deactivated {@link BlockBoundingBox}es
     */
    protected Set<Material> deactivated = new HashSet<>();
}
