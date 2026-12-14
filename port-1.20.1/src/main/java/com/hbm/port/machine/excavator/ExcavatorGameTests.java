package com.hbm.port.machine.excavator;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.material.NuclearMaterials;
import com.hbm.port.material.coltan.ColtanRegistration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the excavator slice: original block/block-entity/item values, the 262 cell
 * multiblock and its four ports, the power and drill gates, the exact ring mining result, silk
 * touch, the crusher dust rule, vein mining, walling, the output chute and buffer, the fluid gate,
 * the original NBT keys and the menu layout.
 *
 * <p>The machine logic stops at the original absolute Y 0, so a core placed at the game test
 * structure's negative Y would never pass the {@code targetDepth <= coreY - 4} gate. Every test
 * therefore builds the machine in an air pocket at absolute Y 64 inside the test chunk, which keeps
 * the original rule intact while giving the drill 60 layers above Y 0.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ExcavatorGameTests {
    private static final Direction FACING = Direction.NORTH;
    /** Template-relative core used for the layout checks. */
    private static final BlockPos CORE = new BlockPos(7, 8, 7);
    /** Absolute Y of the built machines, far above the original absolute Y 0 drill limit. */
    private static final int MACHINE_Y = 64;
    private static final int STEEL_HARDNESS_TICKS = 14;

    @GameTest(template = "fluidutil_layout")
    public static void registrationsMatchTheOriginalValues(GameTestHelper helper) {
        if (ExcavatorRegistration.MACHINE_EXCAVATOR.get().defaultBlockState()
                .getDestroySpeed(helper.getLevel(), helper.absolutePos(CORE)) != 5.0F
                || ExcavatorRegistration.MACHINE_EXCAVATOR.get().getExplosionResistance() != 100.0F) {
            helper.fail("machine_excavator does not keep the original 5/100 hardness/resistance");
            return;
        }
        if (ExcavatorRegistration.BARRICADE.get().defaultBlockState()
                .getDestroySpeed(helper.getLevel(), helper.absolutePos(CORE)) != 1.0F
                || ExcavatorRegistration.BARRICADE.get().getExplosionResistance() != 2.5F) {
            helper.fail("barricade does not keep the original 1/2.5 hardness/resistance");
            return;
        }
        if (!ExcavatorRegistration.MACHINE_EXCAVATOR.get().getLootTable()
                .equals(ExcavatorRegistration.id("blocks/machine_excavator"))) {
            helper.fail("machine_excavator does not use its own loot table");
            return;
        }
        if (!ExcavatorRegistration.MACHINE_EXCAVATOR_PART.get().getLootTable().equals(BuiltInLootTables.EMPTY)
                || !ExcavatorRegistration.BARRICADE.get().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("The shells or the barricade can be obtained as an item");
            return;
        }
        if (ExcavatorRegistration.MACHINE_EXCAVATOR_PART.get().defaultBlockState().getRenderShape() != RenderShape.INVISIBLE) {
            helper.fail("The excavator shell is not invisible");
            return;
        }
        if (ExcavatorRegistration.MACHINE_EXCAVATOR.get().asItem() == Items.AIR
                || ExcavatorRegistration.BARRICADE.get().asItem() == Items.AIR
                || ExcavatorRegistration.MACHINE_EXCAVATOR_ENTITY.get() == null
                || ExcavatorRegistration.MACHINE_EXCAVATOR_PORT_ENTITY.get() == null
                || ExcavatorRegistration.MACHINE_EXCAVATOR_MENU.get() == null) {
            helper.fail("A block item, block entity type or the menu is missing");
            return;
        }
        if (ExcavatorEntity.MAX_POWER != 1_000_000L || ExcavatorEntity.BASE_CONSUMPTION != 10_000L
                || ExcavatorEntity.TANK_CAPACITY != 16_000 || ExcavatorEntity.INVENTORY_SIZE != 14
                || ExcavatorEntity.CHUTE_TIME != 40 || ExcavatorEntity.SLOT_DRILL != 4
                || ExcavatorEntity.SLOT_BUFFER_FIRST != 5 || ExcavatorEntity.SLOT_BUFFER_LAST != 13
                || ExcavatorEntity.MAX_SPEED_LEVEL != 3 || ExcavatorEntity.MAX_POWER_LEVEL != 3
                || ExcavatorEntity.MAX_EFFECT_LEVEL != 3) {
            helper.fail("The excavator constants do not match the original values");
            return;
        }
        if (DrillType.values().length != 10 || ExcavatorRegistration.DRILLBITS.size() != 10) {
            helper.fail("Expected the original ten drill types");
            return;
        }
        for (DrillType type : DrillType.values()) {
            if (ExcavatorRegistration.drillbit(type) == null
                    || !(ExcavatorRegistration.drillbit(type) instanceof ItemDrillbit drillbit)
                    || drillbit.type() != type || drillbit.getMaxStackSize(new ItemStack(drillbit)) != 1) {
                helper.fail("Drill bit " + type + " is not registered with its original type/stack size");
                return;
            }
        }
        DrillType[] expected = DrillType.values();
        double[] speeds = {1.0D, 1.0D, 1.2D, 1.2D, 1.5D, 1.5D, 2.0D, 2.0D, 2.5D, 2.5D};
        int[] tiers = {1, 1, 2, 2, 3, 3, 4, 4, 5, 5};
        int[] fortunes = {0, 2, 0, 3, 1, 4, 1, 4, 1, 4};
        boolean[] veins = {false, false, true, true, true, true, true, true, true, true};
        boolean[] silks = {false, true, false, true, true, true, true, true, true, true};
        for (int i = 0; i < expected.length; i++) {
            if (expected[i].speed != speeds[i] || expected[i].tier != tiers[i] || expected[i].fortune != fortunes[i]
                    || expected[i].vein != veins[i] || expected[i].silk != silks[i]) {
                helper.fail("Drill type " + expected[i] + " does not match the original table");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void shellAssemblesAndDismantles(GameTestHelper helper) {
        if (!java.util.Arrays.equals(ExcavatorLayout.DIMENSIONS, new int[]{3, 0, 3, 3, 3, 3})
                || ExcavatorLayout.OFFSET != 3 || ExcavatorLayout.HEIGHT_OFFSET != 3) {
            helper.fail("The excavator dimensions/offsets do not match the original {3,0,3,3,3,3}/3/3");
            return;
        }
        for (Direction facing : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            List<BlockPos> occupied = ExcavatorLayout.occupiedPositions(CORE, facing);
            if (occupied.size() != ExcavatorLayout.CELL_COUNT || occupied.size() != 262) {
                helper.fail("The shell is not 262 cells for " + facing + ": " + occupied.size());
                return;
            }
            if (ExcavatorLayout.ports(CORE, facing).size() != 4) {
                helper.fail("The machine does not have exactly four ports for " + facing);
                return;
            }
            BlockPos anchor = CORE.relative(facing, ExcavatorLayout.OFFSET).below(ExcavatorLayout.HEIGHT_OFFSET);
            if (!ExcavatorLayout.coreFromAnchor(anchor, facing).equals(CORE)) {
                helper.fail("The anchor does not resolve back to the core for " + facing);
                return;
            }
            if (lowerLayerCount(CORE, facing) != 22) {
                helper.fail("The three lower layers are not 22 cells each for " + facing);
                return;
            }
        }

        BlockPos core = absoluteCore(helper);
        clearArea(helper, core);
        Player player = helper.makeMockPlayer();
        player.setYRot(0.0F);
        player.setYHeadRot(0.0F);
        if (!((BlockItem) ExcavatorRegistration.MACHINE_EXCAVATOR_ITEM.get())
                .place(placementContext(player, core.relative(FACING, ExcavatorLayout.OFFSET)
                        .below(ExcavatorLayout.HEIGHT_OFFSET))).consumesAction()) {
            helper.fail("Excavator placement failed");
            return;
        }

        BlockState coreState = helper.getLevel().getBlockState(core);
        if (!coreState.is(ExcavatorRegistration.MACHINE_EXCAVATOR.get()) || coreState.getValue(ExcavatorBlock.FACING) != FACING) {
            helper.fail("The clicked cell was not moved into the core position");
            return;
        }
        ExcavatorEntity excavator = helper.getLevel().getBlockEntity(core) instanceof ExcavatorEntity entity
                ? entity : null;
        if (excavator == null) {
            helper.fail("The excavator core block entity was not created");
            return;
        }

        List<BlockPos> ports = ExcavatorLayout.portPositions(core, FACING);
        int partCount = 0;
        for (BlockPos pos : ExcavatorLayout.occupiedPositions(core, FACING)) {
            if (pos.equals(core)) continue;
            BlockState state = helper.getLevel().getBlockState(pos);
            if (!state.is(ExcavatorRegistration.MACHINE_EXCAVATOR_PART.get())) {
                helper.fail("Shell part missing at " + pos);
                return;
            }
            partCount++;
            if (!ExcavatorPartBlock.core(pos, state).equals(core)) {
                helper.fail("Shell part at " + pos + " points at the wrong core");
                return;
            }
            boolean port = ports.contains(pos);
            if (state.getValue(ExcavatorPartBlock.PORT) != port) {
                helper.fail("Wrong port flag at " + pos);
                return;
            }
            if (port) {
                if (!(helper.getLevel().getBlockEntity(pos) instanceof ExcavatorPartEntity proxy)
                        || proxy.getFluidCore() != excavator || proxy.getEnergyHandler() != excavator) {
                    helper.fail("Port at " + pos + " does not resolve to the core");
                    return;
                }
            } else if (helper.getLevel().getBlockEntity(pos) != null) {
                helper.fail("Non-port shell at " + pos + " carries a block entity");
                return;
            }
        }
        if (partCount != 261) {
            helper.fail("Expected 261 shell cells, got " + partCount);
            return;
        }

        // Breaking any shell dismantles the whole machine, like BlockDummyable.breakBlock.
        helper.getLevel().destroyBlock(core.above(1), false);
        for (BlockPos pos : ExcavatorLayout.occupiedPositions(core, FACING)) {
            if (!helper.getLevel().getBlockState(pos).isAir()) {
                helper.fail("Breaking a shell left the machine behind at " + pos);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void powerAndDrillGateTheMachine(GameTestHelper helper) {
        ExcavatorEntity excavator = buildExcavator(helper);
        if (excavator == null) {
            helper.fail("The excavator could not be built");
            return;
        }
        fillLayer(helper, absoluteCore(helper), drillY(helper, excavator), Blocks.STONE.defaultBlockState());

        excavator.enableDrill = true;
        excavator.power = ExcavatorEntity.MAX_POWER;
        excavator.tick();
        if (excavator.operational || excavator.power != ExcavatorEntity.MAX_POWER || excavator.targetDepth != 0
                || !helper.getLevel().getBlockState(absoluteCore(helper).below(4)).is(Blocks.STONE)) {
            helper.fail("The machine ran without a drill bit");
            return;
        }

        excavator.setItem(ExcavatorEntity.SLOT_DRILL, new ItemStack(ExcavatorRegistration.drillbit(DrillType.STEEL)));
        if (excavator.getInstalledDrill() != DrillType.STEEL || excavator.getFortuneLevel() != 0) {
            helper.fail("The steel drill bit was not detected in slot 4");
            return;
        }
        excavator.power = ExcavatorEntity.BASE_CONSUMPTION - 1;
        excavator.tick();
        if (excavator.operational || excavator.power != ExcavatorEntity.BASE_CONSUMPTION - 1 || excavator.targetDepth != 0) {
            helper.fail("The machine ran below its 10,000 HE per tick draw");
            return;
        }

        excavator.power = ExcavatorEntity.MAX_POWER;
        excavator.tick();
        if (!excavator.operational || excavator.power != ExcavatorEntity.MAX_POWER - ExcavatorEntity.BASE_CONSUMPTION
                || excavator.ticksWorked != 1 || excavator.targetDepth != 0) {
            helper.fail("One powered tick did not draw 10,000 HE and start the ring");
            return;
        }

        excavator.enableDrill = false;
        long powerBefore = excavator.power;
        excavator.tick();
        if (excavator.operational || excavator.power != powerBefore || excavator.targetDepth != 0) {
            helper.fail("The machine kept running with the drill toggled off");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void exactStoneRingBecomesNineCobblestone(GameTestHelper helper) {
        ExcavatorEntity excavator = buildExcavator(helper);
        if (excavator == null) {
            helper.fail("The excavator could not be built");
            return;
        }
        int y = drillY(helper, excavator);
        fillLayer(helper, absoluteCore(helper), y, Blocks.STONE.defaultBlockState());
        excavator.setItem(ExcavatorEntity.SLOT_DRILL, new ItemStack(ExcavatorRegistration.drillbit(DrillType.STEEL)));
        excavator.enableDrill = true;
        excavator.power = ExcavatorEntity.MAX_POWER;

        for (int i = 0; i < STEEL_HARDNESS_TICKS; i++) excavator.tick();

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos core = absoluteCore(helper);
                if (!helper.getLevel().getBlockState(new BlockPos(core.getX() + dx, y, core.getZ() + dz)).isAir()) {
                    helper.fail("The 3 x 3 stone ring was not fully mined");
                    return;
                }
            }
        }
        if (excavator.power != ExcavatorEntity.MAX_POWER - STEEL_HARDNESS_TICKS * ExcavatorEntity.BASE_CONSUMPTION) {
            helper.fail("14 mined ticks did not cost exactly 140,000 HE: " + excavator.power);
            return;
        }
        ItemStack first = excavator.getItem(ExcavatorEntity.SLOT_BUFFER_FIRST);
        if (!first.is(Items.COBBLESTONE) || first.getCount() != 9) {
            helper.fail("The nine stone blocks did not merge into one stack of nine cobblestone: " + first);
            return;
        }
        for (int slot = ExcavatorEntity.SLOT_BUFFER_FIRST + 1; slot <= ExcavatorEntity.SLOT_BUFFER_LAST; slot++) {
            if (!excavator.getItem(slot).isEmpty()) {
                helper.fail("Unexpected extra buffer stack in slot " + slot + ": " + excavator.getItem(slot));
                return;
            }
        }
        if (excavator.chuteTimer != ExcavatorEntity.CHUTE_TIME) {
            helper.fail("The chute timer was not set to 40 after the transfer");
            return;
        }
        if (!excavator.getItem(ExcavatorEntity.SLOT_DRILL).is(ExcavatorRegistration.drillbit(DrillType.STEEL))
                || excavator.getItem(ExcavatorEntity.SLOT_DRILL).getCount() != 1) {
            helper.fail("The drill bit was worn or consumed; the original never damages it");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void silkTouchReturnsStoneBlocks(GameTestHelper helper) {
        ExcavatorEntity excavator = buildExcavator(helper);
        if (excavator == null) {
            helper.fail("The excavator could not be built");
            return;
        }
        fillLayer(helper, absoluteCore(helper), drillY(helper, excavator), Blocks.STONE.defaultBlockState());
        excavator.setItem(ExcavatorEntity.SLOT_DRILL, new ItemStack(ExcavatorRegistration.drillbit(DrillType.STEEL_DIAMOND)));
        excavator.enableDrill = true;
        excavator.enableSilkTouch = true;
        excavator.power = ExcavatorEntity.MAX_POWER;

        if (!excavator.canSilkTouch()) {
            helper.fail("The diamond-tipped steel drill does not enable the silk touch mode");
            return;
        }
        for (int i = 0; i < STEEL_HARDNESS_TICKS; i++) excavator.tick();

        int stone = 0;
        for (int slot = ExcavatorEntity.SLOT_BUFFER_FIRST; slot <= ExcavatorEntity.SLOT_BUFFER_LAST; slot++) {
            ItemStack stack = excavator.getItem(slot);
            if (stack.isEmpty()) continue;
            if (!stack.is(Items.STONE)) {
                helper.fail("Silk touch produced " + stack + " instead of stone");
                return;
            }
            stone += stack.getCount();
        }
        if (stone != 9) {
            helper.fail("Silk touch produced " + stone + " stone instead of 9");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void crusherKeepsBlocksTheShredderWouldGrindToDust(GameTestHelper helper) {
        ExcavatorEntity excavator = buildExcavator(helper);
        if (excavator == null) {
            helper.fail("The excavator could not be built");
            return;
        }
        int y = drillY(helper, excavator);
        // Sand falls, so the layer below is filled first to keep the 3 x 3 sand block in place.
        fillLayer(helper, absoluteCore(helper), y - 1, Blocks.STONE.defaultBlockState());
        fillLayer(helper, absoluteCore(helper), y, Blocks.SAND.defaultBlockState());
        excavator.setItem(ExcavatorEntity.SLOT_DRILL, new ItemStack(ExcavatorRegistration.drillbit(DrillType.STEEL)));
        excavator.enableDrill = true;
        excavator.enableCrusher = true;
        excavator.power = ExcavatorEntity.MAX_POWER;

        for (int i = 0; i < 5; i++) excavator.tick();

        int sand = 0;
        int dust = 0;
        for (int slot = ExcavatorEntity.SLOT_BUFFER_FIRST; slot <= ExcavatorEntity.SLOT_BUFFER_LAST; slot++) {
            ItemStack stack = excavator.getItem(slot);
            if (stack.isEmpty()) continue;
            if (stack.is(Items.SAND)) sand += stack.getCount();
            else if (stack.is(ColtanRegistration.item("dust"))) dust += stack.getCount();
        }
        if (sand != 9 || dust != 0) {
            helper.fail("The crusher did not keep the sand (shredder dust rule): sand=" + sand + " dust=" + dust);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void veinMinerMinesTheConnectedVein(GameTestHelper helper) {
        ExcavatorEntity excavator = buildExcavator(helper);
        if (excavator == null) {
            helper.fail("The excavator could not be built");
            return;
        }
        int y = drillY(helper, excavator);
        BlockState ore = NuclearMaterials.block("ore_uranium").defaultBlockState();
        BlockPos center = absoluteCore(helper).below(4);
        helper.getLevel().setBlockAndUpdate(center, ore);
        helper.getLevel().setBlockAndUpdate(center.above(), ore);
        helper.getLevel().setBlockAndUpdate(center.below(), ore);

        excavator.setItem(ExcavatorEntity.SLOT_DRILL, new ItemStack(ExcavatorRegistration.drillbit(DrillType.HSS)));
        excavator.enableDrill = true;
        excavator.enableVeinMiner = true;
        excavator.power = ExcavatorEntity.MAX_POWER;
        if (!excavator.canVeinMine()) {
            helper.fail("The HSS drill does not enable the vein miner mode");
            return;
        }

        int ticks = (int) Math.ceil(ore.getDestroySpeed(helper.getLevel(), center) / DrillType.HSS.speed);
        for (int i = 0; i < ticks; i++) excavator.tick();

        if (!helper.getLevel().getBlockState(center).isAir() || !helper.getLevel().getBlockState(center.above()).isAir()
                || !helper.getLevel().getBlockState(center.below()).isAir()) {
            helper.fail("The vein miner did not clear the three-block ore vein at y " + y);
            return;
        }
        int mined = 0;
        for (int slot = ExcavatorEntity.SLOT_BUFFER_FIRST; slot <= ExcavatorEntity.SLOT_BUFFER_LAST; slot++) {
            ItemStack stack = excavator.getItem(slot);
            if (!stack.isEmpty()) mined += stack.getCount();
        }
        if (mined != 3) {
            helper.fail("The vein miner collected " + mined + " ore instead of 3");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void wallingTurnsTheNextRingIntoBarricades(GameTestHelper helper) {
        ExcavatorEntity excavator = buildExcavator(helper);
        if (excavator == null) {
            helper.fail("The excavator could not be built");
            return;
        }
        int y = drillY(helper, excavator);
        fillLayer(helper, absoluteCore(helper), y, Blocks.STONE.defaultBlockState());
        excavator.setItem(ExcavatorEntity.SLOT_DRILL, new ItemStack(ExcavatorRegistration.drillbit(DrillType.STEEL)));
        excavator.enableDrill = true;
        excavator.enableWalling = true;
        excavator.power = ExcavatorEntity.MAX_POWER;

        for (int i = 0; i < STEEL_HARDNESS_TICKS; i++) excavator.tick();

        int barricades = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) != 2 && Math.abs(dz) != 2) continue;
                BlockPos pos = new BlockPos(absoluteCore(helper).getX() + dx, y, absoluteCore(helper).getZ() + dz);
                if (!helper.getLevel().getBlockState(pos).is(ExcavatorRegistration.BARRICADE.get())) {
                    helper.fail("Walling did not place a barricade at " + pos);
                    return;
                }
                barricades++;
            }
        }
        if (barricades != 16) {
            helper.fail("Walling placed " + barricades + " barricades instead of the 16 outer cells");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void bufferEjectsIntoTheChuteContainer(GameTestHelper helper) {
        ExcavatorEntity excavator = buildExcavator(helper);
        if (excavator == null) {
            helper.fail("The excavator could not be built");
            return;
        }
        BlockPos output = absoluteCore(helper).relative(FACING, 4).below(3);
        helper.getLevel().setBlockAndUpdate(output, Blocks.CHEST.defaultBlockState());
        if (!(helper.getLevel().getBlockEntity(output) instanceof net.minecraft.world.Container chest)) {
            helper.fail("The chute chest was not created");
            return;
        }

        excavator.setItem(ExcavatorEntity.SLOT_BUFFER_FIRST, new ItemStack(Items.COBBLESTONE, 5));
        excavator.tryEjectBuffer();
        if (!excavator.getItem(ExcavatorEntity.SLOT_BUFFER_FIRST).isEmpty() || chest.getItem(0).getCount() != 5
                || !chest.getItem(0).is(Items.COBBLESTONE)) {
            helper.fail("The buffer was not ejected into the chute container");
            return;
        }

        fillLayer(helper, absoluteCore(helper), drillY(helper, excavator), Blocks.STONE.defaultBlockState());
        excavator.setItem(ExcavatorEntity.SLOT_DRILL, new ItemStack(ExcavatorRegistration.drillbit(DrillType.STEEL)));
        excavator.enableDrill = true;
        excavator.power = ExcavatorEntity.MAX_POWER;
        for (int i = 0; i < STEEL_HARDNESS_TICKS; i++) excavator.tick();

        if (chest.getItem(0).getCount() != 14 || !chest.getItem(0).is(Items.COBBLESTONE)) {
            helper.fail("Collected drops were not sent straight to the chute container");
            return;
        }
        for (int slot = ExcavatorEntity.SLOT_BUFFER_FIRST; slot <= ExcavatorEntity.SLOT_BUFFER_LAST; slot++) {
            if (!excavator.getItem(slot).isEmpty()) {
                helper.fail("The buffer is not empty after a successful chute transfer");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void fluidIdentifierRetypesTheTank(GameTestHelper helper) {
        ExcavatorEntity excavator = buildExcavator(helper);
        if (excavator == null) {
            helper.fail("The excavator could not be built");
            return;
        }
        if (excavator.getAllTanks().length != 1 || excavator.getAllTanks()[0] != excavator.tank
                || excavator.getReceivingTanks()[0] != excavator.tank || excavator.tank.getMaxFill() != 16_000) {
            helper.fail("The excavator does not expose the original single 16,000 mB receiving tank");
            return;
        }
        if (excavator.tank.getTankType() != HbmFluids.NONE) {
            helper.fail("The tank does not start empty");
            return;
        }

        excavator.setItem(ExcavatorEntity.SLOT_FLUID_ID, ItemFluidIdentifier.create(HbmFluids.WATER, HbmFluids.NONE));
        excavator.tick();
        if (excavator.tank.getTankType() != HbmFluids.WATER) {
            helper.fail("The fluid identifier did not retype the tank to water");
            return;
        }
        if (excavator.transferFluid(HbmFluids.WATER, 0, 1_000) != 0 || excavator.tank.getFill() != 1_000) {
            helper.fail("The tank did not accept 1,000 mB of water");
            return;
        }
        if (excavator.transferFluid(HbmFluids.OIL, 0, 1_000) != 1_000) {
            helper.fail("The water tank accepted oil");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void nbtKeysAndMenuMatchTheOriginal(GameTestHelper helper) {
        ExcavatorEntity excavator = buildExcavator(helper);
        if (excavator == null) {
            helper.fail("The excavator could not be built");
            return;
        }
        excavator.enableDrill = true;
        excavator.enableCrusher = true;
        excavator.enableWalling = true;
        excavator.enableVeinMiner = true;
        excavator.enableSilkTouch = true;
        excavator.targetDepth = 17;
        excavator.power = 654_321L;
        excavator.tank.setTankType(HbmFluids.WATER);
        excavator.tank.setFill(12_345);
        excavator.setItem(ExcavatorEntity.SLOT_DRILL, new ItemStack(ExcavatorRegistration.drillbit(DrillType.DESH)));
        excavator.setItem(ExcavatorEntity.SLOT_BUFFER_FIRST, new ItemStack(Items.COBBLESTONE, 3));

        CompoundTag tag = new CompoundTag();
        excavator.saveAdditional(tag);
        for (String key : new String[]{"d", "c", "w", "v", "s", "t", "p", "tank", "tank_max", "tank_type", "tank_p"}) {
            if (!tag.contains(key)) {
                helper.fail("The original NBT key " + key + " is missing");
                return;
            }
        }

        ExcavatorEntity loaded = new ExcavatorEntity(BlockPos.ZERO,
                ExcavatorRegistration.MACHINE_EXCAVATOR.get().defaultBlockState());
        loaded.load(tag);
        if (!loaded.enableDrill || !loaded.enableCrusher || !loaded.enableWalling || !loaded.enableVeinMiner
                || !loaded.enableSilkTouch || loaded.targetDepth != 17 || loaded.power != 654_321L
                || loaded.tank.getTankType() != HbmFluids.WATER || loaded.tank.getFill() != 12_345
                || loaded.getInstalledDrill() != DrillType.DESH
                || !loaded.getItem(ExcavatorEntity.SLOT_BUFFER_FIRST).is(Items.COBBLESTONE)
                || loaded.getItem(ExcavatorEntity.SLOT_BUFFER_FIRST).getCount() != 3) {
            helper.fail("The original NBT keys did not round-trip");
            return;
        }

        CompoundTag update = excavator.getUpdateTag();
        excavator.power = 0L;
        excavator.targetDepth = 0;
        excavator.enableDrill = false;
        excavator.handleUpdateTag(update);
        if (excavator.power != 654_321L || excavator.targetDepth != 17 || !excavator.enableDrill
                || excavator.tank.getFill() != 12_345) {
            helper.fail("The original update-tag fields did not round-trip");
            return;
        }

        Player player = helper.makeMockPlayer();
        BlockPos absolute = absoluteCore(helper);
        player.setPos(absolute.getX() + 0.5D, absolute.getY() + 0.5D, absolute.getZ() + 0.5D);
        ExcavatorMenu menu = new ExcavatorMenu(0, player.getInventory(), excavator, excavator.data());
        if (menu.slots.size() != 50) {
            helper.fail("The excavator menu has " + menu.slots.size() + " slots instead of 50");
            return;
        }
        int[][] expected = {{220, 72}, {202, 72}, {136, 75}, {154, 75}, {172, 75}, {136, 5}, {172, 41}, {41, 122}, {41, 180}};
        int[] indexes = {0, 1, 2, 3, 4, 5, 13, 14, 41};
        for (int i = 0; i < expected.length; i++) {
            if (menu.getSlot(indexes[i]).x != expected[i][0] || menu.getSlot(indexes[i]).y != expected[i][1]) {
                helper.fail("Menu slot " + indexes[i] + " is not at the original " + expected[i][0] + "," + expected[i][1]);
                return;
            }
        }
        if (menu.getSlot(5).mayPlace(new ItemStack(Items.COBBLESTONE))) {
            helper.fail("The output slots accept items");
            return;
        }

        menu.getSlot(14).set(new ItemStack(ExcavatorRegistration.drillbit(DrillType.HSS)));
        menu.getSlot(ExcavatorEntity.SLOT_DRILL).set(ItemStack.EMPTY);
        if (!menu.quickMoveStack(player, 14).is(ExcavatorRegistration.drillbit(DrillType.HSS))
                || !menu.getSlot(ExcavatorEntity.SLOT_DRILL).getItem().is(ExcavatorRegistration.drillbit(DrillType.HSS))) {
            helper.fail("A shift-clicked drill bit did not move into slot 4");
            return;
        }
        menu.getSlot(15).set(new ItemStack(com.hbm.port.machine.assembly.AssemblyRegistration.UPGRADE_SPEED_1.get()));
        if (menu.quickMoveStack(player, 15).isEmpty() || menu.getSlot(2).getItem().isEmpty()) {
            helper.fail("A shift-clicked upgrade did not move into the 2..3 upgrade slots");
            return;
        }
        if (!menu.clickMenuButton(player, 0) || excavator.enableDrill) {
            helper.fail("Menu button 0 did not toggle the drill");
            return;
        }
        if (!menu.clickMenuButton(player, 0) || !excavator.enableDrill) {
            helper.fail("Menu button 0 did not toggle the drill back");
            return;
        }
        helper.succeed();
    }

    /// HELPERS ///

    private static BlockPos absoluteCore(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(CORE);
        return new BlockPos(origin.getX(), MACHINE_Y, origin.getZ());
    }

    private static ExcavatorEntity buildExcavator(GameTestHelper helper) {
        BlockPos core = absoluteCore(helper);
        clearArea(helper, core);
        helper.getLevel().setBlockAndUpdate(core, ExcavatorRegistration.MACHINE_EXCAVATOR.get().defaultBlockState()
                .setValue(ExcavatorBlock.FACING, FACING));
        ExcavatorBlock.createParts(helper.getLevel(), core, FACING);
        return helper.getLevel().getBlockEntity(core) instanceof ExcavatorEntity entity ? entity : null;
    }

    private static int drillY(GameTestHelper helper, ExcavatorEntity excavator) {
        return absoluteCore(helper).getY() - 4 - excavator.targetDepth;
    }

    /** The machine is built outside the small test structure, so the pocket is cleared by hand. */
    private static void clearArea(GameTestHelper helper, BlockPos core) {
        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = -6; dy <= 5; dy++) {
                for (int dz = -5; dz <= 5; dz++) {
                    helper.getLevel().setBlockAndUpdate(core.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    private static void fillLayer(GameTestHelper helper, BlockPos core, int absoluteY, BlockState state) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                helper.getLevel().setBlockAndUpdate(new BlockPos(core.getX() + dx, absoluteY, core.getZ() + dz), state);
            }
        }
    }

    /** Cells of the three lower layers that are part of the shell; 34 per layer, 15 are the shaft. */
    private static int lowerLayerCount(BlockPos core, Direction facing) {
        List<BlockPos> occupied = ExcavatorLayout.occupiedPositions(core, facing);
        Set<BlockPos> set = new HashSet<>(occupied);
        int count = 0;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (set.contains(core.offset(dx, -1, dz))) count++;
            }
        }
        return count;
    }

    private static BlockPlaceContext placementContext(Player player, BlockPos pos) {
        return new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                new ItemStack(Blocks.STONE), new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }
}
