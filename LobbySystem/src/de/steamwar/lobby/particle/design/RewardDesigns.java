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
import de.steamwar.lobby.particle.elements.custom.HearthBeat;
import de.steamwar.lobby.particle.elements.custom.PulseShimmer;
import de.steamwar.lobby.particle.elements.touch.EventBurst;
import de.steamwar.lobby.particle.elements.touch.Footprints;
import de.steamwar.lobby.particle.elements.touch.Ring;
import de.steamwar.lobby.particle.elements.touch.TeamLink;
import lombok.experimental.UtilityClass;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.List;
import java.util.function.Consumer;

import static de.steamwar.lobby.particle.design.EntryParameters.*;

// Designs unlocked by event and egg hunt rewards. Most are styled like the basic designs, with a particle of the
// player's choice; the others have a fixed look. Rewards whose look the basic designs can already build unlock
// ingredients instead: wing images, a wing motion and particles.
@UtilityClass
public class RewardDesigns {

    private final Consumer<ParameterValues> ALWAYS = values -> values.set(TICK_MODE, TickMode.ALWAYS);

    public enum BurstShape {
        PUFF,
        RING,
    }

    private final int RING_POINTS = 16;

    public final ChoiceParameter<EventBurst.Trigger> BURST_TRIGGER = ChoiceParameter.ofEnum("trigger", "PARTICLE_PARAM_BURST_TRIGGER", EventBurst.Trigger.JUMP, trigger -> false,
            trigger -> switch (trigger) {
                case JUMP -> Unlocks.AIRSHIP_PLACEMENT.get();
                case LAND -> ParticleRequirement.anyOf(Unlocks.UNDERWATER_PLACEMENT.get(), Unlocks.ABSTURZ_PLACEMENT.get(), Unlocks.ANY_EVENT.get(), Unlocks.EGG_HUNT_EXTREME.get());
                case SNEAK -> Unlocks.WARGEAR_SEASON.get();
            });
    public final ChoiceParameter<BurstShape> BURST_SHAPE = ChoiceParameter.ofEnum("burstShape", "PARTICLE_PARAM_BURST_SHAPE", BurstShape.PUFF);
    public final DoubleParameter BURST_RADIUS = new DoubleParameter("burstRadius", "PARTICLE_PARAM_BURST_RADIUS", 1, 0.3, 2, 0.1);
    public final DoubleParameter BURST_FALL = new DoubleParameter("minimumFall", "PARTICLE_PARAM_BURST_FALL", 1, 0, 10, 0.5);

    // Once at the feet when the player jumps, lands or starts sneaking
    public final ParticleDesign BURST = new ParticleDesign("burst", Material.FIREWORK_ROCKET, "PARTICLE_DESIGN_BURST", DesignVisibility.REWARD,
            ParticleRequirement.anyOf(Unlocks.AIRSHIP_PLACEMENT.get(), Unlocks.UNDERWATER_PLACEMENT.get(), Unlocks.ABSTURZ_PLACEMENT.get(),
                    Unlocks.ANY_EVENT.get(), Unlocks.EGG_HUNT_EXTREME.get(), Unlocks.WARGEAR_SEASON.get()),
            BURST_TRIGGER, BURST_SHAPE, BURST_RADIUS, BURST_FALL) {
        @Override
        public ParticleElement build(ParameterValues values, ParticleElement particle) {
            ParticleElement burst = values.get(BURST_SHAPE) == BurstShape.RING ? new Ring(particle, values.get(BURST_RADIUS), RING_POINTS) : particle;
            double minimumFall = values.get(BURST_TRIGGER) == EventBurst.Trigger.LAND ? values.get(BURST_FALL) : 0;
            return new EventBurst(values.get(BURST_TRIGGER), minimumFall, burst);
        }

        // Shows only now and then, so it counts as a single point
        @Override
        public int points(ParameterValues values) {
            return 1;
        }

        @Override
        public boolean showsSetting(Parameter<?> parameter, ParameterValues values) {
            if (parameter == BURST_RADIUS) return values.get(BURST_SHAPE) == BurstShape.RING;
            if (parameter == BURST_FALL) return values.get(BURST_TRIGGER) == EventBurst.Trigger.LAND;
            return true;
        }

        @Override
        public void applyDefaults(ParameterValues values) {
            values.set(TICK_MODE, TickMode.ALWAYS).set(COUNT, 8).set(SPREAD_X, 0.3).set(SPREAD_Y, 0.05).set(SPREAD_Z, 0.3).set(SPEED, 0.02);
        }
    };

    public final IntParameter FOOTPRINT_LIFETIME = new IntParameter("printLifetime", "PARTICLE_PARAM_FOOTPRINT_LIFETIME", 40, 10, 100);
    public final DoubleParameter FOOTPRINT_STEP = new DoubleParameter("printStep", "PARTICLE_PARAM_FOOTPRINT_STEP", 0.6, 0.3, 2, 0.1);
    // Blocks per tick while walking, to estimate how many prints are shown at once
    private final double WALKING_SPEED = 0.22;

    public final ParticleDesign FOOTPRINTS = new ParticleDesign("footprints", Material.LEATHER_BOOTS, "PARTICLE_DESIGN_FOOTPRINTS", DesignVisibility.REWARD,
            ParticleRequirement.anyOf(Unlocks.ADVENT_WAR_SHIP_PLACEMENT.get(), Unlocks.ADVENT_WAR_SHIP.get(), Unlocks.AIRSHIP.get(), Unlocks.EGG_HUNT_EASY.get()),
            FOOTPRINT_LIFETIME, FOOTPRINT_STEP) {
        @Override
        public ParticleElement build(ParameterValues values, ParticleElement particle) {
            return new Footprints(particle, values.get(FOOTPRINT_LIFETIME), values.get(FOOTPRINT_STEP));
        }

        @Override
        public int points(ParameterValues values) {
            return (int) Math.ceil(values.get(FOOTPRINT_LIFETIME) * WALKING_SPEED / values.get(FOOTPRINT_STEP));
        }

        @Override
        public void applyDefaults(ParameterValues values) {
            values.set(TICK_MODE, TickMode.ALWAYS).set(COUNT, 1).set(SPREAD_X, 0.05).set(SPREAD_Z, 0.05).set(SPEED, 0.0);
        }
    };

    public final DoubleParameter LINK_SPACING = new DoubleParameter("linkSpacing", "PARTICLE_PARAM_LINK_SPACING", 0.5, 0.3, 2, 0.1);

    // A line to every nearby player who shows this design too
    public final ParticleDesign TEAM_LINK = new ParticleDesign("team_link", Material.LEAD, "PARTICLE_DESIGN_TEAM_LINK", DesignVisibility.REWARD,
            ParticleRequirement.anyOf(Unlocks.ANY_EVENT.get(), Unlocks.UNDERWATER.get()),
            LINK_SPACING) {
        @Override
        public ParticleElement build(ParameterValues values, ParticleElement particle) {
            return new TeamLink("team_link", particle, values.get(LINK_SPACING));
        }

        // A line to one partner half the range away
        @Override
        public int points(ParameterValues values) {
            return (int) Math.ceil(TeamLink.RANGE / 2 / values.get(LINK_SPACING));
        }

        @Override
        public void applyDefaults(ParameterValues values) {
            values.set(TICK_MODE, TickMode.ALWAYS).set(COUNT, 1).set(SPEED, 0.0);
        }
    };

    public final ParticleDesign SHIMMER = new ParticleDesign("shimmer", Material.AMETHYST_CLUSTER, "PARTICLE_DESIGN_PULSE_SHIMMER", DesignVisibility.REWARD,
            ParticleRequirement.anyOf(Unlocks.MINI_WARGEAR_LIGA.get(), Unlocks.WARGEAR_SEASON_PLACEMENT.get()),
            InternalDesigns.PULSE_SPEED, InternalDesigns.PULSE_ROTATION) {
        @Override
        public ParticleElement build(ParameterValues values, ParticleElement particle) {
            return new PulseShimmer(particle, values.get(InternalDesigns.PULSE_SPEED), values.get(InternalDesigns.PULSE_ROTATION));
        }

        @Override
        public int points(ParameterValues values) {
            return 3;
        }

        @Override
        public void applyDefaults(ParameterValues values) {
            values.set(TICK_MODE, TickMode.ALWAYS).set(MOVEMENT, Movement.STANDING_STILL).set(COUNT, 1).set(SPEED, 0.0);
        }
    };

    public final ParticleDesign HEARTBEAT = new ParticleDesign("heartbeat", Material.RED_DYE, "PARTICLE_DESIGN_HEART_BEAT", DesignVisibility.REWARD,
            Unlocks.EGG_HUNT_HALF.get(),
            InternalDesigns.HEART_BEAT_SPEED) {
        @Override
        public ParticleElement build(ParameterValues values, ParticleElement particle) {
            return new HearthBeat(particle, values.get(InternalDesigns.HEART_BEAT_SPEED));
        }

        @Override
        public void applyDefaults(ParameterValues values) {
            values.set(TICK_MODE, TickMode.ALWAYS).set(MOVEMENT, Movement.STANDING_STILL).set(COUNT, 1).set(SPEED, 0.0);
        }
    };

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
        return List.of(BURST, FOOTPRINTS, TEAM_LINK, SHIMMER, HEARTBEAT, EVENT_PARTICIPATION_UNDERWATER_MWG, EGG_HUNT_MEDIUM, EGG_HUNT_HARD, EGG_HUNT_ADVANCED);
    }
}
