package com.hbm.port.radiation.source;

import com.hbm.port.HbmPort;
import com.hbm.port.material.CobaltMaterials;
import com.hbm.port.material.NuclearMaterials;
import com.hbm.port.radiation.RadiationData;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the {@code BlockHazard} port: the material table, the 20-tick schedule installed
 * on placement, the per-tick chunk increment, the zero-hazard case and the stop on removal. Ticks
 * are driven directly through {@link Block#tick} and {@link RadiationData}.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class RadiationSourceGameTests {
    private static final float EPSILON = 1.0E-4F;
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static final String[] MATERIALS = {
            "uranium", "thorium", "u233", "u235", "u238", "plutonium", "pu238", "pu239", "pu240",
            "neptunium", "polonium", "ra226", "pu_mix", "uranium_fuel", "thorium_fuel",
            "plutonium_fuel", "mox_fuel"};
    private static final float[] BLOCK_RADIATION = {
            0.35F, 0.1F, 5.0F, 1.0F, 0.25F, 7.5F, 10.0F, 5.0F, 7.5F,
            2.5F, 75.0F, 7.5F, 6.25F, 0.5F, 1.75F, 4.25F, 2.5F};

    @GameTest(template = "empty")
    public static void hazardValuesMatchOriginal(GameTestHelper helper) {
        if (MATERIALS.length != NuclearMaterials.BLOCKS.length) {
            helper.fail("The hazard table does not cover every ported nuclear storage block");
            return;
        }
        for (int i = 0; i < MATERIALS.length; i++) {
            Block block = NuclearMaterials.block("block_" + MATERIALS[i]);
            if (block == null) {
                helper.fail("Missing block_" + MATERIALS[i]);
                return;
            }
            float expected = BLOCK_RADIATION[i];
            float actual = HazardRegistry.getBlockRadiation(block);
            if (!close(actual, expected)) {
                helper.fail("block_" + MATERIALS[i] + " radiation is " + actual + " instead of " + expected);
                return;
            }
            float fromStack = HazardRegistry.getRadiation(new ItemStack(block));
            if (!close(fromStack, expected)) {
                helper.fail("The block item of block_" + MATERIALS[i] + " reads " + fromStack
                        + " instead of " + expected);
                return;
            }
        }

        if (!close(HazardRegistry.getRadiation(new ItemStack(NuclearMaterials.item("ingot_uranium"))), 0.35F)
                || !close(HazardRegistry.getRadiation(new ItemStack(NuclearMaterials.item("nugget_uranium"))), 0.035F)
                || !close(HazardRegistry.getRadiation(new ItemStack(NuclearMaterials.item("billet_uranium"))), 0.175F)
                || !close(HazardRegistry.getRadiation(new ItemStack(NuclearMaterials.item("powder_uranium"))), 1.05F)) {
            helper.fail("Uranium item shape multipliers do not match the original DictFrame values");
            return;
        }
        if (HazardRegistry.getRadiation(ItemStack.EMPTY) != 0F) {
            helper.fail("An empty stack must not report radiation");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void uraniumBlockSchedulesAndEmits(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RadiationData.get(level).clear();
        Block block = NuclearMaterials.block("block_uranium");
        helper.setBlock(POS, block);
        BlockPos pos = helper.absolutePos(POS);

        if (!level.getBlockTicks().hasScheduledTick(pos, block)) {
            helper.fail("Placing block_uranium did not schedule the 20-tick hazard update");
            return;
        }
        if (RadiationData.get(level, pos.getX(), pos.getY(), pos.getZ()) != 0F) {
            helper.fail("block_uranium emitted before the first scheduled tick");
            return;
        }

        block.tick(level.getBlockState(pos), level, pos, RandomSource.create());
        float expected = HazardRegistry.U * 0.1F;
        if (!close(RadiationData.get(level, pos.getX(), pos.getY(), pos.getZ()), expected)) {
            helper.fail("block_uranium added " + RadiationData.get(level, pos.getX(), pos.getY(), pos.getZ())
                    + " instead of " + expected);
            return;
        }
        block.tick(level.getBlockState(pos), level, pos, RandomSource.create());
        if (!close(RadiationData.get(level, pos.getX(), pos.getY(), pos.getZ()), expected * 2F)) {
            helper.fail("The second block_uranium tick did not add its radiation again");
            return;
        }
        if (!level.getBlockTicks().hasScheduledTick(pos, block)) {
            helper.fail("The hazard update was not rescheduled after a tick");
            return;
        }
        RadiationData.get(level).clear();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void isotopeBlocksEmitTheirOwnValue(GameTestHelper helper) {
        if (!checkEmission(helper, "block_pu238", HazardRegistry.PU238 * 0.1F)) return;
        if (!checkEmission(helper, "block_u233", HazardRegistry.U233 * 0.1F)) return;
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blocksWithoutHazardDoNotEmit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RadiationData.get(level).clear();
        Block cobalt = CobaltMaterials.block("block_cobalt");
        Block ore = NuclearMaterials.block("ore_uranium");
        if (HazardRegistry.getBlockRadiation(cobalt) != 0F) {
            helper.fail("block_cobalt must not have a radiation hazard");
            return;
        }
        if (!(NuclearMaterials.block("block_uranium") instanceof HazardBlock)) {
            helper.fail("block_uranium is not registered as a HazardBlock");
            return;
        }
        helper.setBlock(POS, cobalt);
        BlockPos pos = helper.absolutePos(POS);
        if (level.getBlockTicks().hasScheduledTick(pos, cobalt)) {
            helper.fail("A block without a hazard scheduled a radiation update");
            return;
        }
        cobalt.tick(level.getBlockState(pos), level, pos, RandomSource.create());
        if (RadiationData.get(level, pos.getX(), pos.getY(), pos.getZ()) != 0F) {
            helper.fail("A block without a hazard emitted chunk radiation");
            return;
        }

        if (HazardRegistry.getRadiation(new ItemStack(ore)) <= 0F) {
            helper.fail("The uranium ore item lost its original radiation value");
            return;
        }
        RadiationData.get(level).clear();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radiationIncrementAndRead(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RadiationData.get(level).clear();
        RadiationData.increment(level, 8, 64, 8, 0.035F);
        if (!close(RadiationData.get(level, 8, 64, 8), 0.035F)) {
            helper.fail("RadiationData increment did not store 0.035");
            return;
        }
        RadiationData.increment(level, 8, 64, 8, 0.5F);
        if (!close(RadiationData.get(level, 8, 64, 8), 0.535F)) {
            helper.fail("RadiationData increment did not accumulate");
            return;
        }
        if (!close(RadiationData.get(level, 10, 0, 9), 0.535F)) {
            helper.fail("Chunk radiation did not address the whole chunk");
            return;
        }
        RadiationData.get(level).clear();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void removalStopsEmission(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RadiationData.get(level).clear();
        Block block = NuclearMaterials.block("block_uranium");
        helper.setBlock(POS, block);
        BlockPos pos = helper.absolutePos(POS);
        BlockState state = level.getBlockState(pos);
        block.tick(state, level, pos, RandomSource.create());
        float afterTick = RadiationData.get(level, pos.getX(), pos.getY(), pos.getZ());
        if (!close(afterTick, HazardRegistry.U * 0.1F)) {
            helper.fail("The removal test did not start with block_uranium emission");
            return;
        }

        level.destroyBlock(pos, false);
        if (!level.getBlockState(pos).isAir()) {
            helper.fail("block_uranium was not removed");
            return;
        }
        block.tick(state, level, pos, RandomSource.create());
        if (!close(RadiationData.get(level, pos.getX(), pos.getY(), pos.getZ()), afterTick)) {
            helper.fail("A removed block still emitted chunk radiation");
            return;
        }
        RadiationData.get(level).clear();
        helper.succeed();
    }

    private static boolean checkEmission(GameTestHelper helper, String name, float expected) {
        ServerLevel level = helper.getLevel();
        RadiationData.get(level).clear();
        Block block = NuclearMaterials.block(name);
        helper.setBlock(POS, block);
        BlockPos pos = helper.absolutePos(POS);
        if (!level.getBlockTicks().hasScheduledTick(pos, block)) {
            helper.fail("Placing " + name + " did not schedule the hazard update");
            return false;
        }
        block.tick(level.getBlockState(pos), level, pos, RandomSource.create());
        if (!close(RadiationData.get(level, pos.getX(), pos.getY(), pos.getZ()), expected)) {
            helper.fail(name + " added " + RadiationData.get(level, pos.getX(), pos.getY(), pos.getZ())
                    + " instead of " + expected);
            return false;
        }
        RadiationData.get(level).clear();
        return true;
    }

    private static boolean close(float actual, float expected) {
        return Math.abs(actual - expected) <= EPSILON;
    }

    private RadiationSourceGameTests() { }
}
