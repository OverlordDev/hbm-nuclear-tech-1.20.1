package com.hbm.port.machine.mininglaser;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the mining laser slice: the original 3 x 3 x 3 multiblock, the five proxy
 * cells, the 100,000,000 HE / 10,000 HE values, the scan focus and range, the break-speed formula,
 * the beam stop without power, the redstone stop, drops and side effects, NBT and the 176 x 222
 * menu.
 *
 * <p>The template is the 3 x 3 x 3 all-air {@code empty}; the core sits at relative (1, 1, 1) and
 * the mined layer is one block below the template at relative y 0 minus one.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class MiningLaserGameTests {
    private static final BlockPos CORE = new BlockPos(1, 1, 1);
    private static final int TARGET_Y = CORE.getY() - 2;

    @GameTest(template = "empty", batch = "mininglaser")
    public static void blocksKeepOriginalPropertiesAndLoot(GameTestHelper helper) {
        BlockState laser = MiningLaserRegistration.MACHINE_MINING_LASER.get().defaultBlockState();
        BlockState part = MiningLaserRegistration.MACHINE_MINING_LASER_PART.get().defaultBlockState();

        if (laser.getBlock().defaultDestroyTime() != 5.0F || part.getBlock().defaultDestroyTime() != 5.0F) {
            helper.fail("A mining laser block does not keep the original hardness 5"); return;
        }
        if (laser.getBlock().getExplosionResistance() != 100.0F || part.getBlock().getExplosionResistance() != 100.0F) {
            helper.fail("A mining laser block does not keep the original blast resistance 100"); return;
        }
        for (BlockState state : List.of(laser, part)) {
            if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE)) { helper.fail(state.getBlock() + " is not in the pickaxe tag"); return; }
        }
        if (!part.getBlock().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("The invisible part carries a loot table"); return;
        }
        if (!laser.getBlock().getDescriptionId().equals("block.hbm.machine_mining_laser")) {
            helper.fail("The laser does not use block.hbm.machine_mining_laser"); return;
        }
        if (!BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(MiningLaserRegistration.MACHINE_MINING_LASER_ENTITY.get()).getPath().equals("machine_mining_laser")) {
            helper.fail("The core block entity is not registered as hbm:machine_mining_laser"); return;
        }
        if (!BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(MiningLaserRegistration.MACHINE_MINING_LASER_PART_ENTITY.get()).getPath().equals("machine_mining_laser_part")) {
            helper.fail("The part block entity is not registered as hbm:machine_mining_laser_part"); return;
        }
        if (!BuiltInRegistries.MENU.getKey(MiningLaserRegistration.MINING_LASER_MENU.get()).getPath().equals("mining_laser")) {
            helper.fail("The menu is not registered as hbm:mining_laser"); return;
        }
        if (!(MiningLaserRegistration.MACHINE_MINING_LASER_ITEM.get() instanceof MiningLaserBlockItem)) {
            helper.fail("The block item does not carry the original tooltip"); return;
        }

        BlockPos pos = helper.absolutePos(new BlockPos(1, 0, 1));
        helper.getLevel().setBlockAndUpdate(pos, laser);
        List<ItemStack> drops = Block.getDrops(helper.getLevel().getBlockState(pos), helper.getLevel(), pos, null);
        if (drops.size() != 1 || !drops.get(0).is(MiningLaserRegistration.MACHINE_MINING_LASER.get().asItem())) {
            helper.fail("machine_mining_laser does not drop itself exactly once"); return;
        }
        helper.getLevel().removeBlock(pos, false);

        List<Component> tooltip = new ArrayList<>();
        MiningLaserRegistration.MACHINE_MINING_LASER_ITEM.get().appendHoverText(new ItemStack(MiningLaserRegistration.MACHINE_MINING_LASER_ITEM.get()),
                null, tooltip, TooltipFlag.Default.NORMAL);
        List<String> lines = tooltip.stream().map(Component::getString).toList();
        if (!lines.contains("3x3x3 Multiblock") || !lines.contains("Only placeable on a ceiling.")) {
            helper.fail("The original two tooltip lines are missing: " + lines); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mininglaser")
    public static void buildsAndDismantlesTheOriginalMultiblock(GameTestHelper helper) {
        if (!Arrays.equals(MiningLaserLayout.DIMENSIONS, new int[]{1, 1, 1, 1, 1, 1})
                || MiningLaserLayout.OFFSET != 0 || MiningLaserLayout.HEIGHT_OFFSET != -1) {
            helper.fail("The mining laser dimensions, offset or height offset differ from MachineMiningLaser"); return;
        }
        List<BlockPos> occupied = MiningLaserLayout.occupiedPositions(CORE);
        if (occupied.size() != 27) { helper.fail("The footprint is " + occupied.size() + " instead of 27"); return; }
        if (!occupied.contains(CORE.above()) || !occupied.contains(CORE.below())) {
            helper.fail("The 3 x 3 x 3 footprint is not centred on the core"); return;
        }

        List<MiningLaserLayout.Port> expected = List.of(
                new MiningLaserLayout.Port(CORE.offset(0, 0, -1), Direction.NORTH, MiningLaserLayout.PortType.COMBO),
                new MiningLaserLayout.Port(CORE.offset(1, 0, 0), Direction.EAST, MiningLaserLayout.PortType.COMBO),
                new MiningLaserLayout.Port(CORE.offset(0, 0, 1), Direction.SOUTH, MiningLaserLayout.PortType.COMBO),
                new MiningLaserLayout.Port(CORE.offset(-1, 0, 0), Direction.WEST, MiningLaserLayout.PortType.COMBO),
                new MiningLaserLayout.Port(CORE.offset(0, 1, 0), Direction.UP, MiningLaserLayout.PortType.ENERGY));
        if (!MiningLaserLayout.ports(CORE).equals(expected)) {
            helper.fail("The five proxy ports differ from getAllPorts/TilePortShapes.flare"); return;
        }

        if (MiningLaserLayout.canPlace(helper.getLevel(), helper.absolutePos(CORE), helper.absolutePos(CORE.above())) != true) {
            // The test world may carry terrain inside the empty template; a real player places
            // the machine into air, so clear the volume first and then test the layout contract.
            for (BlockPos pos : MiningLaserLayout.occupiedPositions(CORE)) {
                helper.getLevel().setBlockAndUpdate(helper.absolutePos(pos), Blocks.AIR.defaultBlockState());
            }
            if (!MiningLaserLayout.canPlace(helper.getLevel(), helper.absolutePos(CORE), helper.absolutePos(CORE.above()))) {
                helper.fail("The cleared empty template was rejected by the placement check"); return;
            }
        }
        BlockPos obstruction = CORE.below();
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(obstruction), Blocks.STONE.defaultBlockState());
        if (MiningLaserLayout.canPlace(helper.getLevel(), helper.absolutePos(CORE), helper.absolutePos(CORE.above()))) {
            helper.fail("The placement check ignored an obstruction"); return;
        }
        helper.getLevel().removeBlock(helper.absolutePos(obstruction), false);

        MiningLaserEntity laser = build(helper, CORE);
        if (laser == null) { helper.fail("The core block entity was not created at " + CORE); return; }

        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(MiningLaserRegistration.MACHINE_MINING_LASER.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(MiningLaserRegistration.MACHINE_MINING_LASER_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!MiningLaserPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            int dx = pos.getX() - CORE.getX() + 1;
            int dy = pos.getY() - CORE.getY() + 1;
            int dz = pos.getZ() - CORE.getZ() + 1;
            if (state.getValue(MiningLaserPartBlock.DX) != dx || state.getValue(MiningLaserPartBlock.DY) != dy
                    || state.getValue(MiningLaserPartBlock.DZ) != dz) {
                helper.fail("Part state at " + pos + " does not match its core offset"); return;
            }
            boolean port = MiningLaserLayout.isPortOffset(dx, dy, dz);
            if ((state.getValue(MiningLaserPartBlock.PORT) != 0) != port) { helper.fail("Wrong port flag at " + pos); return; }
            if (port) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof MiningLaserPartEntity)) {
                    helper.fail("Port part at " + pos + " has no proxy entity"); return;
                }
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port part at " + pos + " carries a block entity"); return;
            }
        }
        if (laser.getPorts().size() != 5) { helper.fail("getPorts returned " + laser.getPorts().size() + " entries"); return; }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.above()), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        laser = build(helper, CORE);
        if (laser == null) { helper.fail("The core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mininglaser")
    public static void powerRangeAndFocusKeepTheOriginalValues(GameTestHelper helper) {
        MiningLaserEntity laser = new MiningLaserEntity(BlockPos.ZERO, MiningLaserRegistration.MACHINE_MINING_LASER.get().defaultBlockState());
        if (MiningLaserEntity.MAX_POWER != 100_000_000L || MiningLaserEntity.CONSUMPTION != 10_000
                || MiningLaserEntity.TANK_CAPACITY != 64_000 || MiningLaserEntity.MAX_RANGE != 25) {
            helper.fail("The mining laser constants differ from the original"); return;
        }
        if (laser.tank.getMaxFill() != 64_000 || laser.tank.getTankType() != com.hbm.port.api.fluid.HbmFluids.OIL) {
            helper.fail("The oil tank is not 64,000 mB OIL"); return;
        }
        if (laser.getConsumption() != 10_000) { helper.fail("getConsumption is not 10,000"); return; }

        laser.setItem(1, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        laser.setItem(2, new ItemStack(AssemblyRegistration.UPGRADE_EFFECT_3.get()));
        laser.setItem(3, new ItemStack(AssemblyRegistration.UPGRADE_POWER_3.get()));
        laser.setItem(4, new ItemStack(AssemblyRegistration.UPGRADE_OVERDRIVE_3.get()));
        if (laser.upgradeLevel(com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType.SPEED) != 3
                || laser.upgradeLevel(com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType.EFFECT) != 3
                || laser.upgradeLevel(com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType.POWER) != 3
                || laser.upgradeLevel(com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType.OVERDRIVE) != 3) {
            helper.fail("The upgrade levels are not the item tiers"); return;
        }
        if (laser.getRange() != 7 || laser.getWidth() != 15) { helper.fail("Effect 3 is not range 7 / width 15"); return; }

        for (int i = 0; i < 3; i++) laser.setItem(5 + i, new ItemStack(AssemblyRegistration.UPGRADE_EFFECT_3.get()));
        if (laser.upgradeLevel(com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType.EFFECT) != 12
                || laser.getRange() != 25 || laser.getWidth() != 51) {
            helper.fail("Four effect 3 upgrades are not the original 12 level / range 25 cap"); return;
        }
        for (int i = 0; i < 4; i++) laser.setItem(1 + i, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        if (laser.upgradeLevel(com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType.SPEED) != 12) {
            helper.fail("The speed cap is not 12"); return;
        }
        for (int i = 0; i < 4; i++) laser.setItem(1 + i, new ItemStack(AssemblyRegistration.UPGRADE_OVERDRIVE_3.get()));
        if (laser.upgradeLevel(com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType.OVERDRIVE) != 9) {
            helper.fail("The overdrive cap is not 9"); return;
        }

        MiningLaserEntity placed = build(helper, CORE);
        if (placed == null) { helper.fail("The core block entity was not created for the break-speed test"); return; }
        BlockPos stone = helper.absolutePos(new BlockPos(1, TARGET_Y, 1));
        helper.getLevel().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        placed.targetX = stone.getX();
        placed.targetY = stone.getY();
        placed.targetZ = stone.getZ();
        if (Math.abs(placed.getBreakSpeed(1) - 1D / 22.5D) > 1.0E-6D || Math.abs(placed.getBreakSpeed(2) - 2D / 22.5D) > 1.0E-6D) {
            helper.fail("Stone break speed is not speed / (hardness * 15)"); return;
        }
        helper.getLevel().removeBlock(stone, false);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mininglaser")
    public static void beamFocusFollowsTheOriginalScan(GameTestHelper helper) {
        MiningLaserEntity laser = build(helper, CORE);
        if (laser == null) { helper.fail("The core block entity was not created"); return; }
        clearTargetLayer(helper);
        int absoluteTargetY = helper.absolutePos(CORE).getY() - 2;
        laser.targetY = absoluteTargetY;

        BlockPos water = helper.absolutePos(new BlockPos(CORE.getX() - 1, TARGET_Y, CORE.getZ() - 1));
        BlockPos stone = helper.absolutePos(new BlockPos(CORE.getX() - 1, TARGET_Y, CORE.getZ() + 1));
        helper.getLevel().setBlockAndUpdate(water, Blocks.WATER.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
        laser.scan(1);
        if (!laser.beam || !new BlockPos(laser.targetX, laser.targetY, laser.targetZ).equals(stone)) {
            helper.fail("scan did not pick the first non-liquid breakable cell at x-major/z-minor order"); return;
        }

        helper.getLevel().removeBlock(water, false);
        helper.getLevel().removeBlock(stone, false);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(new BlockPos(CORE.getX(), TARGET_Y, CORE.getZ())), Blocks.BEDROCK.defaultBlockState());
        BlockPos last = helper.absolutePos(new BlockPos(CORE.getX() + 1, TARGET_Y, CORE.getZ() + 1));
        helper.getLevel().setBlockAndUpdate(last, Blocks.STONE.defaultBlockState());
        laser.scan(1);
        if (!laser.beam || !new BlockPos(laser.targetX, laser.targetY, laser.targetZ).equals(last)) {
            helper.fail("scan did not skip bedrock"); return;
        }

        helper.getLevel().removeBlock(helper.absolutePos(new BlockPos(CORE.getX(), TARGET_Y, CORE.getZ())), false);
        helper.getLevel().removeBlock(last, false);
        laser.scan(1);
        if (laser.beam || laser.targetY != absoluteTargetY - 1) {
            helper.fail("An empty layer did not clear the beam and step down one block"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mininglaser")
    public static void beamMinesOriginalBlocksAndCollectsDrops(GameTestHelper helper) {
        MiningLaserEntity laser = build(helper, CORE);
        if (laser == null) { helper.fail("The core block entity was not created"); return; }
        clearTargetLayer(helper);
        BlockPos target = helper.absolutePos(new BlockPos(CORE.getX(), TARGET_Y, CORE.getZ()));
        helper.getLevel().setBlockAndUpdate(target, Blocks.COAL_ORE.defaultBlockState());
        laser.power = MiningLaserEntity.MAX_POWER;
        laser.isOn = true;

        int ticks = 0;
        while (!helper.getLevel().getBlockState(target).isAir() && ticks < 200) {
            laser.tick();
            ticks++;
        }
        if (!helper.getLevel().getBlockState(target).isAir()) { helper.fail("The beam did not break coal ore"); return; }
        // One extra cycle is the original algorithm: the first tick sets targetX/Z after the
        // lastTarget comparison, so the next tick resets the progress accumulated by tick one.
        if (ticks != 46) { helper.fail("Coal ore took " + ticks + " cycles instead of the original 46"); return; }
        if (!laser.beam) { helper.fail("The beam was not on for the final breaking cycle"); return; }
        if (laser.power != MiningLaserEntity.MAX_POWER - (long) ticks * MiningLaserEntity.CONSUMPTION) {
            helper.fail("The cycles did not consume exactly 10,000 HE each"); return;
        }
        if (outputCount(laser, Items.COAL) != 1) {
            helper.fail("The coal ore drop was not pulled into the output slots"); return;
        }
        double progressAtBreak = laser.breakProgress;
        if (progressAtBreak != 0) { helper.fail("The break progress was not reset"); return; }

        laser.tick();
        if (laser.beam || laser.targetY != helper.absolutePos(CORE).getY() - 3) {
            helper.fail("The beam did not move to the next layer after the block broke"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mininglaser")
    public static void noPowerMeansNoBeam(GameTestHelper helper) {
        MiningLaserEntity laser = build(helper, CORE);
        if (laser == null) { helper.fail("The core block entity was not created"); return; }
        clearTargetLayer(helper);
        BlockPos target = helper.absolutePos(new BlockPos(CORE.getX(), TARGET_Y, CORE.getZ()));
        helper.getLevel().setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());

        laser.power = MiningLaserEntity.CONSUMPTION - 1;
        laser.isOn = true;
        laser.tick();
        if (laser.beam) { helper.fail("The beam turned on without enough power"); return; }
        if (laser.power != MiningLaserEntity.CONSUMPTION - 1) { helper.fail("A stopped laser consumed power"); return; }
        if (!helper.getLevel().getBlockState(target).is(Blocks.STONE)) { helper.fail("The block was mined without power"); return; }
        if (laser.getProgressScaled(1000) != 0) { helper.fail("Break progress advanced without power"); return; }

        laser.power = MiningLaserEntity.CONSUMPTION;
        laser.tick();
        if (!laser.beam || !helper.getLevel().getBlockState(target).is(Blocks.STONE)) {
            helper.fail("Exactly one cycle of power did not start the beam"); return;
        }
        if (laser.power != 0) { helper.fail("One cycle cost more than 10,000 HE"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mininglaser")
    public static void redstoneStopsTheBeam(GameTestHelper helper) {
        MiningLaserEntity laser = build(helper, CORE);
        if (laser == null) { helper.fail("The core block entity was not created"); return; }
        clearTargetLayer(helper);
        BlockPos target = helper.absolutePos(new BlockPos(CORE.getX(), TARGET_Y, CORE.getZ()));
        helper.getLevel().setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());
        laser.power = MiningLaserEntity.MAX_POWER;
        laser.isOn = true;

        BlockPos signal = helper.absolutePos(CORE.east(2));
        helper.getLevel().setBlockAndUpdate(signal, Blocks.REDSTONE_BLOCK.defaultBlockState());
        laser.tick();
        if (!laser.redstonePowered) { helper.fail("The side port did not detect the redstone signal"); return; }
        if (laser.beam || laser.power != MiningLaserEntity.MAX_POWER) { helper.fail("The laser ran while redstone powered"); return; }
        if (!helper.getLevel().getBlockState(target).is(Blocks.STONE)) { helper.fail("The laser mined while redstone powered"); return; }

        helper.getLevel().removeBlock(signal, false);
        laser.tick();
        if (laser.redstonePowered) { helper.fail("The redstone flag stuck after the signal was removed"); return; }
        if (!laser.beam || laser.power != MiningLaserEntity.MAX_POWER - MiningLaserEntity.CONSUMPTION) {
            helper.fail("The laser did not resume after the redstone signal was removed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mininglaser")
    public static void suckDropsFillsOutputsAndBurnsMobs(GameTestHelper helper) {
        MiningLaserEntity laser = build(helper, CORE);
        if (laser == null) { helper.fail("The core block entity was not created"); return; }
        clearTargetLayer(helper);
        BlockPos target = helper.absolutePos(new BlockPos(CORE.getX(), TARGET_Y, CORE.getZ()));
        helper.getLevel().setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());

        ItemEntity diamond = new ItemEntity(helper.getLevel(), target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D,
                new ItemStack(Items.DIAMOND, 2));
        helper.getLevel().addFreshEntity(diamond);
        Cow cow = new Cow(EntityType.COW, helper.getLevel());
        cow.moveTo(target.getX() + 1.5D, target.getY() + 0.5D, target.getZ() + 0.5D);
        cow.setNoGravity(true);
        cow.setNoAi(true);
        helper.getLevel().addFreshEntity(cow);

        laser.power = MiningLaserEntity.MAX_POWER;
        laser.isOn = true;
        for (int i = 0; i < 40 && !helper.getLevel().getBlockState(target).isAir(); i++) laser.tick();
        if (!helper.getLevel().getBlockState(target).isAir()) { helper.fail("The stone target was not broken"); return; }
        if (outputCount(laser, Items.COBBLESTONE) != 1) { helper.fail("The cobblestone drop was not collected"); return; }
        if (outputCount(laser, Items.DIAMOND) != 2) { helper.fail("The nearby diamond was not sucked into the outputs"); return; }
        if (diamond.isRemoved() == false) { helper.fail("The diamond item entity was not consumed"); return; }
        if (cow.getRemainingFireTicks() <= 0) { helper.fail("The laser did not set the nearby mob on fire"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mininglaser")
    public static void outputsMoveIntoAdjacentContainers(GameTestHelper helper) {
        MiningLaserEntity laser = build(helper, CORE);
        if (laser == null) { helper.fail("The core block entity was not created"); return; }
        laser.setItem(MiningLaserEntity.SLOT_OUTPUT, new ItemStack(Items.COBBLESTONE, 5));

        BlockPos chestPos = helper.absolutePos(CORE.east(2));
        helper.getLevel().setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());
        laser.tick();
        if (!(helper.getLevel().getBlockEntity(chestPos) instanceof net.minecraft.world.Container chest)) {
            helper.fail("The test chest has no container"); return;
        }
        int found = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) if (chest.getItem(i).is(Items.COBBLESTONE)) found += chest.getItem(i).getCount();
        if (found != 5) { helper.fail("The output was not pushed into the chest at core + 2"); return; }
        if (!laser.getItem(MiningLaserEntity.SLOT_OUTPUT).isEmpty()) { helper.fail("The output slot was not cleared"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mininglaser")
    public static void nbtRoundTripsTheOriginalKeys(GameTestHelper helper) {
        MiningLaserEntity laser = new MiningLaserEntity(BlockPos.ZERO, MiningLaserRegistration.MACHINE_MINING_LASER.get().defaultBlockState());
        laser.power = 12_345_678L;
        laser.isOn = true;
        laser.redstonePowered = true;
        laser.tank.setFill(4_321);
        laser.setItem(MiningLaserEntity.SLOT_BATTERY, new ItemStack(HbmPort.INGOT_COPPER.get(), 3));
        laser.setItem(MiningLaserEntity.SLOT_UPGRADE, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        laser.targetX = 99;
        laser.targetY = 98;
        laser.targetZ = 97;
        laser.breakProgress = 0.5D;
        laser.beam = true;

        CompoundTag tag = new CompoundTag();
        laser.saveAdditional(tag);
        if (tag.getLong("power") != 12_345_678L || !tag.getBoolean("isOn")) {
            helper.fail("The laser did not write power/isOn under the original keys"); return;
        }
        if (!tag.contains("oil") || !tag.contains("oil_max") || !tag.contains("oil_type")) {
            helper.fail("The tank does not use the original oil prefix"); return;
        }
        if (tag.contains("targetX") || tag.contains("breakProgress") || tag.contains("beam") || tag.contains("redstonePowered")) {
            helper.fail("The laser persisted a field the original did not save"); return;
        }

        MiningLaserEntity loaded = new MiningLaserEntity(BlockPos.ZERO, MiningLaserRegistration.MACHINE_MINING_LASER.get().defaultBlockState());
        loaded.load(tag);
        if (loaded.power != 12_345_678L || !loaded.isOn || loaded.redstonePowered) {
            helper.fail("The laser did not round-trip power/isOn or did not clear redstonePowered"); return;
        }
        if (loaded.tank.getFill() != 4_321 || loaded.tank.getTankType() != com.hbm.port.api.fluid.HbmFluids.OIL) {
            helper.fail("The laser did not round-trip the oil tank"); return;
        }
        if (!loaded.getItem(MiningLaserEntity.SLOT_BATTERY).is(HbmPort.INGOT_COPPER.get())
                || loaded.getItem(MiningLaserEntity.SLOT_BATTERY).getCount() != 3
                || !loaded.getItem(MiningLaserEntity.SLOT_UPGRADE).is(AssemblyRegistration.UPGRADE_SPEED_1.get())) {
            helper.fail("The laser did not round-trip its inventory"); return;
        }
        if (loaded.targetX != 0 || loaded.targetY != 0 || loaded.targetZ != 0 || loaded.breakProgress != 0D || loaded.beam) {
            helper.fail("The laser restored target/progress which the original never saved"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mininglaser")
    public static void menuKeepsTheOriginalSlotsAndButton(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        MiningLaserEntity laser = build(helper, CORE);
        if (laser == null) { helper.fail("The core block entity was not created"); return; }
        laser.power = 54_321_000L;
        laser.isOn = true;
        laser.breakProgress = 0.5D;
        laser.tank.setFill(1_234);
        MiningLaserMenu menu = (MiningLaserMenu) laser.createMenu(0, player.getInventory(), player);

        if (!laser.getDisplayName().equals(Component.translatable("container.hbm.miningLaser"))) {
            helper.fail("The menu title is not container.hbm.miningLaser"); return;
        }
        if (menu.slots.size() != 66) { helper.fail("The menu has " + menu.slots.size() + " slots instead of 66"); return; }
        int[][] expected = {{8, 108},
                {98, 18}, {116, 18}, {134, 18}, {152, 18}, {98, 36}, {116, 36}, {134, 36}, {152, 36},
                {44, 72}, {62, 72}, {80, 72}, {98, 72}, {116, 72}, {134, 72}, {152, 72},
                {44, 90}, {62, 90}, {80, 90}, {98, 90}, {116, 90}, {134, 90}, {152, 90},
                {44, 108}, {62, 108}, {80, 108}, {98, 108}, {116, 108}, {134, 108}, {152, 108}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Machine slot " + i + " is at " + menu.slots.get(i).x + "/" + menu.slots.get(i).y
                        + " instead of " + expected[i][0] + "/" + expected[i][1]); return;
            }
        }
        if (menu.slots.get(0).mayPlace(new ItemStack(Items.DIAMOND))) { helper.fail("The battery slot accepts items"); return; }
        if (menu.slots.get(9).mayPlace(new ItemStack(Items.COAL))) { helper.fail("An output slot accepts items"); return; }
        if (!menu.slots.get(1).mayPlace(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()))) {
            helper.fail("An upgrade slot rejects upgrades"); return;
        }
        if (menu.slots.get(1).mayPlace(new ItemStack(Items.DIAMOND))) { helper.fail("An upgrade slot accepts non-upgrades"); return; }
        if (menu.slots.get(30).x != 8 || menu.slots.get(30).y != 140 || menu.slots.get(39).y != 158 || menu.slots.get(65).y != 198) {
            helper.fail("The player inventory is not at the original 176 x 222 coordinates"); return;
        }
        if (menu.power() != 54_321_000L || menu.maxPower() != MiningLaserEntity.MAX_POWER) {
            helper.fail("The menu power values are wrong"); return;
        }
        if (menu.progressPermille() != 500) { helper.fail("The menu progress is " + menu.progressPermille() + " instead of 500"); return; }
        if (!menu.isOn()) { helper.fail("The menu lost the on state"); return; }
        if (menu.tankFill() != 1_234 || menu.tankTypeId() != com.hbm.port.api.fluid.HbmFluids.OIL.getId()
                || menu.tankCapacity() != MiningLaserEntity.TANK_CAPACITY || menu.laserWidth() != 3) {
            helper.fail("The menu tank or width values are wrong"); return;
        }

        if (!menu.clickMenuButton(player, MiningLaserMenu.BUTTON_TOGGLE) || laser.isOn) {
            helper.fail("The menu button did not toggle isOn"); return;
        }
        menu.clickMenuButton(player, MiningLaserMenu.BUTTON_TOGGLE);
        if (!laser.isOn) { helper.fail("The second button click did not toggle back"); return; }

        menu.slots.get(9).set(new ItemStack(Items.COAL, 3));
        menu.quickMoveStack(player, 9);
        if (!menu.slots.get(9).getItem().isEmpty() || countPlayerItem(player, Items.COAL) != 3) {
            helper.fail("Shift-clicking an output did not reach the player inventory"); return;
        }
        menu.slots.get(30).set(new ItemStack(AssemblyRegistration.UPGRADE_POWER_1.get()));
        menu.quickMoveStack(player, 30);
        if (!menu.slots.get(1).getItem().is(AssemblyRegistration.UPGRADE_POWER_1.get())) {
            helper.fail("Shift-clicking an upgrade did not reach slot 1"); return;
        }
        helper.succeed();
    }

    private static MiningLaserEntity build(GameTestHelper helper, BlockPos core) {
        BlockPos anchor = core.above();
        BlockState state = MiningLaserRegistration.MACHINE_MINING_LASER.get().defaultBlockState();
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((MiningLaserBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof MiningLaserEntity laser ? laser : null;
    }

    /** Clears the 3 x 3 x 3 target layer below the core. */
    private static void clearTargetLayer(GameTestHelper helper) {
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                helper.getLevel().setBlockAndUpdate(helper.absolutePos(new BlockPos(CORE.getX() + x, TARGET_Y, CORE.getZ() + z)),
                        Blocks.AIR.defaultBlockState());
            }
        }
    }

    private static int outputCount(MiningLaserEntity laser, Item item) {
        int count = 0;
        for (int slot = MiningLaserEntity.SLOT_OUTPUT; slot <= MiningLaserEntity.SLOT_OUTPUT_END; slot++) {
            if (laser.getItem(slot).is(item)) count += laser.getItem(slot).getCount();
        }
        return count;
    }

    private static int countPlayerItem(Player player, Item item) {
        int count = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(item)) count += player.getInventory().getItem(slot).getCount();
        }
        return count;
    }
}
