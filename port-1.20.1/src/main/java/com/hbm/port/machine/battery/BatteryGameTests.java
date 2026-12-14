package com.hbm.port.machine.battery;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.item.battery.ItemBattery;
import com.hbm.port.item.battery.ItemBatteryCreative;
import com.hbm.port.item.battery.ItemBatterySc;
import com.hbm.port.machine.ShortSync;
import java.math.BigInteger;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the battery slice. All expectations are the 1.7.10 values:
 *
 * <ul>
 *   <li>{@code MachineBattery.maxPower}: 1,000,000 / 10,000 / 50,000,000 / 25,000,000,000 /
 *       1,000,000,000,000 HE, charge {@code max/200}, discharge {@code max/600};</li>
 *   <li>modes 0..3, {@code redLow = 0}, {@code redHigh = 2}, priority LOW, comparator
 *       {@code (int)(power/max*15)+1};</li>
 *   <li>socket: capacity and rates from the inserted item, rounded comparator, SC discharge timer
 *       1200..3600 ticks and a clamped 0.1..1 power multiplier;</li>
 *   <li>FEnSU: {@code BigInteger} storage, {@code Long.MAX_VALUE/100} connection speed;</li>
 *   <li>BAT9000: 2,048,000 mB barrel with the original modes, speeds and NBT keys.</li>
 * </ul>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class BatteryGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);
    private static final Direction FACING = Direction.NORTH;

    @GameTest(template = "empty")
    public static void registrationsAndBlockValues(GameTestHelper helper) {
        long[] capacities = {1_000_000L, 10_000L, 50_000_000L, 25_000_000_000L, 1_000_000_000_000L};
        String[] ids = {"machine_battery", "machine_battery_potato", "machine_lithium_battery",
                "machine_schrabidium_battery", "machine_dineutronium_battery"};
        List<net.minecraftforge.registries.RegistryObject<Block>> blocks = BatteryRegistration.batteries();
        for (int i = 0; i < blocks.size(); i++) {
            Block block = blocks.get(i).get();
            if (!BuiltInRegistries.BLOCK.getKey(block).equals(BatteryRegistration.id(ids[i]))) {
                helper.fail("Battery block id is " + BuiltInRegistries.BLOCK.getKey(block)); return;
            }
            if (!(block instanceof BatteryBlock battery) || battery.capacity() != capacities[i]) {
                helper.fail(ids[i] + " does not carry the original capacity " + capacities[i]); return;
            }
            if (block.defaultDestroyTime() != 5.0F || block.getExplosionResistance() != 10.0F) {
                helper.fail(ids[i] + " lost hardness 5 / resistance 10"); return;
            }
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail(ids[i] + " is not in the pickaxe tag"); return;
            }
            if (!(BatteryRegistration.MACHINE_BATTERY_ITEM.get() instanceof BlockItem)
                    || ForgeRegistries.ITEMS.getValue(BatteryRegistration.id(ids[i])) == null) {
                helper.fail(ids[i] + " has no BlockItem"); return;
            }
            if (!block.getLootTable().equals(BatteryRegistration.id("blocks/" + ids[i]))) {
                helper.fail(ids[i] + " does not use its own loot table: " + block.getLootTable()); return;
            }
        }

        String[] multiblocks = {"machine_battery_socket", "machine_battery_redd", "machine_bat9000"};
        List<net.minecraftforge.registries.RegistryObject<Block>> machines = BatteryRegistration.multiblocks();
        for (int i = 0; i < machines.size(); i++) {
            Block block = machines.get(i).get();
            if (!(block instanceof BatteryMultiblockBlock machine)) { helper.fail("Not a multiblock core"); return; }
            if (!BuiltInRegistries.BLOCK.getKey(block).equals(BatteryRegistration.id(multiblocks[i]))) {
                helper.fail("Machine id is " + BuiltInRegistries.BLOCK.getKey(block)); return;
            }
            if (block.defaultDestroyTime() != 5.0F || block.getExplosionResistance() != 10.0F) {
                helper.fail(multiblocks[i] + " lost 5/10"); return;
            }
            if (machine.kind().volume != (i == 0 ? 8 : i == 1 ? 450 : 165)) {
                helper.fail(multiblocks[i] + " has the wrong volume " + machine.kind().volume); return;
            }
        }
        if (!BatteryRegistration.MACHINE_BATTERY_SOCKET.get().defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("The socket is not in the pickaxe tag"); return;
        }
        if (ForgeRegistries.ITEMS.containsKey(BatteryRegistration.id("battery_part"))) {
            helper.fail("The invisible shell got an item of its own"); return;
        }
        if (BatteryRegistration.BATTERY_ENTITY.get() == null || BatteryRegistration.BATTERY_SOCKET_ENTITY.get() == null
                || BatteryRegistration.BATTERY_REDD_ENTITY.get() == null || BatteryRegistration.BATTERY_TANK_ENTITY.get() == null
                || BatteryRegistration.BATTERY_PART_ENTITY.get() == null
                || BatteryRegistration.BATTERY_MENU.get() == null || BatteryRegistration.BATTERY_SOCKET_MENU.get() == null
                || BatteryRegistration.BATTERY_REDD_MENU.get() == null || BatteryRegistration.BATTERY_TANK_MENU.get() == null) {
            helper.fail("A block entity type or menu type is missing"); return;
        }
        if (!BatteryRegistration.MACHINE_BATTERY.get().getDescriptionId().equals("block.hbm.machine_battery")) {
            helper.fail("The battery does not use block.hbm.machine_battery"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void batteryCapacitiesAndIoMatchOriginal(GameTestHelper helper) {
        long[] capacities = {1_000_000L, 10_000L, 50_000_000L, 25_000_000_000L, 1_000_000_000_000L};
        List<net.minecraftforge.registries.RegistryObject<Block>> blocks = BatteryRegistration.batteries();
        for (int i = 0; i < blocks.size(); i++) {
            BlockState state = blocks.get(i).get().defaultBlockState();
            BatteryEntity battery = new BatteryEntity(BlockPos.ZERO, state);
            long max = capacities[i];
            if (battery.getMaxPower() != max) {
                helper.fail("getMaxPower() is " + battery.getMaxPower() + " instead of " + max); return;
            }
            // Default redLow = 0: input only, receiver max/200, no provider.
            if (battery.redLow != 0 || battery.redHigh != 2 || battery.priority != ConnectionPriority.LOW) {
                helper.fail("Default modes/priority differ from the original"); return;
            }
            if (battery.getReceiverSpeed() != max / 200L || battery.getProviderSpeed() != 0L) {
                helper.fail("Input mode speeds are not max/200 and 0"); return;
            }
            battery.setRedLow((short) 1);
            if (battery.getReceiverSpeed() != max / 200L || battery.getProviderSpeed() != max / 600L) {
                helper.fail("Buffer mode is not max/200 + max/600"); return;
            }
            battery.setRedLow((short) 2);
            if (battery.getReceiverSpeed() != 0L || battery.getProviderSpeed() != max / 600L) {
                helper.fail("Output mode is not 0 + max/600"); return;
            }
            battery.setRedLow((short) 3);
            if (battery.getReceiverSpeed() != 0L || battery.getProviderSpeed() != 0L) {
                helper.fail("Mode 3 is not disabled"); return;
            }
        }
        if (BatteryRegistration.MACHINE_BATTERY.get() instanceof BatteryBlock block
                && block.capacity() != 1_000_000L) {
            helper.fail("The plain battery capacity changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void batteryChargesAndDischargesItems(GameTestHelper helper) {
        helper.setBlock(POS, BatteryRegistration.MACHINE_BATTERY_POTATO.get());
        BatteryEntity battery = (BatteryEntity) helper.getBlockEntity(POS);
        if (battery == null) { helper.fail("Missing potato battery block entity"); return; }

        ItemStack potato = new ItemStack(BatteryRegistration.BATTERY_POTATO.get());
        IBatteryItem potatoItem = (IBatteryItem) potato.getItem();
        if (potatoItem.getCharge(potato) != 1_000L || potatoItem.getMaxCharge(potato) != 1_000L
                || potatoItem.getChargeRate(potato) != 0L || potatoItem.getDischargeRate(potato) != 100L) {
            helper.fail("battery_potato is not 1000 / 0 / 100"); return;
        }
        potato.setCount(1);
        battery.setItem(BatteryEntity.SLOT_DISCHARGE, potato);
        battery.tick();
        if (battery.power != 100L || potatoItem.getCharge(potato) != 900L) {
            helper.fail("Discharging a potato gave power=" + battery.power + " charge=" + potatoItem.getCharge(potato)); return;
        }

        // A full input slot must not discharge further: the slot is empty now.
        battery.setItem(BatteryEntity.SLOT_DISCHARGE, ItemStack.EMPTY);
        ItemStack cube = new ItemStack(BatteryRegistration.CUBE_POWER.get());
        ((IBatteryItem) cube.getItem()).setCharge(cube, 0L);
        battery.setItem(BatteryEntity.SLOT_CHARGE, cube);
        battery.tick();
        if (battery.power != 0L || ((IBatteryItem) cube.getItem()).getCharge(cube) != 100L) {
            helper.fail("Charging an item did not move the 100 HE: power=" + battery.power); return;
        }

        // The creative battery forces the buffer full and refuses to be charged.
        battery.setItem(BatteryEntity.SLOT_DISCHARGE, new ItemStack(BatteryRegistration.BATTERY_CREATIVE.get()));
        battery.tick();
        if (battery.power != battery.getMaxPower()) { helper.fail("Creative battery did not fill the buffer"); return; }
        battery.setItem(BatteryEntity.SLOT_DISCHARGE, ItemStack.EMPTY);
        battery.setItem(BatteryEntity.SLOT_CHARGE, new ItemStack(BatteryRegistration.BATTERY_CREATIVE.get()));
        battery.tick();
        if (battery.power != 0L) { helper.fail("The creative battery accepted a charge"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void batteryRedstoneModeComparatorAndPriority(GameTestHelper helper) {
        helper.setBlock(POS, BatteryRegistration.MACHINE_BATTERY.get());
        BatteryEntity battery = (BatteryEntity) helper.getBlockEntity(POS);
        if (battery == null) { helper.fail("Missing battery block entity"); return; }

        if (battery.getRelevantMode() != 0 || battery.getProviderSpeed() != 0L) {
            helper.fail("An unpowered battery is not in input mode"); return;
        }
        helper.setBlock(POS.above(), Blocks.REDSTONE_BLOCK);
        if (battery.getRelevantMode() != 2 || battery.getProviderSpeed() != battery.getMaxPower() / 600L
                || battery.getReceiverSpeed() != 0L) {
            helper.fail("Redstone did not switch the battery to output mode"); return;
        }
        helper.setBlock(POS.above(), Blocks.AIR);
        if (battery.getRelevantMode() != 0) { helper.fail("Removing redstone did not restore input mode"); return; }

        battery.setPower(500_000L);
        if (battery.getComparatorPower() != 8) {
            helper.fail("Half-full comparator is " + battery.getComparatorPower() + " instead of 8"); return;
        }
        battery.setPower(0L);
        if (battery.getComparatorPower() != 0) { helper.fail("Empty battery emits comparator power"); return; }
        battery.setPower(battery.getMaxPower());
        if (battery.getComparatorPower() != 15) { helper.fail("Full battery does not emit 15"); return; }

        battery.setPriority(ConnectionPriority.LOW);
        battery.cyclePriority();
        if (battery.priority != ConnectionPriority.NORMAL) { helper.fail("Priority did not go LOW -> NORMAL"); return; }
        battery.cyclePriority();
        if (battery.priority != ConnectionPriority.HIGH) { helper.fail("Priority did not go NORMAL -> HIGH"); return; }
        battery.cyclePriority();
        if (battery.priority != ConnectionPriority.LOW) { helper.fail("Priority did not wrap HIGH -> LOW"); return; }

        battery.setRedLow((short) 3);
        battery.cycleLow();
        if (battery.redLow != 0) { helper.fail("Low mode did not wrap 3 -> 0"); return; }
        battery.setRedHigh((short) 3);
        battery.cycleHigh();
        if (battery.redHigh != 0) { helper.fail("High mode did not wrap 3 -> 0"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void batteryMenuKeepsOriginalLayout(GameTestHelper helper) {
        BatteryEntity battery = new BatteryEntity(BlockPos.ZERO,
                BatteryRegistration.MACHINE_BATTERY.get().defaultBlockState());
        BatteryMenu menu = new BatteryMenu(0, helper.makeMockPlayer().getInventory(), battery, battery.data());
        if (menu.slots.size() != 38) { helper.fail("Battery menu has " + menu.slots.size() + " slots"); return; }
        if (menu.getSlot(0).x != 26 || menu.getSlot(0).y != 17 || menu.getSlot(1).x != 26 || menu.getSlot(1).y != 53) {
            helper.fail("Battery slots are not at (26,17) and (26,53)"); return;
        }
        if (!(battery.getDisplayName().getContents() instanceof TranslatableContents title)
                || !title.getKey().equals("container.hbm.battery")) {
            helper.fail("Battery title is " + battery.getDisplayName()); return;
        }
        battery.setRedLow((short) 0);
        battery.setRedHigh((short) 1);
        battery.setPriority(ConnectionPriority.LOW);
        if (!menu.clickMenuButton(helper.makeMockPlayer(), 0) || battery.redLow != 1) {
            helper.fail("Menu button 0 did not cycle the low mode"); return;
        }
        if (!menu.clickMenuButton(helper.makeMockPlayer(), 1) || battery.redHigh != 2) {
            helper.fail("Menu button 1 did not cycle the high mode"); return;
        }
        if (!menu.clickMenuButton(helper.makeMockPlayer(), 2) || battery.priority != ConnectionPriority.NORMAL) {
            helper.fail("Menu button 2 did not cycle the priority"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void batterySavesAndLoadsOriginalKeys(GameTestHelper helper) {
        BatteryEntity battery = new BatteryEntity(BlockPos.ZERO,
                BatteryRegistration.MACHINE_BATTERY.get().defaultBlockState());
        battery.setPower(1_234_567L);
        battery.setRedLow((short) 1);
        battery.setRedHigh((short) 3);
        battery.setPriority(ConnectionPriority.HIGH);
        battery.lastRedstone = 7;
        battery.setItem(BatteryEntity.SLOT_DISCHARGE, new ItemStack(BatteryRegistration.BATTERY_POTATO.get()));

        CompoundTag saved = battery.saveWithFullMetadata();
        if (saved.getLong("power") != 1_234_567L || saved.getShort("redLow") != 1
                || saved.getShort("redHigh") != 3 || saved.getByte("lastRedstone") != 7
                || saved.getByte("priority") != ConnectionPriority.HIGH.ordinal()) {
            helper.fail("Battery NBT does not use power/redLow/redHigh/lastRedstone/priority"); return;
        }
        BatteryEntity loaded = new BatteryEntity(BlockPos.ZERO,
                BatteryRegistration.MACHINE_BATTERY.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.getPower() != 1_234_567L || loaded.redLow != 1 || loaded.redHigh != 3
                || loaded.priority != ConnectionPriority.HIGH || loaded.lastRedstone != 7
                || !(loaded.getItem(BatteryEntity.SLOT_DISCHARGE).getItem() instanceof ItemBattery)) {
            helper.fail("Battery state did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void socketTakesCapacityAndRatesFromBattery(GameTestHelper helper) {
        BatterySocketEntity socket = new BatterySocketEntity(BlockPos.ZERO,
                BatteryRegistration.MACHINE_BATTERY_SOCKET.get().defaultBlockState());
        if (socket.getPower() != 0L || socket.getMaxPower() != 0L || socket.getProviderSpeed() != 0L) {
            helper.fail("An empty socket has power"); return;
        }

        ItemStack cube = new ItemStack(BatteryRegistration.CUBE_POWER.get());
        ((IBatteryItem) cube.getItem()).setCharge(cube, 1_000_000_000_000_000_000L);
        socket.setItem(BatterySocketEntity.SLOT_BATTERY, cube);
        if (socket.getMaxPower() != 1_000_000_000_000_000_000L
                || socket.getPower() != 1_000_000_000_000_000_000L
                || socket.getReceiverSpeed() != 1_000_000_000_000_000L
                || socket.getProviderSpeed() != 0L) {
            helper.fail("Socket does not use cube_power capacity / charge rate / input mode"); return;
        }
        socket.setRedLow((short) 2);
        if (socket.getProviderSpeed() != 1_000_000_000_000_000L || socket.getReceiverSpeed() != 0L) {
            helper.fail("Socket output mode does not use the discharge rate"); return;
        }
        socket.setPower(50L);
        if (((IBatteryItem) cube.getItem()).getCharge(cube) != 50L) {
            helper.fail("Socket setPower did not write the item charge"); return;
        }

        ItemStack potato = new ItemStack(BatteryRegistration.BATTERY_POTATO.get());
        socket.setItem(BatterySocketEntity.SLOT_BATTERY, potato);
        if (socket.getMaxPower() != 1_000L || socket.getProviderSpeed() != 100L
                || socket.getReceiverSpeed() != 0L) {
            helper.fail("Potato socket is not 1000 HE / 100 discharge / 0 charge"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void socketScBatteryDrivesTheDischargeTimer(GameTestHelper helper) {
        helper.setBlock(POS, BatteryRegistration.MACHINE_BATTERY_SOCKET.get());
        BatterySocketEntity socket = (BatterySocketEntity) helper.getBlockEntity(POS);
        if (socket == null) { helper.fail("Missing socket block entity"); return; }
        socket.setItem(BatterySocketEntity.SLOT_BATTERY, new ItemStack(BatteryRegistration.BATTERY_SC_PO210.get()));
        if (!socket.hasSCLoaded()) { helper.fail("A po210 battery is not detected as a self-charging battery"); return; }
        if (socket.getMaxPower() != 1_250L) { helper.fail("po210 capacity is not 1250"); return; }

        socket.tick();
        if (socket.damageTimer != 1 || socket.damageTarget < 1200 || socket.damageTarget >= 3600) {
            helper.fail("Discharge timer is " + socket.damageTimer + "/" + socket.damageTarget); return;
        }
        if (socket.scPowerMult < 0.1D || socket.scPowerMult > 1D) {
            helper.fail("Power multiplier left 0.1..1: " + socket.scPowerMult); return;
        }
        long power = socket.getPower();
        if (power < 125L || power > 1_250L) { helper.fail("SC socket power is " + power); return; }

        socket.setItem(BatterySocketEntity.SLOT_BATTERY, new ItemStack(BatteryRegistration.BATTERY_SC_EMPTY.get()));
        if (socket.hasSCLoaded()) { helper.fail("The empty self-charging battery counts as loaded"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void socketSavesAndLoadsOriginalKeys(GameTestHelper helper) {
        BatterySocketEntity socket = new BatterySocketEntity(BlockPos.ZERO,
                BatteryRegistration.MACHINE_BATTERY_SOCKET.get().defaultBlockState());
        socket.setRedLow((short) 1);
        socket.setRedHigh((short) 3);
        socket.setPriority(ConnectionPriority.HIGH);
        socket.damageTimer = 42;
        socket.damageTarget = 999;
        socket.scPowerMult = 0.55D;
        socket.setItem(BatterySocketEntity.SLOT_BATTERY, new ItemStack(BatteryRegistration.BATTERY_SC_CO60.get()));

        CompoundTag saved = socket.saveWithFullMetadata();
        if (saved.getShort("redLow") != 1 || saved.getShort("redHigh") != 3
                || saved.getByte("priority") != ConnectionPriority.HIGH.ordinal()
                || saved.getInt("damageTimer") != 42 || saved.getInt("damageTarget") != 999
                || saved.getDouble("scPowerMult") != 0.55D) {
            helper.fail("Socket NBT keys differ from the original"); return;
        }
        BatterySocketEntity loaded = new BatterySocketEntity(BlockPos.ZERO,
                BatteryRegistration.MACHINE_BATTERY_SOCKET.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.redLow != 1 || loaded.redHigh != 3 || loaded.priority != ConnectionPriority.HIGH
                || loaded.damageTimer != 42 || loaded.damageTarget != 999 || loaded.scPowerMult != 0.55D
                || !(loaded.getItem(BatterySocketEntity.SLOT_BATTERY).getItem() instanceof ItemBatterySc)) {
            helper.fail("Socket state did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void reddStoresBigIntegerAtOriginalSpeed(GameTestHelper helper) {
        BatteryReddEntity redd = new BatteryReddEntity(BlockPos.ZERO,
                BatteryRegistration.MACHINE_BATTERY_REDD.get().defaultBlockState());
        long max = Long.MAX_VALUE / 100L;
        if (redd.getMaxPower() != max) { helper.fail("FEnSU max power is " + redd.getMaxPower()); return; }
        if (redd.getProviderSpeed() != 0L || redd.getReceiverSpeed() != max) {
            helper.fail("FEnSU input mode is not receive-only at max"); return;
        }
        redd.setRedLow((short) 2);
        if (redd.getProviderSpeed() != max || redd.getReceiverSpeed() != 0L) {
            helper.fail("FEnSU output mode is not send-only at max"); return;
        }

        if (redd.transferPower(1_000_000_000_000_000_000L) != 0L) {
            helper.fail("FEnSU transferPower did not consume the whole amount"); return;
        }
        if (!redd.power.equals(BigInteger.valueOf(1_000_000_000_000_000_000L))) {
            helper.fail("FEnSU stored " + redd.power); return;
        }
        if (redd.getPower() != max / 2L) { helper.fail("FEnSU provision is not clamped to max/2"); return; }
        redd.usePower(5L);
        if (!redd.power.equals(BigInteger.valueOf(999_999_999_999_999_995L))) {
            helper.fail("FEnSU usePower changed the amount incorrectly: " + redd.power); return;
        }

        redd.power = BigInteger.TEN.pow(25);
        redd.setRedLow((short) 0);
        CompoundTag saved = redd.saveWithFullMetadata();
        if (!new BigInteger(saved.getByteArray("power")).equals(BigInteger.TEN.pow(25))) {
            helper.fail("FEnSU NBT is not the original power byte array"); return;
        }
        BatteryReddEntity loaded = new BatteryReddEntity(BlockPos.ZERO,
                BatteryRegistration.MACHINE_BATTERY_REDD.get().defaultBlockState());
        loaded.load(saved);
        if (!loaded.power.equals(BigInteger.TEN.pow(25))) { helper.fail("FEnSU power did not survive save"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tankKeepsBarrelContractAndCapacity(GameTestHelper helper) {
        BatteryTankEntity tank = new BatteryTankEntity(BlockPos.ZERO,
                BatteryRegistration.MACHINE_BAT9000.get().defaultBlockState());
        if (tank.tank.getMaxFill() != 2_048_000 || tank.getMode() != BatteryTankEntity.MODE_RECEIVE) {
            helper.fail("BAT9000 capacity or default mode is wrong"); return;
        }
        tank.setTankType(HbmFluids.FLUE);
        if (tank.getDemand(HbmFluids.FLUE, 0) != 2_048_000 || tank.getFluidAvailable(HbmFluids.FLUE, 0) != 0
                || tank.getReceiverSpeed(HbmFluids.FLUE, 0) != 1_000_000_000L
                || tank.getProviderSpeed(HbmFluids.FLUE, 0) != 0L) {
            helper.fail("BAT9000 mode 0 is not receive-only"); return;
        }
        tank.tank.setFill(1_000_000);
        tank.setMode(BatteryTankEntity.MODE_SEND);
        if (tank.getDemand(HbmFluids.FLUE, 0) != 0 || tank.getFluidAvailable(HbmFluids.FLUE, 0) != 1_000_000
                || tank.getProviderSpeed(HbmFluids.FLUE, 0) != 1_000_000_000L
                || tank.getReceiverSpeed(HbmFluids.FLUE, 0) != 0L) {
            helper.fail("BAT9000 mode 2 is not send-only"); return;
        }
        tank.setMode(BatteryTankEntity.MODE_BOTH);
        if (tank.getFluidPriority() != ConnectionPriority.LOW) { helper.fail("Mode 1 is not LOW priority"); return; }

        tank.setMode(BatteryTankEntity.MODE_SEND);
        CompoundTag saved = tank.saveWithFullMetadata();
        if (saved.getShort("mode") != 2 || saved.getInt("tank") != 1_000_000
                || saved.getInt("tank_max") != 2_048_000 || saved.getInt("tank_type") != HbmFluids.FLUE.getId()
                || saved.getShort("tank_p") != 0) {
            helper.fail("BAT9000 NBT does not use mode/tank/tank_max/tank_type/tank_p"); return;
        }
        BatteryTankEntity loaded = new BatteryTankEntity(BlockPos.ZERO,
                BatteryRegistration.MACHINE_BAT9000.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.getMode() != 2 || loaded.tank.getTankType() != HbmFluids.FLUE
                || loaded.tank.getFill() != 1_000_000 || loaded.tank.getMaxFill() != 2_048_000) {
            helper.fail("BAT9000 tank did not survive save and reload"); return;
        }
        if (loaded.getComparatorPower() != 8) {
            helper.fail("BAT9000 comparator at ~49% is " + loaded.getComparatorPower()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void multiblockLayoutsMatchOriginalDimensions(GameTestHelper helper) {
        BlockPos core = new BlockPos(10, 5, 10);
        for (BatteryLayout.Kind kind : BatteryLayout.Kind.values()) {
            List<BlockPos> cells = BatteryLayout.cells(kind, core, FACING);
            Set<BlockPos> unique = new HashSet<>(cells);
            if (cells.size() != kind.volume || unique.size() != kind.volume) {
                helper.fail(kind + " has " + cells.size() + " cells (" + unique.size() + " unique) instead of " + kind.volume); return;
            }
            if (!cells.contains(core)) { helper.fail(kind + " does not contain its core"); return; }
            if (BatteryLayout.ports(kind, core, FACING).size() != (kind == BatteryLayout.Kind.SOCKET ? 4
                    : kind == BatteryLayout.Kind.REDD ? 6 : 8)) {
                helper.fail(kind + " has the wrong port count"); return;
            }
        }
        if (!BatteryLayout.coreFromAnchor(BatteryLayout.Kind.SOCKET, core, FACING).equals(core)
                || !BatteryLayout.coreFromAnchor(BatteryLayout.Kind.REDD, core, FACING).equals(core.relative(FACING.getOpposite(), 2))
                || !BatteryLayout.coreFromAnchor(BatteryLayout.Kind.TANK, core, FACING).equals(core.relative(FACING.getOpposite(), 2))) {
            helper.fail("coreFromAnchor does not apply the original offset"); return;
        }

        List<BlockPos> south = BatteryLayout.cells(BatteryLayout.Kind.REDD, core, Direction.SOUTH);
        List<BlockPos> north = BatteryLayout.cells(BatteryLayout.Kind.REDD, core, Direction.NORTH);
        for (int i = 0; i < south.size(); i++) {
            BlockPos expected = core.offset(core.getX() - south.get(i).getX(), south.get(i).getY() - core.getY(),
                    core.getZ() - south.get(i).getZ());
            if (!north.get(i).equals(expected)) { helper.fail("North/south rotation of the FEnSU is not mirrored"); return; }
        }

        List<BlockPos> ports = BatteryLayout.ports(BatteryLayout.Kind.TANK, core, FACING);
        for (BlockPos port : ports) {
            if (!BatteryLayout.cells(BatteryLayout.Kind.TANK, core, FACING).contains(port)) {
                helper.fail("A BAT9000 port is outside the volume: " + port); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void socketMultiblockBuildsAndDismantles(GameTestHelper helper) {
        Direction facing = Direction.NORTH;
        BlockPos core = POS;
        BlockPos absolute = helper.absolutePos(core);
        helper.getLevel().setBlock(absolute, BatteryRegistration.MACHINE_BATTERY_SOCKET.get()
                .defaultBlockState().setValue(BatteryMultiblockBlock.FACING, facing), 3);
        if (!BatteryLayout.canPlace(helper.getLevel(), BatteryLayout.Kind.SOCKET, absolute, absolute, facing)) {
            helper.fail("The empty template should have room for the 2x2x2 socket"); return;
        }
        BatteryMultiblocks.createParts(helper.getLevel(), BatteryLayout.Kind.SOCKET, absolute, facing);

        int parts = 0;
        for (BlockPos cell : BatteryLayout.cells(BatteryLayout.Kind.SOCKET, absolute, facing)) {
            BlockState state = helper.getLevel().getBlockState(cell);
            if (cell.equals(absolute)) {
                if (!(state.getBlock() instanceof BatterySocketBlock)) { helper.fail("Core block is missing"); return; }
            } else if (state.getBlock() instanceof BatteryPartBlock partBlock) {
                if (!BatteryPartBlock.core(cell, state).equals(absolute)) {
                    helper.fail("A shell cell points at the wrong core"); return;
                }
                parts++;
            } else {
                helper.fail("Missing shell cell " + cell + " (" + state + ")"); return;
            }
        }
        if (parts != 7) { helper.fail("The socket shell has " + parts + " cells instead of 7"); return; }

        helper.getLevel().destroyBlock(absolute, false);
        for (BlockPos cell : BatteryLayout.cells(BatteryLayout.Kind.SOCKET, absolute, facing)) {
            if (!helper.getLevel().getBlockState(cell).isAir()) {
                helper.fail("Breaking the core left " + helper.getLevel().getBlockState(cell) + " at " + cell); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void socketRecipesExistWithResolvableIngredients(GameTestHelper helper) {
        String[] ids = {"machine_battery_socket_from_polymer_plate", "machine_battery_socket_from_steel_plate"};
        for (String id : ids) {
            ResourceLocation key = BatteryRegistration.id(id);
            Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(key).orElse(null);
            if (!(recipe instanceof CraftingRecipe)) { helper.fail("Missing socket recipe " + key); return; }
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            if (result.getItem() != BatteryRegistration.MACHINE_BATTERY_SOCKET_ITEM.get() || result.getCount() != 1) {
                helper.fail("Recipe " + id + " returns " + result); return;
            }
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (ingredient.isEmpty()) continue;
                if (ingredient.getItems().length == 0) { helper.fail("Unresolved ingredient in " + id); return; }
            }
        }
        // The original 3x3 pattern is still craftable in a real grid.
        CraftingRecipe recipe = (CraftingRecipe) helper.getLevel().getRecipeManager()
                .byKey(BatteryRegistration.id("machine_battery_socket_from_polymer_plate")).orElseThrow();
        TransientCraftingContainer grid = new TransientCraftingContainer(new net.minecraft.world.inventory.AbstractContainerMenu(
                null, -1) {
            @Override public boolean stillValid(net.minecraft.world.entity.player.Player p) { return true; }
            @Override public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int index) { return ItemStack.EMPTY; }
        }, 3, 3);
        // "I I" / "I I" / "IRI": polymer plates around the coil in the bottom middle.
        int[] polymerSlots = {0, 2, 3, 5, 6, 8};
        ItemStack plate = new ItemStack(com.hbm.port.material.Components.PLATE_POLYMER.get());
        for (int slot : polymerSlots) grid.setItem(slot, plate.copy());
        grid.setItem(7, new ItemStack(com.hbm.port.material.parts.PartsRegistration.item("coil_copper")));
        if (!recipe.matches(grid, helper.getLevel())) { helper.fail("The polymer socket pattern does not match"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void batteryItemsCarryOriginalValues(GameTestHelper helper) {
        ItemBattery potato = (ItemBattery) BatteryRegistration.BATTERY_POTATO.get();
        if (potato.maxCharge() != 1_000L) { helper.fail("battery_potato is not 1000 HE"); return; }
        ItemBattery cube = (ItemBattery) BatteryRegistration.CUBE_POWER.get();
        ItemStack cubeStack = new ItemStack(cube);
        if (!(cubeStack.getItem() instanceof IBatteryItem battery) || battery.getMaxCharge(cubeStack) != 1_000_000_000_000_000_000L
                || battery.getChargeRate(cubeStack) != 1_000_000_000_000_000L
                || battery.getDischargeRate(cubeStack) != 1_000_000_000_000_000L) {
            helper.fail("cube_power is not 1e18 / 1e15 / 1e15"); return;
        }
        if (!(BatteryRegistration.BATTERY_CREATIVE.get() instanceof ItemBatteryCreative creative)) {
            helper.fail("battery_creative is not the creative battery"); return;
        }
        ItemStack creativeStack = new ItemStack(creative);
        if (creative.getMaxCharge(creativeStack) != Long.MAX_VALUE
                || creative.getChargeRate(creativeStack) != Long.MAX_VALUE / 100L
                || creative.getCharge(creativeStack) != Long.MAX_VALUE / 2L) {
            helper.fail("The creative battery values changed"); return;
        }

        long[] sc = {0L, 150L, 200L, 500L, 750L, 1_000L, 1_250L, 1_500L, 2_000L, 2_500L};
        List<net.minecraftforge.registries.RegistryObject<net.minecraft.world.item.Item>> items = BatteryRegistration.scItems();
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = new ItemStack(items.get(i).get());
            if (!(stack.getItem() instanceof ItemBatterySc cell) || cell.power() != sc[i]
                    || cell.getMaxCharge(stack) != sc[i] || cell.getDischargeRate(stack) != sc[i]
                    || cell.getChargeRate(stack) != 0L) {
                helper.fail("Self-charging battery " + i + " does not carry " + sc[i] + " HE"); return;
            }
            if (cell.empty() != (i == 0)) { helper.fail("Self-charging battery " + i + " has the wrong empty flag"); return; }
        }

        ItemStack fresh = new ItemStack(BatteryRegistration.BATTERY_POTATO.get());
        if (((IBatteryItem) fresh.getItem()).getCharge(fresh) != 1_000L) {
            helper.fail("A fresh battery does not start full"); return;
        }
        ItemStack empty = IBatteryItem.emptyBattery(fresh);
        if (empty.isEmpty() || ((IBatteryItem) empty.getItem()).getCharge(empty) != 0L) {
            helper.fail("emptyBattery did not produce an empty copy"); return;
        }
        if (BatterySync.join(ShortSync.low(1234), ShortSync.high(1234), 0, 0) != 1234L) {
            helper.fail("The 16-bit word sync helper is broken"); return;
        }
        helper.succeed();
    }
}
