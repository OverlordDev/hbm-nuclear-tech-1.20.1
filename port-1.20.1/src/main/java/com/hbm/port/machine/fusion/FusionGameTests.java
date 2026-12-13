package com.hbm.port.machine.fusion;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the fusion stage 1 slice: block properties, the original 15 x 15 x 5 layout,
 * assembly from a placed controller and from a component shell, dismantling, the klystron energy
 * push, the ignition threshold, the plasma output and fuel/power arithmetic, the coolant loop, the
 * creative klystron and the NBT round trips.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class FusionGameTests {
    private static final String TEMPLATE = "fusion_layout";
    /** Controller position inside the 21 x 9 x 21 plot; the shell spans 3..17 in x and z. */
    private static final BlockPos CORE = new BlockPos(10, 1, 10);
    private static final BlockPos KLYSTRON = new BlockPos(18, 1, 10);
    private static final Direction SIDE = Direction.EAST;

    @GameTest(template = TEMPLATE)
    public static void blocksMatchTheOriginal(GameTestHelper helper) {
        Block[] machineBlocks = {
                FusionRegistration.FUSION_COMPONENT.get(), FusionRegistration.FUSION_TORUS.get(),
                FusionRegistration.FUSION_KLYSTRON.get(), FusionRegistration.FUSION_KLYSTRON_CREATIVE.get(),
                FusionRegistration.FUSION_HATCH.get(), FusionRegistration.STRUCT_TORUS_CORE.get()
        };
        float[] resistances = {30F, 60F, 60F, 60F, 10F, 10F};
        for (int i = 0; i < machineBlocks.length; i++) {
            Block block = machineBlocks[i];
            if (block.defaultDestroyTime() != 5F) {
                helper.fail("Fusion block hardness is not the original 5: " + block); return;
            }
            if (block.getExplosionResistance() != resistances[i]) {
                helper.fail("Fusion block resistance is not the original " + resistances[i] + ": " + block); return;
            }
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail("Fusion block is missing the pickaxe tag: " + block); return;
            }
            if (block.asItem() == Items.AIR) {
                helper.fail("Fusion block has no item: " + block); return;
            }
        }
        if (FusionRegistration.STRUCT_TORUS_CORE.get().defaultBlockState().getLightEmission() != 15) {
            helper.fail("struct_torus_core does not emit the original light level 1.0"); return;
        }
        if (FusionRegistration.FUSION_TORUS_PART.get().asItem() != Items.AIR) {
            helper.fail("The hidden fusion_torus_part unexpectedly has an item"); return;
        }
        BlockState variant3 = FusionRegistration.FUSION_COMPONENT.get().defaultBlockState()
                .setValue(FusionComponentBlock.VARIANT, 3);
        if (variant3.getValue(FusionComponentBlock.VARIANT) != 3) {
            helper.fail("fusion_component does not expose the four original variants"); return;
        }
        if (FusionComponentItem.variantOf(ItemStack.EMPTY) != 0 || FusionComponentItem.variantOf(FusionComponentItem.createStack(2, 1)) != 2) {
            helper.fail("fusion_component item variant tag round trip failed"); return;
        }
        if (FusionKlystronBlock.facing(FusionRegistration.FUSION_KLYSTRON.get().defaultBlockState()) != Direction.NORTH) {
            helper.fail("fusion_klystron does not expose the horizontal facing property"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void layoutMatchesTheOriginal(GameTestHelper helper) {
        int[] counts = FusionLayout.variantCounts();
        if (counts[0] != 484 || counts[1] != 160 || counts[2] != 281) {
            helper.fail("Layout variant counts are not the original 484/160/281: " + counts[0] + "/" + counts[1] + "/" + counts[2]); return;
        }
        int air = 0;
        int occupied = 0;
        for (int dy = 0; dy < FusionLayout.HEIGHT; dy++) {
            for (int dx = -FusionLayout.RADIUS; dx <= FusionLayout.RADIUS; dx++) {
                for (int dz = -FusionLayout.RADIUS; dz <= FusionLayout.RADIUS; dz++) {
                    if (FusionLayout.at(dx, dy, dz) == 0) air++;
                    else occupied++;
                }
            }
        }
        if (occupied != 925 || air != 200) {
            helper.fail("Layout cell counts are not the original 925 occupied / 200 air: " + occupied + "/" + air); return;
        }
        if (FusionLayout.at(0, 0, 0) != 3 || !FusionLayout.isCoreCell(0, 0, 0)) {
            helper.fail("The controller cell is not the original motor cell at the layout centre"); return;
        }
        if (FusionLayout.at(0, 2, 0) != 3 || FusionLayout.at(0, 1, 0) != 3 || FusionLayout.at(0, 4, 0) != 3) {
            helper.fail("The vertical layer mirror of the original layout is wrong"); return;
        }
        int ports = 0;
        for (int[] port : FusionLayout.PORTS) {
            if (FusionLayout.at(port[0], port[1], port[2]) == 0) {
                helper.fail("A port cell points at air: " + port[0] + "/" + port[1] + "/" + port[2]); return;
            }
            ports++;
        }
        if (ports != 26) {
            helper.fail("The original port list has 26 cells, got " + ports); return;
        }
        BlockPos core = new BlockPos(10, 4, 10);
        if (!FusionLayout.nodePos(core, Direction.NORTH).equals(new BlockPos(10, 6, 3))
                || !FusionLayout.nodePos(core, Direction.EAST).equals(new BlockPos(17, 6, 10))) {
            helper.fail("The four network nodes are not at core + dir * 7, y + 2"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void assemblesAndDismantlesTheVessel(GameTestHelper helper) {
        FusionNodes.clearAll();
        ServerLevel level = helper.getLevel();
        BlockPos core = helper.absolutePos(CORE);
        level.setBlock(core, FusionRegistration.FUSION_TORUS.get().defaultBlockState(), Block.UPDATE_ALL);
        FusionTorusBlock.buildShell(level, core);

        FusionTorusEntity torus = level.getBlockEntity(core) instanceof FusionTorusEntity entity ? entity : null;
        if (torus == null) {
            helper.fail("The fusion torus block entity was not created"); return;
        }
        if (!level.getBlockState(core).is(FusionRegistration.FUSION_TORUS.get())) {
            helper.fail("The controller block is missing"); return;
        }

        int parts = 0;
        for (int dy = 0; dy < FusionLayout.HEIGHT; dy++) {
            for (int dx = -FusionLayout.RADIUS; dx <= FusionLayout.RADIUS; dx++) {
                for (int dz = -FusionLayout.RADIUS; dz <= FusionLayout.RADIUS; dz++) {
                    int variant = FusionLayout.at(dx, dy, dz);
                    if (variant == 0 || FusionLayout.isCoreCell(dx, dy, dz)) continue;
                    BlockState state = level.getBlockState(core.offset(dx, dy, dz));
                    if (!state.is(FusionRegistration.FUSION_TORUS_PART.get())) {
                        helper.fail("Missing vessel part at " + dx + "/" + dy + "/" + dz); return;
                    }
                    if (state.getValue(FusionTorusPartBlock.VARIANT) != variant - 1) {
                        helper.fail("Wrong part variant at " + dx + "/" + dy + "/" + dz); return;
                    }
                    if (FusionTorusPartBlock.core(core.offset(dx, dy, dz), state).equals(core) == false) {
                        helper.fail("Part at " + dx + "/" + dy + "/" + dz + " does not point at the core"); return;
                    }
                    parts++;
                }
            }
        }
        if (parts != 924) {
            helper.fail("The assembled vessel should have 924 parts, got " + parts); return;
        }
        BlockPos port = FusionTorusBlock.portPos(core, 2);
        if (!(level.getBlockEntity(port) instanceof FusionTorusPortEntity portEntity)
                || portEntity.core() != torus) {
            helper.fail("A vessel port cell does not proxy to the controller"); return;
        }
        if (level.getBlockEntity(FusionTorusBlock.portPos(core, 1)) != torus) {
            helper.fail("The controller cell is not the controller port"); return;
        }
        if (level.getBlockEntity(core.offset(1, 0, 0)) != null) {
            helper.fail("A plain vessel cell carries a block entity"); return;
        }

        // Breaking any shell cell destroys the controller with the original single item drop.
        BlockPos part = core.offset(6, 0, 0);
        level.destroyBlock(part, false);
        if (!level.getBlockState(core).isAir()) {
            helper.fail("Breaking a vessel part did not remove the controller"); return;
        }
        for (int dy = 0; dy < FusionLayout.HEIGHT; dy++) {
            for (int dx = -FusionLayout.RADIUS; dx <= FusionLayout.RADIUS; dx++) {
                for (int dz = -FusionLayout.RADIUS; dz <= FusionLayout.RADIUS; dz++) {
                    if (level.getBlockState(core.offset(dx, dy, dz)).is(FusionRegistration.FUSION_TORUS_PART.get())) {
                        helper.fail("A vessel part survived the dismantle at " + dx + "/" + dy + "/" + dz); return;
                    }
                }
            }
        }
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(
                core.getX() - 8, core.getY() - 1, core.getZ() - 8,
                core.getX() + 9, core.getY() + 6, core.getZ() + 9));
        boolean found = false;
        for (ItemEntity drop : drops) if (drop.getItem().is(FusionRegistration.FUSION_TORUS_ITEM.get())) found = true;
        if (!found) {
            helper.fail("Dismantling did not drop the fusion_torus item"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void assemblesFromTheComponentShell(GameTestHelper helper) {
        FusionNodes.clearAll();
        ServerLevel level = helper.getLevel();
        BlockPos core = helper.absolutePos(CORE);
        for (int dy = 0; dy < FusionLayout.HEIGHT; dy++) {
            for (int dx = -FusionLayout.RADIUS; dx <= FusionLayout.RADIUS; dx++) {
                for (int dz = -FusionLayout.RADIUS; dz <= FusionLayout.RADIUS; dz++) {
                    int variant = FusionLayout.at(dx, dy, dz);
                    if (variant == 0) continue;
                    level.setBlock(core.offset(dx, dy, dz), FusionRegistration.FUSION_COMPONENT.get().defaultBlockState()
                            .setValue(FusionComponentBlock.VARIANT, variant), Block.UPDATE_ALL);
                }
            }
        }
        level.setBlock(core, FusionRegistration.STRUCT_TORUS_CORE.get().defaultBlockState(), Block.UPDATE_ALL);
        if (!(level.getBlockEntity(core) instanceof FusionStructCoreEntity)) {
            helper.fail("struct_torus_core did not create its block entity"); return;
        }
        if (!FusionTorusBlock.assembleFromComponents(level, core)) {
            helper.fail("The completed component shell did not assemble"); return;
        }
        if (!level.getBlockState(core).is(FusionRegistration.FUSION_TORUS.get())
                || !(level.getBlockEntity(core) instanceof FusionTorusEntity)) {
            helper.fail("The structure core was not replaced by the controller"); return;
        }
        if (!level.getBlockState(core.offset(7, 2, 0)).is(FusionRegistration.FUSION_TORUS_PART.get())) {
            helper.fail("The component shell was not converted into vessel parts"); return;
        }

        // A single wrong component must reject the conversion.
        BlockPos wrong = core.offset(1, 0, 0);
        level.setBlock(wrong, Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL);
        if (FusionTorusBlock.assembleFromComponents(level, core)) {
            helper.fail("A vessel with a dirt cell assembled"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void klystronChargesTheTorus(GameTestHelper helper) {
        FusionTorusEntity torus = placeTorus(helper);
        if (torus == null) { helper.fail("No torus"); return; }
        torus.tick();
        if (torus.klystronEnergy != 0L) {
            helper.fail("The torus collected klystron energy without a klystron"); return;
        }

        BlockPos klystronPos = helper.absolutePos(KLYSTRON);
        helper.getLevel().setBlock(klystronPos, FusionRegistration.FUSION_KLYSTRON.get().defaultBlockState()
                .setValue(FusionKlystronBlock.FACING, SIDE), Block.UPDATE_ALL);
        if (!(helper.getLevel().getBlockEntity(klystronPos) instanceof FusionKlystronEntity klystron)) {
            helper.fail("The klystron block entity was not created"); return;
        }
        klystron.power = 50_000_000L;
        klystron.compair.setFill(FusionKlystronEntity.AIR_TANK);
        klystron.outputTarget = FusionKlystronEntity.MAX_OUTPUT;

        klystron.tick();
        if (klystron.output != 1_000_000L) {
            helper.fail("The klystron output is not the original 1,000,000 KyU: " + klystron.output); return;
        }
        if (klystron.power != 49_000_000L) {
            helper.fail("The klystron did not consume its output as power: " + klystron.power); return;
        }
        if (klystron.compair.getFill() != FusionKlystronEntity.AIR_TANK - FusionKlystronEntity.AIR_CONSUMPTION) {
            helper.fail("The klystron air draw is not the original 2,500 mB/tick: " + klystron.compair.getFill()); return;
        }
        if (torus.klystronEnergy != 1_000_000L) {
            helper.fail("The torus did not receive the klystron output: " + torus.klystronEnergy); return;
        }

        // A klystron facing away from the vessel must not connect.
        torus.klystronEnergy = 0L;
        helper.getLevel().setBlock(klystronPos, helper.getLevel().getBlockState(klystronPos)
                .setValue(FusionKlystronBlock.FACING, SIDE.getOpposite()), Block.UPDATE_ALL);
        if (helper.getLevel().getBlockEntity(klystronPos) instanceof FusionKlystronEntity turned) {
            turned.power = 50_000_000L;
            turned.compair.setFill(FusionKlystronEntity.AIR_TANK);
            turned.outputTarget = FusionKlystronEntity.MAX_OUTPUT;
            turned.tick();
        }
        if (torus.klystronEnergy != 0L) {
            helper.fail("A klystron facing away charged the torus: " + torus.klystronEnergy); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void belowIgnitionNoPlasma(GameTestHelper helper) {
        FusionTorusEntity torus = preparedTorus(helper);
        if (torus == null) return;
        torus.klystronEnergy = 749_999L;
        torus.tick();
        if (torus.didProcess || torus.plasmaEnergy != 0L) {
            helper.fail("The torus ignited below the 750,000 KyU ignition threshold"); return;
        }
        if (torus.tanks[0].getFill() != FusionTorusEntity.TANK_CAPACITY) {
            helper.fail("The torus consumed fuel without plasma"); return;
        }
        if (torus.power != 5_000_000L) {
            helper.fail("The torus consumed power without plasma"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void ignitesAtTheThresholdAndOutputsTheOriginalValues(GameTestHelper helper) {
        FusionTorusEntity torus = preparedTorus(helper);
        if (torus == null) return;
        TestReceiver receiver = new TestReceiver();
        FusionNodes.addReceiver(helper.getLevel(), FusionNodes.Kind.PLASMA, FusionLayout.nodePos(torus.getBlockPos(), SIDE), receiver);

        torus.klystronEnergy = 750_000L;
        torus.tick();

        if (!torus.didProcess) { helper.fail("The torus did not ignite at the original 750,000 KyU"); return; }
        if (torus.plasmaEnergy != 1_000_000L) {
            helper.fail("The plasma output is not the original 1,000,000 TU: " + torus.plasmaEnergy); return;
        }
        if (torus.fuelConsumption != 1D) {
            helper.fail("The fuel consumption factor is not 1.0: " + torus.fuelConsumption); return;
        }
        if (torus.tanks[0].getFill() != FusionTorusEntity.TANK_CAPACITY - 20) {
            helper.fail("The deuterium consumption is not the original 20 mB/tick: " + torus.tanks[0].getFill()); return;
        }
        if (torus.power != 5_000_000L - FusionRecipes.SOLENOID) {
            helper.fail("The torus power cost is not the original 25,000 HE/tick: " + torus.power); return;
        }
        if (torus.klystronEnergy != 0L) {
            helper.fail("The torus did not clear the collected klystron energy"); return;
        }
        if (receiver.power != 1_000_000L || receiver.flux != 50D
                || receiver.r != 1F || receiver.g != 0.2F || receiver.b != 0.2F) {
            helper.fail("The receiver did not get the original 1,000,000 TU / 50 flux / RGB: "
                    + receiver.power + " / " + receiver.flux + " / " + receiver.r + "," + receiver.g + "," + receiver.b); return;
        }
        if (torus.progress <= 0D || torus.progress >= 1D) {
            helper.fail("The recipe progress did not advance by the original 1%: " + torus.progress); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void powerAndFuelScaleTheOutput(GameTestHelper helper) {
        FusionTorusEntity torus = preparedTorus(helper);
        if (torus == null) return;
        torus.power = 2_500_000L;
        torus.klystronEnergy = 750_000L;
        torus.tick();
        if (!torus.didProcess || torus.plasmaEnergy != 500_000L || torus.fuelConsumption != 0.5D) {
            helper.fail("Half power did not halve the plasma output and fuel use: "
                    + torus.plasmaEnergy + " / " + torus.fuelConsumption); return;
        }
        if (torus.tanks[0].getFill() != FusionTorusEntity.TANK_CAPACITY - 10) {
            helper.fail("Half power did not consume the original 10 mB/tick: " + torus.tanks[0].getFill()); return;
        }
        if (torus.power != 2_500_000L - 12_500L) {
            helper.fail("Half power did not consume the original 12,500 HE/tick: " + torus.power); return;
        }
        if (FusionTorusEntity.getOuputIntensity(1) != 1D || FusionTorusEntity.getOuputIntensity(2) != 0.625D
                || FusionTorusEntity.getOuputIntensity(3) != 0.5D || FusionTorusEntity.getOuputIntensity(4) != 0.4375D) {
            helper.fail("The original plasma output intensities changed"); return;
        }
        if (Math.abs(FusionTorusEntity.getSpeedScaled(100D, 49.9D) - 0.998D) > 1e-9D
                || FusionTorusEntity.getSpeedScaled(100D, 50D) != 1D
                || FusionTorusEntity.getSpeedScaled(0D, 10D) != 0D) {
            helper.fail("getSpeedScaled does not match the original ramp"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void coolantLoopMatchesTheOriginal(GameTestHelper helper) {
        FusionTorusEntity torus = placeTorus(helper);
        if (torus == null) return;
        torus.temperature = 293F;
        torus.coolantTanks[0].setFill(4_000);
        torus.tickTemperature();
        if (torus.temperature != 285.5F) {
            helper.fail("The first cooling tick is not the original 285.5 K: " + torus.temperature); return;
        }
        if (torus.coolantTanks[0].getFill() != 3_985 || torus.coolantTanks[1].getFill() != 15) {
            helper.fail("The coolant loop did not move the original 15 mB: "
                    + torus.coolantTanks[0].getFill() + "/" + torus.coolantTanks[1].getFill()); return;
        }
        torus.coolantTanks[0].setFill(0);
        torus.temperature = 293F;
        torus.tickTemperature();
        if (torus.temperature != 293F) {
            helper.fail("The torus cooled without coolant"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void creativeKlystronFeedsMaxInput(GameTestHelper helper) {
        FusionTorusEntity torus = placeTorus(helper);
        if (torus == null) return;
        torus.tick();
        BlockPos pos = helper.absolutePos(KLYSTRON);
        helper.getLevel().setBlock(pos, FusionRegistration.FUSION_KLYSTRON_CREATIVE.get().defaultBlockState()
                .setValue(FusionKlystronBlock.FACING, SIDE), Block.UPDATE_ALL);
        if (!(helper.getLevel().getBlockEntity(pos) instanceof FusionKlystronCreativeEntity creative)) {
            helper.fail("The creative klystron block entity was not created"); return;
        }
        creative.tick();
        if (!creative.isConnected) {
            helper.fail("The creative klystron did not connect"); return;
        }
        if (torus.klystronEnergy != FusionRecipes.MAX_INPUT || FusionRecipes.MAX_INPUT != 10_000_000L) {
            helper.fail("The creative klystron did not feed the original 10,000,000 KyU: " + torus.klystronEnergy); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void recipeTableMatchesTheOriginal(GameTestHelper helper) {
        if (FusionRecipes.ALL.size() != 10) {
            helper.fail("The fusion recipe table does not have the original ten entries"); return;
        }
        FusionRecipes.FusionRecipe dd = FusionRecipes.byName("fus.dd");
        if (dd == null || dd.ignitionTemp != 750_000L || dd.outputTemp != 1_000_000L || dd.neutronFlux != 50D
                || dd.power != 25_000L || dd.duration != 100 || dd.inputAmounts[0] != 20
                || dd.inputFluids[0] != HbmFluids.DEUTERIUM || dd.outputFluid != HbmFluids.HELIUM4
                || dd.outputAmount != 1_000 || dd.hasItemOutput()) {
            helper.fail("fus.dd does not match the original entry"); return;
        }
        FusionRecipes.FusionRecipe tcl = FusionRecipes.byName("fus.tcl");
        if (tcl == null || tcl.ignitionTemp != 2_500_000L || tcl.outputTemp != 6_250_000L || tcl.neutronFlux != 500D
                || tcl.r != 0.8F || tcl.g != 0.6F || tcl.b != 0.4F || !tcl.hasItemOutput()
                || !tcl.outputItem().is(com.hbm.port.material.missing.MissingItemsRegistration.item("powder_chlorophyte"))) {
            helper.fail("fus.tcl does not match the original entry"); return;
        }
        FusionRecipes.FusionRecipe stellar = FusionRecipes.byName("fus.stellar");
        if (stellar == null || stellar.ignitionTemp != 10_000_000L || stellar.outputTemp != 50_000_000L
                || stellar.neutronFlux != 10_000D || stellar.inputAmounts[0] != 5) {
            helper.fail("fus.stellar does not match the original entry"); return;
        }
        if (FusionRecipes.byName("null") != null || FusionRecipes.byName("nope") != null
                || FusionRecipes.indexOf("fus.dt") != 2) {
            helper.fail("Recipe lookup does not use the original order"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void nbtRoundTrips(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FusionTorusEntity torus = new FusionTorusEntity(helper.absolutePos(CORE), FusionRegistration.FUSION_TORUS.get().defaultBlockState());
        torus.setLevel(level);
        torus.power = 1_234_567L;
        torus.temperature = 200F;
        torus.recipe = "fus.dt";
        torus.progress = 0.25D;
        torus.bonus = 0.75D;
        torus.klystronEnergy = 900_000L;
        torus.plasmaEnergy = 3_750_000L;
        torus.fuelConsumption = 0.5D;
        torus.tanks[0].setTankType(HbmFluids.DEUTERIUM);
        torus.tanks[0].setFill(1_000);
        torus.coolantTanks[0].setFill(2_000);
        CompoundTag tag = torus.saveWithoutMetadata();

        FusionTorusEntity loaded = new FusionTorusEntity(helper.absolutePos(CORE), FusionRegistration.FUSION_TORUS.get().defaultBlockState());
        loaded.setLevel(level);
        loaded.load(tag);
        if (loaded.power != 1_234_567L || loaded.temperature != 200F || !"fus.dt".equals(loaded.recipe)
                || loaded.progress != 0.25D || loaded.bonus != 0.75D || loaded.klystronEnergy != 900_000L
                || loaded.plasmaEnergy != 3_750_000L || loaded.fuelConsumption != 0.5D
                || loaded.tanks[0].getTankType() != HbmFluids.DEUTERIUM || loaded.tanks[0].getFill() != 1_000
                || loaded.coolantTanks[0].getFill() != 2_000) {
            helper.fail("The torus NBT did not round trip"); return;
        }
        if (loaded.getUpdateTag().getLong("power") != 1_234_567L) {
            helper.fail("The torus update tag does not carry the saved state"); return;
        }

        FusionKlystronEntity klystron = new FusionKlystronEntity(helper.absolutePos(KLYSTRON), FusionRegistration.FUSION_KLYSTRON.get().defaultBlockState());
        klystron.setLevel(level);
        klystron.power = 42_000_000L;
        klystron.maxPower = 100_000_000L;
        klystron.outputTarget = 1_000_000L;
        klystron.compair.setFill(100_000);
        CompoundTag klystronTag = klystron.saveWithoutMetadata();

        FusionKlystronEntity loadedKlystron = new FusionKlystronEntity(helper.absolutePos(KLYSTRON), FusionRegistration.FUSION_KLYSTRON.get().defaultBlockState());
        loadedKlystron.setLevel(level);
        loadedKlystron.load(klystronTag);
        if (loadedKlystron.power != 42_000_000L || loadedKlystron.maxPower != 100_000_000L
                || loadedKlystron.outputTarget != 1_000_000L || loadedKlystron.compair.getFill() != 100_000) {
            helper.fail("The klystron NBT did not round trip"); return;
        }
        helper.succeed();
    }

    /// HELPERS ///

    private static FusionTorusEntity placeTorus(GameTestHelper helper) {
        FusionNodes.clearAll();
        ServerLevel level = helper.getLevel();
        BlockPos core = helper.absolutePos(CORE);
        level.setBlock(core, FusionRegistration.FUSION_TORUS.get().defaultBlockState(), Block.UPDATE_ALL);
        FusionTorusBlock.buildShell(level, core);
        if (level.getBlockEntity(core) instanceof FusionTorusEntity torus) return torus;
        helper.fail("The fusion torus block entity was not created");
        return null;
    }

    /** Torus cooled to the original 123 K target, half-full power and one full deuterium tank. */
    private static FusionTorusEntity preparedTorus(GameTestHelper helper) {
        FusionTorusEntity torus = placeTorus(helper);
        if (torus == null) return null;
        torus.temperature = FusionTorusEntity.TEMPERATURE_TARGET;
        torus.coolantTanks[0].setFill(FusionTorusEntity.COOLANT_CAPACITY);
        torus.power = 5_000_000L;
        torus.setRecipe("fus.dd");
        torus.tanks[0].setTankType(HbmFluids.DEUTERIUM);
        torus.tanks[0].setFill(FusionTorusEntity.TANK_CAPACITY);
        return torus;
    }

    /** Original-interface receiver used to observe the plasma output. */
    private static final class TestReceiver implements IFusionPowerReceiver {
        long power;
        double flux;
        float r;
        float g;
        float b;

        @Override public boolean receivesFusionPower() { return true; }

        @Override
        public void receiveFusionPower(long fusionPower, double neutronPower, float r, float g, float b) {
            this.power = fusionPower;
            this.flux = neutronPower;
            this.r = r;
            this.g = g;
            this.b = b;
        }
    }
}
