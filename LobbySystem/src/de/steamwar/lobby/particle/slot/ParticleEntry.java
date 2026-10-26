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

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.steamwar.lobby.particle.Gradient;
import de.steamwar.lobby.particle.ParticleElement;
import de.steamwar.lobby.particle.ParticleTickData;
import de.steamwar.lobby.particle.UnlockContext;
import de.steamwar.lobby.particle.design.*;
import de.steamwar.lobby.particle.elements.*;
import de.steamwar.lobby.particle.elements.touch.AfterJump;
import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.data.BlockData;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

import static de.steamwar.lobby.particle.design.EntryParameters.*;

@Getter
public class ParticleEntry {

    private final ParticleDesign design;
    private final ParameterValues values;

    public ParticleEntry(ParticleDesign design, ParameterValues values) {
        this.design = design;
        this.values = values;
    }

    // A new entry with the design's default conditions and timing
    public ParticleEntry(ParticleDesign design) {
        this(design, new ParameterValues());
        design.applyDefaults(values);
    }

    public <T> ParticleEntry with(Parameter<T> parameter, T value) {
        values.set(parameter, value);
        return this;
    }

    // For presets that go beyond what the builder allows
    public <T> ParticleEntry withUnchecked(Parameter<T> parameter, T value) {
        values.setUnchecked(parameter, value);
        return this;
    }

    public List<Parameter<?>> getParameters() {
        return parametersOf(design);
    }

    private static List<Parameter<?>> parametersOf(ParticleDesign design) {
        List<Parameter<?>> parameters = new ArrayList<>(EntryParameters.ALL);
        parameters.addAll(design.getParameters());
        return parameters;
    }

    public ParticleElement build() {
        ParticleElement element;
        if (design.usesEntryParticle()) {
            element = design.build(values, withOffset(particle()));
        } else {
            element = withOffset(design.build(values, null));
        }

        if (values.get(PLACEMENT) == Placement.BODY) {
            element = new BodyRelative(element);
        }
        element = values.get(MOVEMENT).wrap(element);
        element = values.get(GLIDING).wrap(element);
        element = values.get(GROUND).wrap(element);
        element = values.get(SNEAK).wrap(element);
        element = values.get(VISIBILITY).wrap(element);

        int interval = values.get(INTERVAL);
        if (interval > 1 && design.absorbsTouch(values.get(TOUCH))) {
            // The jump beat needs every tick to look smooth; outside of it the usual interval applies, and the
            // extra redraws are not counted towards the budget
            element = new AfterJump(element, new Delayed(element, interval), Wing.JUMP_BEAT_TICKS);
        } else if (interval > 1) {
            element = new Delayed(element, interval);
        }
        if (values.get(TICK_MODE) == TickMode.ALWAYS) {
            element = new Always(element);
        }
        return element;
    }

    private ParticleElement particle() {
        ParticleType type = values.get(PARTICLE);
        float spreadX = values.get(SPREAD_X).floatValue();
        float spreadY = values.get(SPREAD_Y).floatValue();
        float spreadZ = values.get(SPREAD_Z).floatValue();
        double speed = values.get(SPEED);
        int count = amount();

        List<Color> colors = values.get(COLORS);
        Gradient gradient = colors.isEmpty() ? null : new Gradient(colors.toArray(new Color[0]));
        Material block = values.get(BLOCK);
        BiFunction<ParticleTickData, Location, Object> data = switch (type.getData()) {
            // Dust keeps its own element below, so presets look exactly as before
            case NONE, DUST -> null;
            case COLOR -> (tick, location) -> DataParticle.color(gradient, tick);
            case COLOR_TRANSITION -> (tick, location) -> new Particle.DustTransition(
                    colors.isEmpty() ? DataParticle.color(null, tick) : bukkitColor(colors.get(0)),
                    colors.size() < 2 ? DataParticle.color(null, tick) : bukkitColor(colors.get(1)),
                    1);
            case BLOCK -> {
                BlockData blockData = block.createBlockData();
                yield (tick, location) -> blockData;
            }
            case ITEM -> {
                ItemStack item = new ItemStack(block);
                yield (tick, location) -> item;
            }
            case TRAIL -> {
                int duration = values.get(TRAIL_DURATION);
                Vector target = new Vector(values.get(TRAIL_TARGET_X), values.get(TRAIL_TARGET_Y), values.get(TRAIL_TARGET_Z));
                // The target follows the body like offsets do when the entry is placed relative to it
                yield (tick, location) -> new Particle.Trail(
                        location.clone().add(tick.getFrame() == null ? target : tick.getFrame().local(target.getX(), target.getY(), target.getZ())),
                        DataParticle.color(gradient, tick), duration);
            }
            case ZERO_INT -> (tick, location) -> 0;
            case ZERO_FLOAT -> (tick, location) -> 0f;
        };

        if (type.isDust()) {
            return new DustParticle(type.getParticle(), spreadX, spreadY, spreadZ, speed, count, gradient);
        }
        if (data != null) {
            return new DataParticle(type.getParticle(), spreadX, spreadY, spreadZ, speed, count, data);
        }
        return new SimpleParticle(type.getParticle(), spreadX, spreadY, spreadZ, speed, count);
    }

    private static org.bukkit.Color bukkitColor(Color color) {
        return org.bukkit.Color.fromRGB(color.getRed(), color.getGreen(), color.getBlue());
    }

    private ParticleElement withOffset(ParticleElement element) {
        double offsetX = values.get(OFFSET_X);
        double offsetY = values.get(OFFSET_Y);
        double offsetZ = values.get(OFFSET_Z);
        if (offsetX == 0 && offsetY == 0 && offsetZ == 0) {
            return element;
        }
        return new LocationMutator(element, offsetX, offsetY, offsetZ);
    }

    // The entry's touch with its placement and visibility, or null; touches ignore conditions and timing
    public ParticleElement buildTouch() {
        if (design.absorbsTouch(values.get(TOUCH))) {
            return null;
        }
        ParticleElement touch = values.get(TOUCH).element().get();
        if (touch == null) {
            return null;
        }
        if (values.get(PLACEMENT) == Placement.BODY) {
            touch = new BodyRelative(touch);
        }
        return new Always(values.get(VISIBILITY).wrap(touch));
    }

    // Shown only when the design, its chosen options, the touch and, for designs that use it, the particle type are unlocked
    @SuppressWarnings("unchecked")
    public boolean isUnlocked(UnlockContext context) {
        if (!design.getRequirement().test(context)) {
            return false;
        }
        if (!TOUCH.requirement(values.get(TOUCH)).test(context)) {
            return false;
        }
        for (Parameter<?> parameter : design.getParameters()) {
            if (parameter instanceof ChoiceParameter<?> choice && !((ChoiceParameter<Object>) choice).requirement(values.get(choice)).test(context)) {
                return false;
            }
        }
        return !design.usesEntryParticle() || PARTICLE.requirement(values.get(PARTICLE)).test(context);
    }

    // Particles each point spawns; designs that set their own point count replace the amount with 1
    private int amount() {
        return design.replacesAmount(values) ? 1 : values.get(COUNT);
    }

    // Particle positions spawned per tick, used for the slot budget
    public double cost() {
        double perTick = design.usesEntryParticle() ? (double) design.points(values) * amount() : design.points(values);
        int touchPoints = design.absorbsTouch(values.get(TOUCH)) ? 0 : values.get(TOUCH).points();
        return perTick / values.get(INTERVAL) + touchPoints;
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("design", design.getId());
        json.add("values", values.toJson(getParameters()));
        return json;
    }

    // Returns null for entries that cannot be loaded from player storage
    public static ParticleEntry fromJson(JsonObject json) {
        JsonElement designId = json.get("design");
        if (designId == null || !designId.isJsonPrimitive()) {
            return null;
        }
        ParticleDesign design = Designs.byId(designId.getAsString());
        if (design == null || design.getVisibility() == DesignVisibility.INTERNAL) {
            return null;
        }
        JsonElement values = json.get("values");
        JsonObject valuesJson = values != null && values.isJsonObject() ? values.getAsJsonObject() : new JsonObject();
        return new ParticleEntry(design, ParameterValues.fromJson(valuesJson, parametersOf(design)));
    }
}
