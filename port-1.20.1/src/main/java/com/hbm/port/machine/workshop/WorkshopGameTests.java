package com.hbm.port.machine.workshop;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.material.ExtraMaterialsRegistration;
import com.hbm.port.material.circuit.CircuitRegistration;
import com.hbm.port.material.circuit.CircuitType;
import com.hbm.port.material.parts.PartsRegistration;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the workshop slice: registrations, both multiblocks and their port tables,
 * the 27 soldering and 13 rotary recipes, the exact process times and power/steam costs, the
 * stop conditions, the upgrade formulas, the original NBT keys, both port networks and the two
 * menus.
 *
 * <p>The soldering station uses the 3 x 3 x 3 {@code hbm:empty} template with its core at
 * relative (1, 1, 1); the 2 x 1 x 2 body fits with one free column on the south and east sides for
 * ducts and cables. The rotary furnace uses the 17 x 16 x 17 all-air {@code oil_layout} with its
 * core at relative (8, 6, 8), so the 5 x 5 x 3 body and the placement offset fit. Ticks are driven
 * directly on the block entity for deterministic costs.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class WorkshopGameTests {
    private static final Direction FACING = Direction.SOUTH;
    private static final BlockPos SOLDERER_CORE = new BlockPos(1, 1, 1);
    private static final BlockPos FURNACE_CORE = new BlockPos(8, 6, 8);
    private static final String SOLDERING_ANALOG = "hbm:soldering/circuit_analog";
    private static final String SOLDERING_BASIC = "hbm:soldering/circuit_basic";
    private static final String SOLDERING_CAPACITOR_BOARD = "hbm:soldering/circuit_capacitor_board";
    private static final String SOLDERING_SPEED = "hbm:soldering/upgrade_speed_1";
    private static final String SOLDERING_POWER = "hbm:soldering/upgrade_power_1";
    private static final String ROTARY_STEEL = "hbm:rotary_furnace/steel_from_iron";
    private static final String ROTARY_GUNMETAL = "hbm:rotary_furnace/gunmetal_from_copper";

    @GameTest(template = "empty")
    public static void registrationsArePresent(GameTestHelper helper) {
        if (WorkshopRegistration.SOLDERING_STATION.getId() == null || WorkshopRegistration.SOLDERING_STATION_PART.getId() == null
                || WorkshopRegistration.ROTARY_FURNACE.getId() == null || WorkshopRegistration.ROTARY_FURNACE_PART.getId() == null) {
            helper.fail("A workshop block key is missing"); return;
        }
        if (WorkshopRegistration.SOLDERING_STATION_ENTITY.get() == null || WorkshopRegistration.ROTARY_FURNACE_ENTITY.get() == null
                || WorkshopRegistration.SOLDERING_STATION_MENU.get() == null || WorkshopRegistration.ROTARY_FURNACE_MENU.get() == null
                || WorkshopRegistration.SOLDERING_SERIALIZER.get() == null || WorkshopRegistration.ROTARY_FURNACE_SERIALIZER.get() == null
                || WorkshopRegistration.SOLDERING_TYPE.get() == null || WorkshopRegistration.ROTARY_FURNACE_TYPE.get() == null) {
            helper.fail("A workshop block entity, menu or recipe registration is missing"); return;
        }
        if (WorkshopRegistration.SOLDERING_STATION_ITEM.get() == null || WorkshopRegistration.ROTARY_FURNACE_ITEM.get() == null) {
            helper.fail("A workshop block item is missing"); return;
        }
        if (WorkshopRegistration.SOLDERING_STATION.getId().getPath().equals("machine_soldering_station") == false
                || WorkshopRegistration.ROTARY_FURNACE.getId().getPath().equals("machine_rotary_furnace") == false) {
            helper.fail("The workshop block ids differ from ModBlocks"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blocksKeepOriginalPropertiesAndLoot(GameTestHelper helper) {
        Block soldering = WorkshopRegistration.SOLDERING_STATION.get();
        Block solderingPart = WorkshopRegistration.SOLDERING_STATION_PART.get();
        Block rotary = WorkshopRegistration.ROTARY_FURNACE.get();
        Block rotaryPart = WorkshopRegistration.ROTARY_FURNACE_PART.get();

        if (soldering.defaultDestroyTime() != 5.0F || solderingPart.defaultDestroyTime() != 5.0F
                || rotary.defaultDestroyTime() != 5.0F || rotaryPart.defaultDestroyTime() != 5.0F) {
            helper.fail("A workshop block does not keep the original hardness 5"); return;
        }
        if (soldering.getExplosionResistance() != 30.0F || solderingPart.getExplosionResistance() != 30.0F) {
            helper.fail("The soldering station does not keep the original blast resistance 30"); return;
        }
        if (rotary.getExplosionResistance() != 10.0F || rotaryPart.getExplosionResistance() != 10.0F) {
            helper.fail("The rotary furnace does not keep the original blast resistance 10"); return;
        }
        if (!solderingPart.getLootTable().equals(BuiltInLootTables.EMPTY) || !rotaryPart.getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("An invisible workshop part carries a loot table"); return;
        }
        if (!soldering.getDescriptionId().equals("block.hbm.machine_soldering_station")
                || !rotary.getDescriptionId().equals("block.hbm.machine_rotary_furnace")) {
            helper.fail("A workshop block does not use its original description key"); return;
        }

        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(1, 1, 1), soldering);
        List<ItemStack> drops = Block.getDrops(helper.getLevel().getBlockState(pos), helper.getLevel(), pos, null);
        if (drops.size() != 1 || !drops.get(0).is(WorkshopRegistration.SOLDERING_STATION_ITEM.get())) {
            helper.fail("machine_soldering_station does not drop itself exactly once"); return;
        }
        helper.setBlock(new BlockPos(1, 1, 1), rotary);
        drops = Block.getDrops(helper.getLevel().getBlockState(pos), helper.getLevel(), pos, null);
        if (drops.size() != 1 || !drops.get(0).is(WorkshopRegistration.ROTARY_FURNACE_ITEM.get())) {
            helper.fail("machine_rotary_furnace does not drop itself exactly once"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void solderingMultiblockBuildsAndDismantles(GameTestHelper helper) {
        if (!Arrays.equals(SolderingStationLayout.DIMENSIONS, new int[]{0, 0, 1, 0, 1, 0}) || SolderingStationLayout.OFFSET != 0) {
            helper.fail("The soldering station dimensions or offset differ from MachineSolderingStation"); return;
        }
        List<BlockPos> occupied = SolderingStationLayout.occupiedPositions(SOLDERER_CORE, FACING);
        if (occupied.size() != 4) { helper.fail("The soldering footprint is " + occupied.size() + " cells instead of 4"); return; }
        if (!occupied.contains(SOLDERER_CORE.offset(-1, 0, 0)) || !occupied.contains(SOLDERER_CORE.offset(0, 0, -1))
                || !occupied.contains(SOLDERER_CORE.offset(-1, 0, -1))) {
            helper.fail("The 2 x 1 x 2 footprint is missing a corner"); return;
        }
        List<SolderingStationLayout.Port> ports = SolderingStationLayout.ports(SOLDERER_CORE, FACING);
        if (ports.size() != 8) { helper.fail("The original soldering port table has eight entries, got " + ports.size()); return; }
        expectPort(helper, ports.get(0), SOLDERER_CORE.offset(1, 0, 0), Direction.SOUTH);
        expectPort(helper, ports.get(2), SOLDERER_CORE.offset(0, 0, -1), Direction.NORTH);
        expectPort(helper, ports.get(4), SOLDERER_CORE.offset(1, 0, 0), Direction.EAST);
        if (SolderingStationLayout.portCells(SOLDERER_CORE, FACING).size() != 4) {
            helper.fail("The soldering body does not have four proxy cells"); return;
        }

        SolderingStationEntity station = buildSoldering(helper, SOLDERER_CORE, FACING);
        if (station == null) { helper.fail("Soldering station core was not created"); return; }
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(SOLDERER_CORE)) {
                if (!state.is(WorkshopRegistration.SOLDERING_STATION.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(WorkshopRegistration.SOLDERING_STATION_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!SolderingStationPartBlock.core(pos, state).equals(SOLDERER_CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof SolderingStationPartEntity)) {
                helper.fail("Part at " + pos + " has no proxy entity"); return;
            }
        }

        helper.getLevel().destroyBlock(helper.absolutePos(SOLDERER_CORE.offset(0, 0, -1)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }
        station = buildSoldering(helper, SOLDERER_CORE, FACING);
        if (station == null) { helper.fail("Soldering station core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(SOLDERER_CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void solderingStationPlacesWithOriginalFacing(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BlockPos pos = helper.absolutePos(SOLDERER_CORE);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            player.setYRot(yawFor(facing));
            player.setYHeadRot(yawFor(facing));
            if (!placeBlock(WorkshopRegistration.SOLDERING_STATION.get(), player, pos).consumesAction()) {
                helper.fail("Soldering placement failed for facing " + facing); return;
            }
            BlockState state = helper.getLevel().getBlockState(pos);
            if (!state.is(WorkshopRegistration.SOLDERING_STATION.get()) || state.getValue(SolderingStationBlock.FACING) != facing) {
                helper.fail("Soldering placement has the wrong block or facing for " + facing); return;
            }
            for (BlockPos part : SolderingStationLayout.occupiedPositions(SOLDERER_CORE, facing)) {
                if (part.equals(SOLDERER_CORE)) continue;
                if (!helper.getLevel().getBlockState(helper.absolutePos(part)).is(WorkshopRegistration.SOLDERING_STATION_PART.get())) {
                    helper.fail("Soldering placement did not fill " + part + " for " + facing); return;
                }
            }
            helper.getLevel().destroyBlock(pos, false);
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void rotaryMultiblockBuildsAndDismantles(GameTestHelper helper) {
        if (!Arrays.equals(RotaryFurnaceLayout.DIMENSIONS, new int[]{4, 0, 1, 1, 2, 2}) || RotaryFurnaceLayout.OFFSET != 1) {
            helper.fail("The rotary furnace dimensions or offset differ from MachineRotaryFurnace"); return;
        }
        List<BlockPos> occupied = RotaryFurnaceLayout.occupiedPositions(FURNACE_CORE, FACING);
        if (occupied.size() != 75) { helper.fail("The rotary footprint is " + occupied.size() + " cells instead of 75"); return; }
        if (!occupied.contains(FURNACE_CORE.offset(2, 4, 1)) || !occupied.contains(FURNACE_CORE.offset(-2, 0, -1))) {
            helper.fail("The 5 x 5 x 3 footprint is missing a corner"); return;
        }
        List<RotaryFurnaceLayout.Port> ports = RotaryFurnaceLayout.ports(FURNACE_CORE, FACING);
        if (ports.size() != 9) { helper.fail("The original rotary port table has nine entries, got " + ports.size()); return; }
        expectPort(helper, ports.get(0), FURNACE_CORE.offset(-2, 0, -1), Direction.NORTH);
        expectPort(helper, ports.get(4), FURNACE_CORE.offset(2, 0, -1), Direction.NORTH);
        expectPort(helper, ports.get(5), FURNACE_CORE.offset(-1, 4, 0), Direction.UP);
        expectPort(helper, ports.get(7), FURNACE_CORE.offset(-2, 0, 1), Direction.WEST);
        if (RotaryFurnaceLayout.portCells(FURNACE_CORE, FACING).size() != 8) {
            helper.fail("The rotary furnace does not have eight port cells"); return;
        }

        RotaryFurnaceEntity furnace = buildRotary(helper, FURNACE_CORE, FACING);
        if (furnace == null) { helper.fail("Rotary furnace core was not created"); return; }
        int proxies = 0;
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(FURNACE_CORE)) {
                if (!state.is(WorkshopRegistration.ROTARY_FURNACE.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(WorkshopRegistration.ROTARY_FURNACE_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!RotaryFurnacePartBlock.core(pos, state).equals(FURNACE_CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean port = RotaryFurnaceLayout.portCells(FURNACE_CORE, FACING).contains(pos);
            if (state.getValue(RotaryFurnacePartBlock.PORT) != port) { helper.fail("Wrong port flag at " + pos); return; }
            if (port) {
                proxies++;
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof RotaryFurnacePartEntity)) {
                    helper.fail("Port part at " + pos + " has no proxy entity"); return;
                }
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port part at " + pos + " carries a block entity"); return;
            }
        }
        if (proxies != 8) { helper.fail("Expected eight rotary proxies, got " + proxies); return; }

        if (!Arrays.equals(furnace.getAccessibleSlotsAt(helper.absolutePos(FURNACE_CORE.offset(-2, 0, -1))), new int[]{0})
                || !Arrays.equals(furnace.getAccessibleSlotsAt(helper.absolutePos(FURNACE_CORE.offset(-1, 0, -1))), new int[]{1})
                || !Arrays.equals(furnace.getAccessibleSlotsAt(helper.absolutePos(FURNACE_CORE.offset(0, 0, -1))), new int[]{2})
                || !Arrays.equals(furnace.getAccessibleSlotsAt(helper.absolutePos(FURNACE_CORE.offset(-1, 0, 1))), new int[]{4})
                || !Arrays.equals(furnace.getAccessibleSlotsAt(helper.absolutePos(FURNACE_CORE)), new int[]{})) {
            helper.fail("The original per-port inventory routing differs"); return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(FURNACE_CORE.offset(2, 4, 1)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }
        furnace = buildRotary(helper, FURNACE_CORE, FACING);
        if (furnace == null) { helper.fail("Rotary furnace core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(FURNACE_CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void rotaryPlacesWithOriginalOffsetAndFacing(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos clicked = helper.absolutePos(FURNACE_CORE.relative(facing));
            player.setYRot(yawFor(facing));
            player.setYHeadRot(yawFor(facing));
            if (!placeBlock(WorkshopRegistration.ROTARY_FURNACE.get(), player, clicked).consumesAction()) {
                helper.fail("Rotary placement failed for facing " + facing); return;
            }
            BlockState coreState = helper.getLevel().getBlockState(helper.absolutePos(FURNACE_CORE));
            if (!coreState.is(WorkshopRegistration.ROTARY_FURNACE.get()) || coreState.getValue(RotaryFurnaceBlock.FACING) != facing) {
                helper.fail("The rotary core is not at the offset position for " + facing); return;
            }
            int parts = 0;
            for (BlockPos pos : RotaryFurnaceLayout.occupiedPositions(FURNACE_CORE, facing)) {
                if (pos.equals(FURNACE_CORE)) continue;
                if (helper.getLevel().getBlockState(helper.absolutePos(pos)).is(WorkshopRegistration.ROTARY_FURNACE_PART.get())) parts++;
            }
            if (parts != 74) { helper.fail("Rotary placement filled " + parts + " parts instead of 74 for " + facing); return; }
            helper.getLevel().destroyBlock(helper.absolutePos(FURNACE_CORE), false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void solderingRecipesKeepOriginalValues(GameTestHelper helper) {
        List<SolderingRecipe> all = SolderingRecipes.all(helper.getLevel());
        if (all.size() != 27) { helper.fail("Expected the 27 ported soldering recipes (exp1 added the three fortune upgrades, recipes2b the radius/health upgrades), got " + all.size()); return; }

        SolderingRecipe analog = SolderingRecipes.byId(helper.getLevel(), new ResourceLocation(SOLDERING_ANALOG));
        if (analog == null) { helper.fail("Missing the analog circuit recipe"); return; }
        if (analog.duration() != 100 || analog.consumption() != 100L || analog.fluid() != null
                || analog.output().getCount() != 1 || !analog.output().is(CircuitRegistration.item(CircuitType.ANALOG))) {
            helper.fail("The analog circuit recipe does not keep 100 ticks / 100 HE"); return;
        }
        if (analog.toppings().size() != 2 || analog.toppings().get(0).count() != 3
                || !analog.toppings().get(0).ingredient().test(new ItemStack(CircuitRegistration.item(CircuitType.VACUUM_TUBE)))
                || analog.toppings().get(1).count() != 2
                || !analog.toppings().get(1).ingredient().test(new ItemStack(CircuitRegistration.item(CircuitType.CAPACITOR)))) {
            helper.fail("The analog topping group is not three vacuum tubes + two capacitors"); return;
        }
        if (analog.pcb().size() != 1 || analog.pcb().get(0).count() != 4
                || !analog.pcb().get(0).ingredient().test(new ItemStack(CircuitRegistration.item(CircuitType.PCB)))) {
            helper.fail("The analog PCB group is not four PCBs"); return;
        }
        if (analog.solder().size() != 1 || analog.solder().get(0).count() != 4
                || !analog.solder().get(0).ingredient().test(new ItemStack(PartsRegistration.item("wire_fine_lead")))) {
            helper.fail("The analog solder group is not four fine lead wires"); return;
        }
        if (!analog.matches(new ItemStack[]{new ItemStack(CircuitRegistration.item(CircuitType.VACUUM_TUBE), 3),
                        new ItemStack(CircuitRegistration.item(CircuitType.CAPACITOR), 2), ItemStack.EMPTY},
                new ItemStack[]{new ItemStack(CircuitRegistration.item(CircuitType.PCB), 4), ItemStack.EMPTY},
                new ItemStack[]{new ItemStack(PartsRegistration.item("wire_fine_lead"), 4)})) {
            helper.fail("The analog recipe does not match its exact inputs"); return;
        }
        if (analog.matches(new ItemStack[]{new ItemStack(CircuitRegistration.item(CircuitType.VACUUM_TUBE), 2),
                        new ItemStack(CircuitRegistration.item(CircuitType.CAPACITOR), 2), ItemStack.EMPTY},
                new ItemStack[]{new ItemStack(CircuitRegistration.item(CircuitType.PCB), 4), ItemStack.EMPTY},
                new ItemStack[]{new ItemStack(PartsRegistration.item("wire_fine_lead"), 4)})) {
            helper.fail("The analog recipe matched a two-item vacuum tube stack"); return;
        }

        SolderingRecipe capacitorBoard = SolderingRecipes.byId(helper.getLevel(), new ResourceLocation(SOLDERING_CAPACITOR_BOARD));
        if (capacitorBoard == null || capacitorBoard.fluid() != HbmFluids.PEROXIDE || capacitorBoard.fluidAmount() != 250
                || capacitorBoard.duration() != 200 || capacitorBoard.consumption() != 300L) {
            helper.fail("The capacitor board recipe does not keep 250 mB peroxide / 200 ticks / 300 HE"); return;
        }
        SolderingRecipe basic = SolderingRecipes.byId(helper.getLevel(), new ResourceLocation(SOLDERING_BASIC));
        if (basic == null || basic.duration() != 200 || basic.consumption() != 250L) {
            helper.fail("The basic circuit recipe does not keep 200 ticks / 250 HE"); return;
        }
        SolderingRecipe speed = SolderingRecipes.byId(helper.getLevel(), new ResourceLocation(SOLDERING_SPEED));
        SolderingRecipe power = SolderingRecipes.byId(helper.getLevel(), new ResourceLocation(SOLDERING_POWER));
        if (speed == null || speed.duration() != 200 || speed.consumption() != 1_000L || speed.solder().size() != 0
                || !speed.output().is(AssemblyRegistration.UPGRADE_SPEED_1.get())
                || !speed.pcb().get(1).ingredient().test(new ItemStack(HbmPort.POWDER_RED_COPPER.get()))) {
            helper.fail("The speed upgrade recipe differs from the original"); return;
        }
        if (power == null || power.duration() != 200 || power.consumption() != 1_000L
                || !power.output().is(AssemblyRegistration.UPGRADE_POWER_1.get())
                || !power.pcb().get(1).ingredient().test(new ItemStack(ExtraMaterialsRegistration.item("powder_gold")))) {
            helper.fail("The power upgrade recipe differs from the original"); return;
        }
        for (String skipped : new String[]{
                "rtty_card"}) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm:soldering/" + skipped)).isPresent()) {
                helper.fail("Invented skipped soldering recipe " + skipped); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void solderingRecipeCompletesWithExactOutput(GameTestHelper helper) {
        SolderingStationEntity station = buildSoldering(helper, SOLDERER_CORE, FACING);
        if (station == null) { helper.fail("Soldering station core was not created"); return; }
        station.setItem(SolderingStationEntity.SLOT_TOPPING_1, new ItemStack(CircuitRegistration.item(CircuitType.VACUUM_TUBE), 3));
        station.setItem(SolderingStationEntity.SLOT_TOPPING_2, new ItemStack(CircuitRegistration.item(CircuitType.CAPACITOR), 2));
        station.setItem(SolderingStationEntity.SLOT_PCB_1, new ItemStack(CircuitRegistration.item(CircuitType.PCB), 4));
        station.setItem(SolderingStationEntity.SLOT_SOLDER, new ItemStack(PartsRegistration.item("wire_fine_lead"), 4));
        station.power = 10_000L;
        station.maxPower = 10_000L;

        for (int i = 0; i < 99; i++) tickStation(helper, station);
        if (!station.getItem(SolderingStationEntity.SLOT_OUTPUT).isEmpty()) { helper.fail("The analog circuit completed before 100 ticks"); return; }
        if (station.progress != 99 || station.power != 100L) {
            helper.fail("After 99 ticks progress is " + station.progress + " and power is " + station.power); return;
        }
        if (station.getItem(SolderingStationEntity.SLOT_TOPPING_1).getCount() != 3
                || station.getItem(SolderingStationEntity.SLOT_PCB_1).getCount() != 4) {
            helper.fail("An input was consumed before completion"); return;
        }

        tickStation(helper, station);
        ItemStack output = station.getItem(SolderingStationEntity.SLOT_OUTPUT);
        if (!output.is(CircuitRegistration.item(CircuitType.ANALOG)) || output.getCount() != 1) {
            helper.fail("The analog recipe did not produce one analog circuit"); return;
        }
        if (!station.getItem(SolderingStationEntity.SLOT_TOPPING_1).isEmpty()
                || !station.getItem(SolderingStationEntity.SLOT_TOPPING_2).isEmpty()
                || !station.getItem(SolderingStationEntity.SLOT_PCB_1).isEmpty()
                || !station.getItem(SolderingStationEntity.SLOT_SOLDER).isEmpty()) {
            helper.fail("The analog recipe did not consume all inputs"); return;
        }
        if (station.power != 0L || station.consumption != 100L || station.processTime != 100 || station.maxPower != 2_000L) {
            helper.fail("Analog completion state is wrong: power=" + station.power + " consumption=" + station.consumption
                    + " processTime=" + station.processTime + " maxPower=" + station.maxPower); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void solderingStopsWithoutPowerSpaceOrRecipe(GameTestHelper helper) {
        SolderingStationEntity station = buildSoldering(helper, SOLDERER_CORE, FACING);
        if (station == null) { helper.fail("Soldering station core was not created"); return; }
        station.setItem(SolderingStationEntity.SLOT_TOPPING_1, new ItemStack(CircuitRegistration.item(CircuitType.VACUUM_TUBE), 3));
        station.setItem(SolderingStationEntity.SLOT_TOPPING_2, new ItemStack(CircuitRegistration.item(CircuitType.CAPACITOR), 2));
        station.setItem(SolderingStationEntity.SLOT_PCB_1, new ItemStack(CircuitRegistration.item(CircuitType.PCB), 4));
        station.setItem(SolderingStationEntity.SLOT_SOLDER, new ItemStack(PartsRegistration.item("wire_fine_lead"), 4));
        station.power = 99L;

        for (int i = 0; i < 10; i++) tickStation(helper, station);
        if (station.progress != 0 || station.power != 99L) { helper.fail("The station processed below 100 HE"); return; }

        station.power = 100L;
        tickStation(helper, station);
        if (station.progress != 1 || station.power != 0L) { helper.fail("The station did not start at exactly 100 HE"); return; }
        tickStation(helper, station);
        if (station.progress != 0) { helper.fail("Progress did not reset after the power ran out"); return; }

        station.power = 10_000L;
        station.maxPower = 10_000L;
        station.setItem(SolderingStationEntity.SLOT_OUTPUT, new ItemStack(CircuitRegistration.item(CircuitType.ANALOG), 64));
        tickStation(helper, station);
        if (station.progress != 0 || station.power != 10_000L) { helper.fail("A full output stack did not block the station"); return; }

        station.setItem(SolderingStationEntity.SLOT_OUTPUT, new ItemStack(Items.DIRT));
        tickStation(helper, station);
        if (station.progress != 0 || station.power != 10_000L) { helper.fail("An incompatible output item did not block the station"); return; }

        station.setItem(SolderingStationEntity.SLOT_OUTPUT, ItemStack.EMPTY);
        station.setItem(SolderingStationEntity.SLOT_SOLDER, new ItemStack(PartsRegistration.item("wire_fine_lead"), 3));
        tickStation(helper, station);
        if (station.progress != 0 || station.power != 10_000L) { helper.fail("A three-wire solder stack did not block the four-wire recipe"); return; }

        station.setItem(SolderingStationEntity.SLOT_TOPPING_3, new ItemStack(Items.DIRT));
        station.setItem(SolderingStationEntity.SLOT_SOLDER, new ItemStack(PartsRegistration.item("wire_fine_lead"), 4));
        tickStation(helper, station);
        if (station.progress != 0 || station.power != 10_000L) { helper.fail("An extra topping slot did not block the recipe"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void solderingFluidRecipeConsumesPeroxide(GameTestHelper helper) {
        SolderingStationEntity station = buildSoldering(helper, SOLDERER_CORE, FACING);
        if (station == null) { helper.fail("Soldering station core was not created"); return; }
        station.setItem(SolderingStationEntity.SLOT_TOPPING_1, new ItemStack(CircuitRegistration.item(CircuitType.CAPACITOR_TANTALIUM), 3));
        station.setItem(SolderingStationEntity.SLOT_PCB_1, new ItemStack(CircuitRegistration.item(CircuitType.PCB), 1));
        station.setItem(SolderingStationEntity.SLOT_SOLDER, new ItemStack(PartsRegistration.item("wire_fine_lead"), 3));
        station.power = 100_000L;
        station.maxPower = 100_000L;

        for (int i = 0; i < 20; i++) tickStation(helper, station);
        if (station.progress != 0) { helper.fail("The capacitor board recipe ran without peroxide"); return; }

        station.getTank().setTankType(HbmFluids.PEROXIDE);
        station.getTank().setFill(250);
        for (int i = 0; i < 199; i++) tickStation(helper, station);
        if (!station.getItem(SolderingStationEntity.SLOT_OUTPUT).isEmpty()) { helper.fail("The capacitor board completed before 200 ticks"); return; }
        if (station.getTank().getFill() != 250) { helper.fail("Peroxide was consumed before completion"); return; }
        tickStation(helper, station);
        if (!station.getItem(SolderingStationEntity.SLOT_OUTPUT).is(CircuitRegistration.item(CircuitType.CAPACITOR_BOARD))) {
            helper.fail("The capacitor board recipe did not produce its output"); return;
        }
        if (station.getTank().getFill() != 0) { helper.fail("The capacitor board recipe did not consume 250 mB"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void solderingUpgradesKeepOriginalFormulas(GameTestHelper helper) {
        SolderingStationEntity station = buildSoldering(helper, SOLDERER_CORE, FACING);
        if (station == null) { helper.fail("Soldering station core was not created"); return; }
        station.setItem(SolderingStationEntity.SLOT_TOPPING_1, new ItemStack(CircuitRegistration.item(CircuitType.VACUUM_TUBE), 3));
        station.setItem(SolderingStationEntity.SLOT_TOPPING_2, new ItemStack(CircuitRegistration.item(CircuitType.CAPACITOR), 2));
        station.setItem(SolderingStationEntity.SLOT_PCB_1, new ItemStack(CircuitRegistration.item(CircuitType.PCB), 4));
        station.setItem(SolderingStationEntity.SLOT_SOLDER, new ItemStack(PartsRegistration.item("wire_fine_lead"), 4));

        station.setItem(SolderingStationEntity.SLOT_UPGRADE_SPEED, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        tickStation(helper, station);
        if (station.processTime != 50 || station.consumption != 400L || station.maxPower != 8_000L) {
            helper.fail("Speed III is not duration / 2 at +300% consumption"); return;
        }

        station.setItem(SolderingStationEntity.SLOT_UPGRADE_SPEED, ItemStack.EMPTY);
        station.setItem(SolderingStationEntity.SLOT_UPGRADE_POWER, new ItemStack(AssemblyRegistration.UPGRADE_POWER_3.get()));
        tickStation(helper, station);
        if (station.processTime != 200 || station.consumption != 50L || station.maxPower != 1_000L) {
            helper.fail("Power III is not double duration at half consumption"); return;
        }

        station.setItem(SolderingStationEntity.SLOT_UPGRADE_SPEED, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        tickStation(helper, station);
        if (station.processTime != 150 || station.consumption != 350L || station.maxPower != 7_000L) {
            helper.fail("The combined speed/power formulas differ from the original"); return;
        }

        station.setItem(SolderingStationEntity.SLOT_UPGRADE_SPEED, new ItemStack(AssemblyRegistration.UPGRADE_OVERDRIVE_3.get()));
        station.setItem(SolderingStationEntity.SLOT_UPGRADE_POWER, ItemStack.EMPTY);
        station.power = 8_000L;
        station.progress = 0;
        tickStation(helper, station);
        if (station.progress != 4 || station.power != 6_200L || station.consumption != 800L) {
            helper.fail("Overdrive III is not +4 progress at x8 consumption"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void solderingSavesAndLoadsOriginalKeys(GameTestHelper helper) {
        BlockState state = WorkshopRegistration.SOLDERING_STATION.get().defaultBlockState();
        SolderingStationEntity station = new SolderingStationEntity(BlockPos.ZERO, state);
        station.power = 54_321L;
        station.maxPower = 123_456L;
        station.progress = 17;
        station.processTime = 333;
        station.consumption = 4_242L;
        station.collisionPrevention = true;
        station.getTank().setTankType(HbmFluids.PEROXIDE);
        station.getTank().setFill(7_000);
        station.setItem(SolderingStationEntity.SLOT_TOPPING_1, new ItemStack(CircuitRegistration.item(CircuitType.CHIP), 3));
        station.setItem(SolderingStationEntity.SLOT_OUTPUT, new ItemStack(CircuitRegistration.item(CircuitType.ANALOG), 2));

        CompoundTag tag = station.saveWithoutMetadata();
        if (!tag.contains("power") || !tag.contains("maxPower") || !tag.contains("progress")
                || !tag.contains("processTime") || !tag.contains("collisionPrevention")
                || !tag.contains("t") || !tag.contains("t_type")) {
            helper.fail("A soldering station NBT key is missing"); return;
        }
        if (tag.contains("consumption")) { helper.fail("The port invented a consumption NBT key"); return; }

        SolderingStationEntity loaded = new SolderingStationEntity(BlockPos.ZERO, state);
        loaded.load(tag);
        if (loaded.power != 54_321L || loaded.maxPower != 123_456L || loaded.progress != 17 || loaded.processTime != 333
                || !loaded.collisionPrevention) {
            helper.fail("The soldering station scalar NBT values did not round-trip"); return;
        }
        if (loaded.getTank().getTankType() != HbmFluids.PEROXIDE || loaded.getTank().getFill() != 7_000) {
            helper.fail("The soldering tank did not round-trip through the original t keys"); return;
        }
        if (!loaded.getItem(SolderingStationEntity.SLOT_TOPPING_1).is(CircuitRegistration.item(CircuitType.CHIP))
                || loaded.getItem(SolderingStationEntity.SLOT_TOPPING_1).getCount() != 3
                || !loaded.getItem(SolderingStationEntity.SLOT_OUTPUT).is(CircuitRegistration.item(CircuitType.ANALOG))) {
            helper.fail("The soldering inventory did not round-trip"); return;
        }
        if (loaded.consumption != 0L) { helper.fail("Consumption should not be persisted, like the original"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void solderingMenuKeepsOriginalSlotsAndValues(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        SolderingStationEntity station = new SolderingStationEntity(BlockPos.ZERO,
                WorkshopRegistration.SOLDERING_STATION.get().defaultBlockState());
        station.power = 12_345_678L;
        station.maxPower = 20_000_000L;
        station.consumption = 400L;
        station.progress = 33;
        station.processTime = 100;
        station.getTank().setTankType(HbmFluids.PEROXIDE);
        station.getTank().setFill(5_000);
        station.collisionPrevention = true;
        SolderingStationMenu menu = (SolderingStationMenu) station.createMenu(0, player.getInventory(), player);

        if (menu.slots.size() != 47) { helper.fail("The soldering menu has " + menu.slots.size() + " slots instead of 47"); return; }
        int[][] expected = {{17, 18}, {35, 18}, {53, 18}, {17, 36}, {35, 36}, {53, 36}, {107, 27}, {152, 72}, {17, 63}, {89, 63}, {107, 63}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.getSlot(i).x != expected[i][0] || menu.getSlot(i).y != expected[i][1]) {
                helper.fail("Soldering slot " + i + " is at " + menu.getSlot(i).x + "/" + menu.getSlot(i).y); return;
            }
        }
        if (menu.getSlot(0).x != 17 || menu.getSlot(1).x != 35 || menu.getSlot(11).x != 8 || menu.getSlot(11).y != 122) {
            helper.fail("The player inventory of the soldering menu is misplaced"); return;
        }
        if (menu.getSlot(SolderingStationEntity.SLOT_OUTPUT).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("The soldering output slot accepts items"); return;
        }
        if (!menu.getSlot(SolderingStationEntity.SLOT_UPGRADE_SPEED).mayPlace(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()))
                || menu.getSlot(SolderingStationEntity.SLOT_UPGRADE_SPEED).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("The soldering upgrade slot validation is wrong"); return;
        }
        if (menu.power() != 12_345_678L || menu.maxPower() != 20_000_000L || menu.consumption() != 400L
                || menu.progress() != 33 || menu.processTime() != 100 || menu.tankFill() != 5_000
                || menu.tankTypeId() != HbmFluids.PEROXIDE.getId() || !menu.collisionPrevention()) {
            helper.fail("The soldering menu split values do not recombine"); return;
        }

        menu.getSlot(11).set(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        menu.quickMoveStack(player, 11);
        if (!menu.getSlot(SolderingStationEntity.SLOT_UPGRADE_SPEED).getItem().is(AssemblyRegistration.UPGRADE_SPEED_1.get())) {
            helper.fail("Shift-clicking an upgrade did not reach the soldering upgrade slot"); return;
        }
        menu.getSlot(12).set(ItemFluidIdentifier.create(HbmFluids.PEROXIDE, HbmFluids.NONE));
        menu.quickMoveStack(player, 12);
        if (!(menu.getSlot(SolderingStationEntity.SLOT_FLUID_ID).getItem().getItem() instanceof ItemFluidIdentifier)) {
            helper.fail("Shift-clicking an identifier did not reach the soldering fluid slot"); return;
        }
        menu.getSlot(13).set(new ItemStack(CircuitRegistration.item(CircuitType.VACUUM_TUBE), 2));
        menu.quickMoveStack(player, 13);
        if (!menu.getSlot(SolderingStationEntity.SLOT_TOPPING_1).getItem().is(CircuitRegistration.item(CircuitType.VACUUM_TUBE))) {
            helper.fail("Shift-clicking a topping did not reach slots 0..2"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rotaryRecipesKeepOriginalValues(GameTestHelper helper) {
        List<RotaryFurnaceRecipe> all = RotaryFurnaceRecipes.all(helper.getLevel());
        if (all.size() != 13) { helper.fail("Expected the 13 ported rotary recipes, got " + all.size()); return; }

        if (!expectRotary(helper, "steel_from_iron", RotaryMaterial.STEEL, 72, 100, 100, null, 0,
                new Object[][]{{"tag", "forge:ingots/iron", 1}, {"tag", "forge:gems/coal", 1}})) return;
        if (!expectRotary(helper, "steel_from_coke", RotaryMaterial.STEEL, 72, 100, 100, null, 0,
                new Object[][]{{"tag", "forge:ingots/iron", 1}, {"tag", "forge:gems/coke", 1}})) return;
        if (!expectRotary(helper, "steel_from_fragments_and_coal", RotaryMaterial.STEEL, 144, 200, 25, null, 0,
                new Object[][]{{"item", "hbm:bedrock_ore_fragment_iron", 9}, {"tag", "forge:gems/coal", 1}})) return;
        if (!expectRotary(helper, "steel_from_fragments_and_coke", RotaryMaterial.STEEL, 144, 200, 25, null, 0,
                new Object[][]{{"item", "hbm:bedrock_ore_fragment_iron", 9}, {"tag", "forge:gems/coke", 1}})) return;
        if (!expectRotary(helper, "steel_from_fragments_coke_and_flux", RotaryMaterial.STEEL, 288, 400, 25, null, 0,
                new Object[][]{{"item", "hbm:bedrock_ore_fragment_iron", 9}, {"tag", "forge:gems/coke", 1},
                        {"item", "hbm:powder_flux", 1}})) return;
        if (!expectRotary(helper, "desh_from_lightoil", RotaryMaterial.DESH, 72, 100, 200, HbmFluids.LIGHTOIL, 100,
                new Object[][]{{"item", "hbm:powder_desh_ready", 1}})) return;
        if (!expectRotary(helper, "gunmetal_from_copper", RotaryMaterial.GUNMETAL, 288, 200, 100, null, 0,
                new Object[][]{{"item", "hbm:ingot_copper", 3}, {"item", "hbm:ingot_aluminium", 1}})) return;
        if (!expectRotary(helper, "weaponsteel_from_gas_coker", RotaryMaterial.WEAPONSTEEL, 72, 200, 400,
                HbmFluids.GAS_COKER, 100,
                new Object[][]{{"tag", "forge:ingots/steel", 1}, {"item", "hbm:powder_flux", 2}})) return;
        if (!expectRotary(helper, "saturnite_from_reformgas", RotaryMaterial.SATURNITE, 144, 200, 400,
                HbmFluids.REFORMGAS, 250,
                new Object[][]{{"item", "hbm:powder_dura_steel", 4}, {"tag", "forge:dusts/copper", 1}})) return;
        if (!expectRotary(helper, "saturnite_from_reformgas_and_borax", RotaryMaterial.SATURNITE, 288, 200, 300,
                HbmFluids.REFORMGAS, 250,
                new Object[][]{{"item", "hbm:powder_dura_steel", 4}, {"tag", "forge:dusts/copper", 1},
                        {"item", "hbm:powder_borax", 1}})) return;
        if (!expectRotary(helper, "aluminium_from_sodium_aluminate", RotaryMaterial.ALUMINIUM, 144, 100, 400,
                HbmFluids.SODIUM_ALUMINATE, 150, new Object[][]{})) return;
        if (!expectRotary(helper, "aluminium_from_sodium_aluminate_and_flux", RotaryMaterial.ALUMINIUM, 216, 40, 200,
                HbmFluids.SODIUM_ALUMINATE, 150,
                new Object[][]{{"item", "hbm:powder_flux", 2}})) return;
        if (!expectRotary(helper, "titanium_from_tetrachloride", RotaryMaterial.TITANIUM, 288, 40, 100,
                HbmFluids.TITANIUM_TETRACHLORIDE, 1_000,
                new Object[][]{{"item", "hbm:powder_flux", 1}})) return;

        RotaryFurnaceRecipe steel = RotaryFurnaceRecipes.byId(helper.getLevel(), new ResourceLocation(ROTARY_STEEL));
        if (steel == null) { helper.fail("Missing the rotary steel recipe"); return; }
        if (!steel.matches(List.of(new ItemStack(Items.IRON_INGOT), new ItemStack(Items.COAL)))
                || steel.matches(List.of(new ItemStack(Items.IRON_INGOT)))
                || steel.matches(List.of(new ItemStack(Items.IRON_INGOT), new ItemStack(Items.COAL), new ItemStack(Items.DIRT)))) {
            helper.fail("The rotary steel recipe matcher differs from the original"); return;
        }
        if (RotaryFurnaceRecipes.find(helper.getLevel(), HbmFluids.NONE, new ItemStack(Items.IRON_INGOT), new ItemStack(Items.COAL)) != steel) {
            helper.fail("The rotary lookup does not find the steel recipe"); return;
        }
        if (RotaryFurnaceRecipes.byId(helper.getLevel(), new ResourceLocation(ROTARY_GUNMETAL)) == null) {
            helper.fail("Missing the gunmetal recipe"); return;
        }
        for (String absent : new String[]{"steel_from_coke_v1", "desh", "weaponsteel", "saturnite", "aluminium", "titanium"}) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm:rotary_furnace/" + absent)).isPresent()) {
                helper.fail("Unexpected extra rotary recipe " + absent); return;
            }
        }
        helper.succeed();
    }

    private static boolean expectRotary(GameTestHelper helper, String name, RotaryMaterial material, int amount,
            int duration, int steam, com.hbm.port.api.fluid.HbmFluid fluid, int fluidAmount, Object[][] ingredients) {
        RotaryFurnaceRecipe recipe = RotaryFurnaceRecipes.byId(helper.getLevel(),
                new ResourceLocation("hbm:rotary_furnace/" + name));
        if (recipe == null) { helper.fail("Missing rotary recipe " + name); return false; }
        if (recipe.output() != material || recipe.outputAmount() != amount || recipe.duration() != duration
                || recipe.steam() != steam || recipe.fluid() != fluid || recipe.fluidAmount() != fluidAmount) {
            helper.fail("Rotary recipe " + name + " values differ from the original"); return false;
        }
        if (recipe.ingredients().size() != ingredients.length) {
            helper.fail("Rotary recipe " + name + " has " + recipe.ingredients().size() + " ingredients instead of " + ingredients.length);
            return false;
        }
        for (int i = 0; i < ingredients.length; i++) {
            String kind = (String) ingredients[i][0];
            String value = (String) ingredients[i][1];
            int count = (Integer) ingredients[i][2];
            WorkshopIngredient actual = recipe.ingredients().get(i);
            if (actual.count() != count) { helper.fail("Rotary recipe " + name + " ingredient " + i + " count differs"); return false; }
            if (kind.equals("item")) {
                net.minecraft.world.item.Item item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new ResourceLocation(value));
                if (item == null || !actual.ingredient().test(new ItemStack(item))) {
                    helper.fail("Rotary recipe " + name + " ingredient " + i + " does not accept " + value); return false;
                }
            } else {
                var tag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, new ResourceLocation(value));
                var items = net.minecraftforge.registries.ForgeRegistries.ITEMS.tags().getTag(tag);
                if (items.isEmpty()) { helper.fail("Rotary recipe " + name + " tag " + value + " is empty"); return false; }
                for (net.minecraft.world.item.Item item : items) {
                    if (!actual.ingredient().test(new ItemStack(item))) {
                        helper.fail("Rotary recipe " + name + " ingredient " + i + " misses " + item); return false;
                    }
                }
            }
            if (actual.ingredient().test(new ItemStack(Items.DIRT))) {
                helper.fail("Rotary recipe " + name + " ingredient " + i + " accepts dirt"); return false;
            }
        }
        return true;
    }

    @GameTest(template = "oil_layout", timeoutTicks = 300)
    public static void rotarySteelRecipeCompletesAtExactDuration(GameTestHelper helper) {
        RotaryFurnaceEntity furnace = buildRotary(helper, FURNACE_CORE, FACING);
        if (furnace == null) { helper.fail("Rotary furnace core was not created"); return; }
        furnace.setItem(RotaryFurnaceEntity.SLOT_INPUT_1, new ItemStack(Items.IRON_INGOT, 2));
        furnace.setItem(RotaryFurnaceEntity.SLOT_INPUT_2, new ItemStack(Items.COAL, 2));
        furnace.setItem(RotaryFurnaceEntity.SLOT_FUEL, new ItemStack(Items.COAL, 2));
        furnace.tanks[1].setFill(12_000);

        for (int i = 0; i < 100; i++) tickFurnace(helper, furnace);
        if (furnace.outputMaterial != null) { helper.fail("The rotary steel completed before 101 ticks"); return; }
        if (furnace.burnTime != 700 || furnace.maxBurnTime != 800) {
            helper.fail("Coal did not burn for the original 800 ticks / 2: burn=" + furnace.burnTime + " max=" + furnace.maxBurnTime); return;
        }
        if (furnace.tanks[1].getFill() != 2_000) { helper.fail("Steam use after 100 ticks is wrong: " + furnace.tanks[1].getFill()); return; }

        tickFurnace(helper, furnace);
        if (furnace.outputMaterial != RotaryMaterial.STEEL || furnace.outputAmount != 72) {
            helper.fail("The rotary steel recipe did not produce 72 units of Steel"); return;
        }
        if (furnace.getItem(RotaryFurnaceEntity.SLOT_INPUT_1).getCount() != 1 || furnace.getItem(RotaryFurnaceEntity.SLOT_INPUT_2).getCount() != 1) {
            helper.fail("The rotary steel recipe did not consume one iron and one coal"); return;
        }
        if (furnace.tanks[1].getFill() != 1_900) { helper.fail("Steam after completion is " + furnace.tanks[1].getFill()); return; }
        if (furnace.tanks[2].getFill() != 101) { helper.fail("Spent steam after completion is " + furnace.tanks[2].getFill()); return; }
        if (furnace.burnTime != 699) { helper.fail("Burn time after completion is " + furnace.burnTime); return; }
        if (furnace.getItem(RotaryFurnaceEntity.SLOT_FUEL).getCount() != 1) { helper.fail("The fuel slot was not decremented once"); return; }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void rotaryStopsWithoutFuelSteamOrOutputSpace(GameTestHelper helper) {
        RotaryFurnaceEntity furnace = buildRotary(helper, FURNACE_CORE, FACING);
        if (furnace == null) { helper.fail("Rotary furnace core was not created"); return; }
        furnace.setItem(RotaryFurnaceEntity.SLOT_INPUT_1, new ItemStack(Items.IRON_INGOT, 2));
        furnace.setItem(RotaryFurnaceEntity.SLOT_INPUT_2, new ItemStack(Items.COAL, 2));
        furnace.tanks[1].setFill(12_000);

        for (int i = 0; i < 10; i++) tickFurnace(helper, furnace);
        if (furnace.progress != 0F) { helper.fail("The rotary furnace processed without fuel"); return; }

        furnace.setItem(RotaryFurnaceEntity.SLOT_FUEL, new ItemStack(Items.COAL, 1));
        furnace.tanks[1].setFill(10);
        tickFurnace(helper, furnace);
        if (furnace.progress != 0F || furnace.burnTime <= 0) { helper.fail("The rotary furnace ran without enough steam"); return; }

        furnace.tanks[1].setFill(12_000);
        furnace.outputMaterial = RotaryMaterial.STEEL;
        furnace.outputAmount = RotaryFurnaceEntity.MAX_OUTPUT;
        tickFurnace(helper, furnace);
        if (furnace.progress != 0F) { helper.fail("A full molten output did not block the rotary furnace"); return; }

        furnace.outputMaterial = RotaryMaterial.GUNMETAL;
        furnace.outputAmount = 72;
        tickFurnace(helper, furnace);
        if (furnace.progress != 0F) { helper.fail("A different molten material did not block the rotary furnace"); return; }

        furnace.outputMaterial = RotaryMaterial.STEEL;
        furnace.outputAmount = RotaryFurnaceEntity.MAX_OUTPUT - 72;
        tickFurnace(helper, furnace);
        if (furnace.progress <= 0F) { helper.fail("A non-full output did not accept the next operation"); return; }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void rotarySavesAndLoadsOriginalKeys(GameTestHelper helper) {
        BlockState state = WorkshopRegistration.ROTARY_FURNACE.get().defaultBlockState();
        RotaryFurnaceEntity furnace = new RotaryFurnaceEntity(BlockPos.ZERO, state);
        furnace.progress = 0.625F;
        furnace.burnTime = 4321;
        furnace.maxBurnTime = 5000;
        furnace.burnHeat = 3.0D;
        furnace.outputMaterial = RotaryMaterial.GUNMETAL;
        furnace.outputAmount = 288;
        furnace.tanks[0].setTankType(HbmFluids.LIGHTOIL);
        furnace.tanks[0].setFill(1_234);
        furnace.tanks[1].setFill(2_345);
        furnace.tanks[2].setFill(45);
        furnace.setItem(RotaryFurnaceEntity.SLOT_INPUT_1, new ItemStack(Items.IRON_INGOT, 3));

        CompoundTag tag = furnace.saveWithoutMetadata();
        for (String key : new String[]{"t0", "t1", "t2", "prog", "burn", "heat", "maxBurn", "outType", "outAmount"}) {
            if (!tag.contains(key)) { helper.fail("Rotary NBT key " + key + " is missing"); return; }
        }

        RotaryFurnaceEntity loaded = new RotaryFurnaceEntity(BlockPos.ZERO, state);
        loaded.load(tag);
        if (loaded.progress != 0.625F || loaded.burnTime != 4321 || loaded.maxBurnTime != 5000 || loaded.burnHeat != 3.0D) {
            helper.fail("The rotary scalar NBT values did not round-trip"); return;
        }
        if (loaded.outputMaterial != RotaryMaterial.GUNMETAL || loaded.outputAmount != 288) {
            helper.fail("The molten output did not round-trip"); return;
        }
        if (loaded.tanks[0].getTankType() != HbmFluids.LIGHTOIL || loaded.tanks[0].getFill() != 1_234
                || loaded.tanks[1].getFill() != 2_345 || loaded.tanks[2].getFill() != 45) {
            helper.fail("The rotary tanks did not round-trip through t0/t1/t2"); return;
        }
        if (!loaded.getItem(RotaryFurnaceEntity.SLOT_INPUT_1).is(Items.IRON_INGOT)
                || loaded.getItem(RotaryFurnaceEntity.SLOT_INPUT_1).getCount() != 3) {
            helper.fail("The rotary inventory did not round-trip"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void rotaryMenuKeepsOriginalSlotsAndValues(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        RotaryFurnaceEntity furnace = new RotaryFurnaceEntity(BlockPos.ZERO,
                WorkshopRegistration.ROTARY_FURNACE.get().defaultBlockState());
        furnace.progress = 0.5F;
        furnace.burnTime = 123;
        furnace.maxBurnTime = 800;
        furnace.outputMaterial = RotaryMaterial.STEEL;
        furnace.outputAmount = 1_000;
        furnace.tanks[0].setTankType(HbmFluids.LIGHTOIL);
        furnace.tanks[0].setFill(500);
        furnace.tanks[1].setFill(6_000);
        furnace.tanks[2].setFill(60);
        furnace.steamUsed = 42;
        furnace.isProgressing = true;
        RotaryFurnaceMenu menu = (RotaryFurnaceMenu) furnace.createMenu(0, player.getInventory(), player);

        if (menu.slots.size() != 41) { helper.fail("The rotary menu has " + menu.slots.size() + " slots instead of 41"); return; }
        int[][] expected = {{8, 18}, {26, 18}, {44, 18}, {8, 54}, {44, 54}, {8, 104}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.getSlot(i).x != expected[i][0] || menu.getSlot(i).y != expected[i][1]) {
                helper.fail("Rotary slot " + i + " is at " + menu.getSlot(i).x + "/" + menu.getSlot(i).y); return;
            }
        }
        if (menu.getSlot(5).x != 8 || menu.getSlot(5).y != 104 || menu.getSlot(40).x != 152 || menu.getSlot(40).y != 162) {
            helper.fail("The player inventory of the rotary menu is misplaced"); return;
        }
        if (menu.progressPermille() != 500 || menu.burnTime() != 123 || menu.maxBurnTime() != 800
                || menu.outputMaterial() != RotaryMaterial.STEEL || menu.outputAmount() != 1_000
                || menu.inputFill() != 500 || menu.inputTypeId() != HbmFluids.LIGHTOIL.getId()
                || menu.steamFill() != 6_000 || menu.spentFill() != 60 || menu.steamUsed() != 42 || !menu.progressing()) {
            helper.fail("The rotary menu split values do not recombine"); return;
        }
        if (menu.inputCapacity() != 16_000 || menu.steamCapacity() != 12_000 || menu.spentCapacity() != 120
                || menu.maxOutput() != 10_368) {
            helper.fail("The rotary menu capacities differ from the original"); return;
        }

        menu.getSlot(5).set(new ItemStack(Items.COAL));
        menu.quickMoveStack(player, 5);
        if (!menu.getSlot(RotaryFurnaceEntity.SLOT_FUEL).getItem().is(Items.COAL)) {
            helper.fail("Shift-clicking coal did not reach the fuel slot"); return;
        }
        menu.getSlot(6).set(ItemFluidIdentifier.create(HbmFluids.LIGHTOIL, HbmFluids.NONE));
        menu.quickMoveStack(player, 6);
        if (!(menu.getSlot(RotaryFurnaceEntity.SLOT_FLUID_ID).getItem().getItem() instanceof ItemFluidIdentifier)) {
            helper.fail("Shift-clicking an identifier did not reach the rotary fluid slot"); return;
        }
        menu.getSlot(7).set(new ItemStack(Items.IRON_INGOT));
        menu.quickMoveStack(player, 7);
        if (!menu.getSlot(RotaryFurnaceEntity.SLOT_INPUT_1).getItem().is(Items.IRON_INGOT)) {
            helper.fail("Shift-clicking an input did not reach the rotary inputs"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipeSerializersRoundTrip(GameTestHelper helper) {
        SolderingRecipe analog = SolderingRecipes.byId(helper.getLevel(), new ResourceLocation(SOLDERING_ANALOG));
        if (analog == null) { helper.fail("Missing the analog recipe"); return; }
        SolderingRecipe.Serializer solderingSerializer = (SolderingRecipe.Serializer) WorkshopRegistration.SOLDERING_SERIALIZER.get();
        ByteBuf solderingBytes = Unpooled.buffer();
        FriendlyByteBuf solderingBuffer = new FriendlyByteBuf(solderingBytes);
        solderingSerializer.toNetwork(solderingBuffer, analog);
        SolderingRecipe analogCopy = solderingSerializer.fromNetwork(analog.getId(), solderingBuffer);
        if (solderingBuffer.readableBytes() != 0 || analogCopy.duration() != 100 || analogCopy.consumption() != 100L
                || analogCopy.toppings().size() != 2 || analogCopy.pcb().size() != 1 || analogCopy.solder().size() != 1
                || !analogCopy.output().is(CircuitRegistration.item(CircuitType.ANALOG))) {
            helper.fail("The soldering serializer did not round-trip the analog recipe"); return;
        }

        RotaryFurnaceRecipe steel = RotaryFurnaceRecipes.byId(helper.getLevel(), new ResourceLocation(ROTARY_STEEL));
        if (steel == null) { helper.fail("Missing the steel recipe"); return; }
        RotaryFurnaceRecipe.Serializer rotarySerializer = (RotaryFurnaceRecipe.Serializer) WorkshopRegistration.ROTARY_FURNACE_SERIALIZER.get();
        ByteBuf rotaryBytes = Unpooled.buffer();
        FriendlyByteBuf rotaryBuffer = new FriendlyByteBuf(rotaryBytes);
        rotarySerializer.toNetwork(rotaryBuffer, steel);
        RotaryFurnaceRecipe steelCopy = rotarySerializer.fromNetwork(steel.getId(), rotaryBuffer);
        if (rotaryBuffer.readableBytes() != 0 || steelCopy.output() != RotaryMaterial.STEEL || steelCopy.outputAmount() != 72
                || steelCopy.duration() != 100 || steelCopy.steam() != 100 || steelCopy.ingredients().size() != 2) {
            helper.fail("The rotary serializer did not round-trip the steel recipe"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void solderingPortsConnectFluidAndPower(GameTestHelper helper) {
        FluidNodespace.clearAll();
        SolderingStationEntity station = buildSoldering(helper, SOLDERER_CORE, FACING);
        if (station == null) { helper.fail("Soldering station core was not created"); return; }
        station.getTank().setTankType(HbmFluids.PEROXIDE);
        station.getTank().setFill(0);

        helper.setBlock(SOLDERER_CORE.offset(0, 0, 1), FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(SOLDERER_CORE.offset(-1, 0, 1), BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(SOLDERER_CORE.offset(0, 0, 1));
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(SOLDERER_CORE.offset(-1, 0, 1));
        if (duct == null || barrel == null) { helper.fail("Missing the soldering duct or barrel"); return; }
        duct.setFluidType(HbmFluids.PEROXIDE);
        barrel.setTankType(HbmFluids.PEROXIDE);
        barrel.setMode(BarrelEntity.MODE_SEND);
        barrel.tank.setFill(3_000);

        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (station.getTank().getFill() != 3_000) {
            helper.fail("Peroxide did not flow into the soldering station: " + station.getTank().getFill()); return;
        }

        UniNodespace.clearAll();
        helper.setBlock(SOLDERER_CORE.offset(1, 0, 0), EnergyRegistration.RED_CABLE.get());
        helper.setBlock(SOLDERER_CORE.offset(1, 0, 1), EnergyRegistration.POWER_TEST_PROVIDER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(SOLDERER_CORE.offset(1, 0, 0));
        PowerTestContent.ProviderEntity source = (PowerTestContent.ProviderEntity) helper.getBlockEntity(SOLDERER_CORE.offset(1, 0, 1));
        if (cable == null || source == null) { helper.fail("Missing the soldering cable or power source"); return; }
        source.power = 1_000L;
        cable.tick(helper.getLevel());
        UniNodespace.tick(helper.getLevel());
        if (station.power != 1_000L || source.power != 0L) {
            helper.fail("Power did not flow into the soldering station: " + station.power); return;
        }
        FluidNodespace.clearAll();
        UniNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void rotaryPortsConnectSteam(GameTestHelper helper) {
        FluidNodespace.clearAll();
        RotaryFurnaceEntity furnace = buildRotary(helper, FURNACE_CORE, FACING);
        if (furnace == null) { helper.fail("Rotary furnace core was not created"); return; }
        furnace.tanks[1].setFill(0);

        BlockPos port = FURNACE_CORE.offset(1, 0, -1);
        BlockPos ductPos = FURNACE_CORE.offset(1, 0, -2);
        BlockPos barrelPos = FURNACE_CORE.offset(2, 0, -2);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(port)) instanceof RotaryFurnacePartEntity part)
                || part.getFluidCore() != furnace) {
            helper.fail("The steam port does not resolve to the rotary core"); return;
        }
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(barrelPos, BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(barrelPos);
        if (duct == null || barrel == null) { helper.fail("Missing the rotary duct or barrel"); return; }
        duct.setFluidType(HbmFluids.STEAM);
        barrel.setTankType(HbmFluids.STEAM);
        barrel.setMode(BarrelEntity.MODE_SEND);
        barrel.tank.setFill(4_000);

        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (furnace.tanks[1].getFill() != 4_000) {
            helper.fail("Steam did not flow into the rotary furnace: " + furnace.tanks[1].getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fluidIdentifiersRetypeTheTanks(GameTestHelper helper) {
        SolderingStationEntity station = buildSoldering(helper, SOLDERER_CORE, FACING);
        if (station == null) { helper.fail("Soldering station core was not created"); return; }
        station.getTank().setTankType(HbmFluids.WATER);
        station.getTank().setFill(1_000);
        station.setItem(SolderingStationEntity.SLOT_FLUID_ID, ItemFluidIdentifier.create(HbmFluids.PEROXIDE, HbmFluids.NONE));
        tickStation(helper, station);
        if (station.getTank().getTankType() != HbmFluids.PEROXIDE || station.getTank().getFill() != 0) {
            helper.fail("The soldering identifier did not retype and void the tank"); return;
        }

        RotaryFurnaceEntity furnace = buildRotary(helper, FURNACE_CORE, FACING);
        if (furnace == null) { helper.fail("Rotary furnace core was not created"); return; }
        furnace.tanks[0].setTankType(HbmFluids.WATER);
        furnace.tanks[0].setFill(1_000);
        furnace.setItem(RotaryFurnaceEntity.SLOT_FLUID_ID, ItemFluidIdentifier.create(HbmFluids.LIGHTOIL, HbmFluids.NONE));
        tickFurnace(helper, furnace);
        if (furnace.tanks[0].getTankType() != HbmFluids.LIGHTOIL || furnace.tanks[0].getFill() != 0) {
            helper.fail("The rotary identifier did not retype and void the input tank"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void rotaryHeatScalesSpeedSteamAndReturn(GameTestHelper helper) {
        RotaryFurnaceEntity furnace = buildRotary(helper, FURNACE_CORE, FACING);
        if (furnace == null) { helper.fail("Rotary furnace core was not created"); return; }
        furnace.setItem(RotaryFurnaceEntity.SLOT_INPUT_1, new ItemStack(Items.IRON_INGOT));
        furnace.setItem(RotaryFurnaceEntity.SLOT_INPUT_2, new ItemStack(Items.COAL));
        furnace.tanks[1].setFill(12_000);
        furnace.burnTime = 800;
        furnace.maxBurnTime = 800;
        furnace.burnHeat = 3.0D;

        tickFurnace(helper, furnace);
        if (Math.abs(furnace.progress - 0.03F) > 0.0001F) {
            helper.fail("A heat of 3 did not advance the progress by 3/100: " + furnace.progress); return;
        }
        if (furnace.tanks[1].getFill() != 11_422) {
            helper.fail("The steam multiplier of heat 3 is wrong: " + furnace.tanks[1].getFill()); return;
        }
        if (furnace.steamUsed != 77 || furnace.tanks[2].getFill() != 5) {
            helper.fail("The spent-steam conversion is wrong: used=" + furnace.steamUsed + " spent=" + furnace.tanks[2].getFill()); return;
        }
        if (furnace.burnTime != 799) { helper.fail("Burn time after one hot tick is " + furnace.burnTime); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void loadedFlagFollowsChunkAndRemoval(GameTestHelper helper) {
        SolderingStationEntity station = buildSoldering(helper, SOLDERER_CORE, FACING);
        if (station == null) { helper.fail("Soldering station core was not created"); return; }
        if (!station.isLoaded()) { helper.fail("A fresh soldering station is not loaded"); return; }
        station.onChunkUnloaded();
        if (station.isLoaded()) { helper.fail("onChunkUnloaded did not clear the soldering loaded flag"); return; }
        tickStation(helper, station);
        if (!station.isLoaded()) { helper.fail("A soldering tick did not restore the loaded flag"); return; }
        station.setRemoved();
        if (station.isLoaded()) { helper.fail("setRemoved did not clear the soldering loaded flag"); return; }
        helper.succeed();
    }

    private static void expectPort(GameTestHelper helper, SolderingStationLayout.Port port, BlockPos pos, Direction side) {
        if (!port.pos().equals(pos) || port.side() != side) {
            helper.fail("Soldering port at " + port.pos() + "/" + port.side() + " is not " + pos + "/" + side);
        }
    }

    private static void expectPort(GameTestHelper helper, RotaryFurnaceLayout.Port port, BlockPos pos, Direction side) {
        if (!port.pos().equals(pos) || port.side() != side) {
            helper.fail("Rotary port at " + port.pos() + "/" + port.side() + " is not " + pos + "/" + side);
        }
    }

    private static SolderingStationEntity buildSoldering(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos pos = helper.absolutePos(core);
        BlockState state = WorkshopRegistration.SOLDERING_STATION.get().defaultBlockState().setValue(SolderingStationBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(pos, state);
        BlockState placed = helper.getLevel().getBlockState(pos);
        ((SolderingStationBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), pos, placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(pos) instanceof SolderingStationEntity station ? station : null;
    }

    private static RotaryFurnaceEntity buildRotary(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = helper.absolutePos(core.relative(facing));
        BlockPos corePos = helper.absolutePos(core);
        BlockState state = WorkshopRegistration.ROTARY_FURNACE.get().defaultBlockState().setValue(RotaryFurnaceBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(anchor, state);
        ((RotaryFurnaceBlock) state.getBlock()).setPlacedBy(helper.getLevel(), anchor, state,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(corePos) instanceof RotaryFurnaceEntity furnace ? furnace : null;
    }

    private static void tickStation(GameTestHelper helper, SolderingStationEntity station) {
        BlockPos pos = station.getBlockPos();
        SolderingStationEntity.serverTick(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), station);
    }

    private static void tickFurnace(GameTestHelper helper, RotaryFurnaceEntity furnace) {
        BlockPos pos = furnace.getBlockPos();
        RotaryFurnaceEntity.serverTick(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), furnace);
    }

    private static InteractionResult placeBlock(Block block, Player player, BlockPos pos) {
        BlockItem item = (BlockItem) block.asItem();
        return item.place(new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(item),
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
    }

    private static float yawFor(Direction facing) {
        return switch (facing) {
            case NORTH -> 0F;
            case EAST -> 90F;
            case SOUTH -> 180F;
            case WEST -> 270F;
            default -> 0F;
        };
    }
}
