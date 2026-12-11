package com.hbm.port.machine.storage;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.FluidTestContent;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the machine fluid tank: the four modes and the machine-specific speeds, the
 * 256,000 mB NBT format, the identifier, the split-large-value menu data, the 5 x 3 x 3
 * multiblock build/dismantle, and real FLUE transfer through a duct into the hidden core.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class MachineFluidTankGameTests {
    private static final Direction FACING = Direction.SOUTH;

    @GameTest(template = "empty")
    public static void tankModesSpeedsCapacityAndComparator(GameTestHelper helper) {
        MachineFluidTankEntity tank = new MachineFluidTankEntity(BlockPos.ZERO, TankRegistration.MACHINE_FLUIDTANK.get().defaultBlockState());
        if (tank.tank().getMaxFill() != 256_000 || tank.getMode() != MachineFluidTankEntity.MODE_RECEIVE) {
            helper.fail("Tank capacity or default mode is wrong"); return;
        }
        tank.setTankType(HbmFluids.FLUE);

        if (tank.getDemand(HbmFluids.FLUE, 0) != 256_000 || tank.getFluidAvailable(HbmFluids.FLUE, 0) != 0
                || tank.getReceiverSpeed(HbmFluids.FLUE, 0) != 2_560 || tank.getProviderSpeed(HbmFluids.FLUE, 0) != 0
                || tank.getFluidPriority() != ConnectionPriority.NORMAL) {
            helper.fail("Mode 0 is not the original receive-only mode"); return;
        }
        if (tank.getDemand(HbmFluids.AIRBLAST, 0) != 0 || tank.getDemand(HbmFluids.FLUE, 1) != 0) {
            helper.fail("Tank demand ignores the fluid type or pressure"); return;
        }

        tank.tank().setFill(500);
        tank.setMode(MachineFluidTankEntity.MODE_BOTH);
        if (tank.getDemand(HbmFluids.FLUE, 0) != 255_500 || tank.getFluidAvailable(HbmFluids.FLUE, 0) != 500
                || tank.getReceiverSpeed(HbmFluids.FLUE, 0) != 2_555 || tank.getProviderSpeed(HbmFluids.FLUE, 0) != 500
                || tank.getFluidPriority() != ConnectionPriority.LOW) {
            helper.fail("Mode 1 is not the original LOW priority transceiver"); return;
        }

        tank.tank().setFill(100_000);
        tank.setMode(MachineFluidTankEntity.MODE_SEND);
        if (tank.getDemand(HbmFluids.FLUE, 0) != 0 || tank.getFluidAvailable(HbmFluids.FLUE, 0) != 100_000
                || tank.getReceiverSpeed(HbmFluids.FLUE, 0) != 0 || tank.getProviderSpeed(HbmFluids.FLUE, 0) != 1_000
                || tank.getFluidPriority() != ConnectionPriority.NORMAL) {
            helper.fail("Mode 2 is not send-only"); return;
        }

        tank.setMode(MachineFluidTankEntity.MODE_DISABLED);
        if (tank.getDemand(HbmFluids.FLUE, 0) != 0 || tank.getFluidAvailable(HbmFluids.FLUE, 0) != 0
                || tank.getProviderSpeed(HbmFluids.FLUE, 0) != 0 || tank.getReceiverSpeed(HbmFluids.FLUE, 0) != 0) {
            helper.fail("Mode 3 is not disabled"); return;
        }

        tank.setMode(MachineFluidTankEntity.MODE_BOTH);
        tank.setExploded(true);
        if (tank.getReceiverSpeed(HbmFluids.FLUE, 0) != 0 || tank.getProviderSpeed(HbmFluids.FLUE, 0) != 0) {
            helper.fail("An exploded tank still has transfer speeds"); return;
        }
        tank.setExploded(false);

        tank.tank().setFill(0);
        if (tank.getComparatorPower() != 0) { helper.fail("Empty tank emits comparator power"); return; }
        tank.tank().setFill(128_000);
        if (tank.getComparatorPower() != 8) { helper.fail("Half full tank emits " + tank.getComparatorPower()); return; }
        tank.tank().setFill(256_000);
        if (tank.getComparatorPower() != 15) { helper.fail("Full tank does not emit 15"); return; }

        for (Direction side : Direction.values()) {
            if (!tank.canConnect(HbmFluids.FLUE, side)) { helper.fail("Tank refuses side " + side); return; }
        }
        if (tank.isLoaded()) { helper.fail("A detached tank claims to be loaded"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tankSavesAndLoadsOriginalKeys(GameTestHelper helper) {
        MachineFluidTankEntity tank = new MachineFluidTankEntity(BlockPos.ZERO, TankRegistration.MACHINE_FLUIDTANK.get().defaultBlockState());
        tank.setTankType(HbmFluids.FLUE);
        tank.tank().setFill(123_456);
        tank.setMode(MachineFluidTankEntity.MODE_SEND);
        tank.setExploded(true);

        CompoundTag saved = tank.saveWithFullMetadata();
        if (saved.getShort("mode") != 2 || saved.getInt("Fill") != 123_456 || saved.getInt("Max") != 256_000
                || saved.getInt("Type") != HbmFluids.FLUE.getId() || saved.getShort("P") != 0 || !saved.getBoolean("exploded")) {
            helper.fail("Tank NBT does not use mode/Fill/Max/Type/P/exploded"); return;
        }

        MachineFluidTankEntity loaded = new MachineFluidTankEntity(BlockPos.ZERO, TankRegistration.MACHINE_FLUIDTANK.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.getMode() != MachineFluidTankEntity.MODE_SEND || loaded.tank().getTankType() != HbmFluids.FLUE
                || loaded.tank().getFill() != 123_456 || loaded.tank().getMaxFill() != 256_000 || !loaded.hasExploded()) {
            helper.fail("Tank data did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void identifierSetsTankType(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, TankRegistration.MACHINE_FLUIDTANK.get());
        MachineFluidTankEntity tank = (MachineFluidTankEntity) helper.getBlockEntity(pos);
        if (tank == null) { helper.fail("Missing tank block entity"); return; }

        BlockPos absolute = helper.absolutePos(pos);
        BlockState state = helper.getLevel().getBlockState(absolute);
        Player player = helper.makeMockPlayer();
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemFluidIdentifier.create(HbmFluids.FLUE, HbmFluids.AIRBLAST));

        InteractionResult result = state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
        if (!result.consumesAction() || tank.tank().getTankType() != HbmFluids.FLUE) {
            helper.fail("Sneak right click with the identifier did not set the tank type"); return;
        }

        MachineFluidTankEntity slotTank = new MachineFluidTankEntity(BlockPos.ZERO, TankRegistration.MACHINE_FLUIDTANK.get().defaultBlockState());
        slotTank.setItem(0, ItemFluidIdentifier.create(HbmFluids.AIRBLAST, HbmFluids.FLUE));
        MachineFluidTankEntity.serverTick(helper.getLevel(), BlockPos.ZERO, TankRegistration.MACHINE_FLUIDTANK.get().defaultBlockState(), slotTank);
        if (slotTank.tank().getTankType() != HbmFluids.AIRBLAST || !slotTank.getItem(0).isEmpty()
                || !(slotTank.getItem(1).getItem() instanceof ItemFluidIdentifier)) {
            helper.fail("Identifier slot did not set the type and move to the take-only slot"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuRecombinesLargeValuesAndSetsMode(GameTestHelper helper) {
        MachineFluidTankEntity tank = new MachineFluidTankEntity(BlockPos.ZERO, TankRegistration.MACHINE_FLUIDTANK.get().defaultBlockState());
        tank.setTankType(HbmFluids.FLUE);
        tank.tank().setFill(200_000);
        Player player = helper.makeMockPlayer();
        MachineFluidTankMenu menu = new MachineFluidTankMenu(0, player.getInventory(), tank, tank.data());

        if (menu.fill() != 200_000 || menu.capacity() != 256_000 || menu.mode() != MachineFluidTankEntity.MODE_RECEIVE) {
            helper.fail("Menu data lost the 256,000 mB range: " + menu.fill() + "/" + menu.capacity()); return;
        }
        if (!menu.clickMenuButton(player, MachineFluidTankEntity.MODE_SEND) || tank.getMode() != MachineFluidTankEntity.MODE_SEND) {
            helper.fail("Menu mode button did not reach the tank"); return;
        }
        if (menu.clickMenuButton(player, 9)) { helper.fail("Menu accepted an out-of-range mode button"); return; }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void tankPlacementChecksTheWholeVolume(GameTestHelper helper) {
        BlockPos core = new BlockPos(2, 1, 2);
        BlockPos anchor = core.relative(FACING);
        BlockPos absoluteCore = helper.absolutePos(core);
        BlockPos absoluteAnchor = helper.absolutePos(anchor);
        if (!MachineFluidTankLayout.canPlace(helper.getLevel(), absoluteCore, absoluteAnchor, FACING)) {
            helper.fail("An empty 5 x 3 x 3 volume was rejected"); return;
        }
        helper.getLevel().setBlockAndUpdate(absoluteCore, Blocks.STONE.defaultBlockState());
        if (MachineFluidTankLayout.canPlace(helper.getLevel(), absoluteCore, absoluteAnchor, FACING)) {
            helper.fail("A blocked core was accepted"); return;
        }
        helper.getLevel().setBlockAndUpdate(absoluteCore, Blocks.AIR.defaultBlockState());
        BlockPos topPart = core.offset(0, 2, 0);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(topPart), Blocks.STONE.defaultBlockState());
        if (MachineFluidTankLayout.canPlace(helper.getLevel(), absoluteCore, absoluteAnchor, FACING)) {
            helper.fail("A blocked shell position was accepted"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void tankBuildsAndDismantlesMultiblock(GameTestHelper helper) {
        BlockPos core = new BlockPos(2, 1, 2);
        MachineFluidTankEntity tank = buildTank(helper, core);
        if (tank == null) { helper.fail("Tank core was not created"); return; }
        if (!helper.getLevel().getBlockState(helper.absolutePos(core)).is(TankRegistration.MACHINE_FLUIDTANK.get())) {
            helper.fail("The clicked anchor was not moved to the core position"); return;
        }

        List<BlockPos> occupied = MachineFluidTankLayout.occupiedPositions(core, FACING);
        if (occupied.size() != MachineFluidTankLayout.VOLUME) { helper.fail("Tank volume is not 45 blocks"); return; }
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(core)) {
                if (!state.is(TankRegistration.MACHINE_FLUIDTANK.get())) { helper.fail("Core block missing at " + pos); return; }
            } else {
                if (!state.is(TankRegistration.MACHINE_FLUIDTANK_PART.get())) { helper.fail("Part block missing at " + pos); return; }
                if (!MachineFluidTankPartBlock.core(pos, state).equals(core)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            }
        }

        BlockPos part = core.offset(0, 1, 1);
        BlockState partState = helper.getLevel().getBlockState(helper.absolutePos(part));
        Player player = helper.makeMockPlayer();
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemFluidIdentifier.create(HbmFluids.FLUE, HbmFluids.AIRBLAST));
        InteractionResult identifier = partState.use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(part)), Direction.UP, helper.absolutePos(part), false));
        if (!identifier.consumesAction() || tank.tank().getTankType() != HbmFluids.FLUE) {
            helper.fail("The identifier did not set the type through a shell part"); return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(part), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a part left " + pos + " behind"); return;
            }
        }

        buildTank(helper, core);
        helper.getLevel().destroyBlock(helper.absolutePos(core), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void flueDuctFillsTankAndModeThreeBlocksTransfer(GameTestHelper helper) {
        FluidNodespace.clearAll();
        BlockPos core = new BlockPos(2, 1, 2);
        MachineFluidTankEntity tank = buildTank(helper, core);
        if (tank == null) { helper.fail("Tank core was not created"); return; }
        tank.setTankType(HbmFluids.FLUE);

        BlockPos ductPos = new BlockPos(2, 1, 4);
        BlockPos providerPos = new BlockPos(3, 1, 4);
        helper.setBlock(providerPos, FluidRegistration.FLUID_TEST_PROVIDER.get());
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        FluidTestContent.ProviderEntity provider = (FluidTestContent.ProviderEntity) helper.getBlockEntity(providerPos);
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        if (provider == null || duct == null) { helper.fail("Missing FLUE provider or duct"); return; }
        provider.tank.setTankType(HbmFluids.FLUE);
        provider.tank.setFill(1_000);
        tank.tank().setFill(255_000);
        duct.setFluidType(HbmFluids.FLUE);
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());

        // The receiver speed is max(500, (256,000 - 255,000) / 100) = 500, so the 1,000 mB
        // provider is drained over two ticks and the 500 mB floor is exercised.
        if (tank.tank().getFill() != 255_500) {
            helper.fail("First FLUE tick did not use the 500 mB receiver floor: " + tank.tank().getFill()); return;
        }
        FluidNodespace.tick(helper.getLevel());
        if (tank.tank().getFill() != 256_000 || provider.tank.getFill() != 0) {
            helper.fail("FLUE did not fill the tank over time: tank=" + tank.tank().getFill() + " provider=" + provider.tank.getFill()); return;
        }

        tank.setMode(MachineFluidTankEntity.MODE_DISABLED);
        tank.tank().setFill(0);
        provider.tank.setFill(1_000);
        for (int tick = 0; tick < 5; tick++) FluidNodespace.tick(helper.getLevel());
        if (tank.tank().getFill() != 0 || provider.tank.getFill() != 1_000) {
            helper.fail("Mode 3 still transferred fluid"); return;
        }

        tank.setMode(MachineFluidTankEntity.MODE_RECEIVE);
        for (int tick = 0; tick < 2; tick++) FluidNodespace.tick(helper.getLevel());
        if (tank.tank().getFill() != 1_000 || provider.tank.getFill() != 0) {
            helper.fail("Mode 0 did not resume the transfer: " + tank.tank().getFill()); return;
        }

        tank.setTankType(HbmFluids.AIRBLAST);
        provider.tank.setFill(500);
        for (int tick = 0; tick < 3; tick++) FluidNodespace.tick(helper.getLevel());
        if (tank.tank().getFill() != 0 || provider.tank.getFill() != 500) {
            helper.fail("A FLUE net filled an AIRBLAST tank"); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void tankConnectsThroughTopShell(GameTestHelper helper) {
        FluidNodespace.clearAll();
        BlockPos core = new BlockPos(2, 1, 2);
        MachineFluidTankEntity tank = buildTank(helper, core);
        if (tank == null) { helper.fail("Tank core was not created"); return; }
        tank.setTankType(HbmFluids.FLUE);

        BlockPos ductPos = new BlockPos(2, 4, 2);
        BlockPos providerPos = new BlockPos(2, 5, 2);
        helper.setBlock(providerPos, FluidRegistration.FLUID_TEST_PROVIDER.get());
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        FluidTestContent.ProviderEntity provider = (FluidTestContent.ProviderEntity) helper.getBlockEntity(providerPos);
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        if (provider == null || duct == null) { helper.fail("Missing top provider or duct"); return; }
        provider.tank.setTankType(HbmFluids.FLUE);
        provider.tank.setFill(800);
        duct.setFluidType(HbmFluids.FLUE);
        duct.tick(helper.getLevel());
        for (int tick = 0; tick < 2; tick++) FluidNodespace.tick(helper.getLevel());

        if (tank.tank().getFill() != 800 || provider.tank.getFill() != 0) {
            helper.fail("A duct on the top shell did not reach the core: " + tank.tank().getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    private static MachineFluidTankEntity buildTank(GameTestHelper helper, BlockPos core) {
        BlockPos anchor = core.relative(FACING);
        BlockState state = TankRegistration.MACHINE_FLUIDTANK.get().defaultBlockState().setValue(MachineFluidTankBlock.FACING, FACING);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((MachineFluidTankBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed, helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof MachineFluidTankEntity tank ? tank : null;
    }
}
