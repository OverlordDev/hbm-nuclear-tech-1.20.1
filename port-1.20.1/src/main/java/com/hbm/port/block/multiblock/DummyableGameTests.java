package com.hbm.port.block.multiblock;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.multiblock.IDummyPart;
import com.hbm.port.api.multiblock.MultiblockShape;
import com.hbm.port.block.crane.CraneBlock;
import com.hbm.port.block.crane.CraneRegistration;
import com.hbm.port.block.crane.CraneSplitterBlock;
import com.hbm.port.block.crane.CraneSplitterEntity;
import com.hbm.port.block.legacy3.Legacy3Layout;
import com.hbm.port.block.legacy3.Legacy3MultiblockBlock;
import com.hbm.port.block.legacy3.Legacy3PartEntity;
import com.hbm.port.block.legacy3.Legacy3Registration;
import com.hbm.port.block.rails.RailDummyBlock;
import com.hbm.port.block.rails.RailsRegistration;
import com.hbm.port.machine.converters.ConverterRegistration;
import com.hbm.port.machine.converters.MachineDrainBlock;
import com.hbm.port.machine.converters.MachineDrainEntity;
import com.hbm.port.machine.converters.MachineDrainPartBlock;
import com.hbm.port.machine.industrial.IndustrialBoilerBlock;
import com.hbm.port.machine.industrial.IndustrialBoilerEntity;
import com.hbm.port.machine.industrial.IndustrialBoilerLayout;
import com.hbm.port.machine.industrial.IndustrialBoilerPortEntity;
import com.hbm.port.machine.industrial.IndustrialRegistration;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.machine.turret.Turret2Registration;
import com.hbm.port.machine.turret.TurretArtyEntity;
import com.hbm.port.machine.turret.TurretBaseBlock;
import com.hbm.port.machine.turret.TurretChekhovEntity;
import com.hbm.port.machine.turret.TurretRegistration;
import com.hbm.port.machine.utilmachines.CombinationOvenEntity;
import com.hbm.port.machine.utilmachines.CombinationOvenLayout;
import com.hbm.port.machine.utilmachines.CombinationOvenPartEntity;
import com.hbm.port.machine.utilmachines.FrackingTowerEntity;
import com.hbm.port.machine.utilmachines.FrackingTowerLayout;
import com.hbm.port.machine.utilmachines.UtilMachineBlock;
import com.hbm.port.machine.utilmachines.UtilMachinesRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

/**
 * Contract tests for the {@code dummyable1} layer: the faithful {@code BlockDummyable} geometry
 * (rotate/fillSpace/rotatePorts/placement yaw), core resolution from every shell cell, per-face
 * capability forwarding, orphan removal, whole-machine dismantle with a single core drop, and
 * spot-checks of the migrated machines (drain, turrets, combination oven, fracking tower,
 * industrial boiler, legacy3 radar, rails) plus the unmigrated crane splitter fallback.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class DummyableGameTests {

    @GameTest(batch = "dummyable1", template = "empty")
    public static void shapeRotateFillAndPortsMatchOriginal(GameTestHelper helper) {
        int[] dim = {6, 0, 3, 3, 9, 10};
        if (!java.util.Arrays.equals(MultiblockShape.rotate(dim, Direction.SOUTH), dim)) { helper.fail("SOUTH must be identity"); return; }
        if (!java.util.Arrays.equals(MultiblockShape.rotate(dim, Direction.NORTH), new int[]{6, 0, 3, 3, 10, 9})) { helper.fail("NORTH rotation wrong"); return; }
        if (!java.util.Arrays.equals(MultiblockShape.rotate(dim, Direction.EAST), new int[]{6, 0, 10, 9, 3, 3})) { helper.fail("EAST rotation wrong"); return; }
        if (!java.util.Arrays.equals(MultiblockShape.rotate(dim, Direction.WEST), new int[]{6, 0, 9, 10, 3, 3})) { helper.fail("WEST rotation wrong"); return; }

        if (MultiblockShape.placementFacing(0F) != Direction.NORTH || MultiblockShape.placementFacing(90F) != Direction.EAST
                || MultiblockShape.placementFacing(180F) != Direction.SOUTH || MultiblockShape.placementFacing(270F) != Direction.WEST) {
            helper.fail("placement yaw mapping differs from onBlockPlacedBy"); return;
        }

        MultiblockShape turret = new MultiblockShape(new int[]{0, 0, 1, 0, 1, 0}, 0);
        List<MultiblockShape.Cell> cells = turret.cells(Direction.SOUTH);
        if (cells.size() != 4) { helper.fail("Light turret footprint is not 4 cells"); return; }
        boolean sawCore = false;
        boolean sawNorthMeta = false;
        boolean sawWestMeta = false;
        for (MultiblockShape.Cell cell : cells) {
            if (cell.core()) { sawCore = true; if (!cell.relative().equals(BlockPos.ZERO)) { helper.fail("Core cell is not at origin"); return; } }
            if (cell.meta() == Direction.NORTH && cell.relative().equals(new BlockPos(0, 0, -1))) sawNorthMeta = true;
            if (cell.meta() == Direction.WEST && cell.relative().equals(new BlockPos(-1, 0, -1))) sawWestMeta = true;
        }
        if (!sawCore || !sawNorthMeta || !sawWestMeta) { helper.fail("fillSpace meta priority differs (west before north)"); return; }

        MultiblockShape drain = new MultiblockShape(new int[]{0, 0, 2, 0, 0, 0}, 0);
        List<MultiblockShape.Cell> drainCells = drain.cells(Direction.NORTH);
        int drainDummies = 0;
        for (MultiblockShape.Cell cell : drainCells) {
            if (cell.core()) continue;
            drainDummies++;
            if (cell.meta() != Direction.SOUTH || cell.relative().getZ() < 1) { helper.fail("Drain dummy meta wrong"); return; }
        }
        if (drainCells.size() != 3 || drainDummies != 2) { helper.fail("Drain footprint wrong"); return; }

        MultiblockShape boiler = new MultiblockShape(new int[]{4, 0, 1, 1, 1, 1}, 1);
        int[][] ports = boiler.rotatePorts(new int[][]{
                {1, 0, 0, Direction.EAST.ordinal()},
                {-1, 0, 0, Direction.WEST.ordinal()},
                {0, 0, -1, Direction.NORTH.ordinal()},
                {0, 0, 1, Direction.SOUTH.ordinal()},
                {0, 4, 0, Direction.UP.ordinal()}}, Direction.SOUTH);
        java.util.Set<String> portCells = new java.util.HashSet<>();
        for (int[] port : ports) portCells.add(port[0] + "," + port[1] + "," + port[2]);
        // rotatePorts returns anchor-relative cells (makeExtra is applied at the clicked anchor),
        // so for SOUTH with offset 1 every cell shifts one block -Z from its core-relative spot.
        if (!portCells.equals(java.util.Set.of("-1,0,-1", "1,0,-1", "0,0,-2", "0,0,0", "0,4,-1"))) {
            helper.fail("rotatePorts cells differ from the original table: " + portCells); return;
        }
        if (ports[0][3] != Direction.WEST.ordinal()) { helper.fail("rotatePorts face rotation wrong"); return; }
        helper.succeed();
    }

    /* --------------------------------------------------------------- drain */

    private static BlockPos placeDrain(GameTestHelper helper, BlockPos relAnchor, Direction facing) {
        Block block = ConverterRegistration.MACHINE_DRAIN.get();
        BlockState state = block.defaultBlockState().setValue(MachineDrainBlock.FACING, facing);
        BlockPos anchor = helper.absolutePos(relAnchor);
        helper.getLevel().setBlockAndUpdate(anchor, state);
        ((MachineDrainBlock) block).setPlacedBy(helper.getLevel(), anchor, state, helper.makeMockPlayer(), ItemStack.EMPTY);
        return anchor;
    }

    @GameTest(batch = "dummyable1", template = "empty")
    public static void drainPlacementFillsShellsAndRefusesObstruction(GameTestHelper helper) {
        BlockPos anchor = placeDrain(helper, new BlockPos(3, 2, 3), Direction.NORTH);
        Level level = helper.getLevel();
        BlockPos part1 = anchor.south(1);
        BlockPos part2 = anchor.south(2);
        if (!level.getBlockState(part1).is(ConverterRegistration.MACHINE_DRAIN_PART.get())
                || !level.getBlockState(part2).is(ConverterRegistration.MACHINE_DRAIN_PART.get())) {
            helper.fail("Drain dummy cells were not filled behind the core"); return;
        }
        if (!(level.getBlockEntity(anchor) instanceof MachineDrainEntity)) { helper.fail("Drain core entity missing"); return; }
        MachineDrainPartBlock part = (MachineDrainPartBlock) level.getBlockState(part1).getBlock();
        if (!anchor.equals(part.coreOf(part1, level.getBlockState(part1)))
                || !anchor.equals(MultiblockHelper.findCore(level, part2))) {
            helper.fail("Drain shells do not resolve to the core"); return;
        }

        Player player = helper.makeMockPlayer();
        BlockPos hitPos = helper.absolutePos(new BlockPos(5, 1, 2));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(hitPos), Direction.UP, hitPos, false);
        BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                new ItemStack(ConverterRegistration.MACHINE_DRAIN_ITEM.get()), hit);
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos corePos = context.getClickedPos().relative(context.getClickedFace());
        BlockPos blocked = corePos.relative(facing.getOpposite(), 1);
        level.setBlock(blocked, Blocks.STONE.defaultBlockState(), 3);
        Block drainBlock = ConverterRegistration.MACHINE_DRAIN.get();
        if (drainBlock.getStateForPlacement(context) != null) {
            helper.fail("Drain placement accepted an obstructed dummy cell"); return;
        }
        level.removeBlock(blocked, false);
        if (drainBlock.getStateForPlacement(context) == null) {
            helper.fail("Drain placement refused a clear footprint"); return;
        }
        helper.succeed();
    }

    @GameTest(batch = "dummyable1", template = "empty")
    public static void drainShellInteractionReachesCoreAndOrphanRemoval(GameTestHelper helper) {
        BlockPos anchor = placeDrain(helper, new BlockPos(3, 2, 3), Direction.NORTH);
        Level level = helper.getLevel();
        BlockPos partPos = anchor.south(1);
        Player player = helper.makeMockPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND,
                ItemFluidIdentifier.create(HbmFluids.WATER, HbmFluids.NONE));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(partPos), Direction.NORTH, partPos, false);
        var result = level.getBlockState(partPos).getBlock().use(level.getBlockState(partPos), level, partPos, player, InteractionHand.MAIN_HAND, hit);
        if (!(level.getBlockEntity(anchor) instanceof MachineDrainEntity drain) || drain.tank.getTankType() != HbmFluids.WATER) {
            helper.fail("Using a drain shell did not reach the core tank: " + result); return;
        }
        IDummyPart part = (IDummyPart) level.getBlockState(partPos).getBlock();
        MultiblockHelper.destroyIfOrphan(level, partPos, part);
        if (!level.getBlockState(partPos).is(ConverterRegistration.MACHINE_DRAIN_PART.get())) {
            helper.fail("An intact drain shell was orphan-removed"); return;
        }
        int intactSignal = level.getBlockState(partPos).getSignal(level, partPos, Direction.NORTH);
        int coreSignal = level.getBlockState(anchor).getSignal(level, anchor, Direction.NORTH);
        if (intactSignal != coreSignal) { helper.fail("Shell redstone does not forward to the core"); return; }

        BlockPos dangling = helper.absolutePos(new BlockPos(5, 2, 5));
        BlockState danglingState = ConverterRegistration.MACHINE_DRAIN_PART.get().defaultBlockState()
                .setValue(MachineDrainPartBlock.FACING, Direction.NORTH).setValue(MachineDrainPartBlock.STEP, 1);
        level.setBlock(dangling, danglingState, 3);
        MultiblockHelper.destroyIfOrphan(level, dangling, part);
        if (!level.getBlockState(dangling).isAir()) { helper.fail("A dangling drain shell was not orphan-removed"); return; }
        helper.succeed();
    }

    @GameTest(batch = "dummyable1", template = "empty")
    public static void drainShellBreakDropsSingleCore(GameTestHelper helper) {
        BlockPos anchor = placeDrain(helper, new BlockPos(3, 2, 3), Direction.NORTH);
        Level level = helper.getLevel();
        level.destroyBlock(anchor.south(2), true);
        if (!level.getBlockState(anchor).isAir() || !level.getBlockState(anchor.south(1)).isAir()
                || !level.getBlockState(anchor.south(2)).isAir()) {
            helper.fail("Breaking a drain shell did not dismantle the whole machine"); return;
        }
        long drops = countDrops(level, anchor, ConverterRegistration.MACHINE_DRAIN_ITEM.get());
        if (drops != 1) { helper.fail("Expected exactly one drain drop, got " + drops); return; }
        helper.succeed();
    }

    @GameTest(batch = "dummyable1", template = "empty")
    public static void drainExplosionPropagatesThroughShells(GameTestHelper helper) {
        BlockPos anchor = placeDrain(helper, new BlockPos(3, 2, 3), Direction.NORTH);
        Level level = helper.getLevel();
        Vec3 boom = Vec3.atCenterOf(anchor.south(1));
        level.explode(null, boom.x, boom.y, boom.z, 4.0F, true, Level.ExplosionInteraction.BLOCK);
        if (!level.getBlockState(anchor).isAir() || !level.getBlockState(anchor.south(1)).isAir()
                || !level.getBlockState(anchor.south(2)).isAir()) {
            helper.fail("Explosion did not destroy the whole drain footprint"); return;
        }
        helper.succeed();
    }

    /* -------------------------------------------------------------- turrets */

    @GameTest(batch = "dummyable1", template = "empty")
    public static void turretLightFootprintAndShellBreak(GameTestHelper helper) {
        Block block = TurretRegistration.TURRET_CHEKHOV.get();
        BlockState state = block.defaultBlockState().setValue(TurretBaseBlock.FACING, Direction.SOUTH);
        BlockPos anchor = helper.absolutePos(new BlockPos(3, 2, 3));
        helper.getLevel().setBlockAndUpdate(anchor, state);
        ((TurretBaseBlock) block).setPlacedBy(helper.getLevel(), anchor, state, helper.makeMockPlayer(), ItemStack.EMPTY);
        Level level = helper.getLevel();
        BlockPos north = anchor.north(1);
        if (!(level.getBlockEntity(anchor) instanceof TurretChekhovEntity turret)) {
            helper.fail("Turret core entity missing at the anchor"); return;
        }
        for (BlockPos shell : new BlockPos[]{north, anchor.west(1), anchor.north(1).west(1)}) {
            if (!level.getBlockState(shell).is(TurretRegistration.TURRET_PART.get())) {
                helper.fail("Missing light turret shell at " + shell); return;
            }
            if (!anchor.equals(MultiblockHelper.findCore(level, shell))) {
                helper.fail("Turret shell does not resolve to the core"); return;
            }
        }
        turret.setItem(0, new ItemStack(Items.IRON_INGOT, 3));
        level.destroyBlock(north, true);
        for (BlockPos cell : new BlockPos[]{anchor, north, anchor.west(1), anchor.north(1).west(1)}) {
            if (!level.getBlockState(cell).isAir()) { helper.fail("Breaking a turret shell left " + cell + " behind"); return; }
        }
        if (countDrops(level, anchor, TurretRegistration.TURRET_CHEKHOV.get().asItem()) != 1) {
            helper.fail("Breaking a turret shell did not drop exactly one core item"); return;
        }
        if (countDrops(level, anchor, Items.IRON_INGOT) != 1) {
            helper.fail("Turret contents were not spilled exactly once"); return;
        }
        helper.succeed();
    }

    @GameTest(batch = "dummyable1", template = "empty")
    public static void turretArtilleryOffsetFootprint(GameTestHelper helper) {
        Block block = Turret2Registration.TURRET_ARTY.get();
        BlockState state = block.defaultBlockState().setValue(TurretBaseBlock.FACING, Direction.SOUTH);
        BlockPos anchor = helper.absolutePos(new BlockPos(4, 2, 4));
        helper.getLevel().setBlockAndUpdate(anchor, state);
        ((TurretBaseBlock) block).setPlacedBy(helper.getLevel(), anchor, state, helper.makeMockPlayer(), ItemStack.EMPTY);
        Level level = helper.getLevel();
        BlockPos core = anchor.north(1);
        if (!(level.getBlockEntity(core) instanceof TurretArtyEntity)) {
            helper.fail("Artillery core is not one block behind the anchor"); return;
        }
        int parts = 0;
        for (BlockPos pos : TurretBaseBlock.ARTILLERY_SHAPE.occupiedPositions(core, Direction.SOUTH)) {
            if (pos.equals(core)) continue;
            if (!level.getBlockState(pos).is(TurretRegistration.TURRET_PART.get())) {
                helper.fail("Missing artillery shell at " + pos); return;
            }
            parts++;
        }
        if (parts != 31) { helper.fail("Artillery shell count is " + parts + " instead of 31"); return; }
        level.destroyBlock(core.above(1), false);
        for (BlockPos pos : TurretBaseBlock.ARTILLERY_SHAPE.occupiedPositions(core, Direction.SOUTH)) {
            if (!level.getBlockState(pos).isAir()) { helper.fail("Breaking an artillery shell left " + pos + " behind"); return; }
        }
        helper.succeed();
    }

    /* ---------------------------------------------------------- utilmachines */

    private static <T> T buildUtil(GameTestHelper helper, BlockPos core, Block block, Class<T> type) {
        Direction facing = Direction.NORTH;
        BlockPos anchor = core.relative(facing, ((UtilMachineBlock) block).shape().offset());
        BlockState state = block.defaultBlockState().setValue(UtilMachineBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((UtilMachineBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        BlockEntity entity = helper.getLevel().getBlockEntity(helper.absolutePos(core));
        return type.isInstance(entity) ? type.cast(entity) : null;
    }

    @GameTest(batch = "dummyable1", template = "empty")
    public static void combinationOvenEveryShellProxiesInventoryAndFluid(GameTestHelper helper) {
        BlockPos coreRel = new BlockPos(3, 2, 3);
        CombinationOvenEntity oven = buildUtil(helper, coreRel, UtilMachinesRegistration.FURNACE_COMBINATION.get(), CombinationOvenEntity.class);
        if (oven == null) { helper.fail("Combination oven core missing"); return; }
        Level level = helper.getLevel();
        BlockPos core = helper.absolutePos(coreRel);
        int shells = 0;
        CombinationOvenPartEntity topShell = null;
        for (BlockPos rel : CombinationOvenLayout.SHAPE.occupiedPositions(coreRel)) {
            if (rel.equals(coreRel)) continue;
            BlockPos pos = helper.absolutePos(rel);
            if (!level.getBlockState(pos).is(UtilMachinesRegistration.FURNACE_COMBINATION_PART.get())) {
                helper.fail("Missing oven shell at " + rel); return;
            }
            if (!(level.getBlockEntity(pos) instanceof CombinationOvenPartEntity part)
                    || part.getFluidCore() != oven || !part.hasInventoryFlag() || !part.hasFluidFlag()) {
                helper.fail("Oven shell at " + rel + " is not an inventory+fluid proxy to the core"); return;
            }
            if (part.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.NORTH).resolve() == null) {
                helper.fail("Oven shell at " + rel + " exposes no item handler"); return;
            }
            if (!core.equals(MultiblockHelper.findCore(level, pos))) { helper.fail("Oven shell does not resolve via findCore"); return; }
            shells++;
            if (rel.equals(coreRel.above(1))) topShell = part;
        }
        if (shells != CombinationOvenLayout.PART_COUNT || topShell == null) {
            helper.fail("Oven shell count wrong: " + shells); return;
        }
        boolean inserted = false;
        Direction[] sides = {null, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.UP, Direction.DOWN};
        for (Direction side : sides) {
            var resolved = topShell.getCapability(ForgeCapabilities.ITEM_HANDLER, side).resolve();
            if (resolved.isEmpty()) continue;
            IItemHandler handler = resolved.get();
            for (int slot = 0; slot < handler.getSlots() && !inserted; slot++) {
                // Sugar cane is a combination-oven recipe input; the input slot rejects anything else.
                ItemStack leftover = handler.insertItem(slot, new ItemStack(Items.SUGAR_CANE, 1), false);
                inserted = leftover.isEmpty();
            }
            if (inserted) break;
        }
        if (!inserted) { helper.fail("Inserting through the top oven shell failed"); return; }
        boolean ovenHasInput = false;
        for (int slot = 0; slot < oven.getContainerSize(); slot++) {
            if (oven.getItem(slot).is(Items.SUGAR_CANE)) ovenHasInput = true;
        }
        if (!ovenHasInput) { helper.fail("Item inserted through the shell did not reach the oven"); return; }
        helper.succeed();
    }

    @GameTest(batch = "dummyable1", template = "utilmachines_layout")
    public static void frackingShellsCarryNoProxyAndBreakWhole(GameTestHelper helper) {
        BlockPos coreRel = new BlockPos(8, 10, 8);
        FrackingTowerEntity tower = buildUtil(helper, coreRel, UtilMachinesRegistration.MACHINE_FRACKING_TOWER.get(), FrackingTowerEntity.class);
        if (tower == null) { helper.fail("Fracking tower core missing"); return; }
        if (FrackingTowerLayout.SHAPE.partCount() != 444) { helper.fail("Fracking shell count changed"); return; }
        Level level = helper.getLevel();
        BlockPos core = helper.absolutePos(coreRel);
        BlockPos columnTop = core.above(3);
        BlockPos slabCorner = core.offset(3, 2, 3);
        BlockPos derrickTop = core.above(24);
        for (BlockPos shell : new BlockPos[]{columnTop, slabCorner, derrickTop}) {
            if (!level.getBlockState(shell).is(UtilMachinesRegistration.MACHINE_FRACKING_TOWER_PART.get())) {
                helper.fail("Missing fracking shell at " + shell); return;
            }
            if (level.getBlockEntity(shell) != null) {
                helper.fail("Fracking shell at " + shell + " carries a proxy the original did not have"); return;
            }
        }
        level.destroyBlock(columnTop, false);
        int remaining = 0;
        for (BlockPos rel : FrackingTowerLayout.SHAPE.occupiedPositions(coreRel)) {
            if (level.getBlockState(helper.absolutePos(rel)).is(UtilMachinesRegistration.MACHINE_FRACKING_TOWER_PART.get())) remaining++;
        }
        if (remaining != 0 || !level.getBlockState(core).isAir()) {
            helper.fail("Breaking a fracking shell left " + remaining + " shells behind"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------- industrial */

    @GameTest(batch = "dummyable1", template = "empty")
    public static void industrialBoilerPortsResolveAndShellBreakDropsOnce(GameTestHelper helper) {
        BlockPos anchorRel = new BlockPos(3, 2, 3);
        Block block = IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER;
        BlockState state = block.defaultBlockState().setValue(IndustrialBoilerBlock.FACING, Direction.NORTH);
        BlockPos anchor = helper.absolutePos(anchorRel);
        helper.getLevel().setBlockAndUpdate(anchor, state);
        ((IndustrialBoilerBlock) block).setPlacedBy(helper.getLevel(), anchor, state, helper.makeMockPlayer(), ItemStack.EMPTY);
        Level level = helper.getLevel();
        BlockPos core = IndustrialBoilerLayout.coreFromAnchor(anchor, Direction.NORTH);
        if (!(level.getBlockEntity(core) instanceof IndustrialBoilerEntity boiler)) {
            helper.fail("Industrial boiler core missing behind the anchor"); return;
        }
        int ports = 0;
        int shells = 0;
        for (BlockPos pos : IndustrialBoilerLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            if (!level.getBlockState(pos).is(IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER_PART)) {
                helper.fail("Missing boiler shell at " + pos); return;
            }
            shells++;
            BlockEntity entity = level.getBlockEntity(pos);
            boolean isPort = IndustrialBoilerLayout.isPortOffset(pos.getX() - core.getX() + 1, pos.getY() - core.getY(), pos.getZ() - core.getZ() + 1);
            if (isPort) {
                if (!(entity instanceof IndustrialBoilerPortEntity port) || port.getFluidCore() != boiler) {
                    helper.fail("Boiler port shell at " + pos + " does not resolve to the core"); return;
                }
                ports++;
            } else if (entity != null) {
                helper.fail("Non-port boiler shell at " + pos + " carries an entity"); return;
            }
            if (!core.equals(MultiblockHelper.findCore(level, pos))) { helper.fail("Boiler shell does not resolve via findCore"); return; }
        }
        if (shells != 44 || ports != 5) { helper.fail("Boiler footprint wrong: " + shells + " shells, " + ports + " ports"); return; }
        BlockPos corner = core.offset(1, 0, 1);
        level.destroyBlock(corner, true);
        for (BlockPos pos : IndustrialBoilerLayout.occupiedPositions(core)) {
            if (!level.getBlockState(pos).isAir()) { helper.fail("Breaking a boiler shell left " + pos + " behind"); return; }
        }
        if (countDrops(level, core, IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER_ITEM) != 1) {
            helper.fail("Breaking a boiler shell did not drop exactly one core item"); return;
        }
        helper.succeed();
    }

    /* ---------------------------------------------------------------- legacy3 */

    @GameTest(batch = "dummyable1", template = "utilmachines_layout")
    public static void legacy3RadarShellOrphanAndBreak(GameTestHelper helper) {
        Block block = Legacy3Registration.MACHINE_TRACKING_RADAR.get();
        BlockState state = block.defaultBlockState().setValue(Legacy3MultiblockBlock.FACING, Direction.NORTH);
        BlockPos anchor = helper.absolutePos(new BlockPos(8, 2, 8));
        helper.getLevel().setBlockAndUpdate(anchor, state);
        ((Legacy3MultiblockBlock) block).setPlacedBy(helper.getLevel(), anchor, state, helper.makeMockPlayer(), ItemStack.EMPTY);
        Level level = helper.getLevel();
        BlockPos core = Legacy3Layout.coreFromAnchor(Legacy3Layout.Kind.RADAR, anchor, Direction.NORTH);
        BlockPos top = core.above(9);
        if (!level.getBlockState(top).is(Legacy3Registration.LEGACY3_PART.get())
                || !(level.getBlockEntity(top) instanceof Legacy3PartEntity part) || !core.equals(part.corePos())) {
            helper.fail("Legacy3 radar top shell does not link to the core"); return;
        }
        BlockPos danglingRel = new BlockPos(12, 2, 12);
        BlockPos dangling = helper.absolutePos(danglingRel);
        level.setBlock(dangling, Legacy3Registration.LEGACY3_PART.get().defaultBlockState(), 3);
        Block partBlock = level.getBlockState(dangling).getBlock();
        partBlock.neighborChanged(level.getBlockState(dangling), level, dangling, Blocks.STONE, dangling.north(), false);
        if (!level.getBlockState(dangling).isAir()) { helper.fail("An unlinked legacy3 shell was not orphan-removed"); return; }

        level.destroyBlock(core.above(5), false);
        if (!level.getBlockState(core).isAir() || !level.getBlockState(top).isAir()) {
            helper.fail("Breaking a legacy3 shell did not dismantle the radar"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------- rails */

    @GameTest(batch = "dummyable1", template = "empty")
    public static void railsStraightShortFindCoreAndCollapse(GameTestHelper helper) {
        Block block = RailsRegistration.RAIL_LARGE_STRAIGHT_SHORT.get();
        BlockPos anchor = helper.absolutePos(new BlockPos(3, 2, 3));
        helper.getLevel().setBlockAndUpdate(anchor, block.defaultBlockState());
        ((RailDummyBlock) block).setPlacedBy(helper.getLevel(), anchor, block.defaultBlockState(), helper.makeMockPlayer(), ItemStack.EMPTY);
        Level level = helper.getLevel();
        BlockPos core = null;
        BlockPos dummy = null;
        int cells = 0;
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            BlockPos pos = anchor.offset(x, 0, z);
            BlockState state = level.getBlockState(pos);
            if (!state.is(block)) continue;
            cells++;
            if (state.getValue(RailDummyBlock.PART)) dummy = pos; else core = pos;
        }
        if (cells != 2 || core == null || dummy == null) { helper.fail("Straight-short rail footprint is not core+1 dummy"); return; }
        if (!core.equals(((RailDummyBlock) block).findCore(level, dummy))) {
            helper.fail("Rail dummy does not find its core"); return;
        }
        level.destroyBlock(dummy, false);
        if (!level.getBlockState(core).isAir() || !level.getBlockState(dummy).isAir()) {
            helper.fail("Breaking a rail dummy did not collapse the rail"); return;
        }
        helper.succeed();
    }

    /* ----------------------------------------------------- crane splitter (legacy) */

    @GameTest(batch = "dummyable1", template = "empty")
    public static void craneSplitterHasPhysicalDummyCell(GameTestHelper helper) {
        // Migrated in dummyable3 (was the documented legacy fallback in dummyable1/2): the
        // counter-clockwise neighbour is a physical dummy cell with its own splitter entity.
        Block block = CraneRegistration.CRANE_SPLITTER.get();
        BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));
        BlockState state = block.defaultBlockState().setValue(CraneBlock.FACING, Direction.NORTH);
        Level level = helper.getLevel();
        level.setBlockAndUpdate(pos, state);
        ((CraneSplitterBlock) block).setPlacedBy(level, pos, state, null, net.minecraft.world.item.ItemStack.EMPTY);
        if (!(level.getBlockEntity(pos) instanceof CraneSplitterEntity)) { helper.fail("Splitter entity missing"); return; }
        Direction travel = ((CraneSplitterBlock) block).getTravelDirection(level, pos, Vec3.ZERO);
        if (travel != Direction.EAST) { helper.fail("Splitter travel direction wrong for NORTH facing: " + travel); return; }
        BlockPos dummy = pos.west(1);
        if (!level.getBlockState(dummy).is(CraneRegistration.CRANE_SPLITTER_PART.get())) { helper.fail("Physical dummy cell missing west of the core"); return; }
        if (!(level.getBlockEntity(dummy) instanceof CraneSplitterEntity)) { helper.fail("Dummy cell carries no splitter entity"); return; }
        if (!com.hbm.port.block.multiblock.MultiblockHelper.findCore(level, dummy).equals(pos)) { helper.fail("Dummy cell does not resolve to the core"); return; }
        Direction dummyTravel = ((com.hbm.port.block.crane.CraneSplitterPartBlock) CraneRegistration.CRANE_SPLITTER_PART.get())
                .getTravelDirection(level, dummy, Vec3.ZERO);
        if (dummyTravel != Direction.NORTH) { helper.fail("Dummy travel direction wrong: " + dummyTravel); return; }
        level.destroyBlock(dummy, false);
        if (!level.getBlockState(pos).isAir() || !level.getBlockState(dummy).isAir()) { helper.fail("Breaking the dummy did not dismantle the splitter"); return; }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ helpers */

    private static long countDrops(Level level, BlockPos around, net.minecraft.world.item.Item item) {
        long count = 0;
        AABB box = new AABB(around).inflate(3.0D);
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (entity.getItem().is(item)) count++;
        }
        return count;
    }
}
