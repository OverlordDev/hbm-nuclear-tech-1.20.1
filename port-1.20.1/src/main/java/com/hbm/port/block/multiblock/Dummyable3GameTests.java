package com.hbm.port.block.multiblock;

import com.hbm.port.HbmPort;
import com.hbm.port.api.multiblock.IDummyPart;
import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.block.crane.CraneBlock;
import com.hbm.port.block.crane.CraneRegistration;
import com.hbm.port.block.crane.CraneSplitterBlock;
import com.hbm.port.block.crane.CraneSplitterEntity;
import com.hbm.port.block.crane.CraneSplitterPartBlock;
import com.hbm.port.block.conveyor.EntityMovingItem;
import com.hbm.port.energy.IEnergyProxy;
import com.hbm.port.fluid.IFluidProxy;
import com.hbm.port.machine.assembly.AssemblyBlock;
import com.hbm.port.machine.assembly.AssemblyEntity;
import com.hbm.port.machine.assembly.AssemblyPartBlock;
import com.hbm.port.machine.assembly.AssemblyPartEntity;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.fusion.FusionLayout;
import com.hbm.port.machine.fusion.FusionRegistration;
import com.hbm.port.machine.fusion.FusionStage2Registration;
import com.hbm.port.machine.fusion.FusionTorusBlock;
import com.hbm.port.machine.fusion.FusionMachineBlock;
import com.hbm.port.machine.fusion.FusionTorusPartBlock;
import com.hbm.port.missile.LaunchPadPartBlock;
import com.hbm.port.missile.Missile3Registration;
import com.hbm.port.missile.MissileRegistration;
import com.hbm.port.machine.fusion.FusionTorusPortEntity;
import com.hbm.port.machine.icf.IcfPartBlock;
import com.hbm.port.machine.icf.IcfPartEntity;
import com.hbm.port.machine.icf.IcfReactorBlock;
import com.hbm.port.machine.icf.IcfRegistration;
import com.hbm.port.machine.icf.IcfStructureLayout;
import com.hbm.port.machine.satellite.RadarEntity;
import com.hbm.port.machine.satellite.RadarEntry;
import com.hbm.port.machine.satellite.SatelliteMultiblockBlock;
import com.hbm.port.machine.satellite.SatellitePartBlock;
import com.hbm.port.machine.satellite.SatellitePartEntity;
import com.hbm.port.machine.satellite.SatelliteRegistration;
import com.hbm.port.material.tool.special.SpecialToolType;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the {@code dummyable3} migrations: the last prioritized
 * {@code BlockDummyable} families (assembly machine, crane splitter, fusion torus, ICF
 * reactor, launch pads, satellite machines, gas turbine) on the generic dummyable layer -
 * exact shapes/offsets, placement refusal, shell interaction and conditional proxy access,
 * orphan cleanup, single-drop dismantle with contents spill, explosion/redstone behavior and
 * the documented single-block fallbacks.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Dummyable3GameTests {

    /* ------------------------------------------------------------ assembly machine */

    @GameTest(batch = "dummyable3", template = "empty")
    public static void assemblyFootprintRotationAndRefusal(GameTestHelper helper) {
        Level level = helper.getLevel();
        Block block = AssemblyRegistration.ASSEMBLY_MACHINE.get();
        if (!(block instanceof IMultiblock multiblock)
                || !Arrays.equals(multiblock.shape().dimensions(), new int[]{2, 0, 1, 1, 1, 1})
                || multiblock.shape().offset() != 1
                || !multiblock.dummyBlock().equals(AssemblyRegistration.ASSEMBLY_MACHINE_PART.get())) {
            helper.fail("Assembly machine does not carry the exact original IMultiblock shape"); return;
        }
        Direction facing = Direction.EAST;
        BlockPos core = helper.absolutePos(new BlockPos(4, 2, 4));
        BlockPos anchor = core.relative(facing, 1);
        Player player = helper.makeMockPlayer();
        player.setYRot(90.0F);
        player.setYHeadRot(90.0F);
        BlockItem item = (BlockItem) AssemblyRegistration.ASSEMBLY_MACHINE_ITEM.get();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(anchor), Direction.UP, anchor, false);
        BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(item), hit);
        if (block.getStateForPlacement(context) == null) { helper.fail("Assembly placement refused an empty footprint"); return; }
        BlockPos obstructed = core.above(2).east(1);
        level.setBlockAndUpdate(obstructed, Blocks.STONE.defaultBlockState());
        if (block.getStateForPlacement(context) != null) { helper.fail("Assembly placement accepted an obstructed footprint"); return; }
        level.setBlockAndUpdate(obstructed, Blocks.AIR.defaultBlockState());

        BlockState state = block.defaultBlockState().setValue(AssemblyBlock.FACING, facing);
        level.setBlockAndUpdate(anchor, state);
        block.setPlacedBy(level, anchor, state, player, ItemStack.EMPTY);
        if (!level.getBlockState(core).is(block)) { helper.fail("Assembly core is not one cell behind the anchor"); return; }
        int parts = 0;
        int ports = 0;
        for (BlockPos cell : AssemblyBlock.SHAPE.occupiedPositions(core, facing)) {
            if (cell.equals(core)) continue;
            BlockState partState = level.getBlockState(cell);
            if (!partState.is(AssemblyRegistration.ASSEMBLY_MACHINE_PART.get())
                    || !AssemblyPartBlock.core(cell, partState).equals(core)) {
                helper.fail("Assembly shell malformed at " + cell); return;
            }
            parts++;
            BlockEntity partEntity = level.getBlockEntity(cell);
            if (partEntity instanceof AssemblyPartEntity proxy) {
                ports++;
                if (!proxy.hasInventoryFlag() || !proxy.hasPowerFlag() || !proxy.hasFluidFlag()) {
                    helper.fail("Assembly port proxy flags are not inventory/power/fluid"); return;
                }
                if (proxy.getTE() != level.getBlockEntity(core)) { helper.fail("Assembly port proxy does not resolve to the core"); return; }
            } else if (partEntity != null) {
                helper.fail("Non-port assembly shell carries an entity"); return;
            }
        }
        if (parts != 26 || ports != 8) { helper.fail("Assembly footprint should be 26 shells / 8 distinct port cells, got " + parts + "/" + ports); return; }
        helper.succeed();
    }

    @GameTest(batch = "dummyable3", template = "empty")
    public static void assemblyShellAccessOrphanAndDismantle(GameTestHelper helper) {
        Level level = helper.getLevel();
        BlockPos core = helper.absolutePos(new BlockPos(4, 2, 4));
        Direction facing = Direction.SOUTH;
        BlockPos anchor = core.relative(facing, 1);
        BlockState state = AssemblyRegistration.ASSEMBLY_MACHINE.get().defaultBlockState().setValue(AssemblyBlock.FACING, facing);
        level.setBlockAndUpdate(anchor, state);
        AssemblyRegistration.ASSEMBLY_MACHINE.get().setPlacedBy(level, anchor, state, null, ItemStack.EMPTY);
        if (!(level.getBlockEntity(core) instanceof AssemblyEntity entity)) { helper.fail("Assembly core entity missing"); return; }

        // Item access through a port shell: the sided handler only exposes the IO slots, so a
        // recipe-valid copper stack goes into the first input slot through the proxy.
        entity.setRecipe("hbm:assembly/plate_copper");
        BlockPos portCell = null;
        for (BlockPos cell : AssemblyBlock.SHAPE.occupiedPositions(core, facing)) {
            if (level.getBlockEntity(cell) instanceof AssemblyPartEntity) { portCell = cell; break; }
        }
        if (portCell == null) { helper.fail("No assembly port shell found"); return; }
        var handler = level.getBlockEntity(portCell).getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP);
        if (handler.resolve().isEmpty()) { helper.fail("Port shell exposes no item handler"); return; }
        // Handler slots are face-relative: handler slot 0 is the first IO slot (container slot 4).
        ItemStack remainder = handler.resolve().orElseThrow().insertItem(0,
                new ItemStack(HbmPort.INGOT_COPPER.get(), 2), false);
        if (!remainder.isEmpty() || !entity.getItem(AssemblyEntity.SLOT_INPUT).is(HbmPort.INGOT_COPPER.get())
                || entity.getItem(AssemblyEntity.SLOT_INPUT).getCount() != 2) {
            helper.fail("Item inserted through the port shell did not reach the core input slot"); return;
        }

        // Orphan cleanup: removing only the core cell removes every shell and spills contents once.
        level.removeBlock(core, false);
        for (BlockPos cell : AssemblyBlock.SHAPE.occupiedPositions(core, facing)) {
            if (!level.getBlockState(cell).isAir()) { helper.fail("Orphan assembly shell survived at " + cell); return; }
        }
        if (countDrops(level, core, HbmPort.INGOT_COPPER.get()) != 2) { helper.fail("Orphan cleanup did not spill the core contents exactly once"); return; }
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(core).inflate(3.0D))) drop.discard();

        // Dismantle: breaking one shell removes the whole machine with a single core drop.
        level.setBlockAndUpdate(anchor, state);
        AssemblyRegistration.ASSEMBLY_MACHINE.get().setPlacedBy(level, anchor, state, null, ItemStack.EMPTY);
        entity = (AssemblyEntity) level.getBlockEntity(core);
        entity.setItem(AssemblyEntity.SLOT_BATTERY, new ItemStack(Items.STONE, 5));
        level.destroyBlock(core.east(1), false);
        for (BlockPos cell : AssemblyBlock.SHAPE.occupiedPositions(core, facing)) {
            if (!level.getBlockState(cell).isAir()) { helper.fail("Shell-break dismantle left a cell behind at " + cell); return; }
        }
        if (countDrops(level, core, AssemblyRegistration.ASSEMBLY_MACHINE_ITEM.get()) != 1
                || countDrops(level, core, Items.STONE) != 5) {
            helper.fail("Dismantle did not produce exactly one core drop and one contents spill"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------ crane splitter */

    @GameTest(batch = "dummyable3", template = "empty")
    public static void craneSplitterPhysicalBeltWiring(GameTestHelper helper) {
        Level level = helper.getLevel();
        BlockPos core = helper.absolutePos(new BlockPos(5, 2, 5));
        Direction facing = Direction.SOUTH;
        BlockState state = CraneRegistration.CRANE_SPLITTER.get().defaultBlockState().setValue(CraneBlock.FACING, facing);
        level.setBlockAndUpdate(core, state);
        CraneRegistration.CRANE_SPLITTER.get().setPlacedBy(level, core, state, null, ItemStack.EMPTY);
        BlockPos dummy = core.east(1);
        if (!level.getBlockState(dummy).is(CraneRegistration.CRANE_SPLITTER_PART.get())) { helper.fail("Physical dummy cell missing"); return; }
        if (!(level.getBlockEntity(core) instanceof CraneSplitterEntity splitter)
                || !(level.getBlockEntity(dummy) instanceof CraneSplitterEntity)) {
            helper.fail("Core or dummy splitter entity missing"); return;
        }
        CraneSplitterBlock coreBlock = (CraneSplitterBlock) CraneRegistration.CRANE_SPLITTER.get();
        CraneSplitterPartBlock partBlock = (CraneSplitterPartBlock) CraneRegistration.CRANE_SPLITTER_PART.get();
        if (coreBlock.getTravelDirection(level, core, Vec3.ZERO) != Direction.WEST
                || partBlock.getTravelDirection(level, dummy, Vec3.ZERO) != Direction.SOUTH) {
            helper.fail("Splitter travel directions do not match the original per-cell metadata"); return;
        }
        if (!CraneSplitterPartBlock.core(dummy, level.getBlockState(dummy)).equals(core)) { helper.fail("Dummy cell does not resolve to the core"); return; }

        // Screwdriver on the dummy cell edits the core's right ratio; on the core, the left.
        Player player = helper.makeMockPlayer();
        if (!partBlock.onToolUse(level, player, dummy, Direction.UP, 0.5F, 0.5F, 0.5F, SpecialToolType.SCREWDRIVER)
                || splitter.rightRatio != 2 || splitter.leftRatio != 1) {
            helper.fail("Screwdriver on the dummy cell did not edit the right ratio"); return;
        }
        if (!coreBlock.onToolUse(level, player, core, Direction.UP, 0.5F, 0.5F, 0.5F, SpecialToolType.SCREWDRIVER)
                || splitter.leftRatio != 2 || splitter.rightRatio != 2) {
            helper.fail("Screwdriver on the core cell did not edit the left ratio"); return;
        }

        // Belt wiring: an 8-stack splits 4/4; the left half rides core -> dummy -> north, the
        // right half spawns on the dummy cell and rides north. Neither is consumed by the dummy.
        double dummyX = dummy.getX() + 0.5D;
        splitter.enterFromBelt(new ItemStack(Items.STONE, 8));
        List<EntityMovingItem> halves = level.getEntitiesOfClass(EntityMovingItem.class, new AABB(core).inflate(2.5D));
        if (halves.size() != 2 || halves.stream().anyMatch(h -> !h.getItemStack().is(Items.STONE) || h.getItemStack().getCount() != 4)) {
            helper.fail("Splitter did not spawn two 4-stone halves with the physical dummy present"); return;
        }
        boolean reachedDummyLane = false;
        for (int i = 0; i < 60; i++) {
            for (EntityMovingItem half : List.copyOf(halves)) {
                half.tick();
                if (half.isRemoved()) {
                    BlockPos at = BlockPos.containing(half.getX(), half.getY(), half.getZ());
                    if (at.equals(core) || at.equals(dummy)) {
                        helper.fail("A split half was consumed by a splitter cell instead of riding it"); return;
                    }
                } else if (Math.abs(half.getX() - dummyX) < 0.6D && half.getZ() < dummy.getZ() + 0.5D) {
                    reachedDummyLane = true;
                }
            }
        }
        if (!reachedDummyLane) { helper.fail("Split halves did not ride the dummy cell northward"); return; }
        helper.succeed();
    }

    /* ------------------------------------------------------------ fusion torus / ICF */

    @GameTest(batch = "dummyable3", template = "fusion_layout")
    public static void fusionTorusPlacementShapePortsAndDismantle(GameTestHelper helper) {
        Level level = helper.getLevel();
        BlockPos core = helper.absolutePos(new BlockPos(10, 1, 10));
        Block torus = FusionRegistration.FUSION_TORUS.get();
        if (!(torus instanceof IMultiblock multiblock)
                || !Arrays.equals(multiblock.shape().dimensions(), new int[]{4, 0, 7, 7, 7, 7})
                || multiblock.shape().offset() != 7
                || !multiblock.dummyBlock().equals(FusionRegistration.FUSION_TORUS_PART.get())) {
            helper.fail("Torus does not carry the exact original bounding shape/offset"); return;
        }
        BlockPos anchor = core.relative(Direction.SOUTH, 7);
        Player player = helper.makeMockPlayer();
        player.setYRot(180.0F);
        player.setYHeadRot(180.0F);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(anchor), Direction.UP, anchor, false);
        BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, ItemStack.EMPTY, hit);
        BlockPos obstructed = core.offset(7, 2, 0);
        level.setBlockAndUpdate(obstructed, Blocks.STONE.defaultBlockState());
        if (torus.getStateForPlacement(context) != null) { helper.fail("Torus placement accepted an obstructed layout cell"); return; }
        level.setBlockAndUpdate(obstructed, Blocks.AIR.defaultBlockState());
        if (torus.getStateForPlacement(context) == null) { helper.fail("Torus placement refused a free layout"); return; }

        BlockState state = torus.defaultBlockState();
        level.setBlockAndUpdate(anchor, state);
        torus.setPlacedBy(level, anchor, state, player, ItemStack.EMPTY);
        if (!level.getBlockState(core).is(torus)) { helper.fail("Torus core is not seven cells behind the anchor"); return; }
        int parts = 0;
        int ports = 0;
        for (int dy = 0; dy < FusionLayout.HEIGHT; dy++) {
            for (int dx = -FusionLayout.RADIUS; dx <= FusionLayout.RADIUS; dx++) {
                for (int dz = -FusionLayout.RADIUS; dz <= FusionLayout.RADIUS; dz++) {
                    if (FusionLayout.isCoreCell(dx, dy, dz) || FusionLayout.at(dx, dy, dz) == 0) continue;
                    BlockPos pos = core.offset(dx, dy, dz);
                    BlockState partState = level.getBlockState(pos);
                    if (!partState.is(FusionRegistration.FUSION_TORUS_PART.get())) { helper.fail("Vessel shell missing at " + pos); return; }
                    parts++;
                    if (level.getBlockEntity(pos) instanceof FusionTorusPortEntity proxy) {
                        ports++;
                        if (!proxy.hasInventoryFlag() || !proxy.hasPowerFlag() || !proxy.hasFluidFlag()) {
                            helper.fail("Torus port proxy flags are not inventory/power/fluid"); return;
                        }
                    } else if (level.getBlockEntity(pos) != null) {
                        helper.fail("Non-port vessel shell carries an entity: " + level.getBlockEntity(pos).getClass().getSimpleName()
                                + " at " + pos + " state port=" + partState.getValue(FusionTorusPartBlock.PORT)); return;
                    }
                }
            }
        }
        if (parts != 924 || ports != 25) { helper.fail("Vessel should have 924 shells / 25 port proxies, got " + parts + "/" + ports); return; }

        level.destroyBlock(core.offset(6, 0, 0), false);
        if (!level.getBlockState(core).isAir()) { helper.fail("Breaking a vessel shell did not remove the controller"); return; }
        for (int dy = 0; dy < FusionLayout.HEIGHT; dy++) {
            for (int dx = -FusionLayout.RADIUS; dx <= FusionLayout.RADIUS; dx++) {
                for (int dz = -FusionLayout.RADIUS; dz <= FusionLayout.RADIUS; dz++) {
                    if (level.getBlockState(core.offset(dx, dy, dz)).is(FusionRegistration.FUSION_TORUS_PART.get())) {
                        helper.fail("Vessel shell survived the dismantle"); return;
                    }
                }
            }
        }
        if (countDrops(level, core, FusionRegistration.FUSION_TORUS_ITEM.get()) != 1) {
            helper.fail("Vessel dismantle did not drop exactly one torus item"); return;
        }
        helper.succeed();
    }

    @GameTest(batch = "dummyable3", template = "icfsystem_layout")
    public static void icfReactorEastFacingPartsAndDismantle(GameTestHelper helper) {
        Level level = helper.getLevel();
        BlockPos core = helper.absolutePos(new BlockPos(20, 2, 12));
        IcfReactorBlock.placeCore(level, core, Direction.EAST);
        if (!level.getBlockState(core).is(IcfRegistration.ICF.get())) { helper.fail("ICF core missing"); return; }
        int parts = 0;
        int ports = 0;
        for (BlockPos pos : IcfStructureLayout.positions(core, Direction.EAST)) {
            if (pos.equals(core)) continue;
            BlockState partState = level.getBlockState(pos);
            if (!partState.is(IcfRegistration.ICF_PART.get())) { helper.fail("ICF shell missing at " + pos); return; }
            // Regression for the pre-dummyable3 world-axis encoding: EAST/WEST parts must
            // resolve their core through the placement frame.
            if (!IcfPartBlock.core(pos, partState).equals(core)) { helper.fail("ICF shell at " + pos + " does not resolve to the core"); return; }
            parts++;
            if (level.getBlockEntity(pos) instanceof IcfPartEntity proxy) {
                ports++;
                if (!proxy.hasInventoryFlag() || proxy.hasPowerFlag() || !proxy.hasFluidFlag()) {
                    helper.fail("ICF port proxy flags are not inventory/fluid"); return;
                }
            } else if (level.getBlockEntity(pos) != null) {
                helper.fail("Non-port ICF shell carries an entity"); return;
            }
        }
        if (parts != 407 || ports != 5) { helper.fail("ICF should fill 407 shells with 5 port proxies, got " + parts + "/" + ports); return; }
        BlockPos farEnd = IcfStructureLayout.positions(core, Direction.EAST).stream()
                .filter(p -> p.subtract(core).equals(new BlockPos(0, 0, 8))).findFirst().orElse(null);
        if (farEnd == null) { helper.fail("ICF lateral end cell not found"); return; }
        level.destroyBlock(farEnd, false);
        if (!level.getBlockState(core).isAir()) { helper.fail("Breaking an EAST ICF shell did not remove the core"); return; }
        for (BlockPos pos : IcfStructureLayout.positions(core, Direction.EAST)) {
            if (level.getBlockState(pos).is(IcfRegistration.ICF_PART.get())) { helper.fail("ICF shell survived the EAST dismantle at " + pos); return; }
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------ launch pads */

    @GameTest(batch = "dummyable3", template = "empty")
    public static void launchPadsShapesPortsAndRefusal(GameTestHelper helper) {
        Level level = helper.getLevel();

        // Normal pad: 3 x 3, offset 1, proxies only on the four corners.
        BlockPos padCore = helper.absolutePos(new BlockPos(3, 2, 3));
        BlockPos padAnchor = padCore.relative(Direction.SOUTH, 1);
        BlockState padState = MissileRegistration.LAUNCH_PAD.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        level.setBlockAndUpdate(padAnchor, padState);
        padState.getBlock().setPlacedBy(level, padAnchor, padState, null, ItemStack.EMPTY);
        if (!level.getBlockState(padCore).is(padState.getBlock())) { helper.fail("Normal pad core is not one cell behind the anchor"); return; }
        for (int i = 0; i < 8; i++) {
            BlockPos part = padCore.offset(LaunchPadPartBlock.DX[i], 0, LaunchPadPartBlock.DZ[i]);
            boolean corner = LaunchPadPartBlock.CORNERS.contains(i);
            boolean hasProxy = level.getBlockEntity(part) instanceof DummyProxyEntity;
            if (!level.getBlockState(part).is(MissileRegistration.LAUNCH_PAD_PART.get()) || hasProxy != corner) {
                helper.fail("Normal pad part " + i + " malformed (corner=" + corner + ", proxy=" + hasProxy + ")"); return;
            }
            if (corner) {
                DummyProxyEntity proxy = (DummyProxyEntity) level.getBlockEntity(part);
                if (!proxy.hasInventoryFlag() || !proxy.hasPowerFlag() || !proxy.hasFluidFlag()) {
                    helper.fail("Normal pad corner proxy flags are not inventory/power/fluid"); return;
                }
            }
        }

        // Large pad: 9 x 9, offset 4; placement refuses an obstructed footprint.
        BlockPos largeCore = helper.absolutePos(new BlockPos(11, 2, 11));
        BlockState largeState = Missile3Registration.LAUNCH_PAD_LARGE.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        BlockPos obstructed = largeCore.offset(4, 0, 4);
        level.setBlockAndUpdate(obstructed, Blocks.STONE.defaultBlockState());
        Player player = helper.makeMockPlayer();
        player.setYRot(180.0F);
        player.setYHeadRot(180.0F);
        BlockPos largeAnchor = largeCore.relative(Direction.SOUTH, 4);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(largeAnchor), Direction.UP, largeAnchor, false);
        BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, ItemStack.EMPTY, hit);
        if (largeState.getBlock().getStateForPlacement(context) != null) { helper.fail("Large pad placement accepted an obstructed footprint"); return; }
        level.setBlockAndUpdate(obstructed, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(largeAnchor, largeState);
        largeState.getBlock().setPlacedBy(level, largeAnchor, largeState, null, ItemStack.EMPTY);
        if (!level.getBlockState(largeCore).is(largeState.getBlock())) { helper.fail("Large pad core is not four cells behind the anchor"); return; }
        int portCells = 0;
        int inventoryOnly = 0;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos part = largeCore.offset(dx, 0, dz);
                if (!level.getBlockState(part).is(Missile3Registration.LAUNCH_PAD_LARGE_PART.get())) { helper.fail("Large pad shell missing at " + part); return; }
                if (!(level.getBlockEntity(part) instanceof DummyProxyEntity proxy)) { helper.fail("Large pad shell has no proxy at " + part); return; }
                boolean port = (Math.abs(dx) == 4 && Math.abs(dz) == 2) || (Math.abs(dx) == 2 && Math.abs(dz) == 4);
                if (port) {
                    portCells++;
                    if (!proxy.hasInventoryFlag() || !proxy.hasPowerFlag() || !proxy.hasFluidFlag()) {
                        helper.fail("Large pad port proxy flags wrong at " + part); return;
                    }
                } else {
                    inventoryOnly++;
                    if (!proxy.hasInventoryFlag() || proxy.hasPowerFlag() || proxy.hasFluidFlag()) {
                        helper.fail("Large pad non-port proxy should be inventory-only at " + part); return;
                    }
                }
            }
        }
        if (portCells != 8 || inventoryOnly != 72) { helper.fail("Large pad proxy split should be 8 ports / 72 inventory-only, got " + portCells + "/" + inventoryOnly); return; }

        // Rusted pad: same 3 x 3 shape, no proxy entities anywhere.
        BlockPos rustedCore = helper.absolutePos(new BlockPos(3, 2, 12));
        BlockState rustedState = Missile3Registration.LAUNCH_PAD_RUSTED.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
        BlockPos rustedAnchor = rustedCore.relative(Direction.SOUTH, 1);
        level.setBlockAndUpdate(rustedAnchor, rustedState);
        rustedState.getBlock().setPlacedBy(level, rustedAnchor, rustedState, null, ItemStack.EMPTY);
        if (!level.getBlockState(rustedCore).is(rustedState.getBlock())) { helper.fail("Rusted pad core missing"); return; }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos part = rustedCore.offset(dx, 0, dz);
                if (!level.getBlockState(part).is(Missile3Registration.LAUNCH_PAD_RUSTED_PART.get()) || level.getBlockEntity(part) != null) {
                    helper.fail("Rusted pad shell malformed at " + part); return;
                }
            }
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------ satellite family */

    @GameTest(batch = "dummyable3", template = "empty")
    public static void satelliteShapesPortsRedstoneAndOrphan(GameTestHelper helper) {
        Level level = helper.getLevel();

        // Large radar: 3 x 3 x 5, power proxies only on the four horizontal neighbours.
        BlockPos radarCore = helper.absolutePos(new BlockPos(3, 2, 3));
        level.setBlockAndUpdate(radarCore, SatelliteRegistration.MACHINE_RADAR_LARGE.get().defaultBlockState()
                .setValue(SatelliteMultiblockBlock.FACING, Direction.NORTH));
        SatelliteMultiblockBlock.createParts(level, radarCore, Direction.NORTH, SatelliteMultiblockBlock.Shape.RADAR_LARGE);
        if (!(level.getBlockEntity(radarCore) instanceof RadarEntity radar)) { helper.fail("Large radar entity missing"); return; }
        int radarPorts = 0;
        for (BlockPos cell : SatelliteMultiblockBlock.Shape.RADAR_LARGE.multiblock.occupiedPositions(radarCore, Direction.NORTH)) {
            if (cell.equals(radarCore)) continue;
            BlockState partState = level.getBlockState(cell);
            if (!partState.is(SatelliteRegistration.SATELLITE_PART.get())
                    || !SatellitePartBlock.core(cell, partState).equals(radarCore)) {
                helper.fail("Radar shell malformed at " + cell); return;
            }
            boolean neighbour = cell.getY() == radarCore.getY()
                    && Math.abs(cell.getX() - radarCore.getX()) + Math.abs(cell.getZ() - radarCore.getZ()) == 1;
            BlockEntity entity = level.getBlockEntity(cell);
            if (neighbour) {
                radarPorts++;
                if (!(entity instanceof SatellitePartEntity proxy) || !proxy.hasPowerFlag() || proxy.hasInventoryFlag()) {
                    helper.fail("Radar port cell should carry a power-only proxy"); return;
                }
            } else if (entity != null) {
                helper.fail("Non-port radar shell carries an entity"); return;
            }
        }
        if (radarPorts != 4) { helper.fail("Large radar should have four port cells"); return; }
        radar.entries.add(new RadarEntry("t", 1, radarCore.getX(), radarCore.getY(), radarCore.getZ(), 5, 1, true));
        int expected = radar.getRedPower();
        if (expected == 0) { helper.fail("Radar redstone fixture produced no power"); return; }
        BlockPos portCell = radarCore.east(1);
        Block portBlock = SatelliteRegistration.SATELLITE_PART.get();
        if (portBlock.getSignal(level.getBlockState(portCell), level, portCell, Direction.UP) != expected) {
            helper.fail("Radar port shell does not forward the core redstone output"); return;
        }
        BlockPos cornerCell = radarCore.offset(1, 0, 1);
        if (portBlock.getSignal(level.getBlockState(cornerCell), level, cornerCell, Direction.UP) != 0) {
            helper.fail("Non-port radar shell forwards redstone it should not have"); return;
        }

        // Screen: 2 x 2 x 1, rotated side cell clockwise of the facing, no dummy entities.
        BlockPos screenCore = helper.absolutePos(new BlockPos(10, 2, 3));
        level.setBlockAndUpdate(screenCore, SatelliteRegistration.RADAR_SCREEN.get().defaultBlockState()
                .setValue(SatelliteMultiblockBlock.FACING, Direction.NORTH));
        SatelliteMultiblockBlock.createParts(level, screenCore, Direction.NORTH, SatelliteMultiblockBlock.Shape.SCREEN);
        if (!level.getBlockState(screenCore.east(1)).is(SatelliteRegistration.SATELLITE_PART.get())
                || !level.getBlockState(screenCore.east(1).above()).is(SatelliteRegistration.SATELLITE_PART.get())
                || !level.getBlockState(screenCore.west(1)).isAir()) {
            helper.fail("Radar screen side cell is not clockwise of the facing"); return;
        }
        if (level.getBlockEntity(screenCore.east(1)) != null
                || !SatellitePartBlock.core(screenCore.east(1), level.getBlockState(screenCore.east(1))).equals(screenCore)) {
            helper.fail("Radar screen shell malformed"); return;
        }

        // Dock: 3 x 3 x 1, every shell an inventory proxy; orphan cleanup removes the pad.
        BlockPos dockCore = helper.absolutePos(new BlockPos(3, 2, 11));
        level.setBlockAndUpdate(dockCore, SatelliteRegistration.SAT_DOCK.get().defaultBlockState()
                .setValue(SatelliteMultiblockBlock.FACING, Direction.NORTH));
        SatelliteMultiblockBlock.createParts(level, dockCore, Direction.NORTH, SatelliteMultiblockBlock.Shape.DOCK);
        for (BlockPos cell : SatelliteMultiblockBlock.Shape.DOCK.multiblock.occupiedPositions(dockCore, Direction.NORTH)) {
            if (cell.equals(dockCore)) continue;
            if (!(level.getBlockEntity(cell) instanceof SatellitePartEntity proxy)
                    || !proxy.hasInventoryFlag() || proxy.hasPowerFlag()) {
                helper.fail("Dock shell should carry an inventory-only proxy"); return;
            }
        }
        level.removeBlock(dockCore, false);
        for (BlockPos cell : SatelliteMultiblockBlock.Shape.DOCK.multiblock.occupiedPositions(dockCore, Direction.NORTH)) {
            if (!level.getBlockState(cell).isAir()) { helper.fail("Orphan dock shell survived at " + cell); return; }
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------ gas turbine + fallbacks */

    @GameTest(batch = "dummyable3", template = "empty")
    public static void gasTurbineShapePortsOrphanAndFallbacks(GameTestHelper helper) {
        Level level = helper.getLevel();
        Block gas = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", "machine_turbinegas"));
        if (gas == null || !(gas instanceof IMultiblock multiblock)
                || !Arrays.equals(multiblock.shape().dimensions(), new int[]{2, 0, 1, 1, 4, 5})
                || multiblock.shape().offset() != 1) {
            helper.fail("Gas turbine does not carry the exact original shape/offset"); return;
        }
        BlockPos core = helper.absolutePos(new BlockPos(7, 2, 7));
        Direction facing = Direction.SOUTH;
        BlockState state = gas.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        BlockPos anchor = core.relative(facing, 1);
        level.setBlockAndUpdate(anchor, state);
        gas.setPlacedBy(level, anchor, state, null, ItemStack.EMPTY);
        if (!level.getBlockState(core).is(gas)) { helper.fail("Gas turbine core missing"); return; }
        BlockEntity coreEntity = level.getBlockEntity(core);
        List<BlockPos> cells = multiblock.shape().occupiedPositions(core, facing);
        if (cells.size() != 90) { helper.fail("Gas turbine footprint should have 90 cells, got " + cells.size()); return; }
        for (BlockPos cell : cells) {
            if (!cell.equals(core) && !level.getBlockState(cell).is(multiblock.dummyBlock())) {
                helper.fail("Gas turbine shell missing at " + cell); return;
            }
        }
        Direction side = facing.getClockWise();
        BlockPos powerCell = core.above().relative(side, 4);
        BlockPos fluidCell = core.above().relative(side, -5);
        if (!(level.getBlockEntity(powerCell) instanceof DummyProxyEntity)
                || ((IEnergyProxy) level.getBlockEntity(powerCell)).getEnergyHandler() != coreEntity
                || ((IFluidProxy) level.getBlockEntity(powerCell)).getFluidCore() != null) {
            helper.fail("Gas turbine power port does not resolve to the core"); return;
        }
        if (!(level.getBlockEntity(fluidCell) instanceof DummyProxyEntity)
                || ((IFluidProxy) level.getBlockEntity(fluidCell)).getFluidCore() != coreEntity) {
            helper.fail("Gas turbine fluid port does not resolve to the core"); return;
        }
        level.removeBlock(core, false);
        for (BlockPos cell : cells) {
            if (!level.getBlockState(cell).isAir()) { helper.fail("Orphan gas turbine shell survived at " + cell); return; }
        }

        // Documented fallback: the stage-2 fusion machines stay deliberately collapsed to one
        // functional block (their slice shortened the network nodes to match); placing one
        // must not expand a dummyable footprint around it.
        Block breeder = FusionStage2Registration.FUSION_BREEDER.get();
        BlockPos breederPos = helper.absolutePos(new BlockPos(13, 2, 3));
        BlockState breederState = breeder.defaultBlockState().setValue(FusionMachineBlock.FACING, Direction.NORTH);
        level.setBlockAndUpdate(breederPos, breederState);
        breeder.setPlacedBy(level, breederPos, breederState, null, ItemStack.EMPTY);
        for (Direction dir : Direction.values()) {
            BlockPos neighbour = breederPos.relative(dir);
            if (level.getBlockState(neighbour).is(breeder) || level.getBlockState(neighbour).getBlock() instanceof IDummyPart) {
                helper.fail("Collapsed fusion breeder unexpectedly expanded into " + neighbour); return;
            }
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------ helpers */

    private static int countDrops(Level level, BlockPos around, net.minecraft.world.item.Item item) {
        int total = 0;
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, new AABB(around).inflate(3.0D))) {
            if (entity.getItem().is(item)) total += entity.getItem().getCount();
        }
        return total;
    }

}
