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
import de.steamwar.lobby.particle.DrawnWings;
import de.steamwar.lobby.particle.WingDesign;
import de.steamwar.lobby.particle.elements.Circle;
import de.steamwar.lobby.particle.elements.Cloud;
import de.steamwar.lobby.particle.elements.Wing;
import de.steamwar.lobby.particle.elements.custom.YOffset;
import lombok.experimental.UtilityClass;
import org.bukkit.Material;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@UtilityClass
public class Designs {

    // Built on first use, so the design classes never depend on each other's initialisation order
    private Map<String, ParticleDesign> registry;

    public final ParticleDesign SIMPLE = new ParticleDesign("simple", Material.BLAZE_POWDER, "PARTICLE_DESIGN_SIMPLE") {
        @Override
        public ParticleElement build(ParameterValues values, ParticleElement particle) {
            return particle;
        }
    };

    public final DoubleParameter CIRCLE_RADIUS = new DoubleParameter("radius", "PARTICLE_PARAM_RADIUS", 1, 0.2, 3, 0.1);
    public final DoubleParameter CIRCLE_SPEED = new DoubleParameter("circleSpeed", "PARTICLE_PARAM_CIRCLE_SPEED", 1, -20, 20, 0.5);
    public final DoubleParameter CIRCLE_PHASE = new DoubleParameter("phase", "PARTICLE_PARAM_PHASE", 0, 0, 345, 15);
    public final DoubleParameter CIRCLE_RISE = new DoubleParameter("rise", "PARTICLE_PARAM_RISE", 0, 0, 3, 0.1);
    public final DoubleParameter CIRCLE_RISE_SPEED = new DoubleParameter("riseSpeed", "PARTICLE_PARAM_RISE_SPEED", 20, 0, 100, 5);
    public final BooleanParameter CIRCLE_BOUNCE = new BooleanParameter("bounce", "PARTICLE_PARAM_BOUNCE", true);
    public final BooleanParameter CIRCLE_INVERTED = new BooleanParameter("inverted", "PARTICLE_PARAM_INVERTED", false);

    public final ParticleDesign CIRCLE = new ParticleDesign("circle", Material.MAGMA_CREAM, "PARTICLE_DESIGN_CIRCLE",
            CIRCLE_RADIUS, CIRCLE_SPEED, CIRCLE_PHASE, CIRCLE_RISE, CIRCLE_RISE_SPEED, CIRCLE_BOUNCE, CIRCLE_INVERTED) {
        @Override
        public ParticleElement build(ParameterValues values, ParticleElement particle) {
            double rise = values.get(CIRCLE_RISE);
            if (rise > 0) {
                particle = new YOffset(particle, values.get(CIRCLE_RISE_SPEED), 0, rise, values.get(CIRCLE_INVERTED), values.get(CIRCLE_BOUNCE));
            }
            return new Circle(particle, values.get(CIRCLE_RADIUS), values.get(CIRCLE_SPEED), values.get(CIRCLE_PHASE));
        }
    };

    // Images keep their old ids, so saved wings still load; preset and tournament images stay out of the builder
    private final List<ChoiceParameter.Choice<WingShape>> WING_SHAPES = List.of(
            new ChoiceParameter.Choice<>("simple", WingShape.image(WingDesign.SIMPLE, Material.FEATHER), false),
            new ChoiceParameter.Choice<>("complex", WingShape.image(WingDesign.COMPLEX, Material.PHANTOM_MEMBRANE), false),
            new ChoiceParameter.Choice<>("sword", WingShape.image(WingDesign.SWORD, Material.STONE_SWORD), false),
            new ChoiceParameter.Choice<>("bat", WingShape.drawn(DrawnWings.BAT, Material.BAT_SPAWN_EGG), false),
            new ChoiceParameter.Choice<>("butterfly", WingShape.drawn(DrawnWings.BUTTERFLY, Material.PINK_PETALS), false),
            new ChoiceParameter.Choice<>("fairy", WingShape.drawn(DrawnWings.FAIRY, Material.ALLAY_SPAWN_EGG), false),
            // Tournament wing images, unlocked by the placement that earns their reward
            new ChoiceParameter.Choice<>("mwgl", WingShape.image(WingDesign.MWGL, Material.IRON_SWORD), false, Unlocks.MINI_WARGEAR_LIGA_PLACEMENT),
            new ChoiceParameter.Choice<>("sw", WingShape.image(WingDesign.SW, Material.CYAN_CARPET), false, Unlocks.UNDERWATER_MWG_PLACEMENT),
            new ChoiceParameter.Choice<>("wgs", WingShape.image(WingDesign.WGS, Material.DIAMOND_HELMET), false, Unlocks.WARGEAR_SEASON_2022_PLACEMENT),
            new ChoiceParameter.Choice<>("sword_crossed", WingShape.image(WingDesign.SWORD_CROSSED, Material.GOLDEN_SWORD), false, Unlocks.WARGEAR_CLASH_PLACEMENT),
            new ChoiceParameter.Choice<>("eclipse", WingShape.image(WingDesign.ECLIPSE), true),
            new ChoiceParameter.Choice<>("pl", WingShape.image(WingDesign.PL), true),
            new ChoiceParameter.Choice<>("plompa_easter", WingShape.image(WingDesign.PlompaEasterWings), true),
            new ChoiceParameter.Choice<>("ely_e", WingShape.image(WingDesign.ELY_E), true),
            new ChoiceParameter.Choice<>("ely_l", WingShape.image(WingDesign.ELY_L), true),
            new ChoiceParameter.Choice<>("ely_y", WingShape.image(WingDesign.ELY_Y), true),
            new ChoiceParameter.Choice<>("ev", WingShape.image(WingDesign.EV), true)
    );
    public final ChoiceParameter<WingShape> WING_SHAPE = new ChoiceParameter<>("image", "PARTICLE_PARAM_WING_IMAGE", WING_SHAPES.get(0).value(), WING_SHAPES);
    // Points per wing of drawn shapes; it replaces the amount, as every point spawns one particle
    public final IntParameter WING_DETAIL = new IntParameter("detail", "PARTICLE_PARAM_WING_DETAIL", 20, 6, 60);
    public final DoubleParameter WING_SIZE = new DoubleParameter("size", "PARTICLE_PARAM_WING_SIZE", 0.15, 0.05, 0.3, 0.01);

    public enum WingColoring {
        // The whole wing changes colour through the entry's colours over time
        OVER_TIME,
        // The colours run from the spine to the wing tips
        ALONG_WING,
    }

    public final ChoiceParameter<WingColoring> WING_COLORING = ChoiceParameter.ofEnum("coloring", "PARTICLE_PARAM_WING_COLORING", WingColoring.OVER_TIME);
    // Percent of the points shown each tick; fewer makes the wing twinkle and costs less
    public final IntParameter WING_SPARKLE = new IntParameter("sparkle", "PARTICLE_PARAM_WING_SPARKLE", 100, 10, 100);
    public final ChoiceParameter<Wing.Motion> WING_MOTION = ChoiceParameter.ofEnum("motion", "PARTICLE_PARAM_WING_MOTION", Wing.Motion.NONE, motion -> false,
            motion -> motion == Wing.Motion.BEAT_ON_JUMP ? Unlocks.WARGEAR_SEASON_2022.get() : ParticleRequirement.NO_REQUIRMENT);
    // Moving wings need to be redrawn often to look smooth; still ones are fine once a second
    private final int MOVING_WING_INTERVAL = 2;
    private final int STILL_WING_INTERVAL = 20;

    public final ParticleDesign WING = new ParticleDesign("wing", Material.ELYTRA, "PARTICLE_DESIGN_WING", WING_SHAPE, WING_DETAIL, WING_SIZE, WING_COLORING, WING_SPARKLE, WING_MOTION) {
        @Override
        public ParticleElement build(ParameterValues values, ParticleElement particle) {
            WingShape shape = values.get(WING_SHAPE);
            return new Wing(particle, values.get(WING_SIZE), shape.design(values.get(WING_DETAIL)),
                    values.get(WING_COLORING) == WingColoring.ALONG_WING, values.get(WING_SPARKLE), values.get(WING_MOTION));
        }

        @Override
        public boolean redrawsAfterJump(ParameterValues values) {
            return values.get(WING_MOTION) == Wing.Motion.BEAT_ON_JUMP;
        }

        @Override
        public int points(ParameterValues values) {
            int points = values.get(WING_SHAPE).points(values.get(WING_DETAIL));
            return (int) Math.ceil(points * values.get(WING_SPARKLE) / 100.0);
        }

        @Override
        public boolean showsSetting(Parameter<?> parameter, ParameterValues values) {
            return parameter != WING_DETAIL || values.get(WING_SHAPE).isDrawn();
        }

        @Override
        public boolean replacesAmount(ParameterValues values) {
            return values.get(WING_SHAPE).isDrawn();
        }

        @Override
        public void adjust(Parameter<?> changed, ParameterValues values) {
            if (changed != WING_MOTION) return;
            // A beat on jumping is redrawn every tick only while it beats
            boolean moving = values.get(WING_MOTION) == Wing.Motion.FLAP_SLOW || values.get(WING_MOTION) == Wing.Motion.FLAP_FAST;
            int interval = values.get(EntryParameters.INTERVAL);
            if (moving && interval > MOVING_WING_INTERVAL) {
                values.set(EntryParameters.INTERVAL, MOVING_WING_INTERVAL);
            } else if (!moving && interval == MOVING_WING_INTERVAL) {
                values.set(EntryParameters.INTERVAL, STILL_WING_INTERVAL);
            }
        }

        // Image wings spawn a particle on every pixel, so they start sparse, and sit on the back even while gliding
        @Override
        public void applyDefaults(ParameterValues values) {
            values.set(EntryParameters.COUNT, 1)
                    .set(EntryParameters.SPEED, 0.0)
                    .set(EntryParameters.TICK_MODE, EntryParameters.TickMode.ALWAYS)
                    .set(EntryParameters.INTERVAL, STILL_WING_INTERVAL)
                    .set(EntryParameters.PLACEMENT, EntryParameters.Placement.BODY);
        }
    };

    // The wing shape that shows the given image, for presets
    public WingShape wingShape(WingDesign image) {
        return WING_SHAPE.getChoices().stream().map(ChoiceParameter.Choice::value).filter(shape -> shape.shows(image)).findFirst().orElseThrow();
    }

    public final ParticleDesign CLOUD = new ParticleDesign("cloud", Material.WHITE_WOOL, "PARTICLE_DESIGN_CLOUD") {
        @Override
        public ParticleElement build(ParameterValues values, ParticleElement particle) {
            return new Cloud(particle);
        }
    };

    private Map<String, ParticleDesign> registry() {
        if (registry == null) {
            Map<String, ParticleDesign> designs = new LinkedHashMap<>();
            List.of(SIMPLE, CIRCLE, WING, CLOUD).forEach(design -> register(designs, design));
            RewardDesigns.all().forEach(design -> register(designs, design));
            InternalDesigns.all().forEach(design -> register(designs, design));
            registry = designs;
        }
        return registry;
    }

    private void register(Map<String, ParticleDesign> designs, ParticleDesign design) {
        if (designs.put(design.getId(), design) != null) {
            throw new IllegalStateException("Duplicate particle design " + design.getId());
        }
    }

    public ParticleDesign byId(String id) {
        return registry().get(id);
    }

    public List<ParticleDesign> all() {
        return List.copyOf(registry().values());
    }
}
