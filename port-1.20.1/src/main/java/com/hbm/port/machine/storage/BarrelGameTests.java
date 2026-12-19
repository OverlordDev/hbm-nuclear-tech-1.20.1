package com.hbm.port.machine.storage;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.FluidTestContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the steel barrel and the fluid identifier. The barrel modes, speeds and NBT
 * keys are the ones of {@code TileEntityBarrel}; the network tests use the same real duct and fake
 * provider as {@code FluidDuctGameTests}.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class BarrelGameTests {
    private static final BlockPos BARREL = new BlockPos(1, 1, 1);
    private static final BlockPos DUCT = new BlockPos(1, 1, 1);
    private static final BlockPos WEST = new BlockPos(0, 1, 1);
    private static final BlockPos EAST = new BlockPos(2, 1, 1);

    @GameTest(template = "empty")
    public static void barrelModesSpeedsAndCapacity(GameTestHelper helper) {
        BarrelEntity barrel = new BarrelEntity(BlockPos.ZERO, BarrelRegistration.BARREL_STEEL.get().defaultBlockState());
        if (barrel.tank.getMaxFill() != 16_000 || barrel.getMode() != BarrelEntity.MODE_RECEIVE) {
            helper.fail("Barrel capacity or default mode is wrong"); return;
        }
        barrel.setTankType(HbmFluids.FLUE);

        if (barrel.getDemand(HbmFluids.FLUE, 0) != 16_000 || barrel.getFluidAvailable(HbmFluids.FLUE, 0) != 0
                || barrel.getProviderSpeed(HbmFluids.FLUE, 0) != 0 || barrel.getReceiverSpeed(HbmFluids.FLUE, 0) != 1_000_000_000L
                || barrel.getFluidPriority() != ConnectionPriority.NORMAL) {
            helper.fail("Mode 0 is not receive-only"); return;
        }
        if (barrel.getDemand(HbmFluids.AIRBLAST, 0) != 0 || barrel.getDemand(HbmFluids.FLUE, 1) != 0) {
            helper.fail("Barrel demand ignores the fluid type or pressure"); return;
        }

        barrel.tank.setFill(500);
        barrel.setMode(BarrelEntity.MODE_BOTH);
        if (barrel.getDemand(HbmFluids.FLUE, 0) != 15_500 || barrel.getFluidAvailable(HbmFluids.FLUE, 0) != 500
                || barrel.getProviderSpeed(HbmFluids.FLUE, 0) != 1_000_000_000L
                || barrel.getReceiverSpeed(HbmFluids.FLUE, 0) != 1_000_000_000L
                || barrel.getFluidPriority() != ConnectionPriority.LOW) {
            helper.fail("Mode 1 is not a LOW priority transceiver"); return;
        }

        barrel.setMode(BarrelEntity.MODE_SEND);
        if (barrel.getDemand(HbmFluids.FLUE, 0) != 0 || barrel.getFluidAvailable(HbmFluids.FLUE, 0) != 500
                || barrel.getProviderSpeed(HbmFluids.FLUE, 0) != 1_000_000_000L || barrel.getReceiverSpeed(HbmFluids.FLUE, 0) != 0
                || barrel.getFluidPriority() != ConnectionPriority.NORMAL) {
            helper.fail("Mode 2 is not send-only"); return;
        }

        barrel.setMode(BarrelEntity.MODE_DISABLED);
        if (barrel.getDemand(HbmFluids.FLUE, 0) != 0 || barrel.getFluidAvailable(HbmFluids.FLUE, 0) != 0
                || barrel.getProviderSpeed(HbmFluids.FLUE, 0) != 0 || barrel.getReceiverSpeed(HbmFluids.FLUE, 0) != 0) {
            helper.fail("Mode 3 is not disabled"); return;
        }

        barrel.tank.setFill(0);
        if (barrel.getComparatorPower() != 0) { helper.fail("Empty barrel emits comparator power"); return; }
        barrel.tank.setFill(8_000);
        if (barrel.getComparatorPower() != 8) { helper.fail("Half full barrel emits " + barrel.getComparatorPower()); return; }
        barrel.tank.setFill(16_000);
        if (barrel.getComparatorPower() != 15) { helper.fail("Full barrel does not emit 15"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void barrelSavesAndLoadsWithOriginalKeys(GameTestHelper helper) {
        BarrelEntity barrel = new BarrelEntity(BlockPos.ZERO, BarrelRegistration.BARREL_STEEL.get().defaultBlockState());
        barrel.setTankType(HbmFluids.FLUE);
        barrel.tank.setFill(1_234);
        barrel.setMode(BarrelEntity.MODE_SEND);

        CompoundTag saved = barrel.saveWithFullMetadata();
        if (saved.getShort("mode") != 2 || saved.getInt("tank") != 1_234 || saved.getInt("tank_max") != 16_000
                || saved.getInt("tank_type") != HbmFluids.FLUE.getId() || saved.getShort("tank_p") != 0) {
            helper.fail("Barrel NBT does not use mode/tank/tank_max/tank_type/tank_p"); return;
        }

        BarrelEntity loaded = new BarrelEntity(BlockPos.ZERO, BarrelRegistration.BARREL_STEEL.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.getMode() != BarrelEntity.MODE_SEND || loaded.tank.getTankType() != HbmFluids.FLUE
                || loaded.tank.getFill() != 1_234 || loaded.tank.getMaxFill() != 16_000) {
            helper.fail("Barrel tank, mode or capacity did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void identifierSetsBarrelTypeAndIsConsumedBySlot(GameTestHelper helper) {
        helper.setBlock(BARREL, BarrelRegistration.BARREL_STEEL.get());
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(BARREL);
        if (barrel == null) { helper.fail("Missing barrel block entity"); return; }
        BlockPos absolute = helper.absolutePos(BARREL);
        BlockState state = helper.getLevel().getBlockState(absolute);
        Player player = helper.makeMockPlayer();
        player.setShiftKeyDown(true);
        ItemStack identifierStack = ItemFluidIdentifier.create(HbmFluids.FLUE, HbmFluids.AIRBLAST);
        player.setItemInHand(InteractionHand.MAIN_HAND, identifierStack);

        InteractionResult result = state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
        if (!result.consumesAction() || barrel.tank.getTankType() != HbmFluids.FLUE) {
            helper.fail("Sneak right click with the identifier did not set the barrel type"); return;
        }

        BarrelEntity slotBarrel = new BarrelEntity(BlockPos.ZERO, BarrelRegistration.BARREL_STEEL.get().defaultBlockState());
        slotBarrel.setItem(0, ItemFluidIdentifier.create(HbmFluids.AIRBLAST, HbmFluids.FLUE));
        BarrelEntity.serverTick(helper.getLevel(), BlockPos.ZERO, BarrelRegistration.BARREL_STEEL.get().defaultBlockState(), slotBarrel);
        if (slotBarrel.tank.getTankType() != HbmFluids.AIRBLAST || !slotBarrel.getItem(0).isEmpty()
                || !(slotBarrel.getItem(1).getItem() instanceof ItemFluidIdentifier)) {
            helper.fail("Identifier slot did not set the type and move to the take-only slot"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void identifierSwapsAndCyclesPrimary(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ItemStack stack = ItemFluidIdentifier.create(HbmFluids.FLUE, HbmFluids.AIRBLAST);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);

        stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (ItemFluidIdentifier.getPrimary(stack) != HbmFluids.AIRBLAST
                || ItemFluidIdentifier.getSecondary(stack) != HbmFluids.FLUE) {
            helper.fail("Plain use did not swap primary and secondary"); return;
        }

        player.setShiftKeyDown(true);
        stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (ItemFluidIdentifier.getPrimary(stack) != HbmFluids.FLUE
                || ItemFluidIdentifier.getSecondary(stack) != HbmFluids.FLUE) {
            helper.fail("Shift use did not advance the primary type"); return;
        }
        if (ItemFluidIdentifier.getPrimary(new ItemStack(BarrelRegistration.FLUID_IDENTIFIER.get())) != HbmFluids.NONE) {
            helper.fail("A fresh identifier does not start as NONE"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void identifierHasOneCreativeVariantPerFluid(GameTestHelper helper) {
        java.util.List<ItemStack> variants = BarrelRegistration.identifierVariants();
        int expected = 0;
        for (com.hbm.port.api.fluid.HbmFluid fluid : HbmFluids.all()) {
            if (!fluid.isNone() && !fluid.hasTrait(com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_NoID.class)) expected++;
        }
        if (variants.size() != expected || expected < 140) {
            helper.fail("Identifier variants: " + variants.size() + " instead of " + expected); return;
        }
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        for (ItemStack stack : variants) {
            com.hbm.port.api.fluid.HbmFluid primary = ItemFluidIdentifier.getPrimary(stack);
            if (primary.isNone() || !seen.add(primary.getId()) || ItemFluidIdentifier.getSecondary(stack) != HbmFluids.NONE) {
                helper.fail("Bad identifier variant for " + primary.getName()); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void barrelReceivesAndModeGatesTheNetwork(GameTestHelper helper) {
        FluidNodespace.clearAll();
        helper.setBlock(WEST, FluidRegistration.FLUID_TEST_PROVIDER.get());
        helper.setBlock(EAST, BarrelRegistration.BARREL_STEEL.get());
        FluidTestContent.ProviderEntity provider = (FluidTestContent.ProviderEntity) helper.getBlockEntity(WEST);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(EAST);
        if (provider == null || barrel == null) { helper.fail("Missing test blocks"); return; }
        barrel.setTankType(HbmFluids.FLUE);
        barrel.setMode(BarrelEntity.MODE_DISABLED);
        provider.tank.setFill(600);

        FluidDuctEntity duct = placeDuct(helper, DUCT, HbmFluids.FLUE);
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 0 || provider.tank.getFill() != 600) {
            helper.fail("A disabled barrel still received fluid"); return;
        }

        barrel.setMode(BarrelEntity.MODE_RECEIVE);
        FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 600 || provider.tank.getFill() != 0) {
            helper.fail("Mode 0 barrel did not receive through the duct: " + barrel.tank.getFill()); return;
        }
        helper.succeed();
    }

    private static FluidDuctEntity placeDuct(GameTestHelper helper, BlockPos pos, com.hbm.port.api.fluid.HbmFluid fluid) {
        helper.setBlock(pos, FluidRegistration.FLUID_DUCT.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(pos);
        duct.setFluidType(fluid);
        return duct;
    }
}
