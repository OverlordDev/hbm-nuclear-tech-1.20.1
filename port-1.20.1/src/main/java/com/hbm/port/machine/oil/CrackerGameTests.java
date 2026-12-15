package com.hbm.port.machine.oil;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Combustible;
import com.hbm.port.api.fluid.trait.FT_Flammable;
import com.hbm.port.api.fluid.trait.FT_Heatable;
import com.hbm.port.api.fluid.trait.FT_Polluting;
import com.hbm.port.api.fluid.trait.FluidTrait;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Gaseous;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Liquid;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Viscous;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.FluidTestContent;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the catalytic cracking tower slice: the four new cracking fluids, the
 * original five-box multiblock and its eight fluid ports, the six ported {@code hbm:cracking}
 * recipes and their exact amounts, the five-tick two-operation loop with its steam, input and
 * space gates, the original NBT keys, the fluid network and the absence of a GUI (the original has
 * none).
 *
 * <p>The template is the 17 x 16 x 17 all-air {@code oil_layout}; the core sits at relative y 0 so
 * the full 15-block tower fits. Ticks are driven directly on the block entity, which makes the
 * five-tick cadence and the two-operation cap deterministic.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class CrackerGameTests {
    private static final Direction FACING = Direction.SOUTH;
    private static final BlockPos CORE = new BlockPos(8, 0, 8);
    private static final int[] EXPECTED_DIMENSIONS = {0, 0, 3, 3, 2, 3};
    private static final int[][] EXPECTED_ALL_DIMENSIONS = {
            {0, 0, 3, 3, 2, 3},
            {8, -1, 3, -1, 2, 0},
            {13, 0, 0, 3, 2, 1},
            {14, -13, -1, 2, 1, 0},
            {3, -1, 2, 3, -1, 3}
    };

    @GameTest(template = "empty")
    public static void fluidsKeepOriginalValues(GameTestHelper helper) {
        if (HbmFluids.AROMATICS.getId() != 20 || HbmFluids.UNSATURATEDS.getId() != 21
                || HbmFluids.KEROSENE.getId() != 22 || HbmFluids.CRACKOIL.getId() != 23) {
            helper.fail("The cracking fluids were not appended as ids 20/21/22/23: "
                    + HbmFluids.AROMATICS.getId() + "/" + HbmFluids.UNSATURATEDS.getId() + "/"
                    + HbmFluids.KEROSENE.getId() + "/" + HbmFluids.CRACKOIL.getId()); return;
        }
        HbmFluid[] fluids = {HbmFluids.AROMATICS, HbmFluids.UNSATURATEDS, HbmFluids.KEROSENE, HbmFluids.CRACKOIL};
        String[] names = {"AROMATICS", "UNSATURATEDS", "KEROSENE", "CRACKOIL"};
        int[] colors = {0x68A09A, 0x628FAE, 0xFFA5D2, 0x020202};
        for (int i = 0; i < fluids.length; i++) {
            if (!fluids[i].getName().equals(names[i]) || HbmFluids.fromName(names[i]) != fluids[i]
                    || HbmFluids.fromId(20 + i) != fluids[i]) {
                helper.fail(names[i] + " is not registered under its original name and id"); return;
            }
            if (fluids[i].getColor() != colors[i]) {
                helper.fail(names[i] + " colour " + Integer.toHexString(fluids[i].getColor())
                        + " differs from the original table"); return;
            }
            if (fluids[i].getTemperature() != HbmFluid.ROOM_TEMPERATURE) {
                helper.fail(names[i] + " is not at the original room temperature"); return;
            }
            if (!fluids[i].getUnlocalizedName().equals("hbmfluid." + names[i].toLowerCase(java.util.Locale.US))) {
                helper.fail(names[i] + " does not use the original hbmfluid.* key"); return;
            }
        }

        expectTraitSet(helper, HbmFluids.AROMATICS, FT_Flammable.class, FT_Liquid.class, FT_Viscous.class, FT_Polluting.class);
        expectTraitSet(helper, HbmFluids.UNSATURATEDS, FT_Flammable.class, FT_Gaseous.class, FT_Polluting.class);
        expectTraitSet(helper, HbmFluids.KEROSENE, FT_Flammable.class, FT_Combustible.class, FT_Liquid.class, FT_Polluting.class);
        expectTraitSet(helper, HbmFluids.CRACKOIL, FT_Flammable.class, FT_Liquid.class, FT_Viscous.class, FT_Polluting.class);

        expectFlammable(helper, HbmFluids.AROMATICS, 25_000L);
        expectFlammable(helper, HbmFluids.UNSATURATEDS, 1_000_000L);
        expectFlammable(helper, HbmFluids.KEROSENE, 300_000L);
        expectFlammable(helper, HbmFluids.CRACKOIL, 10_000L);

        FT_Combustible combustible = HbmFluids.KEROSENE.getTrait(FT_Combustible.class);
        if (combustible.getGrade() != FT_Combustible.FuelGrade.AERO || combustible.getCombustionEnergy() != 1_250_000L) {
            helper.fail("KEROSENE is not the original AERO 1,250,000 combustible"); return;
        }
        if (HbmFluids.CRACKOIL.hasTrait(FT_Heatable.class)) {
            helper.fail("CRACKOIL got the HOTCRACKOIL heating step although HOTCRACKOIL is not ported"); return;
        }

        expectPollution(helper, HbmFluids.AROMATICS, 0.0002F);
        expectPollution(helper, HbmFluids.UNSATURATEDS, 0.0002F);
        expectPollution(helper, HbmFluids.KEROSENE, 0.001F);
        expectPollution(helper, HbmFluids.CRACKOIL, 0.004F);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blockKeepsOriginalPropertiesAndLoot(GameTestHelper helper) {
        Block machine = CrackerRegistration.MACHINE_CRACKER.get();
        Block part = CrackerRegistration.MACHINE_CRACKER_PART.get();
        BlockState machineState = machine.defaultBlockState();
        BlockState partState = part.defaultBlockState();

        if (machine.defaultDestroyTime() != 5.0F || part.defaultDestroyTime() != 5.0F) {
            helper.fail("Catalytic cracking tower blocks do not keep the original hardness 5"); return;
        }
        if (machine.getExplosionResistance() != 10.0F || part.getExplosionResistance() != 10.0F) {
            helper.fail("Catalytic cracking tower blocks do not keep the original blast resistance 10"); return;
        }
        if (!machineState.is(BlockTags.MINEABLE_WITH_PICKAXE) || !partState.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("Catalytic cracking tower blocks are not in the pickaxe tag"); return;
        }
        if (!machine.getLootTable().equals(new ResourceLocation(HbmPort.MOD_ID, "blocks/machine_catalytic_cracker"))) {
            helper.fail("machine_catalytic_cracker does not use hbm:blocks/machine_catalytic_cracker: " + machine.getLootTable()); return;
        }
        if (!part.getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("The invisible part carries a loot table"); return;
        }
        if (!machine.getDescriptionId().equals("block.hbm.machine_catalytic_cracker")) {
            helper.fail("The tower does not use the block.hbm.machine_catalytic_cracker key"); return;
        }

        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(1, 1, 1), machine);
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
        if (drops.size() != 1 || !drops.get(0).is(CrackerRegistration.MACHINE_CRACKER_ITEM.get())) {
            helper.fail("machine_catalytic_cracker does not drop itself exactly once"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void buildsAndDismantlesMultiblock(GameTestHelper helper) {
        if (!Arrays.equals(CrackerLayout.DIMENSIONS, EXPECTED_DIMENSIONS) || CrackerLayout.OFFSET != 3) {
            helper.fail("The tower dimensions or placement offset differ from MachineCatalyticCracker"); return;
        }
        if (CrackerLayout.ALL_DIMENSIONS.length != EXPECTED_ALL_DIMENSIONS.length) {
            helper.fail("getAllDimensions does not have the original five boxes"); return;
        }
        for (int i = 0; i < EXPECTED_ALL_DIMENSIONS.length; i++) {
            if (!Arrays.equals(CrackerLayout.ALL_DIMENSIONS[i], EXPECTED_ALL_DIMENSIONS[i])) {
                helper.fail("getAllDimensions entry " + i + " differs from the original"); return;
            }
        }
        List<BlockPos> occupied = CrackerLayout.occupiedPositions(CORE, FACING);
        if (occupied.size() != 368 || CrackerLayout.VOLUME != 368) {
            helper.fail("The tower footprint is " + occupied.size() + " instead of 368"); return;
        }
        if (CrackerLayout.occupiedPositions(CORE, Direction.NORTH).size() != 368
                || CrackerLayout.occupiedPositions(CORE, Direction.EAST).size() != 368
                || CrackerLayout.occupiedPositions(CORE, Direction.WEST).size() != 368) {
            helper.fail("The tower footprint changes with the facing"); return;
        }

        List<CrackerLayout.Port> literalPorts = List.of(
                new CrackerLayout.Port(CORE.offset(-1, 0, 3), Direction.SOUTH),
                new CrackerLayout.Port(CORE.offset(2, 0, 3), Direction.SOUTH),
                new CrackerLayout.Port(CORE.offset(-1, 0, -3), Direction.NORTH),
                new CrackerLayout.Port(CORE.offset(2, 0, -3), Direction.NORTH),
                new CrackerLayout.Port(CORE.offset(-2, 0, 2), Direction.WEST),
                new CrackerLayout.Port(CORE.offset(3, 0, 2), Direction.EAST),
                new CrackerLayout.Port(CORE.offset(-2, 0, -2), Direction.WEST),
                new CrackerLayout.Port(CORE.offset(3, 0, -2), Direction.EAST));
        List<BlockPos> literalPortCells = List.of(
                CORE.offset(-1, 0, 3),
                CORE.offset(2, 0, 3),
                CORE.offset(-1, 0, -3),
                CORE.offset(2, 0, -3),
                CORE.offset(-2, 0, 2),
                CORE.offset(3, 0, 2),
                CORE.offset(-2, 0, -2),
                CORE.offset(3, 0, -2));
        if (!CrackerLayout.ports(CORE, FACING).equals(literalPorts)) {
            helper.fail("The eight port definitions differ from TileEntityMachineCatalyticCracker.getPorts"); return;
        }
        if (CrackerLayout.portPositions(CORE, FACING).size() != 8) {
            helper.fail("The ports do not share eight cells"); return;
        }
        List<CrackerLayout.Port> northPorts = List.of(
                new CrackerLayout.Port(CORE.offset(1, 0, -3), Direction.NORTH),
                new CrackerLayout.Port(CORE.offset(-2, 0, -3), Direction.NORTH),
                new CrackerLayout.Port(CORE.offset(1, 0, 3), Direction.SOUTH),
                new CrackerLayout.Port(CORE.offset(-2, 0, 3), Direction.SOUTH),
                new CrackerLayout.Port(CORE.offset(2, 0, -2), Direction.EAST),
                new CrackerLayout.Port(CORE.offset(-3, 0, -2), Direction.WEST),
                new CrackerLayout.Port(CORE.offset(2, 0, 2), Direction.EAST),
                new CrackerLayout.Port(CORE.offset(-3, 0, 2), Direction.WEST));
        if (!CrackerLayout.ports(CORE, Direction.NORTH).equals(northPorts)) {
            helper.fail("The port rotation for a north-facing tower differs from rotatePorts"); return;
        }

        CrackerEntity cracker = buildCracker(helper, CORE);
        if (cracker == null) { helper.fail("Cracker core was not created at " + CORE); return; }

        int portEntities = 0;
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(CrackerRegistration.MACHINE_CRACKER.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(CrackerRegistration.MACHINE_CRACKER_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!CrackerPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            if (state.getValue(CrackerPartBlock.DX) != pos.getX() - CORE.getX() + 3
                    || state.getValue(CrackerPartBlock.DY) != pos.getY() - CORE.getY()
                    || state.getValue(CrackerPartBlock.DZ) != pos.getZ() - CORE.getZ() + 3) {
                helper.fail("Part at " + pos + " stores the wrong offsets"); return;
            }
            boolean shouldBePort = literalPortCells.contains(pos);
            if (state.getValue(CrackerPartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof CrackerPartEntity port)
                        || port.getFluidCore() != cracker) {
                    helper.fail("Port part at " + pos + " does not resolve to the cracker core"); return;
                }
                portEntities++;
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port part at " + pos + " carries a block entity"); return;
            }
        }
        if (portEntities != 8) { helper.fail("Expected eight port entities, found " + portEntities); return; }

        List<CrackerLayout.Port> actual = cracker.getPorts();
        BlockPos absoluteCore = helper.absolutePos(CORE);
        if (actual.size() != 8) { helper.fail("getPorts returned " + actual.size() + " entries"); return; }
        for (int i = 0; i < 8; i++) {
            CrackerLayout.Port expected = literalPorts.get(i);
            CrackerLayout.Port found = actual.get(i);
            if (!found.pos().equals(absoluteCore.offset(expected.pos().getX() - CORE.getX(),
                    expected.pos().getY() - CORE.getY(), expected.pos().getZ() - CORE.getZ()))
                    || found.side() != expected.side()) {
                helper.fail("getPorts entry " + i + " does not match the original position/direction"); return;
            }
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.above(10)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        cracker = buildCracker(helper, CORE);
        if (cracker == null) { helper.fail("Cracker core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void crackingRecipesKeepOriginalPairs(GameTestHelper helper) {
        List<CrackingRecipe> loaded = CrackingRecipes.all(helper.getLevel());
        if (loaded.size() != 12) { helper.fail(loaded.size() + " hbm:cracking recipes are loaded instead of 12"); return; }
        Map<HbmFluid, CrackingRecipe> byInput = loaded.stream()
                .collect(Collectors.toMap(CrackingRecipe::input, Function.identity()));

        expectRecipe(helper, byInput, HbmFluids.OIL, HbmFluids.CRACKOIL, 80, HbmFluids.PETROLEUM, 20);
        expectRecipe(helper, byInput, HbmFluids.BITUMEN, HbmFluids.OIL, 80, HbmFluids.AROMATICS, 20);
        expectRecipe(helper, byInput, HbmFluids.SMEAR, HbmFluids.NAPHTHA, 60, HbmFluids.PETROLEUM, 40);
        expectRecipe(helper, byInput, HbmFluids.GAS, HbmFluids.PETROLEUM, 30, HbmFluids.UNSATURATEDS, 20);
        expectRecipe(helper, byInput, HbmFluids.DIESEL, HbmFluids.KEROSENE, 40, HbmFluids.PETROLEUM, 30);
        expectRecipe(helper, byInput, HbmFluids.KEROSENE, HbmFluids.PETROLEUM, 60, HbmFluids.NONE, 0);
        // pyrofluids1 slice: the six entries previously skipped for missing fluids.
        expectRecipe(helper, byInput, HbmFluids.DIESEL_CRACK, HbmFluids.KEROSENE, 40, HbmFluids.PETROLEUM, 30);
        expectRecipe(helper, byInput, HbmFluids.WOODOIL, HbmFluids.HEATINGOIL, 40, HbmFluids.AROMATICS, 10);
        expectRecipe(helper, byInput, HbmFluids.XYLENE, HbmFluids.AROMATICS, 80, HbmFluids.PETROLEUM, 20);
        expectRecipe(helper, byInput, HbmFluids.HEATINGOIL_VACUUM, HbmFluids.HEATINGOIL, 80, HbmFluids.REFORMGAS, 20);
        expectRecipe(helper, byInput, HbmFluids.REFORMATE, HbmFluids.UNSATURATEDS, 40, HbmFluids.REFORMGAS, 60);
        expectRecipe(helper, byInput, HbmFluids.BIOGAS, HbmFluids.PETROLEUM, 20, HbmFluids.AROMATICS, 20);

        ResourceLocation typeId = net.minecraft.core.registries.BuiltInRegistries.RECIPE_TYPE.getKey(CrackerRegistration.CRACKING_TYPE.get());
        if (typeId == null || !typeId.equals(new ResourceLocation(HbmPort.MOD_ID, "cracking"))) {
            helper.fail("The recipe type is not registered as hbm:cracking"); return;
        }
        if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, "cracking/bitumen")).isEmpty()) {
            helper.fail("The ported BITUMEN cracking recipe is not in the recipe manager"); return;
        }
        for (String added : new String[]{"diesel_crack", "woodoil", "xylene", "heatingoil_vacuum", "reformate", "biogas"}) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, "cracking/" + added)).isEmpty()) {
                helper.fail("A pyrofluids1 cracking recipe is missing: " + added); return;
            }
        }

        CrackingRecipe bitumen = byInput.get(HbmFluids.BITUMEN);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        CrackingRecipe.Serializer serializer = new CrackingRecipe.Serializer();
        serializer.toNetwork(buffer, bitumen);
        CrackingRecipe copy = serializer.fromNetwork(bitumen.getId(), buffer);
        if (copy.input() != HbmFluids.BITUMEN || copy.output1().fluid() != HbmFluids.OIL
                || copy.output1().amount() != 80 || copy.output2().fluid() != HbmFluids.AROMATICS
                || copy.output2().amount() != 20 || !copy.hasSecondOutput()) {
            helper.fail("The BITUMEN cracking recipe did not survive a network round trip"); return;
        }
        if (byInput.get(HbmFluids.KEROSENE).hasSecondOutput()) {
            helper.fail("The KEROSENE entry claims a second output"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void bitumenCracksIntoOilAndAromatics(GameTestHelper helper) {
        CrackerEntity cracker = buildCracker(helper, CORE);
        if (cracker == null) { helper.fail("Cracker core was not created"); return; }
        cracker.tanks[0].setFill(1_000);
        cracker.tanks[1].setFill(2_000);

        for (int tick = 0; tick < 4; tick++) cracker.tick();
        if (cracker.tanks[0].getFill() != 1_000 || cracker.tanks[2].getFill() != 0
                || cracker.tanks[3].getFill() != 0 || cracker.tanks[4].getFill() != 0) {
            helper.fail("The tower cracked before the fifth tick"); return;
        }
        if (cracker.tanks[2].getTankType() != HbmFluids.OIL || cracker.tanks[3].getTankType() != HbmFluids.AROMATICS
                || cracker.tanks[4].getTankType() != HbmFluids.SPENTSTEAM) {
            helper.fail("The output tank types were not derived from the BITUMEN recipe"); return;
        }

        cracker.tick();
        if (cracker.tanks[0].getFill() != 800 || cracker.tanks[1].getFill() != 1_600
                || cracker.tanks[2].getFill() != 160 || cracker.tanks[3].getFill() != 40
                || cracker.tanks[4].getFill() != 4) {
            helper.fail("One call did not run the original two 100 mB + 200 mB operations: "
                    + cracker.tanks[0].getFill() + "/" + cracker.tanks[1].getFill() + "/"
                    + cracker.tanks[2].getFill() + "/" + cracker.tanks[3].getFill() + "/"
                    + cracker.tanks[4].getFill()); return;
        }

        for (int tick = 0; tick < 4; tick++) cracker.tick();
        if (cracker.tanks[0].getFill() != 800) { helper.fail("A second call ran before the fifth tick"); return; }
        cracker.tick();
        if (cracker.tanks[0].getFill() != 600 || cracker.tanks[1].getFill() != 1_200
                || cracker.tanks[2].getFill() != 320 || cracker.tanks[3].getFill() != 80
                || cracker.tanks[4].getFill() != 8) {
            helper.fail("A second five-tick period did not run exactly two operations: "
                    + cracker.tanks[0].getFill() + "/" + cracker.tanks[1].getFill() + "/"
                    + cracker.tanks[2].getFill() + "/" + cracker.tanks[3].getFill() + "/"
                    + cracker.tanks[4].getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void smearCracksIntoNaphthaAndPetroleum(GameTestHelper helper) {
        CrackerEntity cracker = buildCracker(helper, CORE);
        if (cracker == null) { helper.fail("Cracker core was not created"); return; }
        cracker.tanks[0].setTankType(HbmFluids.SMEAR);
        cracker.tanks[0].setFill(100);
        cracker.tanks[1].setFill(200);

        for (int tick = 0; tick < 5; tick++) cracker.tick();
        if (cracker.tanks[0].getFill() != 0 || cracker.tanks[1].getFill() != 0
                || cracker.tanks[2].getTankType() != HbmFluids.NAPHTHA || cracker.tanks[2].getFill() != 60
                || cracker.tanks[3].getTankType() != HbmFluids.PETROLEUM || cracker.tanks[3].getFill() != 40
                || cracker.tanks[4].getFill() != 2) {
            helper.fail("SMEAR did not crack into 60 NAPHTHA + 40 PETROLEUM + 2 SPENTSTEAM: "
                    + cracker.tanks[2].getFill() + "/" + cracker.tanks[3].getFill() + "/"
                    + cracker.tanks[4].getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void keroseneCracksIntoPetroleumOnly(GameTestHelper helper) {
        CrackerEntity cracker = buildCracker(helper, CORE);
        if (cracker == null) { helper.fail("Cracker core was not created"); return; }
        cracker.tanks[0].setTankType(HbmFluids.KEROSENE);
        cracker.tanks[0].setFill(100);
        cracker.tanks[1].setFill(200);

        for (int tick = 0; tick < 5; tick++) cracker.tick();
        if (cracker.tanks[0].getFill() != 0 || cracker.tanks[2].getTankType() != HbmFluids.PETROLEUM
                || cracker.tanks[2].getFill() != 60 || cracker.tanks[3].getTankType() != HbmFluids.NONE
                || cracker.tanks[3].getFill() != 0 || cracker.tanks[4].getFill() != 2) {
            helper.fail("The single-output KEROSENE entry did not produce 60 PETROLEUM + 2 SPENTSTEAM: "
                    + cracker.tanks[2].getFill() + "/" + cracker.tanks[3].getTankType() + "/"
                    + cracker.tanks[4].getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void oilCracksIntoCrackOilAndPetroleum(GameTestHelper helper) {
        CrackerEntity cracker = buildCracker(helper, CORE);
        if (cracker == null) { helper.fail("Cracker core was not created"); return; }
        cracker.tanks[0].setTankType(HbmFluids.OIL);
        cracker.tanks[0].setFill(1_000);
        cracker.tanks[1].setFill(5_000);

        for (int tick = 0; tick < 5; tick++) cracker.tick();
        if (cracker.tanks[0].getFill() != 800 || cracker.tanks[1].getFill() != 4_600
                || cracker.tanks[2].getTankType() != HbmFluids.CRACKOIL || cracker.tanks[2].getFill() != 160
                || cracker.tanks[3].getTankType() != HbmFluids.PETROLEUM || cracker.tanks[3].getFill() != 40
                || cracker.tanks[4].getFill() != 4) {
            helper.fail("OIL did not crack into 80 CRACKOIL + 20 PETROLEUM per operation: "
                    + cracker.tanks[2].getFill() + "/" + cracker.tanks[3].getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void insufficientInputOrSteamStops(GameTestHelper helper) {
        CrackerEntity cracker = buildCracker(helper, CORE);
        if (cracker == null) { helper.fail("Cracker core was not created"); return; }
        cracker.tanks[0].setFill(99);
        cracker.tanks[1].setFill(8_000);

        for (int tick = 0; tick < 5; tick++) cracker.tick();
        if (cracker.tanks[0].getFill() != 99 || cracker.tanks[2].getFill() != 0
                || cracker.tanks[4].getFill() != 0) {
            helper.fail("99 mB of input was enough for an operation"); return;
        }

        cracker.tanks[0].setFill(100);
        cracker.tanks[1].setFill(199);
        for (int tick = 0; tick < 5; tick++) cracker.tick();
        if (cracker.tanks[0].getFill() != 100 || cracker.tanks[1].getFill() != 199
                || cracker.tanks[2].getFill() != 0) {
            helper.fail("199 mB of steam was enough for an operation"); return;
        }

        cracker.tanks[1].setFill(200);
        for (int tick = 0; tick < 5; tick++) cracker.tick();
        if (cracker.tanks[0].getFill() != 0 || cracker.tanks[1].getFill() != 0
                || cracker.tanks[2].getFill() != 80 || cracker.tanks[3].getFill() != 20
                || cracker.tanks[4].getFill() != 2) {
            helper.fail("Exactly 100 mB input and 200 mB steam did not run one operation"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void fullOutputOrSpentSteamStops(GameTestHelper helper) {
        CrackerEntity cracker = buildCracker(helper, CORE);
        if (cracker == null) { helper.fail("Cracker core was not created"); return; }
        cracker.tanks[0].setFill(1_000);
        cracker.tanks[1].setFill(8_000);

        cracker.tanks[2].setFill(4_000);
        for (int tick = 0; tick < 5; tick++) cracker.tick();
        if (cracker.tanks[0].getFill() != 1_000 || cracker.tanks[2].getFill() != 4_000) {
            helper.fail("A full first product tank did not stop the operation"); return;
        }
        cracker.tanks[2].setFill(3_920);
        for (int tick = 0; tick < 5; tick++) cracker.tick();
        if (cracker.tanks[0].getFill() != 900 || cracker.tanks[2].getFill() != 4_000
                || cracker.tanks[3].getFill() != 20) {
            helper.fail("The operation did not run with exactly 80 mB of room in the first product tank"); return;
        }

        cracker.tanks[0].setFill(1_000);
        cracker.tanks[2].setFill(0);
        cracker.tanks[3].setTankType(HbmFluids.AROMATICS);
        cracker.tanks[3].setFill(3_981);
        for (int tick = 0; tick < 5; tick++) cracker.tick();
        if (cracker.tanks[0].getFill() != 1_000) { helper.fail("19 mB of room in the second product tank was enough"); return; }
        cracker.tanks[3].setFill(3_980);
        for (int tick = 0; tick < 5; tick++) cracker.tick();
        if (cracker.tanks[0].getFill() != 900 || cracker.tanks[3].getFill() != 4_000) {
            helper.fail("The operation did not run with exactly 20 mB of room in the second product tank"); return;
        }

        cracker.tanks[0].setFill(1_000);
        cracker.tanks[3].setFill(0);
        cracker.tanks[4].setFill(799);
        for (int tick = 0; tick < 5; tick++) cracker.tick();
        if (cracker.tanks[0].getFill() != 1_000 || cracker.tanks[4].getFill() != 799) {
            helper.fail("799 mB of spent steam did not stop the operation"); return;
        }
        cracker.tanks[4].setFill(798);
        for (int tick = 0; tick < 5; tick++) cracker.tick();
        if (cracker.tanks[0].getFill() != 900 || cracker.tanks[4].getFill() != 800) {
            helper.fail("The operation did not run with exactly 2 mB of room in the spent steam tank"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void unportedInputVoidsOutputs(GameTestHelper helper) {
        CrackerEntity cracker = buildCracker(helper, CORE);
        if (cracker == null) { helper.fail("Cracker core was not created"); return; }
        cracker.tanks[0].setTankType(HbmFluids.WATER);
        cracker.tanks[0].setFill(1_000);
        cracker.tanks[2].setFill(1_000);
        cracker.tanks[3].setFill(1_000);
        cracker.tanks[4].setFill(500);

        cracker.tick();
        if (cracker.tanks[0].getFill() != 1_000 || cracker.tanks[2].getTankType() != HbmFluids.NONE
                || cracker.tanks[2].getFill() != 0 || cracker.tanks[3].getTankType() != HbmFluids.NONE
                || cracker.tanks[3].getFill() != 0 || cracker.tanks[4].getTankType() != HbmFluids.NONE
                || cracker.tanks[4].getFill() != 0) {
            helper.fail("An input without a cracking recipe did not reset the output tanks to NONE"); return;
        }
        if (cracker.tanks[1].getTankType() != HbmFluids.STEAM) {
            helper.fail("The steam tank was reset for an unported input"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void savesAndLoadsOriginalKeys(GameTestHelper helper) {
        CrackerEntity cracker = new CrackerEntity(BlockPos.ZERO, CrackerRegistration.MACHINE_CRACKER.get().defaultBlockState());
        cracker.tanks[0].setFill(1_234);
        cracker.tanks[1].setFill(5_678);
        cracker.tanks[2].setFill(3_210);
        cracker.tanks[3].setFill(1_111);
        cracker.tanks[4].setFill(222);

        CompoundTag saved = cracker.saveWithFullMetadata();
        HbmFluid[] types = {HbmFluids.BITUMEN, HbmFluids.STEAM, HbmFluids.OIL, HbmFluids.PETROLEUM, HbmFluids.SPENTSTEAM};
        int[] fills = {1_234, 5_678, 3_210, 1_111, 222};
        int[] maxes = {4_000, 8_000, 4_000, 4_000, 800};
        for (int i = 0; i < 5; i++) {
            if (saved.getInt("tank" + i) != fills[i] || saved.getInt("tank" + i + "_max") != maxes[i]
                    || saved.getInt("tank" + i + "_type") != types[i].getId()) {
                helper.fail("Tank " + i + " does not use the original tank" + i + " NBT keys"); return;
            }
        }

        CrackerEntity loaded = new CrackerEntity(BlockPos.ZERO, CrackerRegistration.MACHINE_CRACKER.get().defaultBlockState());
        loaded.load(saved);
        for (int i = 0; i < 5; i++) {
            if (loaded.tanks[i].getTankType() != types[i] || loaded.tanks[i].getFill() != fills[i]
                    || loaded.tanks[i].getMaxFill() != maxes[i]) {
                helper.fail("Tank " + i + " did not survive save and reload"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void portsConnectThroughFluidNodespace(GameTestHelper helper) {
        FluidNodespace.clearAll();
        CrackerEntity cracker = buildCracker(helper, CORE);
        if (cracker == null) { helper.fail("Cracker core was not created"); return; }
        cracker.tick();
        cracker.tanks[2].setFill(3_000);

        CrackerLayout.Port outputPort = CrackerLayout.ports(CORE, FACING).get(5);
        BlockPos ductPos = outputPort.pos().relative(outputPort.side());
        BlockPos barrelPos = ductPos.relative(outputPort.side());
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(barrelPos, BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(barrelPos);
        if (duct == null || barrel == null) { helper.fail("Missing OIL duct or barrel"); return; }
        duct.setFluidType(HbmFluids.OIL);
        barrel.setTankType(HbmFluids.OIL);
        barrel.tank.setFill(0);

        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(outputPort.pos())) instanceof CrackerPartEntity part)
                || part.getFluidCore() != cracker) {
            helper.fail("The east output port does not resolve to the cracker core"); return;
        }

        cracker.tick();
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        cracker.tick();
        FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 3_000 || cracker.tanks[2].getFill() != 0) {
            helper.fail("OIL did not flow through the port into the barrel: barrel=" + barrel.tank.getFill()
                    + " cracker=" + cracker.tanks[2].getFill()); return;
        }

        FluidNodespace.clearAll();
        CrackerLayout.Port inputPort = CrackerLayout.ports(CORE, FACING).get(0);
        BlockPos inputDuctPos = inputPort.pos().relative(inputPort.side());
        BlockPos providerPos = inputDuctPos.relative(inputPort.side());
        helper.setBlock(inputDuctPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(providerPos, FluidRegistration.FLUID_TEST_PROVIDER.get());
        FluidDuctEntity inputDuct = (FluidDuctEntity) helper.getBlockEntity(inputDuctPos);
        FluidTestContent.ProviderEntity provider = (FluidTestContent.ProviderEntity) helper.getBlockEntity(providerPos);
        if (inputDuct == null || provider == null) { helper.fail("Missing BITUMEN duct or provider"); return; }
        inputDuct.setFluidType(HbmFluids.BITUMEN);
        provider.tank.setTankType(HbmFluids.BITUMEN);
        provider.tank.setFill(800);
        cracker.tanks[0].setTankType(HbmFluids.BITUMEN);
        cracker.tanks[0].setFill(0);

        cracker.tick();
        inputDuct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        cracker.tick();
        FluidNodespace.tick(helper.getLevel());
        if (cracker.tanks[0].getFill() != 800 || provider.tank.getFill() != 0) {
            helper.fail("BITUMEN did not flow through the port into the input tank: " + cracker.tanks[0].getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void noGuiMatchesTheOriginalAndIdentifierRetypes(GameTestHelper helper) {
        Block machine = CrackerRegistration.MACHINE_CRACKER.get();
        if (machine instanceof MenuProvider) { helper.fail("The original cracking tower has no GUI, but the block is a MenuProvider"); return; }

        CrackerEntity cracker = buildCracker(helper, CORE);
        if (cracker == null) { helper.fail("Cracker core was not created"); return; }

        Player player = helper.makeMockPlayer();
        InteractionResult result = useAt(helper, CORE, player);
        if (result.consumesAction()) { helper.fail("A right click without a fluid identifier was consumed"); return; }

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemFluidIdentifier.create(HbmFluids.AROMATICS, HbmFluids.NONE));
        result = useAt(helper, CORE, player);
        if (!result.consumesAction() || cracker.tanks[0].getTankType() != HbmFluids.AROMATICS) {
            helper.fail("The identifier did not retype the input tank on the core"); return;
        }

        BlockPos portCell = CrackerLayout.ports(CORE, FACING).get(2).pos();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemFluidIdentifier.create(HbmFluids.SMEAR, HbmFluids.NONE));
        result = useAt(helper, portCell, player);
        if (!result.consumesAction() || cracker.tanks[0].getTankType() != HbmFluids.SMEAR) {
            helper.fail("The identifier did not retype the input tank through a shell"); return;
        }

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemFluidIdentifier.create(HbmFluids.GAS, HbmFluids.NONE));
        player.setShiftKeyDown(true);
        result = useAt(helper, CORE, player);
        if (!result.consumesAction() || cracker.tanks[0].getTankType() != HbmFluids.SMEAR) {
            helper.fail("A shift right click retyped the tank or was not consumed"); return;
        }
        helper.succeed();
    }

    private static void expectRecipe(GameTestHelper helper, Map<HbmFluid, CrackingRecipe> byInput, HbmFluid input,
            HbmFluid output1, int amount1, HbmFluid output2, int amount2) {
        CrackingRecipe recipe = byInput.get(input);
        if (recipe == null) { helper.fail("No hbm:cracking recipe for " + input); return; }
        if (recipe.output1().fluid() != output1 || recipe.output1().amount() != amount1
                || recipe.output2().fluid() != output2 || recipe.output2().amount() != amount2) {
            helper.fail(input + " is not the original " + amount1 + " " + output1 + " + " + amount2 + " " + output2);
        }
    }

    private static CrackerEntity buildCracker(GameTestHelper helper, BlockPos core) {
        BlockPos anchor = core.relative(FACING, CrackerLayout.OFFSET);
        BlockState state = CrackerRegistration.MACHINE_CRACKER.get().defaultBlockState().setValue(CrackerBlock.FACING, FACING);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((CrackerBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof CrackerEntity cracker ? cracker : null;
    }

    private static InteractionResult useAt(GameTestHelper helper, BlockPos relative, Player player) {
        BlockPos absolute = helper.absolutePos(relative);
        BlockState state = helper.getLevel().getBlockState(absolute);
        return state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
    }

    @SafeVarargs
    private static void expectTraitSet(GameTestHelper helper, HbmFluid fluid, Class<? extends FluidTrait>... classes) {
        List<Class<? extends FluidTrait>> expected = Arrays.asList(classes);
        if (fluid.getTraits().size() != expected.size()) {
            helper.fail(fluid.getName() + " has " + fluid.getTraits().size() + " traits, expected " + expected); return;
        }
        for (Class<? extends FluidTrait> clazz : classes) {
            if (!fluid.hasTrait(clazz)) {
                helper.fail(fluid.getName() + " is missing " + clazz.getSimpleName()); return;
            }
        }
    }

    private static void expectFlammable(GameTestHelper helper, HbmFluid fluid, long energy) {
        FT_Flammable trait = fluid.getTrait(FT_Flammable.class);
        if (trait == null || trait.getHeatEnergy() != energy) {
            helper.fail(fluid.getName() + " flammable energy is not " + energy); return;
        }
    }

    private static void expectPollution(GameTestHelper helper, HbmFluid fluid, float soot) {
        FT_Polluting trait = fluid.getTrait(FT_Polluting.class);
        if (trait == null) { helper.fail(fluid.getName() + " has no pollution trait"); return; }
        Float burn = trait.burnMap.get(PollutionType.SOOT);
        Float release = trait.releaseMap.get(PollutionType.POISON);
        if (burn == null || Float.compare(burn, soot) != 0 || release == null || Float.compare(release, 0.00005F) != 0) {
            helper.fail(fluid.getName() + " pollution does not match the original trait: " + burn + "/" + release); return;
        }
    }
}
