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

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.Particle;

// Particles that need extra data (BLOCK, ITEM, VIBRATION, DUST_COLOR_TRANSITION) or disturb other players are left out
@AllArgsConstructor
@Getter
public enum ParticleType {

    DUST(Material.REDSTONE, Particle.DUST, true),
    FLAME(Material.FLINT_AND_STEEL, Particle.FLAME, true),
    SOUL(Material.ZOMBIE_HEAD, Particle.SOUL, true),
    SMOKE(Material.COBWEB, Particle.SMOKE, true),
    LARGE_SMOKE(Material.GRAY_WOOL, Particle.LARGE_SMOKE, true),
    CAMPFIRE_COSY_SMOKE(Material.CAMPFIRE, Particle.CAMPFIRE_COSY_SMOKE, true),
    CLOUD(Material.WHITE_WOOL, Particle.CLOUD, true),
    SNEEZE(Material.SLIME_BLOCK, Particle.SNEEZE, true),
    DRIPPING_LAVA(Material.LAVA_BUCKET, Particle.DRIPPING_LAVA, true),
    DRIPPING_WATER(Material.WATER_BUCKET, Particle.DRIPPING_WATER, true),
    DRIPPING_HONEY(Material.HONEY_BOTTLE, Particle.DRIPPING_HONEY, true),
    FALLING_HONEY(Material.HONEY_BLOCK, Particle.FALLING_HONEY, true),
    FALLING_NECTAR(Material.HONEYCOMB, Particle.FALLING_NECTAR, true),
    FALLING_SPORE_BLOSSOM(Material.SPORE_BLOSSOM, Particle.FALLING_SPORE_BLOSSOM, true),
    FALLING_OBSIDIAN_TEAR(Material.CRYING_OBSIDIAN, Particle.FALLING_OBSIDIAN_TEAR, true),
    RAIN(Material.CYAN_DYE, Particle.RAIN, true),
    UNDERWATER(Material.PRISMARINE_SHARD, Particle.UNDERWATER, true),
    BUBBLE_POP(Material.TUBE_CORAL, Particle.BUBBLE_POP, true),
    DOLPHIN(Material.BLUE_DYE, Particle.DOLPHIN, true),
    NAUTILUS(Material.NAUTILUS_SHELL, Particle.NAUTILUS, true),
    SQUID_INK(Material.INK_SAC, Particle.SQUID_INK, true),
    GLOW_SQUID_INK(Material.GLOW_INK_SAC, Particle.GLOW_SQUID_INK, true),
    SNOWFLAKE(Material.SNOWBALL, Particle.SNOWFLAKE, true),
    ITEM_SNOWBALL(Material.SNOW_BLOCK, Particle.ITEM_SNOWBALL, true),
    ITEM_SLIME(Material.SLIME_BALL, Particle.ITEM_SLIME, true),
    HEART(Material.RED_DYE, Particle.HEART, true),
    NOTE(Material.NOTE_BLOCK, Particle.NOTE, true),
    ANGRY_VILLAGER(Material.REDSTONE_BLOCK, Particle.ANGRY_VILLAGER, true),
    DAMAGE_INDICATOR(Material.SPIDER_EYE, Particle.DAMAGE_INDICATOR, true),
    CRIT(Material.CAULDRON, Particle.CRIT, true),
    ENCHANTED_HIT(Material.GLOWSTONE_DUST, Particle.ENCHANTED_HIT, true),
    ENCHANT(Material.ENCHANTING_TABLE, Particle.ENCHANT, true),
    WITCH(Material.EXPERIENCE_BOTTLE, Particle.WITCH, true),
    END_ROD(Material.END_ROD, Particle.END_ROD, true),
    DRAGON_BREATH(Material.DRAGON_BREATH, Particle.DRAGON_BREATH, true),
    FIREWORK(Material.FIRE_CHARGE, Particle.FIREWORK, true),
    TOTEM_OF_UNDYING(Material.TOTEM_OF_UNDYING, Particle.TOTEM_OF_UNDYING, true),
    RAID_OMEN(Material.FIREWORK_STAR, Particle.RAID_OMEN, true),
    EXPLOSION(Material.TNT, Particle.EXPLOSION, false),
    ;

    private final Material icon;
    private final Particle particle;
    private final boolean buildable;

    public String getNameKey() {
        return "PARTICLE_TYPE_" + name();
    }

    public boolean isDust() {
        return particle == Particle.DUST;
    }
}
