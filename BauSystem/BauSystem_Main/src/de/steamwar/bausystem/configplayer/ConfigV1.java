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

package de.steamwar.bausystem.configplayer;

import de.steamwar.bausystem.config.VersionedConfig;
import de.steamwar.bausystem.config.legacy.YapionReader;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The legacy config that was stored in the YAPION format.
 */
@Getter
@Setter
public class ConfigV1 implements VersionedConfig {

    public static final int VERSION = 1;

    @Setter(AccessLevel.NONE)
    protected int version = VERSION;

    /**
     * BauGui item id to inventory slot
     */
    protected Map<Integer, Integer> bauGui = new HashMap<>();
    protected int bauGuiSize = 45;

    /**
     * Minecraft version to the hotbar serialized by YAPION, read with {@link YapionReader}.
     * Use {@link de.steamwar.bausystem.config.legacy.YapionItemDeserializer} to get the items.
     */
    protected Map<Integer, List<?>> hotbars = new HashMap<>();

    protected boolean nightVision = false;
    protected boolean tntClickDetails = true;
    protected boolean detonatorAutostart = false;
    protected boolean inventoryFill = false;
    protected boolean rayVisualizer = false;
    protected boolean smartPlace = false;
    protected boolean blockCounter = false;
    protected boolean depthMessage = true;

    public static ConfigV1 parse(String yapion) {
        Map<String, Object> object = YapionReader.parse(yapion);
        ConfigV1 config = new ConfigV1();
        config.version = (Integer) object.get("@version");

        if (object.get("baugui") instanceof Map<?, ?> bauGui) {
            bauGui.forEach((key, value) -> {
                if (key.equals("size")) {
                    config.bauGuiSize = (Integer) value;
                } else {
                    config.bauGui.put(Integer.parseInt((String) key), (Integer) value);
                }
            });
        }

        object.forEach((key, value) -> {
            if (!(value instanceof List<?> hotbar)) return;
            if (key.equals("hotbar")) {
                // Hotbars were stored without version prior to 1.19
                config.hotbars.putIfAbsent(19, hotbar);
            } else if (key.startsWith("hotbar-")) {
                config.hotbars.put(Integer.parseInt(key.substring("hotbar-".length())), hotbar);
            }
        });

        config.nightVision = getBoolean(object, "nightvision", config.nightVision);
        config.tntClickDetails = getBoolean(object, "tnt_click_details", config.tntClickDetails);
        config.detonatorAutostart = getBoolean(object, "detonator-autostart", config.detonatorAutostart);
        config.inventoryFill = getBoolean(object, "inventoryfill", config.inventoryFill);
        config.rayVisualizer = getBoolean(object, "rayvisualizer", config.rayVisualizer);
        config.smartPlace = getBoolean(object, "smartPlace", config.smartPlace);
        config.blockCounter = getBoolean(object, "blockCounter", config.blockCounter);
        config.depthMessage = getBoolean(object, "depth_message", config.depthMessage);
        return config;
    }

    private static boolean getBoolean(Map<String, Object> object, String key, boolean defaultValue) {
        return object.get(key) instanceof Boolean value ? value : defaultValue;
    }
}
