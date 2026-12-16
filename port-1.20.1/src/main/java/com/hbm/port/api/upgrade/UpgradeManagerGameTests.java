package com.hbm.port.api.upgrade;

import com.hbm.port.HbmPort;
import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import com.hbm.port.item.recipes2.Recipes2Registration;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.centrifuge.CentrifugeEntity;
import com.hbm.port.machine.centrifuge.CentrifugeRegistration;
import com.hbm.port.machine.cyclotron.CyclotronEntity;
import com.hbm.port.machine.cyclotron.CyclotronRegistration;
import com.hbm.port.machine.electricfurnace.ElectricFurnaceEntity;
import com.hbm.port.machine.electricfurnace.ElectricFurnaceRegistration;
import com.hbm.port.machine.gascent.GasCentEntity;
import com.hbm.port.machine.gascent.GasCentRegistration;
import com.hbm.port.machine.ironfurnace.IronFurnaceEntity;
import com.hbm.port.machine.ironfurnace.IronFurnaceRegistration;
import com.hbm.port.machine.mininglaser.MiningLaserEntity;
import com.hbm.port.machine.mininglaser.MiningLaserRegistration;
import com.hbm.port.machine.oil.OilRegistration;
import com.hbm.port.machine.oil.PumpjackEntity;
import com.hbm.port.machine.powergen.PowerGenRegistration;
import com.hbm.port.machine.pyrocoker.PyroCokerRegistration;
import com.hbm.port.machine.pyrocoker.PyroOvenEntity;
import com.hbm.port.machine.turret.TurretMaxwellEntity;
import com.hbm.port.machine.turret.TurretRegistration;
import com.hbm.port.machine.utilmachines.FrackingTowerEntity;
import com.hbm.port.machine.utilmachines.UtilMachinesRegistration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Exactness tests for the ported {@link UpgradeManagerNT} / {@link IUpgradeInfoProvider}:
 * tier sums truncated at the original per-machine valid maxima, the slot-array cache,
 * the mutex rule (including its never-reset quirk), per-machine formula spot checks and
 * the original info-line text. Translation-dependent expectations are computed through
 * the same {@code Component.translatable} resolution the provider uses, so the checks
 * pin key + arguments + colour exactly regardless of the merged lang state.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class UpgradeManagerGameTests {

    private static final BlockPos ANCHOR = new BlockPos(1, 1, 1);

    private static final class TestProvider implements IUpgradeInfoProvider {
        HashMap<UpgradeType, Integer> valid;
        TestProvider(HashMap<UpgradeType, Integer> valid) { this.valid = valid; }
        @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
            return valid != null && valid.containsKey(type);
        }
        @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) { }
        @Override public HashMap<UpgradeType, Integer> getValidUpgrades() { return valid; }
    }

    private static HashMap<UpgradeType, Integer> valid(Object... typeCaps) {
        HashMap<UpgradeType, Integer> map = new HashMap<>();
        for (int i = 0; i < typeCaps.length; i += 2) map.put((UpgradeType) typeCaps[i], (Integer) typeCaps[i + 1]);
        return map;
    }

    private static String tr(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    private static ItemStack stack(Item item) { return new ItemStack(item); }

    private static sun.misc.Unsafe unsafe() {
        try {
            java.lang.reflect.Field field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            return (sun.misc.Unsafe) field.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * A stack of a mutex LM upgrade with the given type/tier. The LM items are not
     * registered in the port and the item registry is frozen when game tests run (a
     * plain {@code new Item} throws), so these are constructor-free instances carrying
     * exactly the type/tier the original items would; the manager only reads those.
     */
    private static ItemStack mutexStack(UpgradeType type, int tier) {
        try {
            sun.misc.Unsafe unsafe = unsafe();
            MachineUpgradeItem item = (MachineUpgradeItem) unsafe.allocateInstance(MachineUpgradeItem.class);
            java.lang.reflect.Field typeField = MachineUpgradeItem.class.getDeclaredField("type");
            unsafe.putObject(item, unsafe.objectFieldOffset(typeField), type);
            java.lang.reflect.Field tierField = MachineUpgradeItem.class.getDeclaredField("tier");
            unsafe.putInt(item, unsafe.objectFieldOffset(tierField), tier);
            // Forge's ItemStack.getItem() returns delegate.get(), not the item field, and
            // Item reads its properties; hand-build a holder wrapping this instance and
            // give it to both (fields found by type, since names differ between mappings).
            net.minecraft.core.Holder.Reference<Item> reference =
                    (net.minecraft.core.Holder.Reference<Item>) unsafe.allocateInstance(net.minecraft.core.Holder.Reference.class);
            for (Class<?> clazz = net.minecraft.core.Holder.Reference.class; clazz != null; clazz = clazz.getSuperclass()) {
                for (java.lang.reflect.Field field : clazz.getDeclaredFields()) {
                    if (field.getType() == Object.class || field.getType() == Item.class) {
                        unsafe.putObject(reference, unsafe.objectFieldOffset(field), item);
                    } else if (field.getType() == boolean.class) {
                        unsafe.putBoolean(reference, unsafe.objectFieldOffset(field), true);
                    } else if (net.minecraft.core.Registry.class.isAssignableFrom(field.getType())) {
                        unsafe.putObject(reference, unsafe.objectFieldOffset(field), BuiltInRegistries.ITEM);
                    } else if (net.minecraft.resources.ResourceKey.class.isAssignableFrom(field.getType())) {
                        unsafe.putObject(reference, unsafe.objectFieldOffset(field),
                                field.getName().contains("regist") || field.getName().contains("type")
                                        ? net.minecraft.core.registries.Registries.ITEM
                                        : net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM,
                                                new ResourceLocation("hbm", "upgrade_speed_1")));
                    }
                }
            }
            for (Class<?> clazz = Item.class; clazz != null; clazz = clazz.getSuperclass()) {
                for (java.lang.reflect.Field field : clazz.getDeclaredFields()) {
                    if (net.minecraft.core.Holder.Reference.class.isAssignableFrom(field.getType())) {
                        unsafe.putObject(item, unsafe.objectFieldOffset(field), reference);
                    } else if (Item.Properties.class.isAssignableFrom(field.getType())) {
                        unsafe.putObject(item, unsafe.objectFieldOffset(field), new Item.Properties().stacksTo(1));
                    }
                }
            }
            ItemStack stack = (ItemStack) unsafe.allocateInstance(ItemStack.class);
            java.lang.reflect.Field itemField = ItemStack.class.getDeclaredField("item");
            unsafe.putObject(stack, unsafe.objectFieldOffset(itemField), item);
            java.lang.reflect.Field countField = ItemStack.class.getDeclaredField("count");
            unsafe.putInt(stack, unsafe.objectFieldOffset(countField), 1);
            for (Class<?> clazz = ItemStack.class; clazz != null; clazz = clazz.getSuperclass()) {
                for (java.lang.reflect.Field field : clazz.getDeclaredFields()) {
                    if (net.minecraft.core.Holder.Reference.class.isAssignableFrom(field.getType())) {
                        unsafe.putObject(stack, unsafe.objectFieldOffset(field), reference);
                    }
                }
            }
            return stack;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @GameTest(template = "empty", batch = "upgrademgr1")
    public static void managerTierSumsCapsAndInvalidTypes(GameTestHelper helper) {
        MiningLaserEntity laser = new MiningLaserEntity(BlockPos.ZERO,
                MiningLaserRegistration.MACHINE_MINING_LASER.get().defaultBlockState());
        laser.setItem(1, stack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        laser.setItem(2, stack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        if (laser.upgradeLevel(UpgradeType.SPEED) != 6) { helper.fail("Two speed 3 tiers did not sum to 6"); return; }
        laser.setItem(3, stack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        laser.setItem(4, stack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        laser.setItem(5, stack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        if (laser.upgradeLevel(UpgradeType.SPEED) != 12) { helper.fail("Five speed 3 tiers were not truncated at the valid maximum 12"); return; }

        laser.clearContent();
        for (int i = 1; i <= 4; i++) laser.setItem(i, stack(AssemblyRegistration.UPGRADE_EFFECT_3.get()));
        if (laser.upgradeLevel(UpgradeType.EFFECT) != 12) { helper.fail("Effect tiers were not truncated at 12"); return; }

        laser.clearContent();
        for (int i = 1; i <= 4; i++) laser.setItem(i, stack(AssemblyRegistration.UPGRADE_OVERDRIVE_3.get()));
        if (laser.upgradeLevel(UpgradeType.OVERDRIVE) != 9) { helper.fail("Overdrive tiers were not truncated at 9"); return; }

        laser.clearContent();
        Item fortune3 = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "upgrade_fortune_3"));
        laser.setItem(1, stack(fortune3));
        laser.setItem(2, stack(fortune3));
        if (laser.upgradeLevel(UpgradeType.FORTUNE) != 3 || laser.fortuneLevel() != 3) {
            helper.fail("Fortune tiers 3 + 3 were not truncated at the valid maximum 3"); return;
        }

        laser.clearContent();
        laser.setItem(1, stack(PowerGenRegistration.UPGRADE_AFTERBURN_3.get()));
        if (laser.upgradeLevel(UpgradeType.AFTERBURN) != 0) { helper.fail("AFTERBURN is not a valid mining laser upgrade and must read 0"); return; }

        FrackingTowerEntity tower = new FrackingTowerEntity(BlockPos.ZERO,
                UtilMachinesRegistration.MACHINE_FRACKING_TOWER.get().defaultBlockState());
        tower.setItem(FrackingTowerEntity.SLOT_UPGRADE_A, stack(AssemblyRegistration.UPGRADE_SPEED_2.get()));
        tower.setItem(FrackingTowerEntity.SLOT_UPGRADE_A + 1, stack(AssemblyRegistration.UPGRADE_SPEED_2.get()));
        if (tower.upgradeLevel(UpgradeType.SPEED) != 3) { helper.fail("Fracking speed tiers 2 + 2 were not truncated at 3"); return; }
        tower.setItem(FrackingTowerEntity.SLOT_UPGRADE_A, stack(AssemblyRegistration.UPGRADE_EFFECT_3.get()));
        if (tower.upgradeLevel(UpgradeType.EFFECT) != 0) { helper.fail("EFFECT is not valid for TileEntityOilDrillBase and must read 0"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "upgrademgr1")
    public static void managerCacheAndCapTruncation(GameTestHelper helper) {
        TestProvider provider = new TestProvider(valid(UpgradeType.SPEED, 3, UpgradeType.POWER, 3));
        UpgradeManagerNT manager = new UpgradeManagerNT(provider);
        ItemStack[] slots = new ItemStack[]{
                stack(AssemblyRegistration.UPGRADE_SPEED_2.get()),
                stack(AssemblyRegistration.UPGRADE_POWER_1.get())};
        manager.checkSlots(slots, 0, 1);
        if (manager.getLevel(UpgradeType.SPEED) != 2 || manager.getLevel(UpgradeType.POWER) != 1) {
            helper.fail("Initial scan levels are wrong"); return;
        }

        manager.upgrades.clear();
        manager.checkSlots(slots, 0, 1);
        if (manager.getLevel(UpgradeType.SPEED) != 0 || manager.getLevel(UpgradeType.POWER) != 0) {
            helper.fail("The same slot stacks must hit the cache and leave levels untouched"); return;
        }
        // Forge 1.20.1 ItemStack.equals(copy) is false (capability identity), so distinct
        // copies do not hit the Arrays.equals cache and rescan; the identical-reference
        // path above is the one real machines take every tick (same inventory objects).
        ItemStack[] copies = new ItemStack[]{slots[0].copy(), slots[1].copy()};
        manager.checkSlots(copies, 0, 1);
        if (manager.getLevel(UpgradeType.SPEED) != 2 || manager.getLevel(UpgradeType.POWER) != 1) {
            helper.fail("Distinct slot copies must rescan under Forge ItemStack.equals"); return;
        }

        copies[1] = stack(AssemblyRegistration.UPGRADE_POWER_3.get());
        copies[0] = stack(AssemblyRegistration.UPGRADE_SPEED_3.get());
        manager.checkSlots(copies, 0, 1);
        if (manager.getLevel(UpgradeType.SPEED) != 3 || manager.getLevel(UpgradeType.POWER) != 3) {
            helper.fail("Changed slots did not rescan"); return;
        }

        ItemStack[] overflow = new ItemStack[]{
                stack(AssemblyRegistration.UPGRADE_SPEED_3.get()),
                stack(AssemblyRegistration.UPGRADE_SPEED_3.get())};
        manager.checkSlots(overflow, 0, 1);
        if (manager.getLevel(UpgradeType.SPEED) != 3) { helper.fail("3 + 3 was not truncated at the valid maximum 3"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "upgrademgr1")
    public static void managerMutexRulesAndRescanQuirk(GameTestHelper helper) {
        TestProvider provider = new TestProvider(valid(
                UpgradeType.LM_SMELTER, 3, UpgradeType.LM_SHREDDER, 3,
                UpgradeType.LM_CENTRIFUGE, 3, UpgradeType.LM_CRYSTALLIZER, 3, UpgradeType.SPEED, 3));
        UpgradeManagerNT first = new UpgradeManagerNT(provider);
        first.checkSlots(new ItemStack[]{mutexStack(UpgradeType.LM_SMELTER, 3), mutexStack(UpgradeType.LM_SHREDDER, 3)}, 0, 1);
        if (first.getLevel(UpgradeType.LM_SHREDDER) != 1 || first.getLevel(UpgradeType.LM_SMELTER) != 0) {
            helper.fail("The higher-ordinal mutex type must replace the lower one at level 1"); return;
        }

        UpgradeManagerNT second = new UpgradeManagerNT(provider);
        second.checkSlots(new ItemStack[]{mutexStack(UpgradeType.LM_SHREDDER, 3), mutexStack(UpgradeType.LM_SMELTER, 3)}, 0, 1);
        if (second.getLevel(UpgradeType.LM_SHREDDER) != 1 || second.getLevel(UpgradeType.LM_SMELTER) != 0) {
            helper.fail("A later lower-ordinal mutex type must not replace the winner"); return;
        }

        // Original quirk: mutexType is never reset on rescan, so the previous winner
        // blocks the same type from winning again after the slots change.
        first.checkSlots(new ItemStack[]{mutexStack(UpgradeType.LM_SMELTER, 3), ItemStack.EMPTY}, 0, 1);
        if (first.getLevel(UpgradeType.LM_SMELTER) != 0 || first.getLevel(UpgradeType.LM_SHREDDER) != 0) {
            helper.fail("The rescan mutex quirk changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "upgrademgr1")
    public static void slotValidationNullValidAndNonProvider(GameTestHelper helper) {
        TestProvider provider = new TestProvider(null);
        UpgradeManagerNT manager = new UpgradeManagerNT(provider);
        ItemStack[] slots = new ItemStack[]{stack(AssemblyRegistration.UPGRADE_SPEED_3.get())};
        manager.checkSlots(slots, 0, 0);
        if (manager.getLevel(UpgradeType.SPEED) != 0) { helper.fail("A null valid-upgrades map must stop the scan"); return; }

        provider.valid = valid(UpgradeType.SPEED, 3);
        manager.checkSlots(slots, 0, 0);
        if (manager.getLevel(UpgradeType.SPEED) != 0) {
            helper.fail("The null-valid scan already updated the cache, so equal slots must not rescan"); return;
        }
        manager.checkSlots(new ItemStack[]{stack(AssemblyRegistration.UPGRADE_SPEED_2.get())}, 0, 0);
        if (manager.getLevel(UpgradeType.SPEED) != 2) { helper.fail("Changed slots after the null-valid quirk did not rescan"); return; }

        UpgradeManagerNT noOwner = new UpgradeManagerNT(new Object());
        noOwner.checkSlots(slots, 0, 0);
        if (noOwner.getLevel(UpgradeType.SPEED) != 0) { helper.fail("A non-provider owner must be a no-op"); return; }

        CentrifugeEntity centrifuge = new CentrifugeEntity(BlockPos.ZERO,
                CentrifugeRegistration.CENTRIFUGE.get().defaultBlockState());
        if (!centrifuge.canPlaceItem(CentrifugeEntity.SLOT_UPGRADE, stack(AssemblyRegistration.UPGRADE_SPEED_1.get()))
                || !centrifuge.canPlaceItem(CentrifugeEntity.SLOT_UPGRADE + 1, stack(AssemblyRegistration.UPGRADE_POWER_1.get()))) {
            helper.fail("Centrifuge upgrade slots must accept machine upgrades"); return;
        }
        if (centrifuge.canPlaceItem(CentrifugeEntity.SLOT_UPGRADE, stack(Items.COAL))) {
            helper.fail("Centrifuge upgrade slot accepted coal"); return;
        }

        IronFurnaceEntity furnace = new IronFurnaceEntity(BlockPos.ZERO,
                IronFurnaceRegistration.IRON_FURNACE.get().defaultBlockState());
        if (!furnace.canPlaceItem(IronFurnaceEntity.SLOT_UPGRADE, stack(AssemblyRegistration.UPGRADE_SPEED_1.get()))
                || furnace.canPlaceItem(IronFurnaceEntity.SLOT_UPGRADE, stack(Items.IRON_INGOT))) {
            helper.fail("Iron furnace upgrade slot validation is wrong"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "upgrademgr1")
    public static void cyclotronSpeedPowerEffectFormulas(GameTestHelper helper) {
        CyclotronEntity cyclotron = new CyclotronEntity(BlockPos.ZERO,
                CyclotronRegistration.MACHINE_CYCLOTRON.get().defaultBlockState());
        if (cyclotron.getSpeed() != 1 || cyclotron.getConsumption() != 1_000_000 || cyclotron.getCoolantConsumption() != 500) {
            helper.fail("Level-0 cyclotron values are wrong"); return;
        }
        cyclotron.setItem(CyclotronEntity.SLOT_UPGRADE, stack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        if (cyclotron.getSpeed() != 4 || cyclotron.getCoolantConsumption() != 2000) {
            helper.fail("Speed 3 must give speed 4 and coolant 500 * 4"); return;
        }
        cyclotron.setItem(CyclotronEntity.SLOT_UPGRADE, stack(AssemblyRegistration.UPGRADE_POWER_3.get()));
        if (cyclotron.getConsumption() != 700_000) { helper.fail("Power 3 must subtract 300,000 HE"); return; }
        cyclotron.setItem(CyclotronEntity.SLOT_UPGRADE, stack(AssemblyRegistration.UPGRADE_EFFECT_3.get()));
        if (cyclotron.getCoolantConsumption() != 125) { helper.fail("Effect 3 must give coolant 500 / 4 * 1"); return; }
        cyclotron.setItem(CyclotronEntity.SLOT_UPGRADE_END, stack(AssemblyRegistration.UPGRADE_EFFECT_3.get()));
        if (cyclotron.getCoolantConsumption() != 125 || cyclotron.upgradeLevel(UpgradeType.EFFECT) != 3) {
            helper.fail("Effect 3 + 3 was not truncated at 3"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "upgrademgr1")
    public static void centrifugeAndElectricFurnaceTickFormulas(GameTestHelper helper) {
        CentrifugeEntity centrifuge = new CentrifugeEntity(BlockPos.ZERO,
                CentrifugeRegistration.CENTRIFUGE.get().defaultBlockState());
        centrifuge.setItem(CentrifugeEntity.SLOT_UPGRADE, stack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        centrifuge.setItem(CentrifugeEntity.SLOT_UPGRADE + 1, stack(AssemblyRegistration.UPGRADE_OVERDRIVE_3.get()));
        centrifuge.power = 100_000L;
        centrifuge.progress = 1;
        centrifuge.serverTick();
        if (centrifuge.currentSpeed() != 64 || centrifuge.currentConsumption() != 30_800 || centrifuge.power != 100_000L - 30_800L) {
            helper.fail("Speed 3 + overdrive 3 centrifuge formula is wrong: speed=" + centrifuge.currentSpeed()
                    + " consumption=" + centrifuge.currentConsumption() + " power=" + centrifuge.power); return;
        }
        centrifuge.setItem(CentrifugeEntity.SLOT_UPGRADE, stack(AssemblyRegistration.UPGRADE_POWER_3.get()));
        centrifuge.setItem(CentrifugeEntity.SLOT_UPGRADE + 1, stack(AssemblyRegistration.UPGRADE_OVERDRIVE_3.get()));
        centrifuge.power = 100_000L;
        centrifuge.progress = 1;
        centrifuge.serverTick();
        if (centrifuge.currentSpeed() != 16 || centrifuge.currentConsumption() != 7_550) {
            helper.fail("Power 3 + overdrive 3 centrifuge formula is wrong: speed=" + centrifuge.currentSpeed()
                    + " consumption=" + centrifuge.currentConsumption()); return;
        }

        helper.setBlock(ANCHOR, ElectricFurnaceRegistration.ELECTRIC_FURNACE.get());
        ElectricFurnaceEntity furnace = (ElectricFurnaceEntity) helper.getBlockEntity(ANCHOR);
        if (furnace == null) { helper.fail("Missing electric furnace"); return; }
        furnace.setItem(ElectricFurnaceEntity.SLOT_INPUT, stack(Items.IRON_ORE));
        furnace.setPower(10_000L);
        furnace.setItem(ElectricFurnaceEntity.SLOT_UPGRADE, stack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        furnace.tick(helper.getLevel(), helper.absolutePos(ANCHOR), helper.getBlockState(ANCHOR));
        if (furnace.maxProgressEff != 25 || furnace.consumptionEff != 200 || furnace.getPower() != 9_800L) {
            helper.fail("Speed 3 electric furnace formula is wrong: maxProgress=" + furnace.maxProgressEff
                    + " consumption=" + furnace.consumptionEff + " power=" + furnace.getPower()); return;
        }
        furnace.setItem(ElectricFurnaceEntity.SLOT_UPGRADE, stack(AssemblyRegistration.UPGRADE_POWER_3.get()));
        furnace.tick(helper.getLevel(), helper.absolutePos(ANCHOR), helper.getBlockState(ANCHOR));
        if (furnace.maxProgressEff != 130 || furnace.consumptionEff != 5) {
            helper.fail("Power 3 electric furnace formula is wrong: maxProgress=" + furnace.maxProgressEff
                    + " consumption=" + furnace.consumptionEff); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "upgrademgr1")
    public static void ironFurnaceAndPumpjackFormulas(GameTestHelper helper) {
        IronFurnaceEntity furnace = new IronFurnaceEntity(BlockPos.ZERO,
                IronFurnaceRegistration.IRON_FURNACE.get().defaultBlockState());
        if (furnace.processingTime() != 160) { helper.fail("Iron furnace level-0 processing time is not 160"); return; }
        furnace.setItem(IronFurnaceEntity.SLOT_UPGRADE, stack(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        if (furnace.processingTime() != 134) { helper.fail("Speed 1 iron furnace time must be 160 - 80 / 3 = 134 (integer truncation)"); return; }
        furnace.setItem(IronFurnaceEntity.SLOT_UPGRADE, stack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        if (furnace.processingTime() != 80) { helper.fail("Speed 3 iron furnace time must be 160 - 240 / 3 = 80"); return; }
        furnace.setItem(IronFurnaceEntity.SLOT_UPGRADE, stack(AssemblyRegistration.UPGRADE_POWER_3.get()));
        if (furnace.processingTime() != 160 || furnace.upgradeLevel(UpgradeType.POWER) != 0) {
            helper.fail("POWER is not a valid iron furnace upgrade and must read 0"); return;
        }

        PumpjackEntity pumpjack = new PumpjackEntity(BlockPos.ZERO,
                OilRegistration.MACHINE_PUMPJACK.get().defaultBlockState());
        pumpjack.setItem(PumpjackEntity.SLOT_UPGRADE_START, stack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        pumpjack.setItem(PumpjackEntity.SLOT_UPGRADE_START + 1, stack(AssemblyRegistration.UPGRADE_OVERDRIVE_3.get()));
        if (pumpjack.upgradeLevel(UpgradeType.SPEED) != 3 || pumpjack.upgradeLevel(UpgradeType.OVERDRIVE) != 3) {
            helper.fail("Pumpjack upgrade levels are wrong"); return;
        }
        pumpjack.speedLevel = 0;
        pumpjack.energyLevel = 0;
        pumpjack.overLevel = 1;
        if (pumpjack.getPowerReqEff() != 200 || pumpjack.getDelayEff() != 25) { helper.fail("Pumpjack level-0 req/delay is wrong"); return; }
        pumpjack.speedLevel = 3;
        if (pumpjack.getPowerReqEff() != 350 || pumpjack.getDelayEff() != 7) { helper.fail("Pumpjack speed 3 req/delay is wrong"); return; }
        pumpjack.energyLevel = 3;
        if (pumpjack.getPowerReqEff() != 200 || pumpjack.getDelayEff() != 13) { helper.fail("Pumpjack speed 3 + power 3 req/delay is wrong"); return; }
        pumpjack.speedLevel = 0;
        pumpjack.energyLevel = 0;
        pumpjack.overLevel = 4;
        if (pumpjack.getPowerReqEff() != 800 || pumpjack.getDelayEff() != 6) { helper.fail("Pumpjack overdrive 3 req/delay is wrong"); return; }
        pumpjack.speedLevel = 3;
        if (pumpjack.getPowerReqEff() != 1_400 || pumpjack.getDelayEff() != 1) { helper.fail("Pumpjack speed 3 + overdrive 3 req/delay is wrong"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "upgrademgr1")
    public static void infoProviderLinesExact(GameTestHelper helper) {
        CyclotronEntity cyclotron = new CyclotronEntity(BlockPos.ZERO,
                CyclotronRegistration.MACHINE_CYCLOTRON.get().defaultBlockState());
        if (!cyclotron.canProvideInfo(UpgradeType.SPEED, 0, false)
                || !cyclotron.canProvideInfo(UpgradeType.POWER, 0, false)
                || !cyclotron.canProvideInfo(UpgradeType.EFFECT, 0, false)
                || cyclotron.canProvideInfo(UpgradeType.OVERDRIVE, 0, false)) {
            helper.fail("Cyclotron canProvideInfo set is wrong"); return;
        }
        if (!cyclotron.getValidUpgrades().equals(valid(UpgradeType.SPEED, 3, UpgradeType.POWER, 3, UpgradeType.EFFECT, 3))) {
            helper.fail("Cyclotron valid upgrades are wrong"); return;
        }
        List<String> lines = new ArrayList<>();
        cyclotron.provideInfo(UpgradeType.SPEED, 3, lines, false);
        List<String> expected = List.of(
                ChatFormatting.YELLOW + ">>> " + tr("block.hbm.machine_cyclotron") + " <<<",
                ChatFormatting.GREEN + tr(IUpgradeInfoProvider.KEY_DELAY, "-75%"),
                ChatFormatting.RED + tr(IUpgradeInfoProvider.KEY_COOLANT_CONSUMPTION, "+300%"));
        if (!lines.equals(expected)) { helper.fail("Cyclotron SPEED info lines differ: " + lines); return; }

        lines.clear();
        cyclotron.provideInfo(UpgradeType.POWER, 2, lines, false);
        if (!lines.equals(List.of(expected.get(0), ChatFormatting.GREEN + tr(IUpgradeInfoProvider.KEY_CONSUMPTION, "-20%")))) {
            helper.fail("Cyclotron POWER info lines differ: " + lines); return;
        }
        lines.clear();
        cyclotron.provideInfo(UpgradeType.EFFECT, 1, lines, false);
        if (!lines.equals(List.of(expected.get(0), ChatFormatting.GREEN + tr(IUpgradeInfoProvider.KEY_COOLANT_CONSUMPTION, "-50%")))) {
            helper.fail("Cyclotron EFFECT info lines differ: " + lines); return;
        }

        TurretMaxwellEntity maxwell = new TurretMaxwellEntity(BlockPos.ZERO,
                TurretRegistration.TURRET_MAXWELL.get().defaultBlockState());
        lines.clear();
        maxwell.provideInfo(UpgradeType.SPEED, 3, lines, false);
        if (lines.size() != 2 || !lines.get(1).equals(ChatFormatting.GREEN + "Damage +0.75/t")) {
            helper.fail("Maxwell SPEED info line differs: " + lines); return;
        }
        lines.clear();
        maxwell.provideInfo(UpgradeType.AFTERBURN, 2, lines, false);
        if (lines.size() != 2 || !lines.get(1).equals(ChatFormatting.GREEN + "Afterburn +3s")) {
            helper.fail("Maxwell AFTERBURN info line differs: " + lines); return;
        }
        lines.clear();
        maxwell.provideInfo(UpgradeType.OVERDRIVE, 1, lines, false);
        if (lines.size() != 2 || !lines.get(1).endsWith("YES")
                || !(lines.get(1).startsWith(ChatFormatting.RED.toString()) || lines.get(1).startsWith(ChatFormatting.DARK_GRAY.toString()))) {
            helper.fail("Maxwell OVERDRIVE blink line differs: " + lines); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "upgrademgr1")
    public static void guiUpgradeInfoLines(GameTestHelper helper) {
        PyroOvenEntity oven = new PyroOvenEntity(BlockPos.ZERO,
                PyroCokerRegistration.MACHINE_PYROOVEN.get().defaultBlockState());
        List<String> lines = IUpgradeInfoProvider.getUpgradeInfo(oven);
        List<String> expected = List.of(
                tr("upgrade.gui.title"),
                tr("upgrade.gui.speed", 3),
                tr("upgrade.gui.power", 3));
        if (!lines.equals(expected)) { helper.fail("Pyro oven GUI upgrade info differs (valid OVERDRIVE must stay unlisted): " + lines); return; }

        MiningLaserEntity laser = new MiningLaserEntity(BlockPos.ZERO,
                MiningLaserRegistration.MACHINE_MINING_LASER.get().defaultBlockState());
        lines = IUpgradeInfoProvider.getUpgradeInfo(laser);
        expected = List.of(
                tr("upgrade.gui.title"),
                tr("upgrade.gui.speed", 12),
                tr("upgrade.gui.effectiveness", 12),
                tr("upgrade.gui.power", 12),
                tr("upgrade.gui.overdrive", 9));
        if (!lines.equals(expected)) { helper.fail("Mining laser GUI upgrade info differs (FORTUNE must have no line): " + lines); return; }

        if (!IUpgradeInfoProvider.getUpgradeInfo(new Object()).isEmpty()) {
            helper.fail("A non-provider must produce no GUI upgrade info"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "upgrademgr1")
    public static void specialTooltipsAndStillBlockedAbsence(GameTestHelper helper) {
        Item radius = Recipes2Registration.UPGRADE_RADIUS.get();
        List<Component> tooltip = new ArrayList<>();
        radius.appendHoverText(stack(radius), null, tooltip, TooltipFlag.NORMAL);
        if (tooltip.size() != 3
                || !tooltip.get(0).getString().equals("Forcefield Range Upgrade")
                || !net.minecraft.network.chat.TextColor.fromLegacyFormat(ChatFormatting.RED).equals(tooltip.get(0).getStyle().getColor())
                || !tooltip.get(1).getString().equals("Radius +16 / Consumption +500")
                || !tooltip.get(2).getString().equals("Stacks to 16")) {
            helper.fail("upgrade_radius tooltip lines differ: " + tooltip); return;
        }

        Item gcSpeed = GasCentRegistration.UPGRADE_GC_SPEED.get();
        tooltip.clear();
        gcSpeed.appendHoverText(stack(gcSpeed), null, tooltip, TooltipFlag.NORMAL);
        if (tooltip.size() != 3
                || !tooltip.get(0).getString().equals("Gas Centrifuge Upgrade")
                || !tooltip.get(1).getString().equals("Allows for total isotopic separation of HEUF6")
                || !tooltip.get(2).getString().equals("also your centrifuge goes sicko mode")
                || !net.minecraft.network.chat.TextColor.fromLegacyFormat(ChatFormatting.YELLOW).equals(tooltip.get(2).getStyle().getColor())) {
            helper.fail("upgrade_gc_speed tooltip lines differ: " + tooltip); return;
        }

        Item speed = AssemblyRegistration.UPGRADE_SPEED_1.get();
        tooltip.clear();
        speed.appendHoverText(stack(speed), null, tooltip, TooltipFlag.NORMAL);
        if (!tooltip.isEmpty()) { helper.fail("A plain speed upgrade must have no hardcoded tooltip lines on the server"); return; }

        if (!(BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "upgrade_smelter"))
                instanceof MachineUpgradeItem smelter) || smelter.type() != MachineUpgradeItem.UpgradeType.SPECIAL
                || smelter.tier() != 0) {
            helper.fail("upgrade_smelter should be registered as a plain SPECIAL tier-0 upgrade by miscitems1"); return;
        }
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof MachineUpgradeItem upgrade && upgrade.type().mutex()) {
                helper.fail("A mutex LM upgrade item is registered unexpectedly"); return;
            }
        }
        if (IUpgradeInfoProvider.class.isAssignableFrom(GasCentEntity.class)) {
            helper.fail("The gas centrifuge must stay outside the upgrade info system"); return;
        }
        helper.succeed();
    }
}
