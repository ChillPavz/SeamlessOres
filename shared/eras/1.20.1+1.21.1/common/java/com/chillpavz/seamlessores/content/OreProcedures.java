package com.chillpavz.seamlessores.content;

import com.chillpavz.seamlessores.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ores whose behaviour sits in static procedures of their mod, called from a loader-only hook of its block class.
 * The variant runs the same procedures, found by name, so there is no compile-time dependency and the installed
 * version's behaviour is the one that runs. If one cannot be found or a call fails, it logs once and that ore's
 * variants do without.
 *
 * <p>The sources run the break procedure right after the block is gone; ours runs from {@code playerWillDestroy},
 * just before, which every loader has. None of these procedures looks at the block.
 */
public final class OreProcedures {

    /** Class names; null for a call the ore does not answer. */
    private record Names(String prefix, String onBreak, String onExplode, String onTick, boolean onUse) {
    }

    private static final Map<String, Names> ORES = Map.of(
            // Born in Chaos: breaking or blowing up infected diamond spawns a Diamond Thermite
            "infected_diamond", new Names("net.mcreator.borninchaosv.procedures.",
                    "InfectedDiamondOreBrekProcedure", "DeepslateDiamondOreInsestProcedure", null, false),
            // Armageddon: portal particles and an enderman's sound, when mined and when used
            "armageddon_voiderite", new Names("net.mcreator.armageddonmod.procedures.",
                    "VoideriteOreOnBlockRightClickedProcedure", null, null, true),
            // Iter RPG: a burst of fire when mined, smouldering once placed
            "iter_rpg_magmanum", new Names("net.thirdlife.iterrpg.procedures.",
                    "MagmanumOreVileProcedure", null, "MagmanumBurnProcedure", false),
            // Sky's Overworld Netherite: experience and its advancement
            "overworld_netherite_ore_ancient_debris", new Names("net.mcreator.overworldnetheriteore.procedures.",
                    "AncientDebrisOreBlockDestroyedByPlayerProcedure", null, null, false),
            // Potassium 'n' Sulfur's Gunpowder: experience when mined, sulphur thrown out when blown up
            "psg_sulphur", new Names("net.mcreator.potassiumandsulfurs.procedures.",
                    "SulphurOreBrokenProcedure", "NethersulphurBlockDestroyedByExplosionProcedure", null, false),
            "psg_nether_sulphur", new Names("net.mcreator.potassiumandsulfurs.procedures.",
                    "NetherSulphurBrokenXPProcedure", "NethersulphurBlockDestroyedByExplosionProcedure", null, false));

    private static final MethodType BY_ENTITY = MethodType.methodType(void.class, LevelAccessor.class,
            double.class, double.class, double.class, Entity.class);
    private static final MethodType AT = MethodType.methodType(void.class, LevelAccessor.class,
            double.class, double.class, double.class);
    private static final Map<String, OreProcedures> RESOLVED = new ConcurrentHashMap<>();

    private final String ore;
    private final Names names;
    private MethodHandle onBreak;
    private MethodHandle onExplode;
    private MethodHandle onTick;
    private volatile boolean failed;

    private OreProcedures(String ore) {
        this.ore = ore;
        this.names = ORES.get(ore);
        try {
            onBreak = find(names.onBreak(), BY_ENTITY);
            onExplode = find(names.onExplode(), AT);
            onTick = find(names.onTick(), AT);
        } catch (ReflectiveOperationException | LinkageError e) {
            fail(e);
        }
    }

    public static boolean handles(OreType ore) {
        return ORES.containsKey(ore.key());
    }

    /** Whether the placed block keeps ticking. */
    static boolean ticks(OreType ore) {
        return ORES.get(ore.key()).onTick() != null;
    }

    static boolean answersUse(OreType ore) {
        return ORES.get(ore.key()).onUse();
    }

    static OreProcedures of(OreType ore) {
        return RESOLVED.computeIfAbsent(ore.key(), OreProcedures::new);
    }

    void broken(Level level, BlockPos pos, Player player) {
        if (onBreak != null && !failed) {
            try {
                onBreak.invoke((LevelAccessor) level, (double) pos.getX(), (double) pos.getY(), (double) pos.getZ(),
                        (Entity) player);
            } catch (Throwable e) {
                fail(e);
            }
        }
    }

    void exploded(Level level, BlockPos pos) {
        call(onExplode, level, pos);
    }

    void ticked(Level level, BlockPos pos) {
        call(onTick, level, pos);
    }

    private void call(MethodHandle handle, Level level, BlockPos pos) {
        if (handle != null && !failed) {
            try {
                handle.invoke((LevelAccessor) level, (double) pos.getX(), (double) pos.getY(), (double) pos.getZ());
            } catch (Throwable e) {
                fail(e);
            }
        }
    }

    private MethodHandle find(String name, MethodType type) throws ReflectiveOperationException {
        return name == null ? null
                : MethodHandles.publicLookup().findStatic(Class.forName(names.prefix() + name), "execute", type);
    }

    private void fail(Throwable e) {
        if (!failed) {
            failed = true;
            Constants.LOG.warn("The procedures behind {} could not be called ({}); its variants are now plain blocks. "
                    + "Everything else is unaffected.", ore, e.toString());
        }
    }
}
