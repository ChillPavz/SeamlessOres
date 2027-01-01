package com.chillpavz.seamlessores.content;

import com.chillpavz.seamlessores.Constants;
import net.minecraft.world.level.block.Block;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * What an ore does of its own, written in its mod's block class, and the block a variant hands those calls to.
 *
 * <p>A variant is our own block, so nothing its source's class does reaches it by itself: strength, drops and tags
 * are copied, a method is not. For the ores below, the variant calls the method on the source block. That keeps
 * every detail (odds, config options, enchantments) as the installed version of the mod has it, with no
 * compile-time dependency. The source is looked up on first use, long after every mod has registered; if it is
 * not there, or a call into it fails, the variant logs once and carries on as a plain ore.
 */
public final class SourceBehaviour {

    /** The calls a variant can hand on. */
    public enum Hook {
        /** {@code playerWillDestroy}: just before a player's break. */
        BREAKING,
        /** {@code playerDestroy}: a player harvested it, drops included. */
        HARVESTED,
        /** {@code destroy}: it is gone, on both sides. */
        SHATTERED,
        /** {@code animateTick}: client particles while it sits in the world. */
        ANIMATED,
        /** {@code randomTick}, through the source's own block state. */
        RANDOM_TICKS,
        /** {@code stepOn}: something walks over it. */
        STEPPED,
        /** {@code spawnAfterBreak}: it was broken and its drops are out. */
        AFTER_BREAK,
        /** {@code getDrops}: the source's drops come from its code, not from a loot table. */
        DROPS,
        /** An explosion reaches it and, instead of being destroyed, it blows up itself: {@code ChainExplodingOreBlock}. */
        EXPLODED
    }

    private static final Map<String, Set<Hook>> HOOKS = Map.ofEntries(
            // Mythic Metals: banglum can blow up as it is mined and smokes as a warning; starrite glitters
            Map.entry("banglum", EnumSet.of(Hook.BREAKING, Hook.ANIMATED)),
            Map.entry("nether_banglum", EnumSet.of(Hook.BREAKING, Hook.ANIMATED)),
            Map.entry("starrite", EnumSet.of(Hook.ANIMATED)),
            Map.entry("end_starrite", EnumSet.of(Hook.ANIMATED)),
            // The Lead Age: toxic fumes when mined without Silk Touch, unless its config turns them off
            Map.entry("theleadage_lead", EnumSet.of(Hook.HARVESTED)),
            // Sky's Overworld Netherite's older Fabric build: its debris and experience come from this call alone
            Map.entry("overworldnetheriteoremodfabric_netherite", EnumSet.of(Hook.HARVESTED)),
            // HBM's Nuclear Tech: uranium leaks radon and asbestos its dust as they sit there and as they are broken,
            // asbestos under foot too; Nether coal gives off carbon monoxide and flames. Clusters and two Nether ores drop from code.
            Map.entry("hbm_uranium", EnumSet.of(Hook.RANDOM_TICKS, Hook.AFTER_BREAK)),
            Map.entry("hbm_nether_uranium", EnumSet.of(Hook.RANDOM_TICKS, Hook.AFTER_BREAK)),
            Map.entry("hbm_asbestos", EnumSet.of(Hook.RANDOM_TICKS, Hook.STEPPED, Hook.AFTER_BREAK)),
            Map.entry("hbm_nether_coal", EnumSet.of(Hook.ANIMATED, Hook.RANDOM_TICKS, Hook.AFTER_BREAK, Hook.DROPS)),
            Map.entry("hbm_nether_phosphorus", EnumSet.of(Hook.DROPS)),
            Map.entry("hbm_iron_cluster", EnumSet.of(Hook.DROPS)),
            Map.entry("hbm_titanium_cluster", EnumSet.of(Hook.DROPS)),
            Map.entry("hbm_aluminium_cluster", EnumSet.of(Hook.DROPS)),
            Map.entry("hbm_copper_cluster", EnumSet.of(Hook.DROPS)),
            // Stargate Journey: an explosion makes naquadah ore unstable, and a moment later it blows up as well
            Map.entry("sgjourney_naquadah", EnumSet.of(Hook.EXPLODED)),
            Map.entry("sgjourney_nether_naquadah", EnumSet.of(Hook.EXPLODED)),
            // Salt: dissolves in water, grows crystals under dripping water, and shows it
            Map.entry("salt_rock_salt", EnumSet.of(Hook.RANDOM_TICKS, Hook.ANIMATED)),
            // RFTools Base: a burst of particles
            Map.entry("dimensional_shard", EnumSet.of(Hook.SHATTERED)),
            Map.entry("nether_dimensional_shard", EnumSet.of(Hook.SHATTERED)),
            // Electrodynamics: its two radioactive ores, if its config lets ores emit radiation
            Map.entry("electrodynamics_uranium", EnumSet.of(Hook.RANDOM_TICKS)),
            Map.entry("electrodynamics_thorium", EnumSet.of(Hook.RANDOM_TICKS)),
            // Create Nuclear and Project Red: the glow is GlowingOreBlock's, the sparks are the source's
            Map.entry("createnuclear_uranium", EnumSet.of(Hook.ANIMATED)),
            Map.entry("projectred_exploration_electrotine", EnumSet.of(Hook.ANIMATED)));

    private final OreVariant variant;
    private final Set<Hook> hooks;
    private volatile Block source;
    private volatile boolean disabled;

    public SourceBehaviour(OreVariant variant) {
        this.variant = variant;
        this.hooks = HOOKS.getOrDefault(variant.ore().key(), Set.of());
        this.disabled = hooks.isEmpty();
    }

    /** Whether this ore's own block answers that call with something of its own. */
    public static boolean has(OreType ore, Hook hook) {
        return HOOKS.getOrDefault(ore.key(), Set.of()).contains(hook);
    }

    /** The block to hand this call to, or null when the variant answers it as a plain ore. */
    public Block source(Hook hook) {
        if (disabled || !hooks.contains(hook)) {
            return null;
        }
        Block found = source;
        if (found == null) {
            found = variant.sourceBlock();
            // Never hand a call to another variant: that would loop between the two.
            if (found == null || found instanceof HostedOreBlock) {
                disabled = true;
                Constants.LOG.warn("{} does not resolve, so {} behaves as a plain ore", variant.source(), variant.path());
                return null;
            }
            source = found;
        }
        return found;
    }

    /** A call into the source failed: this variant is a plain ore from now on. */
    public void failed(Throwable cause) {
        if (!disabled) {
            disabled = true;
            Constants.LOG.error("{} failed when called for {}, which behaves as a plain ore from now on",
                    variant.source(), variant.path(), cause);
        }
    }
}
