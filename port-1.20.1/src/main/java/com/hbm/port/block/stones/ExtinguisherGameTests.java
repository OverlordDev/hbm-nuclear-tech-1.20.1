package com.hbm.port.block.stones;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Foam, boron sand and water from the fire extinguisher bullets. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ExtinguisherGameTests {
    private static BlockPos arena(ServerLevel level, GameTestHelper h) {
        BlockPos c = h.absolutePos(new BlockPos(12, 5, 12));
        for (int x = -3; x <= 3; x++) for (int y = -1; y <= 3; y++) for (int z = -3; z <= 3; z++) {
            level.setBlockAndUpdate(c.offset(x, y, z), y == -1 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        }
        return c;
    }

    private static boolean piles(GameTestHelper h, ServerLevel level, BlockPos at, Block layer, Block full, String name) {
        for (int expected = 1; expected <= 7; expected++) {
            Extinguishers.stack(level, at, layer, full, true);
            if (!level.getBlockState(at).is(layer) || level.getBlockState(at).getValue(BlockStateProperties.LAYERS) != expected) {
                h.fail(name + " layer " + expected + " expected, got " + level.getBlockState(at)); return false;
            }
        }
        Extinguishers.stack(level, at, layer, full, true);
        if (!level.getBlockState(at).is(full)) { h.fail(name + " turns into a full block after the seventh layer"); return false; }
        return true;
    }

    @GameTest(template = "gases_test", batch = "extinguisher")
    public static void foamAndSandPileUpToAFullBlock(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = arena(level, h);
        if (!piles(h, level, c, StonesRegistration.block("foam_layer"), StonesRegistration.block("block_foam"), "Foam")) return;
        if (!piles(h, level, c.east(2), StonesRegistration.block("sand_boron_layer"), StonesRegistration.block("sand_mix"), "Boron sand")) return;
        // Layers refuse to float and ice below.
        BlockPos hover = c.offset(0, 2, 2);
        Extinguishers.stack(level, hover, StonesRegistration.block("foam_layer"), StonesRegistration.block("block_foam"), true);
        if (!level.getBlockState(hover).isAir()) { h.fail("Foam does not hang in the air"); return; }
        h.succeed();
    }

    @GameTest(template = "gases_test", batch = "extinguisher")
    public static void foamPutsOutFireAndWaterWashesFoamAway(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = arena(level, h);
        level.setBlockAndUpdate(c.east(), Blocks.FIRE.defaultBlockState());
        level.setBlockAndUpdate(c.west(), Blocks.FIRE.defaultBlockState());
        Extinguishers.foam(level, c.below(), Direction.UP, c.getX(), c.getY(), c.getZ());
        if (!level.getBlockState(c.east()).isAir() || !level.getBlockState(c.west()).isAir()) { h.fail("Foam puts out fire around the hit"); return; }
        level.setBlockAndUpdate(c, StonesRegistration.block("foam_layer").defaultBlockState());
        level.setBlockAndUpdate(c.north(), StonesRegistration.block("block_foam").defaultBlockState());
        level.setBlockAndUpdate(c.south(), Blocks.FIRE.defaultBlockState());
        if (!Extinguishers.water(level, c.below(), c.getX(), c.getY(), c.getZ())) { h.fail("Water reports it fizzled"); return; }
        for (BlockPos p : new BlockPos[]{c, c.north(), c.south()}) {
            if (!level.getBlockState(p).isAir()) { h.fail("Water washes away foam and fire at " + p); return; }
        }
        h.succeed();
    }
}
