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
import de.steamwar.lobby.particle.elements.*;
import lombok.experimental.UtilityClass;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.function.Consumer;

import static de.steamwar.lobby.particle.design.EntryParameters.*;

// Reward designs the builder cannot make. Other rewards unlock ingredients instead: wing images, particles and touches.
@UtilityClass
public class RewardDesigns {

    private final Consumer<ParameterValues> ALWAYS = values -> values.set(TICK_MODE, TickMode.ALWAYS);

    public final ParticleDesign EVENT_PARTICIPATION_UNDERWATER_MWG = new FixedDesign("event_participation_underwater_mwg", Material.BLUE_CARPET, "PARTICLE_EVENT_RAIN_CLOUD",
            ParticleRequirement.eventParticipation(35), 15, ALWAYS,
            () -> new RandomParticle(
                    rainCloud(Particle.RAIN, Particle.DRIPPING_WATER, 5),
                    rainCloud(null, Particle.DRIPPING_LAVA, 5),
                    rainCloud(null, Particle.FALLING_NECTAR, 5),
                    rainCloud(null, Particle.FALLING_HONEY, 5),
                    rainCloud(null, Particle.FALLING_SPORE_BLOSSOM, 5),
                    rainCloud(null, Particle.FALLING_OBSIDIAN_TEAR, 5),
                    rainCloud(null, Particle.NAUTILUS, 5),
                    rainCloud(null, Particle.ENCHANT, 5),
                    rainCloud(null, Particle.ITEM_SLIME, 5),
                    rainCloud(null, Particle.ITEM_SNOWBALL, 5),
                    rainCloud(null, Particle.SNOWFLAKE, 5),
                    rainCloud(null, Particle.TOTEM_OF_UNDYING, 2)
            ));
    public final ParticleDesign EGG_HUNT_MEDIUM = new FixedDesign("egg_hunt_medium", Material.YELLOW_CONCRETE_POWDER, "PARTICLE_EGG_HUNT_MEDIUM",
            ParticleRequirement.EGG_HUNT_MEDIUM, 5, ALWAYS.andThen(values -> values.set(GROUND, Ground.ON_GROUND).set(SNEAK, Sneak.SNEAKING)),
            () -> new SimpleParticle(Particle.GLOW_SQUID_INK, 0.4F, 0.9F, 0.4F, 0.01));
    public final ParticleDesign EGG_HUNT_HARD = new FixedDesign("egg_hunt_hard", Material.RED_CONCRETE_POWDER, "PARTICLE_EGG_HUNT_HARD",
            ParticleRequirement.EGG_HUNT_HARD, 2, ALWAYS,
            () -> new LocationMutator(new Circle(new DoubleCircle(new DustParticle(Particle.DUST, 0, 0, 0, 0.01, 1, null), new DustParticle(Particle.DUST, 0, 0, 0, 0.01, 1, null)), 0.8, 0.5), 0, 0.5, 0));
    public final ParticleDesign EGG_HUNT_ADVANCED = new FixedDesign("egg_hunt_advanced", Material.BLACK_CONCRETE_POWDER, "PARTICLE_EGG_HUNT_ADVANCED",
            ParticleRequirement.EGG_HUNT_ADVANCED, 2, ALWAYS.andThen(values -> values.set(SNEAK, Sneak.SNEAKING)),
            () -> new LocationMutator(new Group(
                    new SimpleParticle(Particle.SMOKE, 0.02F, 0, 0.02F, 0.05, 1),
                    new SimpleParticle(Particle.LARGE_SMOKE, 0.02F, 0, 0.02F, 0.05, 1),
                    particleTickData -> {
                        Player player = particleTickData.getPlayer();
                        player.setVelocity(player.getVelocity().add(new Vector(0, 0.1, 0)));
                    }
            ), 0, -0.2, 0));

    // A cloud above the head that drips the given particle; rain is an optional second particle inside the cloud
    private ParticleElement rainCloud(Particle rain, Particle drip, int dripCount) {
        ParticleElement cloud = new SimpleParticle(Particle.CLOUD, 0.3F, 0.1F, 0.3F, 0.01);
        ParticleElement drops = new LocationMutator(new SimpleParticle(drip, 0.3F, 0.0F, 0.3F, 0.01, dripCount), 0, -0.3, 0);
        ParticleElement group = rain == null ? new Group(cloud, drops) : new Group(cloud, new SimpleParticle(rain, 0.3F, 0.1F, 0.3F, 0.01), drops);
        return new LocationMutator(group, 0, 2.4, 0);
    }

    public List<ParticleDesign> all() {
        return List.of(EVENT_PARTICIPATION_UNDERWATER_MWG, EGG_HUNT_MEDIUM, EGG_HUNT_HARD, EGG_HUNT_ADVANCED);
    }
}
