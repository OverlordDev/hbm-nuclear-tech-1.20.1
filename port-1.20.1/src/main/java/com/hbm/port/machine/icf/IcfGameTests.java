package com.hbm.port.machine.icf;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.autosawicf.AutosawIcfRegistration;
import com.hbm.port.machine.autosawicf.IcfFuel;
import com.hbm.port.machine.autosawicf.IcfPelletItem;
import com.hbm.port.material.missing2.MissingItems2Registration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the ICF slice: registrations and original block values, the 408 cell vessel
 * assembly, the exact laser ignition threshold, pellet depletion and the sodium/hot sodium
 * conversion, the controller flood fill and its original beam offset, the no-laser/no-pellet case
 * and the NBT of the reactor, controller and assembled laser block.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class IcfGameTests {
    private static final String TEMPLATE = "icfsystem_layout";
    private static final BlockPos CORE = new BlockPos(20, 2, 12);
    private static final BlockPos CONTROLLER = new BlockPos(36, 5, 12);
    private static final BlockPos SHELL_END = new BlockPos(28, 5, 12);
    private static final BlockPos LASER_CONTROLLER = new BlockPos(5, 2, 4);
    private static final BlockPos LASER_CELL = new BlockPos(5, 2, 5);
    private static final BlockPos LASER_EMITTER = new BlockPos(6, 2, 5);
    private static final BlockPos LASER_CAPACITOR = new BlockPos(6, 2, 6);
    private static final BlockPos LASER_TURBO = new BlockPos(6, 2, 7);
    private static final BlockPos LASER_PORT = new BlockPos(4, 2, 5);

    @GameTest(template = "empty")
    public static void registrationsKeepOriginalIdsAndValues(GameTestHelper helper) {
        expectBlockId(helper, IcfRegistration.ICF.get(), "icf");
        expectBlockId(helper, IcfRegistration.ICF_CONTROLLER.get(), "icf_controller");
        expectBlockId(helper, IcfRegistration.ICF_STRUCT_CORE.get(), "struct_icf_core");
        expectBlockId(helper, IcfRegistration.ICF_COMPONENT.get(), "icf_component");
        expectBlockId(helper, IcfRegistration.ICF_LASER_COMPONENT.get(), "icf_laser_component");
        expectBlockId(helper, IcfRegistration.ICF_BLOCK.get(), "icf_block");
        if (IcfRegistration.blocks().size() != 6) { helper.fail("The slice must register six blocks"); return; }

        expectBlockValues(helper, IcfRegistration.ICF.get(), 5.0F, 60.0F);
        expectBlockValues(helper, IcfRegistration.ICF_CONTROLLER.get(), 5.0F, 60.0F);
        expectBlockValues(helper, IcfRegistration.ICF_COMPONENT.get(), 5.0F, 60.0F);
        expectBlockValues(helper, IcfRegistration.ICF_LASER_COMPONENT.get(), 5.0F, 60.0F);
        expectBlockValues(helper, IcfRegistration.ICF_STRUCT_CORE.get(), 5.0F, 10.0F);
        expectBlockValues(helper, IcfRegistration.ICF_BLOCK.get(), 5.0F, 10.0F);
        if (IcfRegistration.ICF_STRUCT_CORE.get().defaultBlockState().getLightEmission() != 1) {
            helper.fail("struct_icf_core must keep light level 1"); return;
        }

        expectItemId(helper, IcfRegistration.ICF_ITEM.get(), "icf");
        expectItemId(helper, IcfRegistration.ICF_CONTROLLER_ITEM.get(), "icf_controller");
        expectItemId(helper, IcfRegistration.ICF_STRUCT_CORE_ITEM.get(), "struct_icf_core");
        expectItemId(helper, IcfRegistration.ICF_COMPONENT_ITEM.get(), "icf_component");
        expectItemId(helper, IcfRegistration.ICF_LASER_COMPONENT_ITEM.get(), "icf_laser_component");
        expectItemId(helper, IcfRegistration.ICF_BLOCK_ITEM.get(), "icf_block");

        expectType(helper, IcfRegistration.ICF_ENTITY.get(), "icf");
        expectType(helper, IcfRegistration.ICF_PART_ENTITY.get(), "icf_part");
        expectType(helper, IcfRegistration.ICF_CONTROLLER_ENTITY.get(), "icf_controller");
        expectType(helper, IcfRegistration.ICF_BLOCK_ENTITY.get(), "icf_block");
        expectType(helper, IcfRegistration.ICF_STRUCT_ENTITY.get(), "struct_icf_core");
        ResourceLocation menu = BuiltInRegistries.MENU.getKey(IcfRegistration.ICF_MENU.get());
        if (menu == null || !menu.equals(IcfRegistration.id("icf"))) { helper.fail("Menu id is " + menu); return; }

        if (!IcfRegistration.ICF.get().getLootTable().equals(IcfRegistration.id("blocks/icf"))
                || !IcfRegistration.ICF_CONTROLLER.get().getLootTable().equals(IcfRegistration.id("blocks/icf_controller"))
                || !IcfRegistration.ICF_COMPONENT.get().getLootTable().equals(IcfRegistration.id("blocks/icf_component"))
                || !IcfRegistration.ICF_LASER_COMPONENT.get().getLootTable().equals(IcfRegistration.id("blocks/icf_laser_component"))) {
            helper.fail("A block loot table is not hbm:blocks/<id>"); return;
        }
        if (!IcfRegistration.ICF_BLOCK.get().getLootTable().equals(BuiltInLootTables.EMPTY)
                || !IcfRegistration.ICF_PART.get().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("The technical laser block and the parts must have no loot table"); return;
        }

        if (IcfRegistration.ICF_COMPONENT.get().defaultBlockState().getProperties().stream()
                .noneMatch(p -> p.getName().equals("variant"))
                || IcfRegistration.ICF_LASER_COMPONENT.get().defaultBlockState().getProperties().stream()
                .noneMatch(p -> p.getName().equals("variant"))) {
            helper.fail("Both component blocks must expose the original metadata as a variant property"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void reactorStructureAssemblesFromComponentShell(GameTestHelper helper) {
        buildComponentShell(helper, CORE, Direction.SOUTH);
        helper.setBlock(CORE, IcfRegistration.ICF_STRUCT_CORE.get().defaultBlockState()
                .setValue(IcfStructBlock.FACING, Direction.SOUTH));
        if (!(helper.getBlockEntity(CORE) instanceof IcfStructEntity struct)) {
            helper.fail("Missing struct block entity"); return;
        }
        if (!struct.tryAssemble()) { helper.fail("The complete component shell did not assemble"); return; }

        BlockState core = helper.getBlockState(CORE);
        if (!core.is(IcfRegistration.ICF.get()) || core.getValue(IcfReactorBlock.FACING) != Direction.SOUTH) {
            helper.fail("The core block or its facing is wrong: " + core); return;
        }
        if (!(helper.getBlockEntity(CORE) instanceof IcfReactorEntity)) { helper.fail("Missing reactor block entity"); return; }

        int parts = 0;
        int portEntities = 0;
        for (IcfStructureLayout.Cell cell : IcfStructureLayout.cells()) {
            BlockPos pos = IcfStructureLayout.position(CORE, Direction.SOUTH, cell);
            if (pos.equals(CORE)) continue;
            BlockState state = helper.getBlockState(pos);
            if (!state.is(IcfRegistration.ICF_PART.get())) { helper.fail("Cell " + pos + " is not an ICF part: " + state); return; }
            parts++;
            if (cell.port()) {
                if (!(helper.getBlockEntity(pos) instanceof IcfPartEntity)) { helper.fail("Port cell " + pos + " has no proxy"); return; }
                portEntities++;
            }
        }
        if (parts != IcfStructureLayout.CELL_COUNT - 1 || portEntities != IcfStructureLayout.PORT_COUNT) {
            helper.fail("The vessel has " + parts + " parts and " + portEntities + " ports"); return;
        }
        if (IcfStructureLayout.positions(CORE, Direction.SOUTH).size() != 408) {
            helper.fail("The layout must contain exactly 408 cells"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void incompleteComponentShellDoesNotAssemble(GameTestHelper helper) {
        buildComponentShell(helper, CORE, Direction.SOUTH);
        BlockPos missing = IcfStructureLayout.position(CORE, Direction.SOUTH,
                new IcfStructureLayout.Cell(-8, 5, 0, false));
        helper.setBlock(missing, net.minecraft.world.level.block.Blocks.AIR);
        helper.setBlock(CORE, IcfRegistration.ICF_STRUCT_CORE.get().defaultBlockState()
                .setValue(IcfStructBlock.FACING, Direction.SOUTH));
        if (!(helper.getBlockEntity(CORE) instanceof IcfStructEntity struct)) { helper.fail("Missing struct block entity"); return; }
        if (struct.tryAssemble()) { helper.fail("A shell missing one casing assembled anyway"); return; }
        if (!helper.getBlockState(CORE).is(IcfRegistration.ICF_STRUCT_CORE.get())) {
            helper.fail("The failed struct block must stay in place"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void laserBelowTheExactThresholdDoesNotFuse(GameTestHelper helper) {
        IcfReactorEntity reactor = reactor(helper, CORE);
        ItemStack pellet = IcfPelletItem.setup(IcfFuel.DEUTERIUM, IcfFuel.TRITIUM, false);
        reactor.setItem(IcfReactorEntity.SLOT_ACTIVE, pellet);
        long threshold = IcfPelletItem.getFusingDifficulty(pellet);
        reactor.laser = threshold - 1;
        reactor.tick();

        long expected = (long) ((long) ((threshold - 1) * 0.25D) * 0.999D);
        if (IcfPelletItem.getDepletion(pellet) != 0L) { helper.fail("A sub-threshold laser depleted the pellet"); return; }
        if (reactor.heat != expected) { helper.fail("Sub-threshold heat is " + reactor.heat + ", expected " + expected); return; }
        if (reactor.laser != 0L || reactor.maxLaser != 0L) { helper.fail("The reactor did not clear the laser fields"); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void exactThresholdIgnitesAndAddsTheOriginalHeat(GameTestHelper helper) {
        IcfReactorEntity reactor = reactor(helper, CORE);
        ItemStack pellet = IcfPelletItem.setup(IcfFuel.DEUTERIUM, IcfFuel.TRITIUM, false);
        reactor.setItem(IcfReactorEntity.SLOT_ACTIVE, pellet);
        long threshold = IcfPelletItem.getFusingDifficulty(pellet);
        if (threshold != 10_500_000L) { helper.fail("The deuterium/tritium threshold is " + threshold); return; }
        reactor.laser = threshold;
        reactor.tick();

        long released = (long) (threshold * 1.25D * 1.50D);
        long expectedHeat = (long) (released * 0.999D);
        if (IcfPelletItem.getDepletion(pellet) != threshold) {
            helper.fail("Depletion is " + IcfPelletItem.getDepletion(pellet) + ", expected " + threshold); return;
        }
        if (reactor.heat != expectedHeat || reactor.heatup != released) {
            helper.fail("Heat is " + reactor.heat + "/" + reactor.heatup + ", expected " + expectedHeat + "/" + released); return;
        }
        if (reactor.tanks[2].getFill() != 1) {
            helper.fail("The stellar flux tank is " + reactor.tanks[2].getFill() + ", expected 1"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pelletDepletesIntoTheOriginalDepletedItemAndEjects(GameTestHelper helper) {
        IcfReactorEntity reactor = reactor(helper, CORE);
        ItemStack pellet = IcfPelletItem.setup(IcfFuel.DEUTERIUM, IcfFuel.TRITIUM, false);
        reactor.setItem(IcfReactorEntity.SLOT_ACTIVE, pellet);
        long laser = 50_000_000_000L;
        reactor.laser = laser;
        reactor.tick();

        Item depleted = MissingItems2Registration.item("icf_pellet_depleted");
        if (depleted == null || !reactor.getItem(IcfReactorEntity.SLOT_ACTIVE).is(depleted)) {
            helper.fail("The depleted pellet item was not produced: " + reactor.getItem(IcfReactorEntity.SLOT_ACTIVE)); return;
        }
        long released = (long) (laser * 1.25D * 1.50D);
        if (reactor.heat != (long) (released * 0.999D)) {
            helper.fail("Depleting heat is " + reactor.heat + ", expected " + (long) (released * 0.999D)); return;
        }

        reactor.tick();
        if (!reactor.getItem(IcfReactorEntity.SLOT_ACTIVE).isEmpty()) {
            helper.fail("The depleted pellet stayed in the active slot"); return;
        }
        if (!reactor.getItem(IcfReactorEntity.SLOT_OUTPUT_FIRST).is(depleted)) {
            helper.fail("The depleted pellet was not ejected to slot 6"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void noLaserAndNoPelletDoesNothing(GameTestHelper helper) {
        IcfReactorEntity reactor = reactor(helper, CORE);
        reactor.tick();
        if (reactor.heat != 0L || reactor.heatup != 0L || reactor.laser != 0L) {
            helper.fail("An idle reactor changed its heat"); return;
        }
        if (reactor.tanks[0].getFill() != 0 || reactor.tanks[1].getFill() != 0 || reactor.tanks[2].getFill() != 0) {
            helper.fail("An idle reactor changed a tank"); return;
        }
        if (reactor.consumption != 0 || reactor.output != 0) { helper.fail("An idle reactor consumed/produced fluid"); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void sodiumHeatingUsesTheExactOriginalCycles(GameTestHelper helper) {
        IcfReactorEntity reactor = reactor(helper, CORE);
        reactor.tanks[0].setFill(100_000);
        reactor.heat = 1_000_000L;
        reactor.tick();

        if (reactor.tanks[0].getFill() != 98_125 || reactor.tanks[1].getFill() != 1_875) {
            helper.fail("Sodium loop is " + reactor.tanks[0].getFill() + " / " + reactor.tanks[1].getFill()); return;
        }
        if (reactor.heat != 249_750L || reactor.consumption != 1_875 || reactor.output != 1_875) {
            helper.fail("Heat/consumption/output are " + reactor.heat + "/" + reactor.consumption + "/" + reactor.output); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fluidIdentifierRetypesTheSodiumTank(GameTestHelper helper) {
        IcfReactorEntity reactor = reactor(helper, CORE);
        reactor.setItem(IcfReactorEntity.SLOT_FLUID_ID,
                com.hbm.port.machine.storage.ItemFluidIdentifier.create(HbmFluids.LEAD, HbmFluids.NONE));
        reactor.tick();
        if (reactor.tanks[0].getTankType() != HbmFluids.LEAD) {
            helper.fail("The identifier did not retype the tank: " + reactor.tanks[0].getTankType()); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void reactorNbtKeepsHeatTanksAndItems(GameTestHelper helper) {
        IcfReactorEntity reactor = reactor(helper, CORE);
        reactor.heat = 123_456_789_012L;
        reactor.tanks[0].setFill(1_234);
        reactor.tanks[1].setFill(5_678);
        reactor.tanks[2].setFill(90);
        reactor.setItem(0, IcfPelletItem.setup(IcfFuel.HELIUM3, IcfFuel.HELIUM4, false));
        reactor.setItem(IcfReactorEntity.SLOT_OUTPUT_FIRST, new ItemStack(MissingItems2Registration.item("icf_pellet_depleted")));

        CompoundTag tag = reactor.saveWithoutMetadata();
        IcfReactorEntity loaded = new IcfReactorEntity(CORE, IcfRegistration.ICF.get().defaultBlockState());
        loaded.load(tag);

        if (loaded.heat != reactor.heat || loaded.tanks[0].getFill() != 1_234
                || loaded.tanks[1].getFill() != 5_678 || loaded.tanks[2].getFill() != 90) {
            helper.fail("The reactor NBT lost heat or a tank"); return;
        }
        if (!loaded.getItem(0).is(AutosawIcfRegistration.ICF_PELLET.get())
                || !loaded.getItem(IcfReactorEntity.SLOT_OUTPUT_FIRST).is(MissingItems2Registration.item("icf_pellet_depleted"))) {
            helper.fail("The reactor NBT lost an item"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void controllerMaxPowerUsesTheOriginalSquareRoots(GameTestHelper helper) {
        IcfControllerEntity controller = new IcfControllerEntity(BlockPos.ZERO,
                IcfRegistration.ICF_CONTROLLER.get().defaultBlockState());
        controller.capacitorCount = 4;
        controller.turbochargerCount = 4;
        if (controller.getMaxPower() != 15_000_000L) {
            helper.fail("Capacity is " + controller.getMaxPower() + ", expected 15,000,000"); return;
        }
        controller.capacitorCount = 9;
        controller.turbochargerCount = 100;
        if (controller.getMaxPower() != 22_500_000L) {
            helper.fail("Capped capacity is " + controller.getMaxPower() + ", expected 22,500,000"); return;
        }
        controller.power = 100_000_000L;
        if (controller.getPower() != 22_500_000L) { helper.fail("getPower must clamp to the capacity"); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void controllerFloodFillFindsTheChainsAndASinglePort(GameTestHelper helper) {
        for (int x = 3; x <= 8; x++) {
            for (int y = 1; y <= 4; y++) {
                for (int z = 3; z <= 9; z++) helper.setBlock(new BlockPos(x, y, z), casing());
            }
        }
        helper.setBlock(LASER_PORT, laserPart(IcfLaserComponentBlock.PORT));
        helper.setBlock(LASER_CELL, laserPart(IcfLaserComponentBlock.CELL));
        helper.setBlock(LASER_EMITTER, laserPart(IcfLaserComponentBlock.EMITTER));
        helper.setBlock(LASER_CAPACITOR, laserPart(IcfLaserComponentBlock.CAPACITOR));
        helper.setBlock(LASER_TURBO, laserPart(IcfLaserComponentBlock.TURBO));
        helper.setBlock(LASER_CONTROLLER, IcfRegistration.ICF_CONTROLLER.get().defaultBlockState()
                .setValue(IcfControllerBlock.FACING, Direction.NORTH));
        if (!(helper.getBlockEntity(LASER_CONTROLLER) instanceof IcfControllerEntity controller)) {
            helper.fail("Missing controller block entity"); return;
        }

        if (!controller.assemble(helper.getLevel(), helper.absolutePos(LASER_CONTROLLER), helper.makeMockPlayer())) {
            helper.fail("The valid laser array did not assemble"); return;
        }
        if (controller.cellCount != 1 || controller.emitterCount != 1 || controller.capacitorCount != 1
                || controller.turbochargerCount != 1 || controller.ports.size() != 1) {
            helper.fail("Counts are " + controller.cellCount + "/" + controller.emitterCount + "/"
                    + controller.capacitorCount + "/" + controller.turbochargerCount + "/" + controller.ports.size()); return;
        }
        if (!helper.getBlockState(LASER_CELL).is(IcfRegistration.ICF_BLOCK.get())
                || helper.getBlockState(LASER_CELL).getValue(IcfBlock.PORT)) {
            helper.fail("The cell was not converted into a non-port icf_block"); return;
        }
        if (!helper.getBlockState(LASER_PORT).getValue(IcfBlock.PORT)) {
            helper.fail("The port cell did not become an energy port"); return;
        }
        if (!(helper.getBlockEntity(LASER_CELL) instanceof IcfBlockEntity block)
                || block.original() == null
                || block.original().getValue(IcfLaserComponentBlock.VARIANT) != IcfLaserComponentBlock.CELL) {
            helper.fail("The converted cell lost its original component state"); return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(LASER_CELL), false);
        BlockState restored = helper.getBlockState(LASER_CELL);
        if (!restored.is(IcfRegistration.ICF_LASER_COMPONENT.get())
                || restored.getValue(IcfLaserComponentBlock.VARIANT) != IcfLaserComponentBlock.CELL) {
            helper.fail("Breaking an assembled cell did not restore the component: " + restored); return;
        }
        if (controller.assembled) { helper.fail("Breaking a cell did not disassemble the controller"); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void controllerBeamFeedsTheCoreAtTheOriginalOffset(GameTestHelper helper) {
        IcfReactorEntity reactor = reactor(helper, CORE);
        helper.setBlock(SHELL_END, IcfRegistration.ICF.get().defaultBlockState());
        helper.setBlock(CONTROLLER, IcfRegistration.ICF_CONTROLLER.get().defaultBlockState()
                .setValue(IcfControllerBlock.FACING, Direction.WEST));
        if (!(helper.getBlockEntity(CONTROLLER) instanceof IcfControllerEntity controller)) {
            helper.fail("Missing controller block entity"); return;
        }
        controller.assembled = true;
        controller.capacitorCount = 16;
        controller.turbochargerCount = 0;
        controller.power = 10_000_000L;
        controller.tick();

        if (reactor.laser != 10_000_000L || reactor.maxLaser != 10_000_000L) {
            helper.fail("The beam delivered " + reactor.laser + "/" + reactor.maxLaser); return;
        }
        if (controller.power != 0L || controller.laserLength != 8) {
            helper.fail("Controller power/length are " + controller.power + "/" + controller.laserLength); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void controllerNbtRoundTripsTheOriginalKeys(GameTestHelper helper) {
        IcfControllerEntity controller = new IcfControllerEntity(BlockPos.ZERO,
                IcfRegistration.ICF_CONTROLLER.get().defaultBlockState());
        controller.power = 7_500_000L;
        controller.assembled = true;
        controller.cellCount = 3;
        controller.emitterCount = 2;
        controller.capacitorCount = 4;
        controller.turbochargerCount = 1;
        controller.ports.add(new BlockPos(1, 2, 3));
        controller.ports.add(new BlockPos(4, 5, 6));

        CompoundTag tag = controller.saveWithoutMetadata();
        IcfControllerEntity loaded = new IcfControllerEntity(BlockPos.ZERO,
                IcfRegistration.ICF_CONTROLLER.get().defaultBlockState());
        loaded.load(tag);
        if (loaded.power != 7_500_000L || !loaded.assembled || loaded.cellCount != 3
                || loaded.emitterCount != 2 || loaded.capacitorCount != 4 || loaded.turbochargerCount != 1
                || loaded.ports.size() != 2 || !loaded.ports.contains(new BlockPos(1, 2, 3))
                || !loaded.ports.contains(new BlockPos(4, 5, 6))) {
            helper.fail("Controller NBT did not round-trip"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void assembledBlockNbtKeepsTheOriginalComponent(GameTestHelper helper) {
        IcfBlockEntity block = new IcfBlockEntity(BlockPos.ZERO, IcfRegistration.ICF_BLOCK.get().defaultBlockState());
        BlockState original = IcfRegistration.ICF_LASER_COMPONENT.get().defaultBlockState()
                .setValue(IcfLaserComponentBlock.VARIANT, IcfLaserComponentBlock.EMITTER);
        block.setOriginal(original, new BlockPos(7, 8, 9));
        CompoundTag tag = block.saveWithoutMetadata();

        IcfBlockEntity loaded = new IcfBlockEntity(BlockPos.ZERO, IcfRegistration.ICF_BLOCK.get().defaultBlockState());
        loaded.load(tag);
        if (loaded.original() == null || !loaded.original().is(IcfRegistration.ICF_LASER_COMPONENT.get())
                || loaded.original().getValue(IcfLaserComponentBlock.VARIANT) != IcfLaserComponentBlock.EMITTER
                || !loaded.core().equals(new BlockPos(7, 8, 9))) {
            helper.fail("The assembled block NBT did not round-trip"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void menuKeepsTheOriginalSlotLayout(GameTestHelper helper) {
        IcfReactorEntity reactor = reactor(helper, CORE);
        IcfMenu menu = new IcfMenu(0, helper.makeMockPlayer().getInventory(), reactor, reactor.data());
        if (menu.slots.size() != 48) { helper.fail("The menu has " + menu.slots.size() + " slots"); return; }
        expectSlot(helper, menu, 0, 80, 18);
        expectSlot(helper, menu, 4, 152, 18);
        expectSlot(helper, menu, 5, 116, 54);
        expectSlot(helper, menu, 6, 80, 90);
        expectSlot(helper, menu, 10, 152, 90);
        expectSlot(helper, menu, 11, 44, 90);
        expectSlot(helper, menu, 12, 44, 140);
        expectSlot(helper, menu, 47, 188, 198);
        if (menu.getSlot(6).mayPlace(new ItemStack(Items.STONE))) {
            helper.fail("The output slot must be take-only"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void allSixBlocksAreInTheSlicePickaxeList(GameTestHelper helper) {
        for (Block block : List.of(IcfRegistration.ICF.get(), IcfRegistration.ICF_CONTROLLER.get(),
                IcfRegistration.ICF_STRUCT_CORE.get(), IcfRegistration.ICF_COMPONENT.get(),
                IcfRegistration.ICF_LASER_COMPONENT.get(), IcfRegistration.ICF_BLOCK.get())) {
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail(block + " is not in #minecraft:mineable/pickaxe"); return;
            }
        }
        helper.succeed();
    }

    /// HELPERS ///

    private static IcfReactorEntity reactor(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, IcfRegistration.ICF.get().defaultBlockState());
        if (helper.getBlockEntity(pos) instanceof IcfReactorEntity reactor) return reactor;
        throw new IllegalStateException("Missing ICF reactor at " + pos);
    }

    private static BlockState casing() {
        return IcfRegistration.ICF_LASER_COMPONENT.get().defaultBlockState()
                .setValue(IcfLaserComponentBlock.VARIANT, IcfLaserComponentBlock.CASING);
    }

    private static BlockState laserPart(int variant) {
        return IcfRegistration.ICF_LASER_COMPONENT.get().defaultBlockState()
                .setValue(IcfLaserComponentBlock.VARIANT, variant);
    }

    private static void buildComponentShell(GameTestHelper helper, BlockPos core, Direction facing) {
        for (IcfStructureLayout.Cell cell : IcfStructureLayout.cells()) {
            BlockPos pos = IcfStructureLayout.position(core, facing, cell);
            if (pos.equals(core)) continue;
            helper.setBlock(pos, IcfRegistration.ICF_COMPONENT.get().defaultBlockState()
                    .setValue(IcfComponentBlock.VARIANT,
                            IcfStructureLayout.componentVariant(cell.dx(), cell.y(), cell.dz())));
        }
    }

    private static void expectSlot(GameTestHelper helper, IcfMenu menu, int index, int x, int y) {
        if (menu.getSlot(index).x != x || menu.getSlot(index).y != y) {
            helper.fail("Slot " + index + " is at (" + menu.getSlot(index).x + "," + menu.getSlot(index).y + ")");
        }
    }

    private static void expectBlockId(GameTestHelper helper, Block block, String id) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
        if (key == null || !key.equals(IcfRegistration.id(id))) helper.fail("Block " + id + " is registered as " + key);
    }

    private static void expectItemId(GameTestHelper helper, Item item, String id) {
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
        if (key == null || !key.equals(IcfRegistration.id(id))) helper.fail("Item " + id + " is registered as " + key);
    }

    private static void expectType(GameTestHelper helper, BlockEntityType<?> type, String id) {
        ResourceLocation key = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
        if (key == null || !key.equals(IcfRegistration.id(id))) helper.fail("Block entity type " + id + " is " + key);
    }

    private static void expectBlockValues(GameTestHelper helper, Block block, float hardness, float resistance) {
        if (block.defaultDestroyTime() != hardness || block.getExplosionResistance() != resistance) {
            helper.fail(block + " does not keep " + hardness + "/" + resistance);
        }
        if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail(block + " is not in the slice pickaxe tag");
        }
    }
}
