package com.hbm.port.machine.condenser;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerNet;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNet;
import com.hbm.port.fluid.FluidNode;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the high-power steam condenser: block properties and loot, the original
 * {2, 0, 1, 1, 3, 3}/1 multiblock shell with its six combined fluid/power ports, the 1:1
 * SPENTSTEAM to WATER conversion for 10 HE per mB with the original 0.95 tolerance, the 10,000,000
 * HE buffer, the empty-input/full-output/no-power cases, the original NBT keys, live connections
 * to both nodespaces, and the absence of a GUI (the 1.7.10 block has none).
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class CondenserPoweredGameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos CORE = new BlockPos(4, 1, 4);
    private static final BlockPos ANCHOR = CORE.relative(FACING, CondenserPoweredLayout.OFFSET);

    @GameTest(template = "condenser_powered_layout")
    public static void buildsAndDismantlesMultiblock(GameTestHelper helper) {
        if (!Arrays.equals(CondenserPoweredLayout.dimensions(), new int[]{2, 0, 1, 1, 3, 3})
                || CondenserPoweredLayout.offset() != 1) {
            helper.fail("Condenser dimensions/offset do not match the original {2,0,1,1,3,3}/1");
            return;
        }
        List<BlockPos> occupied = CondenserPoweredLayout.occupiedPositions(CORE, FACING);
        if (occupied.size() != 63) {
            helper.fail("The filled volume is " + occupied.size() + " cells instead of 63");
            return;
        }
        if (!CondenserPoweredLayout.coreFromAnchor(ANCHOR, FACING).equals(CORE)) {
            helper.fail("The placement anchor does not resolve back to the core");
            return;
        }

        Player player = helper.makeMockPlayer();
        player.setYRot(0F);
        player.setYHeadRot(0F);

        BlockPos obstruction = CORE.above(2);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(obstruction), Blocks.STONE.defaultBlockState());
        if (CondenserPoweredRegistration.MACHINE_CONDENSER_POWERED.get()
                .getStateForPlacement(placementContext(player, helper.absolutePos(ANCHOR))) != null) {
            helper.fail("Placement accepted an obstructed shell");
            return;
        }
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(obstruction), Blocks.AIR.defaultBlockState());

        BlockItem item = (BlockItem) CondenserPoweredRegistration.MACHINE_CONDENSER_POWERED_ITEM.get();
        if (!item.place(placementContext(player, helper.absolutePos(ANCHOR))).consumesAction()) {
            helper.fail("Placement failed at " + ANCHOR);
            return;
        }

        Block coreBlock = CondenserPoweredRegistration.MACHINE_CONDENSER_POWERED.get();
        BlockState coreState = helper.getLevel().getBlockState(helper.absolutePos(CORE));
        if (!coreState.is(coreBlock) || coreState.getValue(CondenserPoweredBlock.FACING) != FACING) {
            helper.fail("The clicked anchor was not moved to the core position");
            return;
        }
        if (coreState.getDestroySpeed(helper.getLevel(), helper.absolutePos(CORE)) != 5.0F
                || coreBlock.getExplosionResistance() != 10.0F) {
            helper.fail("Condenser hardness/resistance do not match the original 5/10");
            return;
        }
        if (!coreState.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("Condenser is not tagged mineable with a pickaxe");
            return;
        }
        if (coreBlock.asItem() == Items.AIR) {
            helper.fail("Condenser block has no item");
            return;
        }
        List<ItemStack> drops = Block.getDrops(coreState, helper.getLevel(), helper.absolutePos(CORE), null, null,
                new ItemStack(Items.IRON_PICKAXE));
        if (drops.size() != 1 || !drops.get(0).is(coreBlock.asItem())) {
            helper.fail("Condenser loot table does not drop the machine");
            return;
        }

        CondenserPoweredEntity condenser = helper.getLevel().getBlockEntity(helper.absolutePos(CORE))
                instanceof CondenserPoweredEntity entity ? entity : null;
        if (condenser == null) {
            helper.fail("Condenser core block entity was not created");
            return;
        }

        Block partBlock = CondenserPoweredRegistration.MACHINE_CONDENSER_POWERED_PART.get();
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) continue;
            if (!state.is(partBlock)) {
                helper.fail("Part block missing at " + pos);
                return;
            }
            if (!CondenserPoweredPartBlock.core(pos, state).equals(CORE)) {
                helper.fail("Part at " + pos + " points at the wrong core");
                return;
            }
            boolean port = CondenserPoweredLayout.isPort(CORE, FACING, pos);
            if (state.getValue(CondenserPoweredPartBlock.PORT) != port) {
                helper.fail("Wrong port flag at " + pos);
                return;
            }
            if (port) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof CondenserPoweredPortEntity proxy)
                        || proxy.getFluidCore() != condenser || proxy.getEnergyHandler() != condenser) {
                    helper.fail("Port part at " + pos + " does not resolve to the core");
                    return;
                }
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port part at " + pos + " carries a block entity");
                return;
            }
        }

        List<CondenserPoweredLayout.Port> expectedPorts = List.of(
                new CondenserPoweredLayout.Port(new BlockPos(7, 2, 4), Direction.EAST),
                new CondenserPoweredLayout.Port(new BlockPos(1, 2, 4), Direction.WEST),
                new CondenserPoweredLayout.Port(new BlockPos(5, 2, 3), Direction.NORTH),
                new CondenserPoweredLayout.Port(new BlockPos(3, 2, 3), Direction.NORTH),
                new CondenserPoweredLayout.Port(new BlockPos(5, 2, 5), Direction.SOUTH),
                new CondenserPoweredLayout.Port(new BlockPos(3, 2, 5), Direction.SOUTH)
        );
        if (!CondenserPoweredLayout.ports(CORE, FACING).equals(expectedPorts)) {
            helper.fail("The six port definitions differ from TilePortShapes.condenser");
            return;
        }
        for (CondenserPoweredLayout.Port port : condenser.getPorts()) {
            if (!condenser.canConnect(HbmFluids.SPENTSTEAM, port.side())
                    || !condenser.canConnect(HbmFluids.WATER, port.side())) {
                helper.fail("A port refuses one of the two tank fluids on side " + port.side());
                return;
            }
        }
        if (condenser.canConnect(HbmFluids.STEAM, Direction.EAST)) {
            helper.fail("A port accepts STEAM, which the machine does not hold");
            return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left a shell block at " + pos);
                return;
            }
        }
        if (condenser.isLoaded()) {
            helper.fail("The removed core still reports itself as loaded");
            return;
        }

        CondenserPoweredEntity rebuilt = buildMachine(helper);
        if (rebuilt == null) {
            helper.fail("The condenser could not be rebuilt");
            return;
        }
        BlockPos topPart = CORE.above(2);
        helper.getLevel().destroyBlock(helper.absolutePos(topPart), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell block left the machine behind at " + pos);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "condenser_powered_layout")
    public static void thousandSpentSteamBecomesWaterForTenThousandEnergy(GameTestHelper helper) {
        CondenserPoweredEntity condenser = buildMachine(helper);
        if (condenser == null) {
            helper.fail("Condenser core was not created");
            return;
        }
        condenser.inputTank().setFill(1_000);
        condenser.outputTank().setFill(0);
        condenser.power = 10_000L;

        condenser.tick();
        if (condenser.inputTank().getFill() != 0 || condenser.outputTank().getFill() != 1_000
                || condenser.outputTank().getTankType() != HbmFluids.WATER) {
            helper.fail("1,000 mB SPENTSTEAM did not become 1,000 mB WATER: input="
                    + condenser.inputTank().getFill() + " output=" + condenser.outputTank().getFill());
            return;
        }
        if (condenser.power != 0L) {
            helper.fail("1,000 mB did not cost 10,000 HE: power=" + condenser.power);
            return;
        }
        if (condenser.throughput != 1_000 || condenser.waterTimer != 20) {
            helper.fail("The conversion did not report the original throughput/water timer: throughput="
                    + condenser.throughput + " timer=" + condenser.waterTimer);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "condenser_powered_layout")
    public static void powerToleranceAcceptsNinetyFivePercentAndRejectsLess(GameTestHelper helper) {
        CondenserPoweredEntity condenser = buildMachine(helper);
        if (condenser == null) {
            helper.fail("Condenser core was not created");
            return;
        }
        condenser.inputTank().setFill(1_000);
        condenser.outputTank().setFill(0);
        condenser.power = 9_500L;

        condenser.tick();
        if (condenser.inputTank().getFill() != 0 || condenser.outputTank().getFill() != 1_000
                || condenser.power != 0L) {
            helper.fail("The 95% tolerance did not accept 9,500 HE for a 10,000 HE conversion: input="
                    + condenser.inputTank().getFill() + " output=" + condenser.outputTank().getFill()
                    + " power=" + condenser.power);
            return;
        }

        condenser.inputTank().setFill(1_000);
        condenser.outputTank().setFill(0);
        condenser.waterTimer = 0;
        condenser.throughput = 0;
        condenser.power = 9_499L;

        condenser.tick();
        if (condenser.inputTank().getFill() != 1_000 || condenser.outputTank().getFill() != 0
                || condenser.power != 9_499L) {
            helper.fail("A conversion below the 95% tolerance was allowed: input="
                    + condenser.inputTank().getFill() + " output=" + condenser.outputTank().getFill()
                    + " power=" + condenser.power);
            return;
        }
        if (condenser.throughput != 1_000 || condenser.waterTimer != 0) {
            helper.fail("The refused conversion did not keep the original offered throughput: throughput="
                    + condenser.throughput + " timer=" + condenser.waterTimer);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "condenser_powered_layout")
    public static void doesNotConvertWithoutPowerSpaceOrInput(GameTestHelper helper) {
        CondenserPoweredEntity condenser = buildMachine(helper);
        if (condenser == null) {
            helper.fail("Condenser core was not created");
            return;
        }

        condenser.inputTank().setFill(1_000);
        condenser.outputTank().setFill(1_000_000);
        condenser.power = 10_000_000L;
        condenser.tick();
        if (condenser.inputTank().getFill() != 1_000 || condenser.outputTank().getFill() != 1_000_000
                || condenser.power != 10_000_000L) {
            helper.fail("A full output tank still converted spent steam");
            return;
        }

        condenser.inputTank().setFill(0);
        condenser.outputTank().setFill(0);
        condenser.tick();
        if (condenser.inputTank().getFill() != 0 || condenser.outputTank().getFill() != 0) {
            helper.fail("An empty input tank produced water");
            return;
        }

        condenser.inputTank().setFill(1_000);
        condenser.outputTank().setFill(0);
        condenser.power = 0L;
        condenser.waterTimer = 0;
        condenser.tick();
        if (condenser.inputTank().getFill() != 1_000 || condenser.outputTank().getFill() != 0
                || condenser.power != 0L || condenser.waterTimer != 0) {
            helper.fail("A condenser without power converted spent steam");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "condenser_powered_layout")
    public static void powerBufferCapsAtTenMillion(GameTestHelper helper) {
        CondenserPoweredEntity condenser = buildMachine(helper);
        if (condenser == null) {
            helper.fail("Condenser core was not created");
            return;
        }
        if (condenser.getMaxPower() != 10_000_000L || condenser.getReceiverSpeed() != 10_000_000L) {
            helper.fail("The buffer is not the original 10,000,000 HE");
            return;
        }

        condenser.setPower(9_999_500L);
        long rejected = condenser.transferPower(1_000L);
        if (rejected != 500L || condenser.getPower() != 10_000_000L) {
            helper.fail("The buffer did not cap at 10,000,000 HE: rejected=" + rejected + " power=" + condenser.getPower());
            return;
        }

        long full = condenser.transferPower(1_000L);
        if (full != 1_000L || condenser.getPower() != 10_000_000L) {
            helper.fail("A full buffer still accepted power");
            return;
        }

        condenser.setPower(0L);
        long overshoot = condenser.transferPower(20_000_000L);
        if (overshoot != 10_000_000L || condenser.getPower() != 10_000_000L) {
            helper.fail("A 20,000,000 HE transfer did not stop at the cap: overshoot=" + overshoot
                    + " power=" + condenser.getPower());
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "condenser_powered_layout")
    public static void savesAndLoadsOriginalKeys(GameTestHelper helper) {
        CondenserPoweredEntity condenser = newCondenser();
        condenser.inputTank().setFill(1_234);
        condenser.outputTank().setFill(4_321);
        condenser.power = 987_654_321L;
        condenser.waterTimer = 17;

        CompoundTag saved = condenser.saveWithFullMetadata();
        if (saved.getLong("power") != 987_654_321L
                || saved.getInt("water") != 1_234 || saved.getInt("water_max") != 1_000_000
                || saved.getInt("water_type") != HbmFluids.SPENTSTEAM.getId()
                || saved.getInt("steam") != 4_321 || saved.getInt("steam_max") != 1_000_000
                || saved.getInt("steam_type") != HbmFluids.WATER.getId()) {
            helper.fail("Condenser NBT does not use the original water/steam/power keys");
            return;
        }
        if (saved.contains("waterTimer") || saved.contains("age") || saved.contains("throughput")) {
            helper.fail("Transient conversion state must not be saved, exactly like the original");
            return;
        }

        CondenserPoweredEntity loaded = newCondenser();
        loaded.load(saved);
        if (loaded.inputTank().getTankType() != HbmFluids.SPENTSTEAM || loaded.inputTank().getFill() != 1_234
                || loaded.inputTank().getMaxFill() != 1_000_000
                || loaded.outputTank().getTankType() != HbmFluids.WATER || loaded.outputTank().getFill() != 4_321
                || loaded.outputTank().getMaxFill() != 1_000_000
                || loaded.power != 987_654_321L || loaded.waterTimer != 0) {
            helper.fail("Condenser tanks or power did not survive save and reload");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "condenser_powered_layout")
    public static void portsConnectFluidAndPowerNetworks(GameTestHelper helper) {
        UniNodespace.clearAll();
        FluidNodespace.clearAll();
        CondenserPoweredEntity condenser = buildMachine(helper);
        if (condenser == null) {
            helper.fail("Condenser core was not created");
            return;
        }

        for (CondenserPoweredLayout.Port port : condenser.getPorts()) {
            if (!(helper.getLevel().getBlockEntity(port.pos()) instanceof CondenserPoweredPortEntity proxy)
                    || proxy.getFluidCore() != condenser || proxy.getEnergyHandler() != condenser) {
                helper.fail("Port at " + port.pos() + " does not forward to the core");
                return;
            }
        }

        BlockPos cablePos = new BlockPos(5, 2, 2);
        BlockPos providerPos = new BlockPos(5, 2, 1);
        helper.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        helper.setBlock(providerPos, EnergyRegistration.POWER_TEST_PROVIDER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(cablePos);
        PowerTestContent.ProviderEntity provider = (PowerTestContent.ProviderEntity) helper.getBlockEntity(providerPos);
        provider.power = 50_000L;
        provider.maxPower = 1_000_000L;
        provider.speed = 1_000_000L;

        cable.tick(helper.getLevel());
        UniNodespace.tick(helper.getLevel());
        if (cable.getNode() == null || !cable.getNode().hasValidNet()) {
            helper.fail("The power cable did not join a net");
            return;
        }
        PowerNet powerNet = cable.getNode().net;
        if (powerNet.receiverCount() != 1 || powerNet.providerCount() != 1) {
            helper.fail("The power net subscribed " + powerNet.receiverCount() + " receivers and "
                    + powerNet.providerCount() + " providers");
            return;
        }
        if (condenser.power != 50_000L || provider.power != 0L) {
            helper.fail("Power did not flow through the port into the condenser: condenser="
                    + condenser.power + " provider=" + provider.power);
            return;
        }

        FluidDuctEntity inputDuct = placeDuct(helper, new BlockPos(0, 2, 4), HbmFluids.SPENTSTEAM);
        inputDuct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        FluidNode inputNode = inputDuct.getNode();
        if (inputNode == null || !inputNode.hasValidNet() || !inputNode.net.getReceiverEntries().contains(condenser)) {
            helper.fail("The condenser was not discovered as a receiver on the SPENTSTEAM port");
            return;
        }

        condenser.inputTank().setFill(1_000);
        condenser.power = 10_000L;
        condenser.tick();
        if (condenser.outputTank().getFill() != 1_000) {
            helper.fail("The powered condenser did not convert while wired to both networks");
            return;
        }

        FluidDuctEntity outputDuct = placeDuct(helper, new BlockPos(8, 2, 4), HbmFluids.WATER);
        outputDuct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        FluidNode outputNode = outputDuct.getNode();
        if (outputNode == null || !outputNode.hasValidNet() || !outputNode.net.getProviderEntries().contains(condenser)) {
            helper.fail("The condenser was not discovered as a provider on the WATER port");
            return;
        }

        UniNodespace.clearAll();
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "condenser_powered_layout")
    public static void hasNoGuiLikeTheOriginal(GameTestHelper helper) {
        CondenserPoweredEntity condenser = buildMachine(helper);
        if (condenser == null) {
            helper.fail("Condenser core was not created");
            return;
        }
        BlockPos coreAbs = helper.absolutePos(CORE);
        BlockState state = helper.getLevel().getBlockState(coreAbs);
        Player player = helper.makeMockPlayer();
        InteractionResult use = state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(coreAbs), Direction.UP, coreAbs, false));
        if (use.consumesAction()) {
            helper.fail("The condenser has no GUI in the original, but a right click was consumed");
            return;
        }
        if (condenser instanceof MenuProvider) {
            helper.fail("The condenser exposes a menu, but the 1.7.10 block has none");
            return;
        }
        helper.succeed();
    }

    private static CondenserPoweredEntity newCondenser() {
        return new CondenserPoweredEntity(BlockPos.ZERO,
                CondenserPoweredRegistration.MACHINE_CONDENSER_POWERED.get().defaultBlockState());
    }

    private static CondenserPoweredEntity buildMachine(GameTestHelper helper) {
        BlockState state = CondenserPoweredRegistration.MACHINE_CONDENSER_POWERED.get().defaultBlockState()
                .setValue(CondenserPoweredBlock.FACING, FACING);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(ANCHOR), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(ANCHOR));
        ((CondenserPoweredBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(ANCHOR),
                placed, helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(CORE)) instanceof CondenserPoweredEntity entity
                ? entity : null;
    }

    private static FluidDuctEntity placeDuct(GameTestHelper helper, BlockPos pos, HbmFluid fluid) {
        helper.setBlock(pos, FluidRegistration.FLUID_DUCT.get());
        if (!(helper.getBlockEntity(pos) instanceof FluidDuctEntity duct)) throw new IllegalStateException("No duct at " + pos);
        duct.setFluidType(fluid);
        return duct;
    }

    private static BlockPlaceContext placementContext(Player player, BlockPos pos) {
        return new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                new ItemStack(CondenserPoweredRegistration.MACHINE_CONDENSER_POWERED_ITEM.get()),
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }
}
