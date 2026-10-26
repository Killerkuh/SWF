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

import de.steamwar.lobby.particle.ParticleRequirement;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.bukkit.Material;
import org.bukkit.Particle;

// Left out: ELDER_GUARDIAN, FLASH and the explosion/gust emitters cover other players' screens,
// BUBBLE, BUBBLE_COLUMN_UP and CURRENT_DOWN only show under water, VIBRATION needs a block or entity to fly to.
// Not buildable: particles a block or more in size or rising for seconds, which wall in players once a design
// spawns many of them (a wing spawns over a hundred); presets may still use them.
@AllArgsConstructor
@Getter
public enum ParticleType {

    DUST(Material.REDSTONE, Particle.DUST, Data.DUST, true),
    DUST_COLOR_TRANSITION(Material.REDSTONE_TORCH, Particle.DUST_COLOR_TRANSITION, Data.COLOR_TRANSITION, true),
    ENTITY_EFFECT(Material.BREWING_STAND, Particle.ENTITY_EFFECT, Data.COLOR, true),
    TINTED_LEAVES(Material.OAK_LEAVES, Particle.TINTED_LEAVES, Data.COLOR, true),
    BLOCK(Material.STONE, Particle.BLOCK, Data.BLOCK, true),
    BLOCK_CRUMBLE(Material.CRACKED_STONE_BRICKS, Particle.BLOCK_CRUMBLE, Data.BLOCK, true),
    BLOCK_MARKER(Material.GLASS, Particle.BLOCK_MARKER, Data.BLOCK, false),
    DUST_PILLAR(Material.MUD, Particle.DUST_PILLAR, Data.BLOCK, false),
    FALLING_DUST(Material.SAND, Particle.FALLING_DUST, Data.BLOCK, true),
    ITEM(Material.ITEM_FRAME, Particle.ITEM, Data.ITEM, true),
    TRAIL(Material.LEAD, Particle.TRAIL, Data.TRAIL, true),

    FLAME(Material.FLINT_AND_STEEL, Particle.FLAME, Data.NONE, true),
    SMALL_FLAME(Material.TORCH, Particle.SMALL_FLAME, Data.NONE, true),
    SOUL_FIRE_FLAME(Material.SOUL_TORCH, Particle.SOUL_FIRE_FLAME, Data.NONE, true),
    SOUL(Material.ZOMBIE_HEAD, Particle.SOUL, Data.NONE, true),
    LAVA(Material.MAGMA_CREAM, Particle.LAVA, Data.NONE, true),
    SMOKE(Material.COBWEB, Particle.SMOKE, Data.NONE, true),
    LARGE_SMOKE(Material.GRAY_WOOL, Particle.LARGE_SMOKE, Data.NONE, false),
    WHITE_SMOKE(Material.LIGHT_GRAY_DYE, Particle.WHITE_SMOKE, Data.NONE, true),
    CAMPFIRE_COSY_SMOKE(Material.CAMPFIRE, Particle.CAMPFIRE_COSY_SMOKE, Data.NONE, true),
    CAMPFIRE_SIGNAL_SMOKE(Material.HAY_BLOCK, Particle.CAMPFIRE_SIGNAL_SMOKE, Data.NONE, false),
    ASH(Material.BASALT, Particle.ASH, Data.NONE, true),
    WHITE_ASH(Material.BONE_MEAL, Particle.WHITE_ASH, Data.NONE, true),
    POOF(Material.WHITE_DYE, Particle.POOF, Data.NONE, true),
    CLOUD(Material.WHITE_WOOL, Particle.CLOUD, Data.NONE, true),
    SNEEZE(Material.SLIME_BLOCK, Particle.SNEEZE, Data.NONE, true),
    SPIT(Material.LLAMA_SPAWN_EGG, Particle.SPIT, Data.NONE, true),
    EXPLOSION(Material.TNT, Particle.EXPLOSION, Data.NONE, false),
    SONIC_BOOM(Material.ECHO_SHARD, Particle.SONIC_BOOM, Data.NONE, false),
    SWEEP_ATTACK(Material.IRON_SWORD, Particle.SWEEP_ATTACK, Data.NONE, false),
    GUST(Material.WIND_CHARGE, Particle.GUST, Data.NONE, false),
    SMALL_GUST(Material.BREEZE_ROD, Particle.SMALL_GUST, Data.NONE, false),

    DRIPPING_WATER(Material.WATER_BUCKET, Particle.DRIPPING_WATER, Data.NONE, true),
    FALLING_WATER(Material.LIGHT_BLUE_DYE, Particle.FALLING_WATER, Data.NONE, true),
    DRIPPING_LAVA(Material.LAVA_BUCKET, Particle.DRIPPING_LAVA, Data.NONE, true),
    FALLING_LAVA(Material.ORANGE_DYE, Particle.FALLING_LAVA, Data.NONE, true),
    LANDING_LAVA(Material.FIRE_CORAL, Particle.LANDING_LAVA, Data.NONE, true),
    DRIPPING_HONEY(Material.HONEY_BOTTLE, Particle.DRIPPING_HONEY, Data.NONE, true),
    FALLING_HONEY(Material.HONEY_BLOCK, Particle.FALLING_HONEY, Data.NONE, true),
    LANDING_HONEY(Material.HONEYCOMB_BLOCK, Particle.LANDING_HONEY, Data.NONE, true),
    FALLING_NECTAR(Material.HONEYCOMB, Particle.FALLING_NECTAR, Data.NONE, true),
    DRIPPING_OBSIDIAN_TEAR(Material.OBSIDIAN, Particle.DRIPPING_OBSIDIAN_TEAR, Data.NONE, true),
    FALLING_OBSIDIAN_TEAR(Material.CRYING_OBSIDIAN, Particle.FALLING_OBSIDIAN_TEAR, Data.NONE, true),
    LANDING_OBSIDIAN_TEAR(Material.RESPAWN_ANCHOR, Particle.LANDING_OBSIDIAN_TEAR, Data.NONE, true),
    DRIPPING_DRIPSTONE_WATER(Material.DRIPSTONE_BLOCK, Particle.DRIPPING_DRIPSTONE_WATER, Data.NONE, true),
    FALLING_DRIPSTONE_WATER(Material.BLUE_ICE, Particle.FALLING_DRIPSTONE_WATER, Data.NONE, true),
    DRIPPING_DRIPSTONE_LAVA(Material.POINTED_DRIPSTONE, Particle.DRIPPING_DRIPSTONE_LAVA, Data.NONE, true),
    FALLING_DRIPSTONE_LAVA(Material.MAGMA_BLOCK, Particle.FALLING_DRIPSTONE_LAVA, Data.NONE, true),
    RAIN(Material.CYAN_DYE, Particle.RAIN, Data.NONE, true),
    SPLASH(Material.KELP, Particle.SPLASH, Data.NONE, true),
    FISHING(Material.FISHING_ROD, Particle.FISHING, Data.NONE, true),
    UNDERWATER(Material.PRISMARINE_SHARD, Particle.UNDERWATER, Data.NONE, true),
    BUBBLE_POP(Material.TUBE_CORAL, Particle.BUBBLE_POP, Data.NONE, true),
    DOLPHIN(Material.BLUE_DYE, Particle.DOLPHIN, Data.NONE, true),
    NAUTILUS(Material.NAUTILUS_SHELL, Particle.NAUTILUS, Data.NONE, true),
    SQUID_INK(Material.INK_SAC, Particle.SQUID_INK, Data.NONE, true),
    GLOW_SQUID_INK(Material.GLOW_INK_SAC, Particle.GLOW_SQUID_INK, Data.NONE, true),
    GLOW(Material.GLOW_BERRIES, Particle.GLOW, Data.NONE, true),

    FALLING_SPORE_BLOSSOM(Material.SPORE_BLOSSOM, Particle.FALLING_SPORE_BLOSSOM, Data.NONE, true),
    SPORE_BLOSSOM_AIR(Material.PINK_PETALS, Particle.SPORE_BLOSSOM_AIR, Data.NONE, true),
    CHERRY_LEAVES(Material.CHERRY_LEAVES, Particle.CHERRY_LEAVES, Data.NONE, true),
    PALE_OAK_LEAVES(Material.PALE_OAK_LEAVES, Particle.PALE_OAK_LEAVES, Data.NONE, true),
    CRIMSON_SPORE(Material.CRIMSON_FUNGUS, Particle.CRIMSON_SPORE, Data.NONE, true),
    WARPED_SPORE(Material.WARPED_FUNGUS, Particle.WARPED_SPORE, Data.NONE, true),
    MYCELIUM(Material.MYCELIUM, Particle.MYCELIUM, Data.NONE, true),
    COMPOSTER(Material.COMPOSTER, Particle.COMPOSTER, Data.NONE, true),
    FIREFLY(Material.FIREFLY_BUSH, Particle.FIREFLY, Data.NONE, true),
    SNOWFLAKE(Material.SNOWBALL, Particle.SNOWFLAKE, Data.NONE, true),
    ITEM_SNOWBALL(Material.SNOW_BLOCK, Particle.ITEM_SNOWBALL, Data.NONE, true),
    ITEM_SLIME(Material.SLIME_BALL, Particle.ITEM_SLIME, Data.NONE, true),
    ITEM_COBWEB(Material.STRING, Particle.ITEM_COBWEB, Data.NONE, true),
    EGG_CRACK(Material.TURTLE_EGG, Particle.EGG_CRACK, Data.NONE, true),
    DUST_PLUME(Material.SUSPICIOUS_SAND, Particle.DUST_PLUME, Data.NONE, true),
    INFESTED(Material.INFESTED_STONE, Particle.INFESTED, Data.NONE, true),

    HEART(Material.RED_DYE, Particle.HEART, Data.NONE, true),
    NOTE(Material.NOTE_BLOCK, Particle.NOTE, Data.NONE, true),
    HAPPY_VILLAGER(Material.EMERALD, Particle.HAPPY_VILLAGER, Data.NONE, true),
    ANGRY_VILLAGER(Material.REDSTONE_BLOCK, Particle.ANGRY_VILLAGER, Data.NONE, true),
    DAMAGE_INDICATOR(Material.SPIDER_EYE, Particle.DAMAGE_INDICATOR, Data.NONE, true),
    CRIT(Material.CAULDRON, Particle.CRIT, Data.NONE, true),
    ENCHANTED_HIT(Material.GLOWSTONE_DUST, Particle.ENCHANTED_HIT, Data.NONE, true),
    ENCHANT(Material.ENCHANTING_TABLE, Particle.ENCHANT, Data.NONE, true),
    EFFECT(Material.POTION, Particle.EFFECT, Data.NONE, true),
    INSTANT_EFFECT(Material.SPLASH_POTION, Particle.INSTANT_EFFECT, Data.NONE, true),
    WITCH(Material.EXPERIENCE_BOTTLE, Particle.WITCH, Data.NONE, true),
    END_ROD(Material.END_ROD, Particle.END_ROD, Data.NONE, true),
    PORTAL(Material.ENDER_PEARL, Particle.PORTAL, Data.NONE, true),
    REVERSE_PORTAL(Material.ENDER_EYE, Particle.REVERSE_PORTAL, Data.NONE, true),
    DRAGON_BREATH(Material.DRAGON_BREATH, Particle.DRAGON_BREATH, Data.NONE, true),
    FIREWORK(Material.FIRE_CHARGE, Particle.FIREWORK, Data.NONE, true),
    TOTEM_OF_UNDYING(Material.TOTEM_OF_UNDYING, Particle.TOTEM_OF_UNDYING, Data.NONE, true),
    ELECTRIC_SPARK(Material.LIGHTNING_ROD, Particle.ELECTRIC_SPARK, Data.NONE, true),
    SCRAPE(Material.COPPER_BLOCK, Particle.SCRAPE, Data.NONE, true),
    WAX_ON(Material.WAXED_COPPER_BLOCK, Particle.WAX_ON, Data.NONE, true),
    WAX_OFF(Material.WAXED_EXPOSED_COPPER, Particle.WAX_OFF, Data.NONE, true),
    SCULK_SOUL(Material.SCULK_CATALYST, Particle.SCULK_SOUL, Data.NONE, true),
    SCULK_CHARGE(Material.SCULK_SENSOR, Particle.SCULK_CHARGE, Data.ZERO_FLOAT, true),
    SCULK_CHARGE_POP(Material.SCULK_VEIN, Particle.SCULK_CHARGE_POP, Data.NONE, true),
    SHRIEK(Material.SCULK_SHRIEKER, Particle.SHRIEK, Data.ZERO_INT, false),
    RAID_OMEN(Material.FIREWORK_STAR, Particle.RAID_OMEN, Data.NONE, true),
    TRIAL_OMEN(Material.TRIAL_KEY, Particle.TRIAL_OMEN, Data.NONE, true),
    OMINOUS_SPAWNING(Material.OMINOUS_TRIAL_KEY, Particle.OMINOUS_SPAWNING, Data.NONE, true),
    TRIAL_SPAWNER_DETECTION(Material.TRIAL_SPAWNER, Particle.TRIAL_SPAWNER_DETECTION, Data.NONE, true),
    TRIAL_SPAWNER_DETECTION_OMINOUS(Material.VAULT, Particle.TRIAL_SPAWNER_DETECTION_OMINOUS, Data.NONE, true),
    VAULT_CONNECTION(Material.HEAVY_CORE, Particle.VAULT_CONNECTION, Data.NONE, true),
    ;

    // The extra data a particle needs when it is spawned
    public enum Data {
        NONE,
        // Colour and size, handled by the dust element
        DUST,
        // A colour from the entry's colours
        COLOR,
        // Fades between the entry's first two colours
        COLOR_TRANSITION,
        // Block data of the entry's block
        BLOCK,
        // An item of the entry's block
        ITEM,
        // Flies to the entry's trail target in its colour, taking the trail duration
        TRAIL,
        ZERO_INT,
        ZERO_FLOAT,
    }

    private final Material icon;
    private final Particle particle;
    private final Data data;
    private final boolean buildable;

    public String getNameKey() {
        return "PARTICLE_TYPE_" + name();
    }

    public boolean isDust() {
        return data == Data.DUST;
    }

    public boolean usesColors() {
        return data == Data.DUST || data == Data.COLOR || data == Data.COLOR_TRANSITION || data == Data.TRAIL;
    }

    // Leaves drift down slowly and pile up around a player, so only the server team may build with them. Cosy smoke is
    // earned by taking part in Hells Bells.
    public ParticleRequirement getRequirement() {
        return switch (this) {
            case CHERRY_LEAVES, PALE_OAK_LEAVES, TINTED_LEAVES -> ParticleRequirement.SERVER_TEAM;
            case CAMPFIRE_COSY_SMOKE -> RewardDesigns.EVENT_PARTICIPATION_HELLS_BELLS.getRequirement();
            default -> ParticleRequirement.NO_REQUIRMENT;
        };
    }

    public boolean isTrail() {
        return data == Data.TRAIL;
    }

    public boolean usesBlock() {
        return data == Data.BLOCK || data == Data.ITEM;
    }
}
