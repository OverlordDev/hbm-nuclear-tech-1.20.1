package com.hbm.port.material.outgas;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Ore and block outgassing of {@code BlockOutgas} for the blocks that ship as plain ores. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OutgasGameTests {
    private static final String[] RADON = {"ore_uranium", "ore_uranium_scorched", "ore_nether_uranium",
            "ore_nether_uranium_scorched", "ore_gneiss_uranium", "ore_gneiss_uranium_scorched"};
    private static final String[] ASBESTOS = {"ore_asbestos", "ore_gneiss_asbestos", "block_asbestos"};

    private static Block block(String id) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
    }

    @GameTest(template = "empty", batch = "outgas")
    public static void oresAreOutgasBlocksWithTheOriginalGas(GameTestHelper helper) {
        for (String id : RADON) {
            if (!(block(id) instanceof OutgasBlock ore) || !ore.gas().equals(OutgasBlock.RADON)) {
                helper.fail(id + " must outgas radon");
                return;
            }
        }
        for (String id : ASBESTOS) {
            if (!(block(id) instanceof OutgasBlock ore) || !ore.gas().equals(OutgasBlock.ASBESTOS)) {
                helper.fail(id + " must outgas asbestos");
                return;
            }
        }
        if (block("ore_thorium") instanceof OutgasBlock) {
            helper.fail("ore_thorium is a plain ore in the original");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "outgas")
    public static void randomTickTurnsAnAdjacentAirBlockIntoGas(GameTestHelper helper) {
        BlockPos rel = new BlockPos(2, 2, 2);
        helper.setBlock(rel, block("ore_uranium"));
        BlockPos abs = helper.absolutePos(rel);
        ServerLevel level = helper.getLevel();
        BlockState state = level.getBlockState(abs);
        for (int i = 0; i < 200; i++) state.getBlock().randomTick(state, level, abs, level.random);
        boolean gas = false;
        for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.values()) {
            if (level.getBlockState(abs.relative(dir)).is(block("gas_radon"))) gas = true;
        }
        if (!gas) {
            helper.fail("ore_uranium never emitted radon in 200 random ticks");
            return;
        }
        if (!state.isRandomlyTicking()) {
            helper.fail("ore_uranium must tick randomly");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "outgas")
    public static void breakingTheOreLeavesTheGasBehind(GameTestHelper helper) {
        BlockPos rel = new BlockPos(2, 2, 2);
        helper.setBlock(rel, block("ore_asbestos"));
        BlockPos abs = helper.absolutePos(rel);
        ServerLevel level = helper.getLevel();
        BlockState state = level.getBlockState(abs);
        level.setBlock(abs, Blocks.AIR.defaultBlockState(), 3);
        state.spawnAfterBreak(level, abs, ItemStack.EMPTY, true);
        if (!level.getBlockState(abs).is(block("gas_asbestos"))) {
            helper.fail("a broken asbestos ore must become gas_asbestos, got " + level.getBlockState(abs));
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "outgas")
    public static void walkingOnAsbestosPuffsGasAbove(GameTestHelper helper) {
        BlockPos rel = new BlockPos(2, 2, 2);
        helper.setBlock(rel, block("block_asbestos"));
        BlockPos abs = helper.absolutePos(rel);
        ServerLevel level = helper.getLevel();
        BlockState state = level.getBlockState(abs);
        Entity walker = helper.makeMockPlayer();
        for (int i = 0; i < 300; i++) state.getBlock().stepOn(level, abs, state, walker);
        if (!level.getBlockState(abs.above()).is(block("gas_asbestos"))) {
            helper.fail("asbestos block never puffed gas when walked on");
            return;
        }
        helper.succeed();
    }
}
