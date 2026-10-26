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

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.steamwar.lobby.particle.design.EntryParameters;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class ParticleSlot implements ParticleSet {

    public static final int VERSION = 1;
    private static final int MAX_NAME_LENGTH = 32;

    private String name;
    // Null means the icon of the first entry's particle type
    private Material icon;
    private final List<ParticleEntry> entries = new ArrayList<>();

    public ParticleSlot(String name) {
        this.name = name;
    }

    public Material getDisplayIcon() {
        if (icon != null) {
            return icon;
        }
        if (entries.isEmpty()) {
            return Material.FIREWORK_STAR;
        }
        return entries.get(0).getValues().get(EntryParameters.PARTICLE).getIcon();
    }

    public double cost() {
        return entries.stream().mapToDouble(ParticleEntry::cost).sum();
    }

    public void setName(String name) {
        this.name = name.length() > MAX_NAME_LENGTH ? name.substring(0, MAX_NAME_LENGTH) : name;
    }

    public JsonObject toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("version", VERSION);
        json.addProperty("name", name);
        if (icon != null) {
            json.addProperty("icon", icon.name());
        }
        JsonArray array = new JsonArray();
        entries.forEach(entry -> array.add(entry.toJson()));
        json.add("entries", array);
        return json;
    }

    public static ParticleSlot fromJson(JsonObject json, String defaultName) {
        JsonElement name = json.get("name");
        ParticleSlot slot = new ParticleSlot(defaultName);
        if (name != null && name.isJsonPrimitive()) {
            slot.setName(name.getAsString());
        }

        JsonElement icon = json.get("icon");
        if (icon != null && icon.isJsonPrimitive()) {
            Material material = Material.matchMaterial(icon.getAsString());
            if (material != null && material.isItem()) {
                slot.icon = material;
            }
        }

        JsonElement entries = json.get("entries");
        if (entries != null && entries.isJsonArray()) {
            for (JsonElement element : entries.getAsJsonArray()) {
                if (slot.entries.size() >= ParticleSlots.MAX_ENTRIES) break;
                if (!element.isJsonObject()) continue;
                ParticleEntry entry = ParticleEntry.fromJson(element.getAsJsonObject());
                if (entry != null) {
                    slot.entries.add(entry);
                }
            }
        }
        return slot;
    }
}
