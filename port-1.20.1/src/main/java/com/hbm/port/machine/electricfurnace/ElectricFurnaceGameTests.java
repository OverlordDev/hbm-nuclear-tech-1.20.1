package com.hbm.port.machine.electricfurnace;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.energy.PowerNet;
import com.hbm.port.machine.ShortSync;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ElectricFurnaceGameTests {
    private static final BlockPos ANCHOR = new BlockPos(1, 1, 1);

    private static final class FakeProvider implements IEnergyProvider {
        long power;
        final long max;
        FakeProvider(long power, long max) { this.power = power; this.max = max; }
        @Override public long getPower() { return power; }
        @Override public void setPower(long power) { this.power = power; }
        @Override public long getMaxPower() { return max; }
        @Override public boolean isLoaded() { return true; }
    }

    @GameTest(template = "empty")
    public static void receiverInterfaceValues(GameTestHelper helper) {
        helper.setBlock(ANCHOR, ElectricFurnaceRegistration.ELECTRIC_FURNACE.get());
        ElectricFurnaceEntity furnace = (ElectricFurnaceEntity) helper.getBlockEntity(ANCHOR);
        if (furnace == null) { helper.fail("Missing electric furnace block entity"); return; }
        if (furnace.getMaxPower() != 100_000L || furnace.getPower() != 0L) { helper.fail("Power capacity or initial power is wrong"); return; }
        if (furnace.getReceiverSpeed() != 100_000L) { helper.fail("Receiver speed is not maxPower"); return; }
        if (furnace.getPriority() != IEnergyReceiver.ConnectionPriority.NORMAL) { helper.fail("Receiver priority is not NORMAL"); return; }
        if (!furnace.isLoaded()) { helper.fail("Placed furnace reports itself unloaded"); return; }
        if (furnace.transferPower(150_000L) != 50_000L || furnace.getPower() != 100_000L) { helper.fail("transferPower did not clamp at maxPower"); return; }
        if (furnace.transferPower(1L) != 1L) { helper.fail("Full receiver accepted power"); return; }
        furnace.setPower(0L);
        furnace.setRemoved();
        if (furnace.isLoaded()) { helper.fail("Removed furnace still reports itself loaded"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void powerNetChargesFurnace(GameTestHelper helper) {
        helper.setBlock(ANCHOR, ElectricFurnaceRegistration.ELECTRIC_FURNACE.get());
        ElectricFurnaceEntity furnace = (ElectricFurnaceEntity) helper.getBlockEntity(ANCHOR);
        if (furnace == null) { helper.fail("Missing electric furnace block entity"); return; }
        furnace.setItem(ElectricFurnaceEntity.SLOT_INPUT, new ItemStack(Items.IRON_ORE));

        PowerNet net = new PowerNet();
        FakeProvider provider = new FakeProvider(10_000L, 100_000L);
        net.addProvider(provider);
        net.addReceiver(furnace);
        net.update();
        if (furnace.getPower() != 10_000L || provider.power != 0L) { helper.fail("PowerNet did not fill the furnace from the provider"); return; }
        if (net.receiverCount() != 1 || net.energyTracker != 10_000L) { helper.fail("PowerNet bookkeeping is wrong"); return; }

        tick(helper, furnace);
        if (furnace.getPower() != 9_950L || furnace.progress() != 1) { helper.fail("Furnace did not consume 50 HE after the network transfer"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void smeltsIn100TicksAt50PerTick(GameTestHelper helper) {
        helper.setBlock(ANCHOR, ElectricFurnaceRegistration.ELECTRIC_FURNACE.get());
        ElectricFurnaceEntity furnace = (ElectricFurnaceEntity) helper.getBlockEntity(ANCHOR);
        if (furnace == null) { helper.fail("Missing electric furnace block entity"); return; }
        furnace.setPower(10_000L);
        furnace.setItem(ElectricFurnaceEntity.SLOT_INPUT, new ItemStack(Items.IRON_ORE));

        for (int i = 0; i < 99; i++) tick(helper, furnace);
        if (furnace.progress() != 99) { helper.fail("Progress after 99 ticks is " + furnace.progress()); return; }
        if (!furnace.getItem(ElectricFurnaceEntity.SLOT_OUTPUT).isEmpty()) { helper.fail("Output appeared before 100 ticks"); return; }
        if (furnace.getPower() != 5_050L) { helper.fail("Power after 99 ticks is " + furnace.getPower() + " instead of 5050"); return; }

        tick(helper, furnace);
        ItemStack output = furnace.getItem(ElectricFurnaceEntity.SLOT_OUTPUT);
        if (!output.is(Items.IRON_INGOT) || output.getCount() != 1 || furnace.progress() != 0) { helper.fail("100 ticks did not produce one vanilla iron ingot"); return; }
        if (!furnace.getItem(ElectricFurnaceEntity.SLOT_INPUT).isEmpty() || furnace.getPower() != 5_000L) { helper.fail("Input consumption or power per tick is wrong"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void twentyTickCooldownAfterPowerLoss(GameTestHelper helper) {
        helper.setBlock(ANCHOR, ElectricFurnaceRegistration.ELECTRIC_FURNACE.get());
        ElectricFurnaceEntity furnace = (ElectricFurnaceEntity) helper.getBlockEntity(ANCHOR);
        if (furnace == null) { helper.fail("Missing electric furnace block entity"); return; }
        furnace.setPower(10_000L);
        furnace.setItem(ElectricFurnaceEntity.SLOT_INPUT, new ItemStack(Items.IRON_ORE));
        for (int i = 0; i < 5; i++) tick(helper, furnace);
        if (furnace.progress() != 5) { helper.fail("Setup did not reach progress 5"); return; }

        furnace.setPower(0L);
        tick(helper, furnace);
        if (furnace.progress() != 0 || furnace.cooldown() != 20) { helper.fail("Power loss did not set the 20-tick cooldown"); return; }

        furnace.setPower(10_000L);
        for (int i = 0; i < 19; i++) tick(helper, furnace);
        if (furnace.progress() != 0 || furnace.getPower() != 10_000L) { helper.fail("Furnace resumed before the cooldown expired"); return; }
        tick(helper, furnace);
        if (furnace.progress() != 1 || furnace.getPower() != 9_950L) { helper.fail("Furnace did not resume exactly on the 20th tick"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void outputBlockingStopsProcessing(GameTestHelper helper) {
        helper.setBlock(ANCHOR, ElectricFurnaceRegistration.ELECTRIC_FURNACE.get());
        ElectricFurnaceEntity furnace = (ElectricFurnaceEntity) helper.getBlockEntity(ANCHOR);
        if (furnace == null) { helper.fail("Missing electric furnace block entity"); return; }
        furnace.setPower(10_000L);
        furnace.setItem(ElectricFurnaceEntity.SLOT_INPUT, new ItemStack(Items.IRON_ORE, 2));
        furnace.setItem(ElectricFurnaceEntity.SLOT_OUTPUT, new ItemStack(Items.DIRT));

        for (int i = 0; i < 10; i++) tick(helper, furnace);
        if (furnace.progress() != 0 || furnace.getPower() != 10_000L) { helper.fail("Furnace processed with an incompatible output item"); return; }
        if (!furnace.getItem(ElectricFurnaceEntity.SLOT_OUTPUT).is(Items.DIRT)) { helper.fail("Incompatible output item was modified"); return; }

        furnace.setItem(ElectricFurnaceEntity.SLOT_OUTPUT, new ItemStack(Items.IRON_INGOT, 63));
        tick(helper, furnace);
        if (furnace.progress() != 1) { helper.fail("Furnace refused a smeltable result in a non-full output stack"); return; }

        furnace.setItem(ElectricFurnaceEntity.SLOT_OUTPUT, new ItemStack(Items.IRON_INGOT, 64));
        for (int i = 0; i < 5; i++) tick(helper, furnace);
        if (furnace.progress() != 0 || furnace.getPower() != 9_950L) { helper.fail("Furnace processed into a full output stack"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void saveAndLoadKeepsPowerAndProgress(GameTestHelper helper) {
        helper.setBlock(ANCHOR, ElectricFurnaceRegistration.ELECTRIC_FURNACE.get());
        ElectricFurnaceEntity furnace = (ElectricFurnaceEntity) helper.getBlockEntity(ANCHOR);
        if (furnace == null) { helper.fail("Missing electric furnace block entity"); return; }
        furnace.setPower(12_345L);
        furnace.setItem(ElectricFurnaceEntity.SLOT_INPUT, new ItemStack(Items.IRON_ORE, 2));
        for (int i = 0; i < 3; i++) tick(helper, furnace);

        CompoundTag tag = furnace.saveWithFullMetadata();
        ElectricFurnaceEntity restored = new ElectricFurnaceEntity(helper.absolutePos(ANCHOR), helper.getLevel().getBlockState(helper.absolutePos(ANCHOR)));
        restored.load(tag);
        if (restored.getPower() != 12_195L || restored.progress() != 3) { helper.fail("Power or progress did not survive save and reload"); return; }
        if (!restored.getItem(ElectricFurnaceEntity.SLOT_INPUT).is(Items.IRON_ORE) || restored.getItem(ElectricFurnaceEntity.SLOT_INPUT).getCount() != 2) {
            helper.fail("Input stack did not survive save and reload");
            return;
        }

        furnace.setPower(0L);
        tick(helper, furnace);
        if (furnace.cooldown() != 20) { helper.fail("Cooldown was not set for the runtime check"); return; }
        CompoundTag cooled = furnace.saveWithFullMetadata();
        ElectricFurnaceEntity restoredCooled = new ElectricFurnaceEntity(helper.absolutePos(ANCHOR), helper.getLevel().getBlockState(helper.absolutePos(ANCHOR)));
        restoredCooled.load(cooled);
        if (restoredCooled.cooldown() != 0) { helper.fail("Cooldown is runtime-only and must not be saved"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuKeepsOriginalSlotsAndShortSyncData(GameTestHelper helper) {
        helper.setBlock(ANCHOR, ElectricFurnaceRegistration.ELECTRIC_FURNACE.get());
        ElectricFurnaceEntity furnace = (ElectricFurnaceEntity) helper.getBlockEntity(ANCHOR);
        if (furnace == null) { helper.fail("Missing electric furnace block entity"); return; }
        furnace.setPower(100_000L);
        furnace.setItem(ElectricFurnaceEntity.SLOT_INPUT, new ItemStack(Items.IRON_ORE));
        for (int i = 0; i < 7; i++) tick(helper, furnace);

        Player player = helper.makeMockPlayer();
        ElectricFurnaceMenu menu = new ElectricFurnaceMenu(0, player.getInventory(), furnace, furnace.data());
        if (menu.slots.size() != 40) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 40"); return; }
        int[][] expected = {{152, 54}, {20, 35}, {80, 35}, {111, 34}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.getSlot(i).x != expected[i][0] || menu.getSlot(i).y != expected[i][1]) { helper.fail("Machine slot " + i + " is at the wrong position"); return; }
        }
        if (menu.getSlot(4).x != 8 || menu.getSlot(4).y != 104 || menu.getSlot(13).y != 122 || menu.getSlot(22).y != 140 || menu.getSlot(31).y != 162) {
            helper.fail("Player inventory slots are misplaced");
            return;
        }
        if (menu.getSlot(0).mayPlace(new ItemStack(Items.COAL)) || menu.getSlot(3).mayPlace(new ItemStack(Items.COAL))) { helper.fail("Battery or upgrade slot accepted an item"); return; }
        if (menu.getSlot(2).mayPlace(new ItemStack(Items.IRON_INGOT))) { helper.fail("Output slot accepted an item"); return; }
        if (!menu.getSlot(1).mayPlace(new ItemStack(Items.DIRT))) { helper.fail("Input slot stopped behaving like the original plain Slot"); return; }

        long power = 99_650L;
        if (menu.power() != power) { helper.fail("Menu power is " + menu.power()); return; }
        if (menu.rawData(0) != ShortSync.low((int) power) || menu.rawData(1) != ShortSync.high((int) power)) { helper.fail("ShortSync words are wrong"); return; }
        if (ShortSync.join(menu.rawData(0), menu.rawData(1)) != power) { helper.fail("ShortSync join did not restore power"); return; }
        if (menu.progress() != 7 || menu.maxProgress() != 100 || menu.consumption() != 50 || menu.maxPower() != 100_000L) { helper.fail("Menu progress or energy values are wrong"); return; }
        if (!menu.lit()) { helper.fail("Menu LIT data is false while processing"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void litStateFollowsWorkingState(GameTestHelper helper) {
        helper.setBlock(ANCHOR, ElectricFurnaceRegistration.ELECTRIC_FURNACE.get());
        ElectricFurnaceEntity furnace = (ElectricFurnaceEntity) helper.getBlockEntity(ANCHOR);
        if (furnace == null) { helper.fail("Missing electric furnace block entity"); return; }
        if (lit(helper)) { helper.fail("Idle furnace is lit"); return; }

        furnace.setPower(10_000L);
        furnace.setItem(ElectricFurnaceEntity.SLOT_INPUT, new ItemStack(Items.IRON_ORE));
        tick(helper, furnace);
        if (!lit(helper) || furnace.progress() != 1) { helper.fail("LIT did not turn on while processing"); return; }

        for (int i = 0; i < 99; i++) tick(helper, furnace);
        if (lit(helper) || furnace.progress() != 0 || !furnace.getItem(ElectricFurnaceEntity.SLOT_OUTPUT).is(Items.IRON_INGOT)) {
            helper.fail("LIT did not turn off when the input ran out");
            return;
        }

        furnace.setItem(ElectricFurnaceEntity.SLOT_INPUT, new ItemStack(Items.IRON_ORE));
        tick(helper, furnace);
        if (!lit(helper)) { helper.fail("LIT did not turn back on with a new input"); return; }
        furnace.setItem(ElectricFurnaceEntity.SLOT_INPUT, ItemStack.EMPTY);
        tick(helper, furnace);
        if (lit(helper) || furnace.progress() != 0) { helper.fail("LIT stayed on without an input"); return; }

        furnace.setPower(50L);
        furnace.setItem(ElectricFurnaceEntity.SLOT_INPUT, new ItemStack(Items.IRON_ORE));
        tick(helper, furnace);
        if (furnace.getPower() != 0L || furnace.progress() != 1 || !lit(helper)) { helper.fail("Last 50 HE tick was not consumed"); return; }
        tick(helper, furnace);
        if (furnace.progress() != 0 || furnace.cooldown() != 20 || lit(helper)) { helper.fail("LIT stayed on after power loss"); return; }
        helper.succeed();
    }

    private static void tick(GameTestHelper helper, ElectricFurnaceEntity furnace) {
        BlockPos pos = helper.absolutePos(ANCHOR);
        ElectricFurnaceEntity.serverTick(helper.getLevel(), pos, helper.getLevel().getBlockState(pos), furnace);
    }

    private static boolean lit(GameTestHelper helper) {
        return helper.getLevel().getBlockState(helper.absolutePos(ANCHOR)).getValue(ElectricFurnaceBlock.LIT);
    }
}
