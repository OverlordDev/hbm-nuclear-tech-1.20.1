package com.hbm.port.machine.annihilator;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.math.BigInteger;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;

/**
 * Contract tests for the annihilator slice: the original block ids and values, the two-box
 * footprint and its three ports, the item/fluid conversion into the pool, the monitor and payout
 * request, the original NBT keys, the 47 slot menu and the proxy part.
 *
 * <p>The template is the 3 x 3 x 3 {@code empty}; the core is placed at relative (1, 1, 1). The full
 * 153 cell structure is not built in tests because the 3 x 3 x 9 body would cross the game test plot
 * spacing; the layout itself is asserted cell by cell instead.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class AnnihilatorGameTests {
    private static final BlockPos CORE = new BlockPos(1, 1, 1);
    private static final Direction FACING = Direction.SOUTH;

    @GameTest(template = "empty", batch = "annihilator")
    public static void registrationsKeepOriginalIdsAndValues(GameTestHelper helper) {
        BlockState annihilator = AnnihilatorRegistration.MACHINE_ANNIHILATOR.get().defaultBlockState();
        BlockState part = AnnihilatorRegistration.MACHINE_ANNIHILATOR_PART.get().defaultBlockState();
        BlockState forceField = AnnihilatorRegistration.MACHINE_FORCEFIELD.get().defaultBlockState();

        expect(helper, annihilator.getBlock(), "machine_annihilator", 5.0F, 10.0F);
        expect(helper, part.getBlock(), "machine_annihilator_part", 5.0F, 10.0F);
        expect(helper, forceField.getBlock(), "machine_forcefield", 5.0F, 100.0F);
        if (!annihilator.getBlock().getDescriptionId().equals("block.hbm.machine_annihilator")) {
            helper.fail("The annihilator does not use block.hbm.machine_annihilator"); return;
        }
        if (!forceField.getBlock().getDescriptionId().equals("block.hbm.machine_forcefield")) {
            helper.fail("The force field does not use block.hbm.machine_forcefield"); return;
        }
        for (BlockState state : List.of(annihilator, part, forceField)) {
            if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE)) { helper.fail(state.getBlock() + " is not in the pickaxe tag"); return; }
        }
        if (!part.getBlock().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("The invisible part carries a loot table"); return;
        }
        if (!(AnnihilatorRegistration.MACHINE_ANNIHILATOR_ITEM.get() instanceof BlockItem)
                || !(AnnihilatorRegistration.MACHINE_FORCEFIELD_ITEM.get() instanceof BlockItem)) {
            helper.fail("A machine item is not a block item"); return;
        }
        expectBlockEntity(helper, AnnihilatorRegistration.MACHINE_ANNIHILATOR_ENTITY.get(), "machine_annihilator");
        expectBlockEntity(helper, AnnihilatorRegistration.MACHINE_ANNIHILATOR_PART_ENTITY.get(), "machine_annihilator_part");
        expectBlockEntity(helper, AnnihilatorRegistration.MACHINE_FORCEFIELD_ENTITY.get(), "machine_forcefield");
        if (!BuiltInRegistries.MENU.getKey(AnnihilatorRegistration.ANNIHILATOR_MENU.get()).getPath().equals("annihilator")) {
            helper.fail("The annihilator menu is not registered as hbm:annihilator"); return;
        }
        if (!BuiltInRegistries.MENU.getKey(AnnihilatorRegistration.FORCE_FIELD_MENU.get()).getPath().equals("force_field")) {
            helper.fail("The force field menu is not registered as hbm:force_field"); return;
        }

        BlockPos pos = helper.absolutePos(new BlockPos(0, 0, 0));
        helper.getLevel().setBlockAndUpdate(pos, annihilator);
        List<ItemStack> drops = Block.getDrops(helper.getLevel().getBlockState(pos), helper.getLevel(), pos, null);
        if (drops.size() != 1 || !drops.get(0).is(AnnihilatorRegistration.MACHINE_ANNIHILATOR_ITEM.get())) {
            helper.fail("machine_annihilator does not drop itself exactly once"); return;
        }
        helper.getLevel().setBlockAndUpdate(pos, forceField);
        drops = Block.getDrops(helper.getLevel().getBlockState(pos), helper.getLevel(), pos, null);
        if (drops.size() != 1 || !drops.get(0).is(AnnihilatorRegistration.MACHINE_FORCEFIELD_ITEM.get())) {
            helper.fail("machine_forcefield does not drop itself exactly once"); return;
        }
        helper.getLevel().removeBlock(pos, false);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "annihilator")
    public static void layoutMatchesTheOriginalDimensionsAndPorts(GameTestHelper helper) {
        if (!java.util.Arrays.equals(AnnihilatorLayout.DIMENSIONS, new int[]{2, 0, 4, 4, 1, 1})
                || AnnihilatorLayout.OFFSET != 4
                || !java.util.Arrays.equals(AnnihilatorLayout.EXTRA_DIMENSIONS, new int[]{8, -2, 1, 1, 1, 1})
                || AnnihilatorLayout.EXTRA_BACK != 3) {
            helper.fail("The annihilator dimensions, offset or extra box differ from MachineAnnihilator"); return;
        }
        for (Direction facing : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            List<BlockPos> occupied = AnnihilatorLayout.occupiedPositions(CORE, facing);
            if (occupied.size() != AnnihilatorLayout.VOLUME || occupied.size() != 153) {
                helper.fail("The " + facing + " footprint has " + occupied.size() + " cells instead of 153"); return;
            }
            if (!occupied.get(0).equals(CORE)) { helper.fail("The core is not the first layout cell"); return; }
            BlockPos chimney = CORE.relative(facing, -3);
            if (!occupied.contains(CORE.relative(facing, 4)) || !occupied.contains(CORE.relative(facing, -4))
                    || !occupied.contains(CORE.offset(0, 2, 0)) || !occupied.contains(chimney.offset(0, 8, 0))
                    || !occupied.contains(chimney.offset(0, -2, 0))) {
                helper.fail("The " + facing + " footprint misses an original extreme cell"); return;
            }
            List<AnnihilatorLayout.Port> ports = AnnihilatorLayout.ports(CORE, facing);
            if (ports.size() != 3) { helper.fail("getAllPorts returned " + ports.size() + " entries"); return; }
            Direction lateral = switch (facing) {
                case NORTH -> Direction.WEST;
                case WEST -> Direction.SOUTH;
                case SOUTH -> Direction.EAST;
                case EAST -> Direction.NORTH;
                default -> throw new IllegalStateException();
            };
            List<AnnihilatorLayout.Port> expected = List.of(
                    new AnnihilatorLayout.Port(CORE.relative(facing, 3).relative(lateral, 1), lateral),
                    new AnnihilatorLayout.Port(CORE.relative(facing, 3).relative(lateral, -1), lateral.getOpposite()),
                    new AnnihilatorLayout.Port(CORE.relative(facing, 4), facing));
            if (!ports.equals(expected)) { helper.fail("The " + facing + " ports differ from getAllPorts"); return; }
            for (AnnihilatorLayout.Port port : ports) {
                if (!occupied.contains(port.pos())) { helper.fail("Port " + port.pos() + " is outside the footprint"); return; }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "annihilator")
    public static void annihilatorConvertsItemsAndFluidIntoThePool(GameTestHelper helper) {
        AnnihilatorEntity annihilator = build(helper, CORE);
        if (annihilator == null) { helper.fail("The annihilator core block entity was not created"); return; }
        if (annihilator.getPorts().size() != 3
                || !annihilator.getPorts().equals(AnnihilatorLayout.ports(helper.absolutePos(CORE), FACING))) {
            helper.fail("getPorts does not match the original three port cells"); return;
        }
        if (annihilator instanceof IEnergyHandler) { helper.fail("The annihilator must not have an energy buffer"); return; }
        String poolName = "annihilator_test_items";
        annihilator.pool = poolName;
        AnnihilatorSavedData data = AnnihilatorSavedData.get(helper.getLevel());
        data.pools.remove(poolName);

        annihilator.setItem(AnnihilatorEntity.SLOT_TRASH, new ItemStack(HbmPort.INGOT_COPPER.get(), 3));
        annihilator.tick();
        if (!annihilator.getItem(AnnihilatorEntity.SLOT_TRASH).isEmpty()) { helper.fail("The trash slot was not voided"); return; }
        AnnihilatorSavedData.Pool pool = data.pools.get(poolName);
        if (pool == null) { helper.fail("The pool was not created"); return; }
        if (!pool.count(HbmPort.INGOT_COPPER.get()).equals(BigInteger.valueOf(3))) {
            helper.fail("The item counter is " + pool.count(HbmPort.INGOT_COPPER.get()) + " instead of 3"); return;
        }
        if (!pool.count(new AnnihilatorSavedData.StackKey(HbmPort.INGOT_COPPER.get(), 0)).equals(BigInteger.valueOf(3))) {
            helper.fail("The stack key counter is not 3"); return;
        }
        for (int slot = AnnihilatorEntity.SLOT_OUTPUT; slot <= AnnihilatorEntity.SLOT_OUTPUT_END; slot++) {
            if (!annihilator.getItem(slot).isEmpty()) { helper.fail("An empty milestone table paid out"); return; }
        }

        annihilator.setItem(AnnihilatorEntity.SLOT_FLUID_ID, ItemFluidIdentifier.create(HbmFluids.OIL, HbmFluids.NONE));
        annihilator.tick();
        if (annihilator.tank.getTankType() != HbmFluids.OIL) { helper.fail("The fluid identifier did not set OIL"); return; }
        annihilator.tank.setFill(1_000);
        annihilator.tick();
        if (annihilator.tank.getFill() != 0) { helper.fail("The tank was not voided"); return; }
        if (!pool.count(HbmFluids.OIL).equals(BigInteger.valueOf(1_000))) {
            helper.fail("The fluid counter is " + pool.count(HbmFluids.OIL) + " instead of 1000"); return;
        }
        if (annihilator.tank.getMaxFill() != 2_500_000) {
            helper.fail("The tank capacity is not the original 2,500,000"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "annihilator")
    public static void monitorAndPayoutRequestFollowTheOriginal(GameTestHelper helper) {
        AnnihilatorEntity annihilator = build(helper, CORE);
        if (annihilator == null) { helper.fail("The annihilator core block entity was not created"); return; }
        String poolName = "annihilator_test_monitor";
        annihilator.pool = poolName;
        AnnihilatorSavedData data = AnnihilatorSavedData.get(helper.getLevel());
        data.pools.remove(poolName);

        annihilator.setItem(AnnihilatorEntity.SLOT_TRASH, new ItemStack(HbmPort.INGOT_COPPER.get(), 5));
        annihilator.tick();
        annihilator.setItem(AnnihilatorEntity.SLOT_MONITOR, new ItemStack(HbmPort.INGOT_COPPER.get(), 64));
        annihilator.tick();
        if (!annihilator.monitorBigInt.equals(BigInteger.valueOf(5))) {
            helper.fail("The item monitor shows " + annihilator.monitorBigInt + " instead of 5"); return;
        }
        annihilator.setItem(AnnihilatorEntity.SLOT_MONITOR, ItemFluidIdentifier.create(HbmFluids.OIL, HbmFluids.NONE));
        annihilator.tick();
        if (!annihilator.monitorBigInt.equals(BigInteger.ZERO)) {
            helper.fail("The fluid monitor shows a non-zero OIL count"); return;
        }

        annihilator.setItem(AnnihilatorEntity.SLOT_REQUEST, new ItemStack(Items.DIAMOND, 2));
        annihilator.tick();
        if (annihilator.getItem(AnnihilatorEntity.SLOT_REQUEST).getCount() != 1) {
            helper.fail("The payout request did not consume exactly one item"); return;
        }
        AnnihilatorSavedData.Pool pool = data.pools.get(poolName);
        if (!pool.count(Items.DIAMOND).equals(BigInteger.ONE)) {
            helper.fail("The payout request did not add one diamond to the pool"); return;
        }
        if (!annihilator.getItem(AnnihilatorEntity.SLOT_PAYOUT).isEmpty()) {
            helper.fail("An empty milestone table produced a payout item"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "annihilator")
    public static void nbtRoundTripsTheOriginalKeys(GameTestHelper helper) {
        BlockState state = AnnihilatorRegistration.MACHINE_ANNIHILATOR.get().defaultBlockState();
        AnnihilatorEntity annihilator = new AnnihilatorEntity(BlockPos.ZERO, state);
        annihilator.pool = "CustomPool";
        annihilator.tank.setTankType(HbmFluids.OIL);
        annihilator.tank.setFill(4_321);
        annihilator.monitorBigInt = BigInteger.valueOf(12_345L);
        annihilator.setItem(AnnihilatorEntity.SLOT_TRASH, new ItemStack(HbmPort.INGOT_COPPER.get(), 3));
        annihilator.setItem(AnnihilatorEntity.SLOT_MONITOR, new ItemStack(Items.DIAMOND, 1));

        CompoundTag tag = new CompoundTag();
        annihilator.saveAdditional(tag);
        if (!tag.getString("pool").equals("CustomPool")) { helper.fail("The pool name was not written to pool"); return; }
        if (!tag.contains("t") || !tag.contains("t_max") || !tag.contains("t_type")) {
            helper.fail("The tank does not use the original t prefix"); return;
        }
        if (!tag.contains("items") || tag.contains("Items")) {
            helper.fail("The inventory does not use the original items list"); return;
        }
        CompoundTag firstItem = tag.getList("items", 10).getCompound(0);
        if (!firstItem.contains("slot") || !firstItem.contains("id")) {
            helper.fail("The item entry does not use the original slot/id keys"); return;
        }
        if (!tag.contains("monitor")) { helper.fail("The monitor value is not persisted"); return; }

        AnnihilatorEntity loaded = new AnnihilatorEntity(BlockPos.ZERO, state);
        loaded.load(tag);
        if (!loaded.pool.equals("CustomPool") || loaded.tank.getFill() != 4_321 || loaded.tank.getTankType() != HbmFluids.OIL) {
            helper.fail("The pool or tank did not round-trip"); return;
        }
        if (!loaded.monitorBigInt.equals(BigInteger.valueOf(12_345L))) { helper.fail("The monitor did not round-trip"); return; }
        if (!loaded.getItem(AnnihilatorEntity.SLOT_TRASH).is(HbmPort.INGOT_COPPER.get())
                || loaded.getItem(AnnihilatorEntity.SLOT_TRASH).getCount() != 3
                || !loaded.getItem(AnnihilatorEntity.SLOT_MONITOR).is(Items.DIAMOND)) {
            helper.fail("The inventory did not round-trip"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "annihilator")
    public static void menuKeepsTheOriginalSlots(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        AnnihilatorEntity annihilator = build(helper, CORE);
        if (annihilator == null) { helper.fail("The annihilator core block entity was not created"); return; }
        annihilator.pool = "MenuPool";
        annihilator.monitorBigInt = BigInteger.valueOf(99L);

        AnnihilatorMenu menu = (AnnihilatorMenu) annihilator.createMenu(0, player.getInventory(), player);
        if (menu == null) { helper.fail("createMenu returned null"); return; }
        if (!annihilator.getDisplayName().equals(Component.translatable("container.hbm.annihilator"))) {
            helper.fail("The menu title is not container.hbm.annihilator"); return;
        }
        if (menu.slots.size() != 47) { helper.fail("The menu has " + menu.slots.size() + " slots instead of 47"); return; }
        int[][] expected = {{17, 45}, {35, 45},
                {80, 36}, {98, 36}, {116, 36}, {80, 54}, {98, 54}, {116, 54},
                {152, 18}, {152, 62}, {152, 80}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Machine slot " + i + " is at " + menu.slots.get(i).x + "/" + menu.slots.get(i).y
                        + " instead of " + expected[i][0] + "/" + expected[i][1]); return;
            }
        }
        if (!menu.slots.get(0).mayPlace(new ItemStack(Items.DIAMOND))) {
            helper.fail("The trash slot rejects items"); return;
        }
        if (menu.slots.get(1).mayPlace(new ItemStack(Items.DIAMOND))) { helper.fail("The fluid slot accepts non-identifiers"); return; }
        if (!menu.slots.get(1).mayPlace(ItemFluidIdentifier.create(HbmFluids.OIL, HbmFluids.NONE))) {
            helper.fail("The fluid slot rejects identifiers"); return;
        }
        if (menu.slots.get(2).mayPlace(new ItemStack(Items.DIAMOND)) || menu.slots.get(10).mayPlace(new ItemStack(Items.DIAMOND))) {
            helper.fail("An output slot accepts items"); return;
        }
        if (menu.slots.get(29).x != 8 || menu.slots.get(11).y != 126 || menu.slots.get(20).y != 144 || menu.slots.get(38).y != 184) {
            helper.fail("The player inventory is not at the original 176 x 208 coordinates"); return;
        }
        if (!menu.pool().equals("MenuPool") || !menu.monitor().equals(BigInteger.valueOf(99L))) {
            helper.fail("The menu pool or monitor is wrong"); return;
        }

        menu.slots.get(2).set(new ItemStack(Items.COAL, 3));
        menu.quickMoveStack(player, 2);
        if (!menu.slots.get(2).getItem().isEmpty()) { helper.fail("Shift-clicking an output did not clear the slot"); return; }
        menu.slots.get(11).set(ItemFluidIdentifier.create(HbmFluids.WATER, HbmFluids.NONE));
        menu.quickMoveStack(player, 11);
        if (!(menu.slots.get(1).getItem().getItem() instanceof ItemFluidIdentifier)) {
            helper.fail("Shift-clicking an identifier did not reach slot 1"); return;
        }
        menu.slots.get(11).set(new ItemStack(Items.DIAMOND, 2));
        menu.quickMoveStack(player, 11);
        if (!menu.slots.get(0).getItem().is(Items.DIAMOND)) { helper.fail("Shift-clicking an item did not reach the trash slot"); return; }

        annihilator.receiveControl("NewPool");
        if (!annihilator.pool.equals("NewPool")) { helper.fail("receiveControl did not set the pool"); return; }
        annihilator.receiveControl("");
        if (!annihilator.pool.equals("NewPool")) { helper.fail("An empty pool name was accepted"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "annihilator")
    public static void partEntityForwardsCapabilitiesToTheCore(GameTestHelper helper) {
        AnnihilatorEntity core = build(helper, CORE);
        if (core == null) { helper.fail("The annihilator core block entity was not created"); return; }
        BlockPos partPos = CORE.offset(0, 0, 1);
        BlockState partState = AnnihilatorRegistration.MACHINE_ANNIHILATOR_PART.get().defaultBlockState()
                .setValue(AnnihilatorPartBlock.DX, 1)
                .setValue(AnnihilatorPartBlock.DY, 2)
                .setValue(AnnihilatorPartBlock.DZ, 2)
                .setValue(AnnihilatorPartBlock.PORT, true);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(partPos), partState);
        if (!AnnihilatorPartBlock.core(partPos, partState).equals(CORE)) {
            helper.fail("The part resolves the wrong core"); return;
        }
        BlockEntity part = helper.getLevel().getBlockEntity(helper.absolutePos(partPos));
        if (!(part instanceof AnnihilatorPartEntity proxy)) { helper.fail("The port part has no proxy entity"); return; }
        if (proxy.getFluidCore() != core) { helper.fail("The proxy does not resolve the core's fluid handler"); return; }

        LazyOptional<IItemHandler> coreHandler = core.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.NORTH);
        LazyOptional<IItemHandler> partHandler = proxy.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.NORTH);
        if (!coreHandler.isPresent() || !partHandler.isPresent()
                || coreHandler.orElse(null) != partHandler.orElse(null)) {
            helper.fail("The part does not forward the core's item handler"); return;
        }
        helper.succeed();
    }

    private static AnnihilatorEntity build(GameTestHelper helper, BlockPos core) {
        BlockState state = AnnihilatorRegistration.MACHINE_ANNIHILATOR.get().defaultBlockState()
                .setValue(AnnihilatorBlock.FACING, FACING);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(core), state);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof AnnihilatorEntity annihilator ? annihilator : null;
    }

    private static void expect(GameTestHelper helper, Block block, String path, float hardness, float resistance) {
        if (!BuiltInRegistries.BLOCK.getKey(block).getPath().equals(path)) {
            helper.fail(block + " is not registered as hbm:" + path); return;
        }
        if (block.defaultDestroyTime() != hardness) { helper.fail(path + " hardness is not " + hardness); return; }
        if (block.getExplosionResistance() != resistance) { helper.fail(path + " resistance is not " + resistance); return; }
    }

    private static void expectBlockEntity(GameTestHelper helper, BlockEntityType<?> type, String path) {
        if (!BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type).getPath().equals(path)) {
            helper.fail("The block entity is not registered as hbm:" + path); return;
        }
    }
}
