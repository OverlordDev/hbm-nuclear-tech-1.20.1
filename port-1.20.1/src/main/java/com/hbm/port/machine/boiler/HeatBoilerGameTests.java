package com.hbm.port.machine.boiler;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.FluidTestContent;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.firebox.FireboxEntity;
import com.hbm.port.machine.firebox.FireboxRegistration;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the copper heat boiler: multiblock placement and dismantling, identifier tank
 * selection, the exact heat pull/decay and 200 TU water conversion, NBT keys, port directions,
 * water input and steam output through real ducts, and the water bucket/bottle container entries.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class HeatBoilerGameTests {
    private static final Direction FACING = Direction.SOUTH;
    private static final BlockPos CORE = new BlockPos(2, 1, 2);

    @GameTest(template = "blast_layout")
    public static void boilerBuildsAndDismantlesMultiblock(GameTestHelper helper) {
        HeatBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }
        if (!helper.getLevel().getBlockState(helper.absolutePos(CORE)).is(BoilerRegistration.MACHINE_BOILER.get())) {
            helper.fail("The clicked anchor was not moved to the core position"); return;
        }

        List<BlockPos> occupied = HeatBoilerLayout.occupiedPositions(CORE);
        if (occupied.size() != HeatBoilerLayout.VOLUME) { helper.fail("Boiler volume is not 36 blocks"); return; }
        int portEntities = 0;
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(BoilerRegistration.MACHINE_BOILER.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(BoilerRegistration.MACHINE_BOILER_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!HeatBoilerPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = HeatBoilerLayout.isPort(CORE, FACING, pos);
            if (state.getValue(HeatBoilerPartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof HeatBoilerPortEntity port)
                        || port.getFluidCore() != boiler) {
                    helper.fail("Port part at " + pos + " does not resolve to the boiler core"); return;
                }
                portEntities++;
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port shell at " + pos + " carries a block entity"); return;
            }
        }
        if (portEntities != 3) { helper.fail("Expected three port entities, found " + portEntities); return; }

        List<HeatBoilerEntity.Port> ports = boiler.getPorts();
        BlockPos absoluteCore = helper.absolutePos(CORE);
        Direction lateral = FACING.getClockWise();
        if (!ports.get(0).equals(new HeatBoilerEntity.Port(absoluteCore.relative(lateral), lateral))
                || !ports.get(1).equals(new HeatBoilerEntity.Port(absoluteCore.relative(lateral.getOpposite()), lateral.getOpposite()))
                || !ports.get(2).equals(new HeatBoilerEntity.Port(absoluteCore.above(3), Direction.UP))) {
            helper.fail("getPorts does not match the original lateral/up ports"); return;
        }
        if (HeatBoilerLayout.lateral(Direction.NORTH) != Direction.EAST
                || HeatBoilerLayout.lateral(Direction.EAST) != Direction.SOUTH
                || HeatBoilerLayout.lateral(Direction.SOUTH) != Direction.WEST
                || HeatBoilerLayout.lateral(Direction.WEST) != Direction.NORTH) {
            helper.fail("Lateral rotation does not match ForgeDirection.getRotation(UP)"); return;
        }

        BlockPos shell = CORE.offset(0, 1, 0);
        helper.getLevel().destroyBlock(helper.absolutePos(shell), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void identifierSetsWaterTankType(GameTestHelper helper) {
        HeatBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }

        boiler.waterTank().setTankType(HbmFluids.NONE);
        Player player = helper.makeMockPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemFluidIdentifier.create(HbmFluids.WATER, HbmFluids.STEAM));
        InteractionResult result = useAt(helper, CORE, player);
        if (!result.consumesAction() || boiler.waterTank().getTankType() != HbmFluids.WATER) {
            helper.fail("The identifier did not set the water tank type on the core"); return;
        }

        boiler.waterTank().setTankType(HbmFluids.NONE);
        BlockPos port = CORE.relative(FACING.getClockWise());
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemFluidIdentifier.create(HbmFluids.WATER, HbmFluids.AIRBLAST));
        result = useAt(helper, port, player);
        if (!result.consumesAction() || boiler.waterTank().getTankType() != HbmFluids.WATER) {
            helper.fail("The identifier did not set the water tank type through a port shell"); return;
        }

        boiler.waterTank().setTankType(HbmFluids.NONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemFluidIdentifier.create(HbmFluids.FLUE, HbmFluids.WATER));
        result = useAt(helper, CORE, player);
        if (!result.consumesAction() || boiler.waterTank().getTankType() != HbmFluids.NONE) {
            helper.fail("A non-boilable identifier type changed the water tank"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void noConversionWithoutHeat(GameTestHelper helper) {
        HeatBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }
        boiler.waterTank().setTankType(HbmFluids.WATER);
        boiler.waterTank().setFill(1_000);
        boiler.heat = 0;

        boiler.tick();
        if (boiler.waterTank().getFill() != 1_000 || boiler.steamTank().getFill() != 0 || boiler.isOn) {
            helper.fail("The boiler converted water without any heat"); return;
        }
        if (boiler.steamTank().getMaxFill() != 1_600_000 || boiler.steamTank().getTankType() != HbmFluids.STEAM) {
            helper.fail("The steam tank was not derived from water's first heating step"); return;
        }
        if (helper.getLevel().getBlockState(helper.absolutePos(CORE)).getValue(HeatBoilerBlock.LIT)) {
            helper.fail("An idle boiler is lit"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void twoHundredHeatConvertsOneWaterIntoOneHundredSteam(GameTestHelper helper) {
        HeatBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }
        boiler.waterTank().setTankType(HbmFluids.WATER);
        boiler.waterTank().setFill(1);
        boiler.steamTank().setFill(0);
        // One tick of decay (max(heat/1000,1) = 1) runs before conversion, so 201 TU leaves the
        // required 200 TU for the operation, exactly like the original update order.
        boiler.heat = 201;

        boiler.tick();
        if (boiler.waterTank().getFill() != 0 || boiler.steamTank().getFill() != 100 || boiler.heat != 0 || !boiler.isOn) {
            helper.fail("200 TU did not convert 1 mB water into 100 mB steam: water=" + boiler.waterTank().getFill()
                    + " steam=" + boiler.steamTank().getFill() + " heat=" + boiler.heat); return;
        }
        if (!helper.getLevel().getBlockState(helper.absolutePos(CORE)).getValue(HeatBoilerBlock.LIT)) {
            helper.fail("A converting boiler is not lit"); return;
        }

        boiler.tick();
        if (boiler.steamTank().getFill() != 100 || boiler.isOn
                || helper.getLevel().getBlockState(helper.absolutePos(CORE)).getValue(HeatBoilerBlock.LIT)) {
            helper.fail("The boiler kept running without heat"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void conversionIsLimitedByHeatWaterAndSpace(GameTestHelper helper) {
        HeatBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }
        boiler.waterTank().setTankType(HbmFluids.WATER);

        // Heat limit: 201 - 1 decay = 200 TU, one operation.
        boiler.waterTank().setFill(10);
        boiler.steamTank().setFill(0);
        boiler.heat = 201;
        boiler.tick();
        if (boiler.waterTank().getFill() != 9 || boiler.steamTank().getFill() != 100 || boiler.heat != 0) {
            helper.fail("Heat did not limit the conversion: water=" + boiler.waterTank().getFill()
                    + " steam=" + boiler.steamTank().getFill() + " heat=" + boiler.heat); return;
        }

        // Water limit: only two operations are possible.
        boiler.waterTank().setFill(2);
        boiler.steamTank().setFill(0);
        boiler.heat = 1_000;
        boiler.tick();
        if (boiler.waterTank().getFill() != 0 || boiler.steamTank().getFill() != 200 || boiler.heat != 599) {
            helper.fail("Water did not limit the conversion: water=" + boiler.waterTank().getFill()
                    + " steam=" + boiler.steamTank().getFill() + " heat=" + boiler.heat); return;
        }

        // Output space: 50 mB free is not enough for one 100 mB operation.
        boiler.waterTank().setFill(10);
        boiler.steamTank().setFill(1_600_000 - 50);
        boiler.heat = 1_000;
        boiler.tick();
        if (boiler.waterTank().getFill() != 10 || boiler.steamTank().getFill() != 1_600_000 - 50 || boiler.heat != 999) {
            helper.fail("A nearly full steam tank still converted water: steam=" + boiler.steamTank().getFill()); return;
        }

        // Exactly 100 mB free allows a single operation.
        boiler.steamTank().setFill(1_600_000 - 100);
        boiler.tick();
        if (boiler.waterTank().getFill() != 9 || boiler.steamTank().getFill() != 1_600_000 || boiler.heat != 798) {
            helper.fail("One free steam operation was not performed: water=" + boiler.waterTank().getFill()
                    + " steam=" + boiler.steamTank().getFill() + " heat=" + boiler.heat); return;
        }

        // Not water: setupTanks disables both tanks and no conversion happens.
        boiler.waterTank().setTankType(HbmFluids.NONE);
        boiler.waterTank().setFill(10);
        boiler.steamTank().setFill(0);
        boiler.heat = 10_000;
        boiler.tick();
        if (boiler.steamTank().getFill() != 0 || boiler.waterTank().getTankType() != HbmFluids.NONE) {
            helper.fail("The boiler converted a non-boilable fluid"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void heatPullsFromSourceBelowWithDiffusionAndCap(GameTestHelper helper) {
        HeatBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }
        helper.setBlock(CORE.below(), FireboxRegistration.FIREBOX.get());
        FireboxEntity source = (FireboxEntity) helper.getBlockEntity(CORE.below());
        if (source == null) { helper.fail("Missing heat source block entity"); return; }

        // ceil((10,000 - 0) * 0.1) = 1,000.
        source.heatEnergy = 10_000;
        boiler.heat = 0;
        boiler.tick();
        if (boiler.heat != 1_000 || source.getHeatStored() != 9_000) {
            helper.fail("0.1 diffusion did not pull 1,000 TU: boiler=" + boiler.heat + " source=" + source.getHeatStored()); return;
        }

        // The pull is capped at the remaining 5 TU of the 3,200,000 buffer.
        source.heatEnergy = HeatBoilerEntity.MAX_HEAT + 1_000;
        boiler.heat = HeatBoilerEntity.MAX_HEAT - 5;
        boiler.tick();
        if (boiler.heat != HeatBoilerEntity.MAX_HEAT || source.getHeatStored() != HeatBoilerEntity.MAX_HEAT + 995) {
            helper.fail("The heat pull was not capped at maxHeat: boiler=" + boiler.heat + " source=" + source.getHeatStored()); return;
        }

        // diff == 0 returns before decay, exactly like the original.
        source.heatEnergy = 1_234;
        boiler.heat = 1_234;
        boiler.tick();
        if (boiler.heat != 1_234) { helper.fail("Equal source and boiler heat decayed the buffer: " + boiler.heat); return; }

        // A colder source does not pull; the boiler decays instead.
        source.heatEnergy = 1_000;
        boiler.heat = 5_000;
        boiler.tick();
        if (boiler.heat != 4_995 || source.getHeatStored() != 1_000) {
            helper.fail("A colder source did not fall through to decay: boiler=" + boiler.heat); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void heatDecaysWithoutSource(GameTestHelper helper) {
        HeatBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }

        boiler.heat = 2_000;
        boiler.tick();
        if (boiler.heat != 1_998) { helper.fail("2,000 TU decayed to " + boiler.heat); return; }

        boiler.heat = 1_000;
        boiler.tick();
        if (boiler.heat != 999) { helper.fail("1,000 TU decayed to " + boiler.heat); return; }

        boiler.heat = 1;
        boiler.tick();
        if (boiler.heat != 0) { helper.fail("1 TU did not decay to 0: " + boiler.heat); return; }

        boiler.heat = 0;
        boiler.tick();
        if (boiler.heat != 0) { helper.fail("An empty buffer decayed below zero: " + boiler.heat); return; }

        boiler.heat = HeatBoilerEntity.MAX_HEAT;
        boiler.tick();
        if (boiler.heat != HeatBoilerEntity.MAX_HEAT - 3_200) {
            helper.fail("maxHeat decayed to " + boiler.heat); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void savesAndLoadsOriginalKeys(GameTestHelper helper) {
        HeatBoilerEntity boiler = new HeatBoilerEntity(BlockPos.ZERO, BoilerRegistration.MACHINE_BOILER.get().defaultBlockState());
        boiler.waterTank().setTankType(HbmFluids.WATER);
        boiler.waterTank().setFill(12_345);
        boiler.steamTank().setTankType(HbmFluids.STEAM);
        boiler.steamTank().setFill(67_890);
        boiler.heat = 4_321;

        CompoundTag saved = boiler.saveWithFullMetadata();
        if (saved.getInt("water") != 12_345 || saved.getInt("water_max") != 16_000
                || saved.getInt("water_type") != HbmFluids.WATER.getId()
                || saved.getInt("steam") != 67_890 || saved.getInt("steam_max") != 1_600_000
                || saved.getInt("steam_type") != HbmFluids.STEAM.getId() || saved.getInt("heat") != 4_321) {
            helper.fail("Boiler NBT does not use the original water/steam/heat keys"); return;
        }

        HeatBoilerEntity loaded = new HeatBoilerEntity(BlockPos.ZERO, BoilerRegistration.MACHINE_BOILER.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.waterTank().getTankType() != HbmFluids.WATER || loaded.waterTank().getFill() != 12_345
                || loaded.waterTank().getMaxFill() != 16_000
                || loaded.steamTank().getTankType() != HbmFluids.STEAM || loaded.steamTank().getFill() != 67_890
                || loaded.steamTank().getMaxFill() != 1_600_000 || loaded.heat != 4_321) {
            helper.fail("Boiler data did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void steamFlowsThroughPortIntoBarrel(GameTestHelper helper) {
        FluidNodespace.clearAll();
        HeatBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }
        boiler.waterTank().setTankType(HbmFluids.WATER);
        boiler.steamTank().setFill(5_000);

        BlockPos ductPos = new BlockPos(0, 1, 2);
        BlockPos barrelPos = new BlockPos(0, 1, 3);
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(barrelPos, BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(barrelPos);
        if (duct == null || barrel == null) { helper.fail("Missing steam duct or barrel"); return; }
        duct.setFluidType(HbmFluids.STEAM);
        barrel.setTankType(HbmFluids.STEAM);
        barrel.tank.setFill(15_000);

        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 16_000 || boiler.steamTank().getFill() != 4_000) {
            helper.fail("Steam did not flow through the port into the barrel: barrel=" + barrel.tank.getFill()
                    + " boiler=" + boiler.steamTank().getFill()); return;
        }

        for (int tick = 0; tick < 5; tick++) FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 16_000 || boiler.steamTank().getFill() != 4_000) {
            helper.fail("A full barrel still accepted steam: " + barrel.tank.getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void waterFlowsThroughPortIntoWaterTank(GameTestHelper helper) {
        FluidNodespace.clearAll();
        HeatBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }
        boiler.waterTank().setTankType(HbmFluids.WATER);
        boiler.waterTank().setFill(0);

        BlockPos ductPos = new BlockPos(4, 1, 2);
        BlockPos providerPos = new BlockPos(4, 1, 1);
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(providerPos, FluidRegistration.FLUID_TEST_PROVIDER.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        FluidTestContent.ProviderEntity provider = (FluidTestContent.ProviderEntity) helper.getBlockEntity(providerPos);
        if (duct == null || provider == null) { helper.fail("Missing water duct or provider"); return; }
        duct.setFluidType(HbmFluids.WATER);
        provider.tank.setTankType(HbmFluids.WATER);
        provider.tank.setFill(800);

        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (boiler.waterTank().getFill() != 800 || provider.tank.getFill() != 0) {
            helper.fail("Water did not flow through the port into the boiler: " + boiler.waterTank().getFill()); return;
        }
        if (boiler.steamTank().getFill() != 0) {
            helper.fail("Water input produced steam without heat"); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waterBucketAndBottleAreContainers(GameTestHelper helper) {
        if (FluidContainerRegistry.getFluidContent(new ItemStack(Items.WATER_BUCKET), HbmFluids.WATER) != 1_000) {
            helper.fail("The water bucket is not a 1,000 mB WATER container"); return;
        }
        if (FluidContainerRegistry.getFluidContent(new ItemStack(Items.POTION), HbmFluids.WATER) != 0) {
            helper.fail("A plain potion without the water potion tag was accepted"); return;
        }
        ItemStack waterBottle = net.minecraft.world.item.alchemy.PotionUtils.setPotion(new ItemStack(Items.POTION), net.minecraft.world.item.alchemy.Potions.WATER);
        if (FluidContainerRegistry.getFluidContent(waterBottle, HbmFluids.WATER) != 250) {
            helper.fail("The water bottle is not a 250 mB WATER container"); return;
        }
        if (!ItemStack.isSameItem(FluidContainerRegistry.getFullContainer(new ItemStack(Items.BUCKET), HbmFluids.WATER), new ItemStack(Items.WATER_BUCKET))) {
            helper.fail("An empty bucket does not fill with WATER into a water bucket"); return;
        }
        if (!ItemStack.isSameItem(FluidContainerRegistry.getEmptyContainer(new ItemStack(Items.WATER_BUCKET)), new ItemStack(Items.BUCKET))) {
            helper.fail("A water bucket does not empty into an empty bucket"); return;
        }

        com.hbm.port.fluid.HbmFluidTank tank = new com.hbm.port.fluid.HbmFluidTank(HbmFluids.WATER, 16_000);
        List<ItemStack> slots = new ArrayList<>(List.of(new ItemStack(Items.WATER_BUCKET), ItemStack.EMPTY));
        if (!FluidContainerSlots.drainInto(tank, slots, 0, 1) || tank.getFill() != 1_000
                || !slots.get(0).isEmpty() || !ItemStack.isSameItem(slots.get(1), new ItemStack(Items.BUCKET))) {
            helper.fail("The water bucket did not drain into a WATER tank"); return;
        }

        slots.set(0, waterBottle);
        slots.set(1, ItemStack.EMPTY);
        if (!FluidContainerSlots.drainInto(tank, slots, 0, 1) || tank.getFill() != 1_250
                || !ItemStack.isSameItem(slots.get(1), new ItemStack(Items.GLASS_BOTTLE))) {
            helper.fail("The water bottle did not drain into a WATER tank"); return;
        }
        helper.succeed();
    }

    private static HeatBoilerEntity buildBoiler(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing);
        BlockState state = BoilerRegistration.MACHINE_BOILER.get().defaultBlockState().setValue(HeatBoilerBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((HeatBoilerBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed, helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof HeatBoilerEntity boiler ? boiler : null;
    }

    private static InteractionResult useAt(GameTestHelper helper, BlockPos relative, Player player) {
        BlockPos absolute = helper.absolutePos(relative);
        BlockState state = helper.getLevel().getBlockState(absolute);
        return state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
    }
}
