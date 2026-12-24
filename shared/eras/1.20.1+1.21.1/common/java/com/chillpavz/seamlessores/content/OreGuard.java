package com.chillpavz.seamlessores.content;

import com.chillpavz.seamlessores.Constants;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Basic Nether Ores' piglins and Basic End Ores' endermen, which turn on whoever mines their ores. The mods decide
 * by the mined block's id (their config lists the guarded ones), so a variant asks them about the ore it stands in
 * for. Found by name; if it is not there or a call fails, it logs once and nobody guards the variants.
 */
public final class OreGuard {

    private static final Map<String, String> GUARDS = Map.of(
            "bno", "net.mcs3.basicnetherores.util.helper.GuardOreBlocks",
            "beo", "net.mcs3.basicendores.util.helper.GuardOreBlocks");
    private static final MethodType GUARD = MethodType.methodType(void.class, Player.class, Level.class,
            BlockPos.class, Block.class);
    private static final Map<String, OreGuard> RESOLVED = new ConcurrentHashMap<>();

    private final String mod;
    private volatile MethodHandle guard;

    private OreGuard(String mod) {
        this.mod = mod;
        try {
            guard = MethodHandles.publicLookup().findStatic(Class.forName(GUARDS.get(mod)), "guardOres", GUARD);
        } catch (ReflectiveOperationException | LinkageError e) {
            fail(e);
        }
    }

    public static boolean handles(OreType ore) {
        return ore.requiredModId() != null && GUARDS.containsKey(ore.requiredModId());
    }

    /** A player harvested this variant. */
    static void mined(OreVariant variant, Level level, Player player, BlockPos pos) {
        final Block source = variant.sourceBlock();
        if (source != null) {
            RESOLVED.computeIfAbsent(variant.ore().requiredModId(), OreGuard::new).call(level, player, pos, source);
        }
    }

    private void call(Level level, Player player, BlockPos pos, Block source) {
        final MethodHandle handle = guard;
        if (handle != null) {
            try {
                handle.invoke(player, level, pos, source);
            } catch (Throwable e) {
                fail(e);
            }
        }
    }

    private void fail(Throwable e) {
        guard = null;
        Constants.LOG.warn("The mobs that guard {}'s ores could not be called ({}); they ignore our variants. "
                + "Everything else is unaffected.", mod, e.toString());
    }
}
