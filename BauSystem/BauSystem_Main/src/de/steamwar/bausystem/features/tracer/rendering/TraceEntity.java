/*
 *   This file is a part of the SteamWar software.
 *
 *   Copyright (C) 2025 SteamWar.de-Serverteam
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

package de.steamwar.bausystem.features.tracer.rendering;

import de.steamwar.bausystem.BauSystem;
import de.steamwar.bausystem.configplayer.Config;
import de.steamwar.bausystem.features.tracer.TNTPoint;
import de.steamwar.bausystem.features.tracer.Trace;
import de.steamwar.bausystem.features.tracer.TraceManager;
import de.steamwar.entity.RBlockDisplay;
import de.steamwar.entity.REntityAction;
import de.steamwar.entity.REntityServer;
import de.steamwar.entity.RInteraction;
import lombok.Getter;
import net.md_5.bungee.api.chat.ClickEvent;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yapion.hierarchy.types.YAPIONValue;

import java.util.List;
import java.util.stream.Collectors;

import static de.steamwar.bausystem.features.util.TNTClickListener.TNT_CLICK_DETAILS;

/**
 * Wrapper for the rendering of a record bundle
 */
public class TraceEntity extends RBlockDisplay {

    private static final float TNT_VISUAL_SCALE = 0.98F;
    private static final float TNT_VISUAL_OFFSET = -TNT_VISUAL_SCALE / 2.0F;
    private static final Transformation TNT_VISUAL_TRANSFORM = new Transformation(
            new Vector3f(TNT_VISUAL_OFFSET, 0.0F, TNT_VISUAL_OFFSET),
            new Quaternionf(0, 0, 0, 1),
            new Vector3f(TNT_VISUAL_SCALE, TNT_VISUAL_SCALE, TNT_VISUAL_SCALE),
            new Quaternionf(0, 0, 0, 1)
    );

    /**
     * The records represented by this REntity
     */
    @Getter
    private final List<TNTPoint> records;

    /**
     * A string of all unique tnt records
     */
    private final String uniqueTntIdsString;

    private final Trace trace;
    private final RInteraction hitbox;

    public TraceEntity(REntityServer server, Location location, boolean isExplosion, List<TNTPoint> records, Trace trace) {
        super(server, location);
        Material material = isExplosion ? Material.RED_STAINED_GLASS : Material.TNT;
        this.records = records;
        this.trace = trace;
        uniqueTntIdsString = records.stream().map(TNTPoint::getTntId).distinct().map(Object::toString).collect(Collectors.joining(" "));
        hitbox = new RInteraction(server, location);
        hitbox.setInteractionHeight(TNT_VISUAL_SCALE);
        hitbox.setInteractionWidth(TNT_VISUAL_SCALE);
        hitbox.setCallback((player, action) -> {
            if (action == REntityAction.INTERACT) {
                printIntoChat(player);
            }
        });
        setTransform(TNT_VISUAL_TRANSFORM);
        setBlock(material.createBlockData());

    }

    @Override
    public void die() {
        hitbox.die();
        super.die();
    }

    /**
     * Message for printing the data contained in this wrapper into player chat
     *
     * @param player the player the message should be printed for
     */
    public void printIntoChat(Player player) {
        if (!Config.getInstance().get(player).getOrSetDefault(TNT_CLICK_DETAILS, new YAPIONValue<>(true)).asBoolean().orElse(true)) {
            return;
        }
        TNTPoint representative = records.get(0);

        BauSystem.MESSAGE.sendPrefixless("TNT_CLICK_HEADER", player);
        BauSystem.MESSAGE.sendPrefixless("TNT_CLICK_FUSE_TIME", player, representative.getFuse());
        BauSystem.MESSAGE.sendPrefixless("TNT_CLICK_POSITION_X", player, representative.getLocation().getX() + "");
        BauSystem.MESSAGE.sendPrefixless("TNT_CLICK_POSITION_Y", player, representative.getLocation().getY() + "");
        BauSystem.MESSAGE.sendPrefixless("TNT_CLICK_POSITION_Z", player, representative.getLocation().getZ() + "");
        BauSystem.MESSAGE.sendPrefixless("TNT_CLICK_VELOCITY_X", player, representative.getVelocity().getX() + "");
        BauSystem.MESSAGE.sendPrefixless("TNT_CLICK_VELOCITY_Y", player, representative.getVelocity().getY() + "");
        BauSystem.MESSAGE.sendPrefixless("TNT_CLICK_VELOCITY_Z", player, representative.getVelocity().getZ() + "");
        BauSystem.MESSAGE.sendPrefixless("TNT_CLICK_ISOLATE", player, BauSystem.MESSAGE.parse("TRACE_MESSAGE_CLICK_ISOLATE", player), new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/trace isolate " + TraceManager.instance.getId(trace) + " " + uniqueTntIdsString));
    }
}
