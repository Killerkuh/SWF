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
import de.steamwar.lobby.particle.WingDesign;
import de.steamwar.lobby.particle.design.Designs;
import de.steamwar.lobby.particle.design.InternalDesigns;
import de.steamwar.lobby.particle.design.ParticleDesign;
import de.steamwar.lobby.particle.design.ParticleType;
import lombok.experimental.UtilityClass;
import org.bukkit.Material;

import java.awt.Color;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static de.steamwar.lobby.particle.design.EntryParameters.*;

// Particles made for specific teams and users
@UtilityClass
public class Presets {

    private final Map<String, ParticlePreset> PRESETS = new LinkedHashMap<>();

    public final ParticlePreset TEAM_34_ECLIPSE = register(new ParticlePreset("team_34_eclipse", Material.ENDER_CHEST, "PARTICLE_EVENT_ENCHANTING", ParticleRequirement.specificTeam(34),
            wing(ParticleType.END_ROD, 0.15, WingDesign.ECLIPSE, 80)));
    public final ParticlePreset TEAM_210_PULSE_1 = register(new ParticlePreset("team_210_pulse_1", Material.GRAY_CANDLE, "PARTICLE_TEAM_PULSE_AURA_2", ParticleRequirement.specificTeam(210),
            pulse(ParticleType.END_ROD, 1)));
    public final ParticlePreset TEAM_210_PULSE_2 = register(new ParticlePreset("team_210_pulse_2", Material.WHITE_CANDLE, "PARTICLE_TEAM_PULSE_AURA_3", ParticleRequirement.specificTeam(210),
            pulse(ParticleType.ENCHANT, 5)));
    public final ParticlePreset TEAM_210_PULSE_LOGO = register(new ParticlePreset("team_210_pulse_logo", Material.ENDER_CHEST, "PARTICLE_TEAM_PULSE_LOGO", ParticleRequirement.specificTeam(210),
            wing(ParticleType.END_ROD, 0.15, WingDesign.PL, 80)));

    public final ParticlePreset PLAYER_9426_AURA = register(new ParticlePreset("player_9426_aura", Material.WHITE_CANDLE, "PARTICLE_PLAYER_HAYLIM_AURA", ParticleRequirement.specificPlayer(9426),
            haylimRing(0, 0.01, false),
            haylimRing(180, 0, true),
            haylimRing(0, 0.01, true),
            haylimRing(180, 0, false)));

    public final ParticlePreset EASTER_PLAYER_1063 = register(new ParticlePreset("easter_player_1063", Material.ENDER_PEARL, "PARTICLE_PLAYER_1063", ParticleRequirement.easterEventSpecificPlayer(1063),
            orbit(0, 0, true),
            orbit(0, 180, false),
            orbit(180, 0, false),
            orbit(180, 180, true)));
    public final ParticlePreset EASTER_PLAYER_10916 = register(new ParticlePreset("easter_player_10916", Material.TORCHFLOWER, "PARTICLE_PLAYER_10916_AURA", ParticleRequirement.easterEventSpecificPlayer(10916),
            redRingTower()));
    public final ParticlePreset EASTER_PLAYER_10697 = register(new ParticlePreset("easter_player_10697", Material.GUNPOWDER, "PARTICLE_PLAYER_10697_AURA", ParticleRequirement.easterEventSpecificPlayer(10697),
            explosion(Visibility.ONLY_SELF, 20),
            explosion(Visibility.ONLY_OTHERS, 2)));
    public final ParticlePreset EASTER_PLAYER_64 = register(new ParticlePreset("easter_player_64", Material.PUFFERFISH_BUCKET, "PARTICLE_PLAYER_64", ParticleRequirement.easterEventSpecificPlayer(64),
            wing(ParticleType.END_ROD, 0.15, WingDesign.PlompaEasterWings, 80)));
    public final ParticlePreset EASTER_TEAM_210_AURA = register(new ParticlePreset("easter_team_210_aura", Material.RED_CANDLE, "PARTICLE_TEAM_PULSE_AURA", ParticleRequirement.easterEventSpecificTeam(210),
            pulse(ParticleType.FLAME, 1)));
    public final ParticlePreset EASTER_TEAM_210_HEART_BEAT = register(new ParticlePreset("easter_team_210_heart_beat", Material.APPLE, "PARTICLE_TEAM_PULSE_HEART_BEAT", ParticleRequirement.easterEventSpecificTeam(210),
            particle(InternalDesigns.HEART_BEAT, ParticleType.FLAME, 0, 0, 1)
                    .with(InternalDesigns.HEART_BEAT_SPEED, 80.0)
                    .with(TICK_MODE, TickMode.ALWAYS)
                    .with(GLIDING, Gliding.NOT_GLIDING)));
    public final ParticlePreset EASTER_PLAYER_153 = register(new ParticlePreset("easter_player_153", Material.OAK_SIGN, "PARTICLE_PLAYER_153", ParticleRequirement.easterEventSpecificPlayer(153),
            dustWing(Color.DARK_GRAY, WingDesign.ELY_E),
            dustWing(Color.GREEN, WingDesign.ELY_L),
            dustWing(Color.GRAY, WingDesign.ELY_Y)));
    public final ParticlePreset EASTER_PLAYER_3266 = register(new ParticlePreset("easter_player_3266", Material.BREAD, "PARTICLE_PLAYER_3266", ParticleRequirement.easterEventSpecificPlayer(3266),
            rainbowRing(0),
            rainbowRing(120),
            rainbowRing(240)));
    public final ParticlePreset EASTER_TEAM_158_WINGS = register(new ParticlePreset("easter_team_158_wings", Material.ENCHANTED_BOOK, "PARTICLE_TEAM_158_1", ParticleRequirement.easterEventSpecificTeam(158),
            wing(ParticleType.CRIT, 0.2, WingDesign.EV, 15)));
    // The red half used to pass dust options to CRIT, which CRIT does not take; it is a plain CRIT now
    public final ParticlePreset EASTER_TEAM_158_RINGS = register(new ParticlePreset("easter_team_158_rings", Material.ENDER_EYE, "PARTICLE_TEAM_158_2", ParticleRequirement.easterEventSpecificTeam(158),
            team158Ring(particle(Designs.CIRCLE, ParticleType.CRIT, 0.01, 0.1, 1), 0),
            team158Ring(particle(Designs.CIRCLE, ParticleType.DUST, 0.01, 0.1, 1).with(COLORS, List.of(Color.BLUE)), 180)));

    private ParticlePreset register(ParticlePreset preset) {
        if (PRESETS.put(preset.getId(), preset) != null) {
            throw new IllegalStateException("Duplicate particle preset " + preset.getId());
        }
        return preset;
    }

    public ParticlePreset byId(String id) {
        return PRESETS.get(id);
    }

    public List<ParticlePreset> all() {
        return List.copyOf(PRESETS.values());
    }

    private ParticleEntry particle(ParticleDesign design, ParticleType type, double spread, double speed, int count) {
        return new ParticleEntry(design)
                .with(PARTICLE, type)
                .with(SPREAD_X, spread)
                .with(SPREAD_Y, spread)
                .with(SPREAD_Z, spread)
                .withUnchecked(SPEED, speed)
                .with(COUNT, count);
    }

    private ParticleEntry wing(ParticleType type, double size, WingDesign image, int interval) {
        return particle(Designs.WING, type, 0, 0, 1)
                .with(Designs.WING_SHAPE, Designs.wingShape(image))
                .with(Designs.WING_SIZE, size)
                .with(TICK_MODE, TickMode.ALWAYS)
                .with(INTERVAL, interval)
                .with(GLIDING, Gliding.NOT_GLIDING)
                .with(PLACEMENT, Placement.WORLD);
    }

    private ParticleEntry dustWing(Color color, WingDesign image) {
        return wing(ParticleType.DUST, 0.15, image, 10)
                .with(COLORS, List.of(color));
    }

    private ParticleEntry pulse(ParticleType type, int count) {
        return particle(InternalDesigns.PULSE_SHIMMER, type, 0, 0, count)
                .with(InternalDesigns.PULSE_SPEED, 80)
                .with(InternalDesigns.PULSE_ROTATION, 2)
                .with(TICK_MODE, TickMode.ALWAYS)
                .with(MOVEMENT, Movement.STANDING_STILL);
    }

    private ParticleEntry haylimRing(double phase, double speed, boolean inverted) {
        return particle(Designs.CIRCLE, ParticleType.ENCHANT, 0, speed, 5)
                .with(Designs.CIRCLE_PHASE, phase)
                .with(Designs.CIRCLE_RISE, 2.0)
                .with(Designs.CIRCLE_RISE_SPEED, 40.0)
                .with(Designs.CIRCLE_BOUNCE, false)
                .with(Designs.CIRCLE_INVERTED, inverted)
                .with(TICK_MODE, TickMode.ALWAYS)
                .with(MOVEMENT, Movement.STANDING_STILL)
                .with(GLIDING, Gliding.NOT_GLIDING);
    }

    private ParticleEntry orbit(double orbitPhase, double phase, boolean inverted) {
        return particle(InternalDesigns.ORBIT, ParticleType.CRIT, 0, 0.01, 1)
                .with(InternalDesigns.ORBIT_RADIUS, 1.5)
                .with(InternalDesigns.ORBIT_SPEED, 1.0)
                .with(InternalDesigns.ORBIT_PHASE, orbitPhase)
                .with(Designs.CIRCLE_RADIUS, 0.5)
                .with(Designs.CIRCLE_SPEED, 4.0)
                .with(Designs.CIRCLE_PHASE, phase)
                .with(Designs.CIRCLE_RISE, 2.0)
                .with(Designs.CIRCLE_RISE_SPEED, 20.0)
                .with(Designs.CIRCLE_BOUNCE, true)
                .with(Designs.CIRCLE_INVERTED, inverted)
                .with(TICK_MODE, TickMode.ALWAYS);
    }

    // Two opposite red rings on each of 19 heights, widening towards the top
    private List<ParticleEntry> redRingTower() {
        double[] radii = {0.5, 0.5, 0.55, 0.55, 0.65, 0.65, 0.7, 0.7, 0.7, 0.75, 0.75, 0.75, 0.8, 0.8, 0.8, 0.85, 0.85, 0.85, 0.9};
        List<ParticleEntry> entries = new ArrayList<>();
        for (int i = 0; i < radii.length; i++) {
            for (double phase : new double[]{0, 180}) {
                entries.add(particle(Designs.CIRCLE, ParticleType.DUST, 0, 0, 1)
                        .with(COLORS, List.of(Color.RED))
                        .with(Designs.CIRCLE_RADIUS, radii[i])
                        .with(Designs.CIRCLE_SPEED, 10.0)
                        .with(Designs.CIRCLE_PHASE, phase)
                        .with(OFFSET_Y, 0.2 + i * 0.1)
                        .with(TICK_MODE, TickMode.ALWAYS)
                        .with(MOVEMENT, Movement.STANDING_STILL));
            }
        }
        return entries;
    }

    private ParticleEntry explosion(Visibility visibility, int interval) {
        return particle(Designs.SIMPLE, ParticleType.EXPLOSION, 0, 0.01, 1)
                .with(TICK_MODE, TickMode.ALWAYS)
                .with(SNEAK, Sneak.SNEAKING)
                .with(VISIBILITY, visibility)
                .with(INTERVAL, interval);
    }

    private ParticleEntry rainbowRing(double phase) {
        return particle(Designs.CIRCLE, ParticleType.DUST, 0.01, 0.01, 5)
                .with(COLORS, List.of(Color.CYAN, Color.BLUE, Color.MAGENTA.darker(), Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN))
                .with(Designs.CIRCLE_RADIUS, 0.7)
                .with(Designs.CIRCLE_SPEED, 0.5)
                .with(Designs.CIRCLE_PHASE, phase)
                .with(OFFSET_Y, 0.6)
                .with(TICK_MODE, TickMode.ALWAYS)
                .with(GLIDING, Gliding.NOT_GLIDING);
    }

    private ParticleEntry team158Ring(ParticleEntry entry, double phase) {
        return entry
                .with(Designs.CIRCLE_RADIUS, 0.7)
                .with(Designs.CIRCLE_SPEED, 1.0)
                .with(Designs.CIRCLE_PHASE, phase)
                .with(Designs.CIRCLE_RISE, 2.0)
                .with(Designs.CIRCLE_RISE_SPEED, 40.0)
                .with(Designs.CIRCLE_BOUNCE, false)
                .with(Designs.CIRCLE_INVERTED, false)
                .with(TICK_MODE, TickMode.ALWAYS)
                .with(GLIDING, Gliding.NOT_GLIDING);
    }
}
