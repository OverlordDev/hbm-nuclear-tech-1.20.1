package com.hbm.port.block.multiblock;

import com.hbm.port.HbmPort;
import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
import com.hbm.port.block.crane.CraneBlock;
import com.hbm.port.block.crane.CraneRegistration;
import com.hbm.port.block.crane.CraneSplitterBlock;
import com.hbm.port.block.crane.CraneSplitterEntity;
import com.hbm.port.machine.assembly.AssemblyBlock;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.assemblyfactory.AssemblyFactoryBlock;
import com.hbm.port.machine.assemblyfactory.AssemblyFactoryRegistration;
import com.hbm.port.machine.chemfactory.ChemFactoryBlock;
import com.hbm.port.machine.chemfactory.ChemFactoryRegistration;
import com.hbm.port.machine.chemical.ChemicalPlantBlock;
import com.hbm.port.machine.chemical.ChemicalPlantRegistration;
import com.hbm.port.machine.cyclotron.CyclotronBlock;
import com.hbm.port.machine.cyclotron.CyclotronRegistration;
import com.hbm.port.machine.cyclotron.PurexBlock;
import com.hbm.port.machine.oil.CrackerRegistration;
import com.hbm.port.machine.oil.FractionRegistration;
import com.hbm.port.machine.oil.FractionTowerBlock;
import com.hbm.port.machine.oil.LiquefactorRegistration;
import com.hbm.port.machine.oil.RefineryBlock;
import com.hbm.port.machine.oil.RefineryRegistration;
import com.hbm.port.machine.orbusprecass.OrbusBlock;
import com.hbm.port.machine.orbusprecass.OrbusPrecassRegistration;
import com.hbm.port.machine.orbusprecass.PrecAssBlock;
import com.hbm.port.machine.pyrocoker.PyroCokerRegistration;
import com.hbm.port.machine.pyrocoker.PyroOvenBlock;
import com.hbm.port.machine.slopperradiolysis.OreSlopperBlock;
import com.hbm.port.machine.slopperradiolysis.RadiolysisBlock;
import com.hbm.port.machine.slopperradiolysis.SlopperRadiolysisRegistration;
import com.hbm.port.machine.turbine.IndustrialTurbineBlock;
import com.hbm.port.machine.turbine.TurbineRegistration;
import com.hbm.port.machine.turbinereformer.LargeTurbineBlock;
import com.hbm.port.machine.turbinereformer.TurbineReformerRegistration;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the {@code dummyable2} migrations: the remaining major
 * {@code BlockDummyable} machines (chemical plant, assembly/chemical factories, cyclotron,
 * PUREX, pyro oven, coker, cracker, fraction tower, refinery, liquefactor/solidifier,
 * precision assembler, Orbus, radiolysis, ore slopper, large/industrial turbines) now sit on
 * the generic layer from {@code dummyable1} - exact {@link MultiblockShape} geometry,
 * {@code IDummyPart} shells resolving to the core from every cell, {@link DummyProxyEntity}
 * port flags copied from the original {@code createNewTileEntity} tables, orphan removal,
 * redstone forwarding and single-drop dismantle. The crane splitter and assembly machine
 * kept their legacy fallback in this slice and were migrated in {@code dummyable3}; the
 * spot-checks at the end now assert the physical dummyable forms.
 *
 * <p>Kept to eight tests on purpose: the runner's structure grid is sequential, and a larger
 * batch pushes the pre-existing {@code mushspreadtransposition} test past the build-height
 * limit its transposed coordinates need (see merge/dummyable2/NOTES.md).</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Dummyable2GameTests {

    /* --------------------------------------------------------------- placement */

    /** Places a core block the way {@code BlockDummyable.onBlockPlacedBy} does: anchor set, then fill. */
    private static BlockPos place(GameTestHelper helper, Block block, BlockPos relCore, Direction facing, int offset) {
        BlockPos core = helper.absolutePos(relCore);
        BlockPos anchor = offset == 0 ? core : core.relative(facing, offset);
        BlockState state = block.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        helper.getLevel().setBlockAndUpdate(anchor, state);
        block.setPlacedBy(helper.getLevel(), anchor, state, helper.makeMockPlayer(), ItemStack.EMPTY);
        return core;
    }

    private static void checkShape(GameTestHelper helper, Block block, int[] dims, int offset) {
        if (!(block instanceof IMultiblock multiblock)) { helper.fail(block + " does not implement IMultiblock"); return; }
        if (!Arrays.equals(multiblock.shape().dimensions(), dims) || multiblock.shape().offset() != offset) {
            helper.fail("Shape of " + block + " is " + Arrays.toString(multiblock.shape().dimensions())
                    + " offset " + multiblock.shape().offset()); return;
        }
        Block dummy = multiblock.dummyBlock();
        if (dummy == null || dummy == block) { helper.fail(block + " reports no distinct dummy block"); }
    }

    /** Every non-core shape cell must be the dummy block resolving back to the core; returns the port entities found. */
    private static int checkFootprint(GameTestHelper helper, Level level, BlockPos core, MultiblockShape shape,
            Direction facing, Block dummy, Block coreBlock) {
        int ports = 0;
        for (BlockPos pos : shape.occupiedPositions(core, facing)) {
            if (pos.equals(core)) {
                if (!level.getBlockState(pos).is(coreBlock)) { helper.fail("Core cell missing at " + pos); return -1; }
                continue;
            }
            if (!level.getBlockState(pos).is(dummy)) { helper.fail("Missing dummy cell at " + pos); return -1; }
            if (!core.equals(MultiblockHelper.findCore(level, pos))) { helper.fail("Dummy at " + pos + " does not resolve to the core"); return -1; }
            if (level.getBlockEntity(pos) instanceof DummyProxyEntity) ports++;
        }
        return ports;
    }

    private static DummyProxyEntity firstPortEntity(Level level, BlockPos core, MultiblockShape shape, Direction facing) {
        for (BlockPos pos : shape.occupiedPositions(core, facing)) {
            if (level.getBlockEntity(pos) instanceof DummyProxyEntity port) return port;
        }
        return null;
    }

    private static boolean checkFlags(GameTestHelper helper, DummyProxyEntity port, String name,
            boolean inv, boolean power, boolean fluid) {
        if (port == null) { helper.fail(name + ": no proxy port entity on the footprint"); return false; }
        if (port.hasInventoryFlag() != inv || port.hasPowerFlag() != power || port.hasFluidFlag() != fluid) {
            helper.fail(name + ": flags inv=" + port.hasInventoryFlag() + " power=" + port.hasPowerFlag()
                    + " fluid=" + port.hasFluidFlag() + ", expected " + inv + "/" + power + "/" + fluid);
            return false;
        }
        return true;
    }

    private static long countDrops(Level level, BlockPos around, net.minecraft.world.item.Item item) {
        long count = 0;
        AABB box = new AABB(around).inflate(3.0D);
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (entity.getItem().is(item)) count++;
        }
        return count;
    }

    private static void checkAllAir(GameTestHelper helper, Level level, List<BlockPos> cells) {
        for (BlockPos pos : cells) {
            if (!level.getBlockState(pos).isAir()) { helper.fail("Cell left behind at " + pos); return; }
        }
    }

    /** Removes a placed machine so the next sub-check can reuse the same structure space. */
    private static void clear(GameTestHelper helper, BlockPos core) {
        helper.getLevel().destroyBlock(core, false);
    }

    /* ------------------------------------------------------------ chemical plant */

    @GameTest(batch = "dummyable2", template = "empty")
    public static void chemicalPlantShapeFlagsAccessAndSingleDropBreak(GameTestHelper helper) {
        checkShape(helper, ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get(), new int[]{2, 0, 1, 1, 1, 1}, 1);
        BlockPos core = place(helper, ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get(),
                new BlockPos(5, 2, 5), Direction.SOUTH, 1);
        Level level = helper.getLevel();
        int ports = checkFootprint(helper, level, core, ChemicalPlantBlock.SHAPE, Direction.SOUTH,
                ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT_PART.get(),
                ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get());
        if (ports < 0) return;
        // Original: the 8 core-level ring cells are TileEntityProxyCombo().inventory().power().fluid().
        if (ports != 8) { helper.fail("Expected 8 chemical port entities, got " + ports); return; }
        if (!checkFlags(helper, firstPortEntity(level, core, ChemicalPlantBlock.SHAPE, Direction.SOUTH),
                "chemical plant", true, true, true)) return;
        // Fluid/power network access through a ring shell resolves to the core itself (the
        // port's nodespaces use the proxy interfaces; the core exposes no Forge fluid/energy
        // capability, exactly as the pre-migration part entity behaved through the same core).
        BlockEntity shellEntity = level.getBlockEntity(core.north(1));
        if (!(shellEntity instanceof DummyProxyEntity shellProxy)) { helper.fail("Ring shell carries no proxy entity"); return; }
        BlockEntity coreEntity = level.getBlockEntity(core);
        if (((com.hbm.port.fluid.IFluidProxy) shellProxy).getFluidCore() != coreEntity
                || ((com.hbm.port.energy.IEnergyProxy) shellProxy).getEnergyHandler() != coreEntity) {
            helper.fail("Chemical ring shell does not resolve fluid/power to the core"); return;
        }
        if (!(coreEntity instanceof net.minecraft.world.Container container) || container.getContainerSize() == 0) {
            helper.fail("Chemical core container missing"); return;
        }
        // The plain (non-port) shell above the core has no block entity, like the original.
        if (level.getBlockEntity(core.above(1)) != null) { helper.fail("Non-port chemical shell unexpectedly has an entity"); return; }
        // Breaking a shell dismantles the machine: one core drop, contents spilled once.
        container.setItem(0, new ItemStack(Items.IRON_INGOT, 5));
        level.destroyBlock(core.above(2), true);
        if (!level.getBlockState(core).isAir() || !level.getBlockState(core.above(2)).isAir()) {
            helper.fail("Breaking a chemical shell did not dismantle the whole machine"); return;
        }
        checkAllAir(helper, level, ChemicalPlantBlock.SHAPE.occupiedPositions(core, Direction.SOUTH));
        if (countDrops(level, core, ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get().asItem()) != 1) {
            helper.fail("Expected exactly one chemical core drop"); return;
        }
        if (countDrops(level, core, Items.IRON_INGOT) != 1) {
            helper.fail("Chemical contents were not spilled exactly once"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------ factories */

    @GameTest(batch = "dummyable2", template = "empty")
    public static void assemblyAndChemFactoriesFootprintsPortsConditional(GameTestHelper helper) {
        checkShape(helper, AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY.get(), new int[]{2, 0, 2, 2, 2, 2}, 2);
        checkShape(helper, ChemFactoryRegistration.machineChemicalFactory(), new int[]{2, 0, 2, 2, 2, 2}, 2);
        Level level = helper.getLevel();

        BlockPos asmCore = place(helper, AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY.get(),
                new BlockPos(5, 2, 5), Direction.EAST, 2);
        int ports = checkFootprint(helper, level, asmCore, AssemblyFactoryBlock.SHAPE, Direction.EAST,
                AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_PART.get(),
                AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY.get());
        if (ports < 0) return;
        // Original TileEntityProxyDyn().inventory().power().fluid() on the 16 purex ring cells.
        if (ports != 16) { helper.fail("Expected 16 assembly factory port entities, got " + ports); return; }
        if (!checkFlags(helper, firstPortEntity(level, asmCore, AssemblyFactoryBlock.SHAPE, Direction.EAST),
                "assembly factory", true, true, true)) return;
        clear(helper, asmCore);

        BlockPos chemCore = place(helper, ChemFactoryRegistration.machineChemicalFactory(),
                new BlockPos(5, 2, 5), Direction.WEST, 2);
        ports = checkFootprint(helper, level, chemCore, ChemFactoryBlock.SHAPE, Direction.WEST,
                ChemFactoryRegistration.machineChemicalFactoryPart(),
                ChemFactoryRegistration.machineChemicalFactory());
        if (ports < 0) return;
        // 30 port connections share 26 cells; only those carry the ProxyDyn port entity.
        if (ports != 26) { helper.fail("Expected 26 chem factory port entities, got " + ports); return; }
        if (!checkFlags(helper, firstPortEntity(level, chemCore, ChemFactoryBlock.SHAPE, Direction.WEST),
                "chem factory", true, true, true)) return;
        // Conditional access: the port shell answers the core's per-cell slot table with the
        // shell's own position (the original IConditionalInvAccess delegation), and its
        // fluid proxy resolves to the core entity.
        BlockEntity shellEntity = level.getBlockEntity(chemCore.west(2));
        if (!(shellEntity instanceof DummyProxyEntity shellProxy)) {
            helper.fail("Chem factory ring shell carries no proxy entity"); return;
        }
        if (!(shellProxy instanceof com.hbm.port.api.tile.IConditionalItemAccess conditional)) {
            helper.fail("Chem factory port shell is not conditionally accessible"); return;
        }
        if (!(level.getBlockEntity(chemCore) instanceof com.hbm.port.api.tile.IConditionalItemAccess coreConditional)) {
            helper.fail("Chem factory core is not conditionally accessible"); return;
        }
        int[] viaShell = conditional.getAccessibleSlotsFromSide(chemCore, Direction.WEST);
        int[] viaCore = coreConditional.getAccessibleSlotsFromSide(chemCore.west(2), Direction.WEST);
        if (!Arrays.equals(viaShell, viaCore)) {
            helper.fail("Chem factory shell conditional slots " + Arrays.toString(viaShell)
                    + " != core slots for the shell cell " + Arrays.toString(viaCore)); return;
        }
        if (((com.hbm.port.fluid.IFluidProxy) shellProxy).getFluidCore() != level.getBlockEntity(chemCore)) {
            helper.fail("Chem factory shell does not resolve fluid to the core"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------ cyclotron / PUREX */

    @GameTest(batch = "dummyable2", template = "empty")
    public static void cyclotronAndPurexShapesPortsAndConditionalAccess(GameTestHelper helper) {
        checkShape(helper, CyclotronRegistration.MACHINE_CYCLOTRON.get(), new int[]{2, 0, 2, 2, 2, 2}, 2);
        checkShape(helper, CyclotronRegistration.MACHINE_PUREX.get(), new int[]{4, 0, 2, 2, 2, 2}, 2);
        Level level = helper.getLevel();
        BlockPos cyclotronCore = place(helper, CyclotronRegistration.MACHINE_CYCLOTRON.get(),
                new BlockPos(4, 2, 4), Direction.SOUTH, 2);
        int ports = checkFootprint(helper, level, cyclotronCore, CyclotronBlock.SHAPE, Direction.SOUTH,
                CyclotronRegistration.MACHINE_CYCLOTRON_PART.get(),
                CyclotronRegistration.MACHINE_CYCLOTRON.get());
        if (ports < 0) return;
        if (ports != 12) { helper.fail("Expected 12 cyclotron port entities, got " + ports); return; }
        if (!checkFlags(helper, firstPortEntity(level, cyclotronCore, CyclotronBlock.SHAPE, Direction.SOUTH),
                "cyclotron", true, true, true)) return;
        clear(helper, cyclotronCore);

        BlockPos purexCore = place(helper, CyclotronRegistration.MACHINE_PUREX.get(),
                new BlockPos(5, 2, 5), Direction.NORTH, 2);
        ports = checkFootprint(helper, level, purexCore, PurexBlock.SHAPE, Direction.NORTH,
                CyclotronRegistration.MACHINE_PUREX_PART.get(),
                CyclotronRegistration.MACHINE_PUREX.get());
        if (ports < 0) return;
        if (ports != 16) { helper.fail("Expected 16 PUREX port entities, got " + ports); return; }
        if (!checkFlags(helper, firstPortEntity(level, purexCore, PurexBlock.SHAPE, Direction.NORTH),
                "PUREX", true, true, true)) return;
        helper.succeed();
    }

    /* ------------------------------------------------------------ pyro oven / coker */

    @GameTest(batch = "dummyable2", template = "empty")
    public static void pyroOvenRotatedPortsOrphanAndCokerUnion(GameTestHelper helper) {
        checkShape(helper, PyroCokerRegistration.MACHINE_PYROOVEN.get(), new int[]{2, 0, 3, 3, 2, 2}, 3);
        Level level = helper.getLevel();
        // EAST facing: the original rotate() transposes the 5 x 7 base to 7 x 5.
        BlockPos core = place(helper, PyroCokerRegistration.MACHINE_PYROOVEN.get(),
                new BlockPos(5, 2, 5), Direction.EAST, 3);
        int ports = checkFootprint(helper, level, core, PyroOvenBlock.SHAPE, Direction.EAST,
                PyroCokerRegistration.MACHINE_PYROOVEN_PART.get(),
                PyroCokerRegistration.MACHINE_PYROOVEN.get());
        if (ports < 0) return;
        if (ports != 6) { helper.fail("Expected 6 pyro oven port entities, got " + ports); return; }
        if (!checkFlags(helper, firstPortEntity(level, core, PyroOvenBlock.SHAPE, Direction.EAST),
                "pyro oven", true, true, true)) return;
        // Redstone queries forward from a shell to the core block.
        BlockPos shell = core.west(2);
        int coreSignal = level.getBlockState(core).getSignal(level, core, Direction.WEST);
        if (level.getBlockState(shell).getSignal(level, shell, Direction.WEST) != coreSignal) {
            helper.fail("Pyro shell redstone does not forward to the core"); return;
        }
        // Orphan: a dangling shell whose coreOf lands on itself (no core) removes itself.
        BlockPos dangling = helper.absolutePos(new BlockPos(1, 2, 1));
        level.setBlock(dangling, PyroCokerRegistration.MACHINE_PYROOVEN_PART.get().defaultBlockState(), 3);
        MultiblockHelper.destroyIfOrphan(level, dangling,
                (com.hbm.port.api.multiblock.IDummyPart) level.getBlockState(dangling).getBlock());
        if (!level.getBlockState(dangling).isAir()) { helper.fail("Dangling pyro shell was not orphan-removed"); return; }
        clear(helper, core);

        // Coker: multi-box union (getAllDimensions) - behavioral migration only (IDummyPart
        // shells resolving to the core, inventory+fluid DummyProxyEntity ports, orphan removal).
        BlockPos cokerCore = place(helper, PyroCokerRegistration.MACHINE_COKER.get(),
                new BlockPos(5, 2, 5), Direction.SOUTH, 1);
        int shells = 0;
        int cokerPorts = 0;
        for (int y = 0; y <= 22; y++) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    BlockPos pos = cokerCore.offset(x, y, z);
                    if (!level.getBlockState(pos).is(PyroCokerRegistration.MACHINE_COKER_PART.get())) continue;
                    shells++;
                    if (!cokerCore.equals(MultiblockHelper.findCore(level, pos))) {
                        helper.fail("Coker shell at " + pos + " does not resolve to the core"); return;
                    }
                    if (level.getBlockEntity(pos) instanceof DummyProxyEntity port) {
                        cokerPorts++;
                        if (!checkFlags(helper, port, "coker", true, false, true)) return;
                    }
                }
            }
        }
        // Original 307-cell union: 306 shells, 4 inventory+fluid port proxies at the base corners.
        if (shells != 306) { helper.fail("Expected 306 coker shells, got " + shells); return; }
        if (cokerPorts != 4) { helper.fail("Expected 4 coker port entities, got " + cokerPorts); return; }
        BlockPos cokerDangling = helper.absolutePos(new BlockPos(1, 2, 1));
        level.setBlock(cokerDangling, PyroCokerRegistration.MACHINE_COKER_PART.get().defaultBlockState(), 3);
        MultiblockHelper.destroyIfOrphan(level, cokerDangling,
                (com.hbm.port.api.multiblock.IDummyPart) level.getBlockState(cokerDangling).getBlock());
        if (!level.getBlockState(cokerDangling).isAir()) { helper.fail("Dangling coker shell was not orphan-removed"); return; }
        helper.succeed();
    }

    /* ------------------------------------------------------------ oil machines */

    @GameTest(batch = "dummyable2", template = "empty")
    public static void oilMachinesFluidPortsShapesAndCrackerUnion(GameTestHelper helper) {
        checkShape(helper, FractionRegistration.MACHINE_FRACTION_TOWER.get(), new int[]{2, 0, 1, 1, 1, 1}, 1);
        checkShape(helper, RefineryRegistration.MACHINE_REFINERY.get(), new int[]{8, 0, 1, 1, 1, 1}, 1);
        checkShape(helper, LiquefactorRegistration.MACHINE_LIQUEFACTOR.get(), new int[]{3, 0, 1, 1, 1, 1}, 1);
        checkShape(helper, LiquefactorRegistration.MACHINE_SOLIDIFIER.get(), new int[]{3, 0, 1, 1, 1, 1}, 1);
        Level level = helper.getLevel();
        MultiblockShape oilShape = ((IMultiblock) LiquefactorRegistration.MACHINE_LIQUEFACTOR.get()).shape();

        BlockPos fractionCore = place(helper, FractionRegistration.MACHINE_FRACTION_TOWER.get(),
                new BlockPos(4, 2, 4), Direction.SOUTH, 1);
        int ports = checkFootprint(helper, level, fractionCore, FractionTowerBlock.SHAPE, Direction.SOUTH,
                FractionRegistration.MACHINE_FRACTION_TOWER_PART.get(),
                FractionRegistration.MACHINE_FRACTION_TOWER.get());
        if (ports < 0) return;
        // Original TileEntityProxyCombo(false, false, true): fluid only, at the 4 edge centres.
        if (ports != 4) { helper.fail("Expected 4 fraction port entities, got " + ports); return; }
        DummyProxyEntity fractionPort = firstPortEntity(level, fractionCore, FractionTowerBlock.SHAPE, Direction.SOUTH);
        if (!checkFlags(helper, fractionPort, "fraction tower", false, false, true)) return;
        if (((com.hbm.port.fluid.IFluidProxy) fractionPort).getFluidCore() != level.getBlockEntity(fractionCore)) {
            helper.fail("Fraction shell does not resolve fluid to the core"); return;
        }
        clear(helper, fractionCore);

        BlockPos refineryCore = place(helper, RefineryRegistration.MACHINE_REFINERY.get(),
                new BlockPos(5, 2, 5), Direction.NORTH, 1);
        ports = checkFootprint(helper, level, refineryCore, RefineryBlock.SHAPE, Direction.NORTH,
                RefineryRegistration.MACHINE_REFINERY_PART.get(),
                RefineryRegistration.MACHINE_REFINERY.get());
        if (ports < 0) return;
        // Original: 4 base corners upgraded to ProxyCombo().fluid().power().inventory().
        if (ports != 4) { helper.fail("Expected 4 refinery port entities, got " + ports); return; }
        if (!checkFlags(helper, firstPortEntity(level, refineryCore, RefineryBlock.SHAPE, Direction.NORTH),
                "refinery", true, true, true)) return;
        clear(helper, refineryCore);

        BlockPos liqCore = place(helper, LiquefactorRegistration.MACHINE_LIQUEFACTOR.get(),
                new BlockPos(4, 2, 4), Direction.SOUTH, 1);
        ports = checkFootprint(helper, level, liqCore, oilShape, Direction.SOUTH,
                LiquefactorRegistration.MACHINE_LIQUEFACTOR_PART.get(),
                LiquefactorRegistration.MACHINE_LIQUEFACTOR.get());
        if (ports < 0) return;
        // Original TileEntityProxyCombo(true, true, true) at the 5 non-core TilePortShapes cells.
        if (ports != 5) { helper.fail("Expected 5 liquefactor port entities, got " + ports); return; }
        if (!checkFlags(helper, firstPortEntity(level, liqCore, oilShape, Direction.SOUTH),
                "liquefactor", true, true, true)) return;
        clear(helper, liqCore);

        BlockPos solCore = place(helper, LiquefactorRegistration.MACHINE_SOLIDIFIER.get(),
                new BlockPos(5, 2, 5), Direction.NORTH, 1);
        ports = checkFootprint(helper, level, solCore, oilShape, Direction.NORTH,
                LiquefactorRegistration.MACHINE_SOLIDIFIER_PART.get(),
                LiquefactorRegistration.MACHINE_SOLIDIFIER.get());
        if (ports < 0) return;
        if (ports != 5) { helper.fail("Expected 5 solidifier port entities, got " + ports); return; }
        if (!checkFlags(helper, firstPortEntity(level, solCore, oilShape, Direction.NORTH),
                "solidifier", true, true, true)) return;
        clear(helper, solCore);

        // Cracker: multi-box union (getAllDimensions) - behavioral migration only.
        BlockPos crackerCore = place(helper, CrackerRegistration.MACHINE_CRACKER.get(),
                new BlockPos(5, 2, 5), Direction.SOUTH, 3);
        int shells = 0;
        int crackerPorts = 0;
        for (int y = -1; y <= 14; y++) {
            for (int x = -3; x <= 3; x++) {
                for (int z = -4; z <= 4; z++) {
                    BlockPos pos = crackerCore.offset(x, y, z);
                    if (!level.getBlockState(pos).is(CrackerRegistration.MACHINE_CRACKER_PART.get())) continue;
                    shells++;
                    if (!crackerCore.equals(MultiblockHelper.findCore(level, pos))) {
                        helper.fail("Cracker shell at " + pos + " does not resolve to the core"); return;
                    }
                    if (level.getBlockEntity(pos) instanceof DummyProxyEntity port) {
                        crackerPorts++;
                        if (!checkFlags(helper, port, "cracker", false, false, true)) return;
                    }
                }
            }
        }
        if (shells == 0) { helper.fail("No cracker shells were placed"); return; }
        // Original TileEntityProxyCombo(false, false, true) at the 8 getPorts() cells.
        if (crackerPorts != 8) { helper.fail("Expected 8 cracker port entities, got " + crackerPorts); return; }
        helper.succeed();
    }

    /* ------------------------------------------------------------ orbus / prec-assembler */

    @GameTest(batch = "dummyable2", template = "empty")
    public static void precAssemblerAndOrbusShapesAndResolution(GameTestHelper helper) {
        checkShape(helper, OrbusPrecassRegistration.MACHINE_PRECASS.get(), new int[]{2, 0, 1, 1, 1, 1}, 1);
        checkShape(helper, OrbusPrecassRegistration.MACHINE_ORBUS.get(), new int[]{4, 0, 2, 1, 2, 1}, 1);
        Level level = helper.getLevel();

        BlockPos precCore = place(helper, OrbusPrecassRegistration.MACHINE_PRECASS.get(),
                new BlockPos(4, 2, 4), Direction.WEST, 1);
        int ports = checkFootprint(helper, level, precCore, PrecAssBlock.SHAPE, Direction.WEST,
                OrbusPrecassRegistration.PRECASS_PART.get(),
                OrbusPrecassRegistration.MACHINE_PRECASS.get());
        if (ports < 0) return;
        // Inherited from MachineAssemblyMachine: 8 ring proxies, inventory+power+fluid.
        if (ports != 8) { helper.fail("Expected 8 prec-assembler port entities, got " + ports); return; }
        if (!checkFlags(helper, firstPortEntity(level, precCore, PrecAssBlock.SHAPE, Direction.WEST),
                "prec-assembler", true, true, true)) return;
        clear(helper, precCore);

        BlockPos orbusCore = place(helper, OrbusPrecassRegistration.MACHINE_ORBUS.get(),
                new BlockPos(5, 2, 5), Direction.EAST, 1);
        // Every cell of the 4x5x4 volume is a shell resolving to the core (the pre-existing
        // every-cell fluid proxy entity is kept; see merge/dummyable2/NOTES.md).
        List<BlockPos> cells = OrbusBlock.SHAPE.occupiedPositions(orbusCore, Direction.EAST);
        if (cells.size() != 80) { helper.fail("Orbus footprint is " + cells.size() + " cells, expected 80"); return; }
        for (BlockPos pos : cells) {
            if (pos.equals(orbusCore)) continue;
            if (!level.getBlockState(pos).is(OrbusPrecassRegistration.ORBUS_PART.get())) {
                helper.fail("Missing Orbus shell at " + pos); return;
            }
            if (!orbusCore.equals(MultiblockHelper.findCore(level, pos))) {
                helper.fail("Orbus shell at " + pos + " does not resolve to the core"); return;
            }
        }
        // Breaking a shell dismantles the machine with the single core drop (contents are
        // tank NBT on the drop, covered by the orbusprecass slice tests).
        level.destroyBlock(orbusCore.above(4), true);
        if (!level.getBlockState(orbusCore).isAir()) { helper.fail("Breaking an Orbus shell left the core behind"); return; }
        checkAllAir(helper, level, cells);
        if (countDrops(level, orbusCore, OrbusPrecassRegistration.MACHINE_ORBUS.get().asItem()) != 1) {
            helper.fail("Expected exactly one Orbus core drop"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------ slopper / radiolysis / turbines */

    @GameTest(batch = "dummyable2", template = "empty")
    public static void radiolysisSlopperAndTurbinesShapesPorts(GameTestHelper helper) {
        checkShape(helper, SlopperRadiolysisRegistration.RADIOLYSIS.get(), new int[]{2, 0, 1, 1, 1, 1}, 0);
        checkShape(helper, SlopperRadiolysisRegistration.ORE_SLOPPER.get(), new int[]{3, 0, 3, 3, 1, 1}, 3);
        checkShape(helper, TurbineReformerRegistration.MACHINE_LARGE_TURBINE.get(), new int[]{1, 0, 3, 1, 1, 1}, 1);
        checkShape(helper, TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE.get(), new int[]{2, 0, 3, 3, 1, 1}, 3);
        Level level = helper.getLevel();

        // Offset 0: the clicked anchor IS the core.
        BlockPos radCore = place(helper, SlopperRadiolysisRegistration.RADIOLYSIS.get(),
                new BlockPos(4, 2, 4), Direction.NORTH, 0);
        int ports = checkFootprint(helper, level, radCore, RadiolysisBlock.SHAPE, Direction.NORTH,
                SlopperRadiolysisRegistration.RADIOLYSIS_PART.get(),
                SlopperRadiolysisRegistration.RADIOLYSIS.get());
        if (ports < 0) return;
        // Original TileEntityProxyCombo(true, true, true) at the 4 core-level side cells.
        if (ports != 4) { helper.fail("Expected 4 radiolysis port entities, got " + ports); return; }
        if (!checkFlags(helper, firstPortEntity(level, radCore, RadiolysisBlock.SHAPE, Direction.NORTH),
                "radiolysis", true, true, true)) return;
        clear(helper, radCore);

        BlockPos slopCore = place(helper, SlopperRadiolysisRegistration.ORE_SLOPPER.get(),
                new BlockPos(5, 2, 5), Direction.EAST, 3);
        ports = checkFootprint(helper, level, slopCore, OreSlopperBlock.SHAPE, Direction.EAST,
                SlopperRadiolysisRegistration.ORE_SLOPPER_PART.get(),
                SlopperRadiolysisRegistration.ORE_SLOPPER.get());
        if (ports < 0) return;
        if (ports != 8) { helper.fail("Expected 8 ore slopper port entities, got " + ports); return; }
        if (!checkFlags(helper, firstPortEntity(level, slopCore, OreSlopperBlock.SHAPE, Direction.EAST),
                "ore slopper", true, true, true)) return;
        clear(helper, slopCore);

        // EAST facing also exercises the world-axis part encoding fix (dummyable2 NOTES).
        BlockPos largeCore = place(helper, TurbineReformerRegistration.MACHINE_LARGE_TURBINE.get(),
                new BlockPos(4, 2, 5), Direction.EAST, 1);
        ports = checkFootprint(helper, level, largeCore, LargeTurbineBlock.SHAPE, Direction.EAST,
                TurbineReformerRegistration.MACHINE_LARGE_TURBINE_PART.get(),
                TurbineReformerRegistration.MACHINE_LARGE_TURBINE.get());
        if (ports < 0) return;
        // Original TileEntityProxyCombo(false, true, true): power+fluid at the 3 port cells.
        if (ports != 3) { helper.fail("Expected 3 large turbine port entities, got " + ports); return; }
        if (!checkFlags(helper, firstPortEntity(level, largeCore, LargeTurbineBlock.SHAPE, Direction.EAST),
                "large turbine", false, true, true)) return;
        clear(helper, largeCore);

        BlockPos indCore = place(helper, TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE.get(),
                new BlockPos(5, 2, 5), Direction.SOUTH, 3);
        ports = checkFootprint(helper, level, indCore, IndustrialTurbineBlock.SHAPE, Direction.SOUTH,
                TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE_PART.get(),
                TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE.get());
        if (ports < 0) return;
        // Original TileEntityProxyCombo().fluid().power() at the 7 getAllPorts cells.
        if (ports != 7) { helper.fail("Expected 7 industrial turbine port entities, got " + ports); return; }
        if (!checkFlags(helper, firstPortEntity(level, indCore, IndustrialTurbineBlock.SHAPE, Direction.SOUTH),
                "industrial turbine", false, true, true)) return;
        helper.succeed();
    }

    /* ------------------------------------------------------------ explosion + legacy fallbacks */

    @GameTest(batch = "dummyable2", template = "empty")
    public static void explosionPropagationAndLegacyFallbacks(GameTestHelper helper) {
        Level level = helper.getLevel();
        // Fraction tower (resistance 10): a power-20 blast at a corner shell directly
        // destroys the exposed cells; raycast-occluded far cells are removed by the
        // dismantle chain the destroyed shell triggers.
        BlockPos core = place(helper, FractionRegistration.MACHINE_FRACTION_TOWER.get(),
                new BlockPos(5, 2, 5), Direction.SOUTH, 1);
        Vec3 boom = Vec3.atCenterOf(core.north(1).above(2));
        level.explode(null, boom.x, boom.y, boom.z, 20.0F, false, Level.ExplosionInteraction.BLOCK);
        checkAllAir(helper, level, FractionTowerBlock.SHAPE.occupiedPositions(core, Direction.SOUTH));

        // Crane splitter: migrated to a physical dummyable in dummyable3 - the
        // counter-clockwise neighbour is a dummy cell carrying its own splitter entity.
        Block splitter = CraneRegistration.CRANE_SPLITTER.get();
        BlockPos splitPos = helper.absolutePos(new BlockPos(3, 2, 3));
        BlockState splitState = splitter.defaultBlockState().setValue(CraneBlock.FACING, Direction.NORTH);
        level.setBlockAndUpdate(splitPos, splitState);
        splitter.setPlacedBy(level, splitPos, splitState, null, ItemStack.EMPTY);
        if (!(level.getBlockEntity(splitPos) instanceof CraneSplitterEntity)) {
            helper.fail("Splitter entity missing"); return;
        }
        Direction travel = ((CraneSplitterBlock) splitter).getTravelDirection(level, splitPos, Vec3.ZERO);
        if (travel != Direction.EAST) { helper.fail("Splitter travel direction wrong: " + travel); return; }
        if (!level.getBlockState(splitPos.west(1)).is(CraneRegistration.CRANE_SPLITTER_PART.get())) {
            helper.fail("Splitter physical dummy cell missing"); return;
        }

        // Assembly machine: migrated to the full 3 x 3 x 3 dummyable in dummyable3.
        BlockPos asmPos = helper.absolutePos(new BlockPos(7, 2, 7));
        Block asm = AssemblyRegistration.ASSEMBLY_MACHINE.get();
        level.setBlockAndUpdate(asmPos, asm.defaultBlockState().setValue(AssemblyBlock.FACING, Direction.NORTH));
        AssemblyBlock.createParts(level, asmPos, Direction.NORTH, asmPos.relative(Direction.NORTH, 1));
        if (!level.getBlockState(asmPos).is(asm)) { helper.fail("Assembly machine block missing"); return; }
        int asmParts = 0;
        int asmPorts = 0;
        for (BlockPos cell : AssemblyBlock.SHAPE.occupiedPositions(asmPos, Direction.NORTH)) {
            if (cell.equals(asmPos)) continue;
            if (!level.getBlockState(cell).is(AssemblyRegistration.ASSEMBLY_MACHINE_PART.get())) {
                helper.fail("Assembly machine shell missing at " + cell); return;
            }
            asmParts++;
            if (level.getBlockEntity(cell) instanceof com.hbm.port.machine.assembly.AssemblyPartEntity) asmPorts++;
        }
        if (asmParts != 26 || asmPorts != 8) {
            helper.fail("Assembly machine should fill 26 shells with 8 port proxies, got "
                    + asmParts + "/" + asmPorts); return;
        }
        helper.succeed();
    }
}
