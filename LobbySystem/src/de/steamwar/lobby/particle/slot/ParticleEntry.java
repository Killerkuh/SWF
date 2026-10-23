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
import de.steamwar.lobby.particle.design.*;
import de.steamwar.lobby.particle.elements.*;
import lombok.Getter;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import static de.steamwar.lobby.particle.design.EntryParameters.*;

@Getter
public class ParticleEntry {

    private final ParticleDesign design;
    private final ParameterValues values;

    public ParticleEntry(ParticleDesign design, ParameterValues values) {
        this.design = design;
        this.values = values;
    }

    public ParticleEntry(ParticleDesign design) {
        this(design, new ParameterValues());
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
        ParticleType type = values.get(PARTICLE);
        float spreadX = values.get(SPREAD_X).floatValue();
        float spreadY = values.get(SPREAD_Y).floatValue();
        float spreadZ = values.get(SPREAD_Z).floatValue();
        double speed = values.get(SPEED);
        int count = values.get(COUNT);

        ParticleElement element;
        if (type.isDust()) {
            List<Color> colors = values.get(COLORS);
            Gradient gradient = colors.isEmpty() ? null : new Gradient(colors.toArray(new Color[0]));
            element = new DustParticle(type.getParticle(), spreadX, spreadY, spreadZ, speed, count, gradient);
        } else {
            element = new SimpleParticle(type.getParticle(), spreadX, spreadY, spreadZ, speed, count);
        }

        double offsetX = values.get(OFFSET_X);
        double offsetY = values.get(OFFSET_Y);
        double offsetZ = values.get(OFFSET_Z);
        if (offsetX != 0 || offsetY != 0 || offsetZ != 0) {
            element = new LocationMutator(element, offsetX, offsetY, offsetZ);
        }

        element = design.build(values, element);
        element = values.get(MOVEMENT).wrap(element);
        element = values.get(GLIDING).wrap(element);
        element = values.get(GROUND).wrap(element);
        element = values.get(SNEAK).wrap(element);
        element = values.get(VISIBILITY).wrap(element);

        int interval = values.get(INTERVAL);
        if (interval > 1) {
            element = new Delayed(element, interval);
        }
        if (values.get(TICK_MODE) == TickMode.ALWAYS) {
            element = new Always(element);
        }
        return element;
    }

    // Particles spawned per tick, used for the slot budget
    public double cost() {
        return (double) design.points(values) * values.get(COUNT) / values.get(INTERVAL);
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
