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

package de.steamwar.bausystem.features.simulator.storage;

import de.steamwar.bausystem.config.ConfigStore;
import de.steamwar.bausystem.config.VersionedConfig;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;

import java.util.ArrayList;
import java.util.List;

/**
 * The current stored form of a simulator, saved as JSON in a .sim file. Files
 * saved before the version was stored have no version and are version 1.
 * Fields missing in the stored JSON keep the default value of their initializer,
 * so adding a new field does not need a new version.
 * <p>
 * When a field gets removed, renamed or its meaning changes, copy this class
 * to SimulatorConfigV{@link #VERSION} (without the {@link #STORE}), increase {@link #VERSION}, write a
 * {@link de.steamwar.bausystem.config.ConfigConverter} from the copy to
 * this class and register it in the {@link #STORE}.
 */
@Getter
@Setter
public class SimulatorConfig implements VersionedConfig {

    public static final int VERSION = 1;

    /**
     * Files saved before the version was stored are version 1
     */
    public static final ConfigStore<SimulatorConfig> STORE = new ConfigStore<>(SimulatorConfig.class, VERSION, SimulatorConfig::new)
            .unversioned(1);

    @Setter(AccessLevel.NONE)
    protected int version = VERSION;

    protected Material material = Material.BARREL;
    protected boolean autoTrace = false;
    protected boolean autoTestblock = false;
    protected List<Group> groups = new ArrayList<>();

    @Getter
    @Setter
    public static class Group {

        protected Material material = Material.CHEST;
        protected boolean disabled = false;
        protected List<Element> elements = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class Element {

        /**
         * One of "TNT", "Redstone" or "Observer"
         */
        protected String type;
        protected Material material;
        protected boolean disabled = false;
        protected double x;
        protected double y;
        protected double z;

        /**
         * Only used by TNT
         */
        protected Double alignmentX;
        protected Double alignmentZ;

        protected List<Phase> phases = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class Phase {

        protected int tickOffset;
        protected int lifetime;
        protected int order;

        /**
         * Only used by TNT
         */
        protected Integer count;
        protected Boolean xJump;
        protected Boolean yJump;
        protected Boolean zJump;

        /**
         * Only used by Observer
         */
        protected BlockFace orientation;
    }
}
