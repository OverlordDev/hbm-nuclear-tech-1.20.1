package com.hbm.port.world.world2.dungeon;

import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.block.jungle.JungleRegistration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Block-state mapping helpers for the cellular jungle dungeon. The original dungeon used
 * 1.7.10 block + metadata pairs ({@code MetaBlock}); the port stores {@link BlockState}s.
 * To preserve the original palette weights, {@link #glyph(int)} maps the 16 legacy glyph
 * metadata values onto the {@code meta} property of {@code brick_jungle_glyph}, and
 * {@link #trap(int)} maps the original {@code TrappedBrick.Trap} ordinals onto the {@code meta}
 * property of {@code brick_jungle_trap}.
 */
public final class JungleBlocks {
    /** Ordinals of the original {@code TrappedBrick.Trap} enum, in declaration order. */
    public static final int TRAP_FALLING_ROCKS = 0;
    public static final int TRAP_FIRE = 1;
    public static final int TRAP_ARROW = 2;
    public static final int TRAP_SPIKES = 3;
    public static final int TRAP_MINE = 4;
    public static final int TRAP_WEB = 5;
    public static final int TRAP_FLAMING_ARROW = 6;
    public static final int TRAP_PILLAR = 7;
    public static final int TRAP_RAD_CONVERSION = 8;
    public static final int TRAP_MAGIC_CONVERSION = 9;
    public static final int TRAP_SLOWNESS = 10;
    public static final int TRAP_WEAKNESS = 11;
    public static final int TRAP_POISON_DART = 12;
    public static final int TRAP_ZOMBIE = 13;
    public static final int TRAP_SPIDERS = 14;

    private JungleBlocks() { }

    public static BlockState brick() { return DecoRegistration.BRICK_JUNGLE.get().defaultBlockState(); }
    public static BlockState cracked() { return DecoRegistration.BRICK_JUNGLE_CRACKED.get().defaultBlockState(); }
    public static BlockState lava() { return DecoRegistration.BRICK_JUNGLE_LAVA.get().defaultBlockState(); }
    public static BlockState circle() { return JungleRegistration.CIRCLE.get().defaultBlockState(); }
    public static BlockState fragile() { return JungleRegistration.FRAGILE.get().defaultBlockState(); }

    /** {@code new MetaBlock(ModBlocks.brick_jungle_glyph, meta)}. */
    public static BlockState glyph(int meta) {
        return withMeta(JungleRegistration.GLYPH.get().defaultBlockState(), meta);
    }

    /** {@code new MetaBlock(ModBlocks.brick_jungle_trap, Trap.values()[ordinal].ordinal())}. */
    public static BlockState trap(int ordinal) {
        return withMeta(JungleRegistration.TRAP.get().defaultBlockState(), ordinal);
    }

    private static BlockState withMeta(BlockState state, int meta) {
        Property<?> property = state.getBlock().getStateDefinition().getProperty("meta");
        if (property instanceof IntegerProperty integer) return state.setValue(integer, meta);
        return state;
    }

    public static boolean isBrick(BlockState state) {
        return state.is(DecoRegistration.BRICK_JUNGLE.get())
                || state.is(DecoRegistration.BRICK_JUNGLE_CRACKED.get())
                || state.is(DecoRegistration.BRICK_JUNGLE_LAVA.get());
    }

    public static boolean isBrickOrTrap(BlockState state) {
        return isBrick(state) || state.is(JungleRegistration.TRAP.get());
    }

    public static boolean isTrap(BlockState state) {
        return state.is(JungleRegistration.TRAP.get());
    }

    public static boolean is(BlockState state, Block block) {
        return state.is(block);
    }
}
