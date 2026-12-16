package com.hbm.port.api.energy;

import com.hbm.port.HbmPort;
import com.hbm.port.item.battpack.BattPackRegistration;
import com.hbm.port.item.battpack.ItemBatteryPack;
import com.hbm.port.machine.ammopress.AmmoPressRegistration;
import com.hbm.port.machine.ammopress.AutocrafterEntity;
import com.hbm.port.machine.battery.BatteryRegistration;
import com.hbm.port.machine.chemfactory.ChemFactoryEntity;
import com.hbm.port.machine.chemfactory.ChemFactoryRegistration;
import com.hbm.port.machine.cyclotron.CyclotronEntity;
import com.hbm.port.machine.cyclotron.CyclotronRegistration;
import com.hbm.port.machine.orbusprecass.OrbusPrecassRegistration;
import com.hbm.port.machine.orbusprecass.PrecAssEntity;
import com.hbm.port.machine.powergen.CombustionEngineEntity;
import com.hbm.port.machine.powergen.PowerGenRegistration;
import com.hbm.port.machine.powergen.TurbofanEntity;
import com.hbm.port.machine.pyrocoker.PyroCokerRegistration;
import com.hbm.port.machine.pyrocoker.PyroOvenEntity;
import com.hbm.port.machine.turret.Turret2Registration;
import com.hbm.port.machine.turret.TurretSentryEntity;
import com.hbm.port.machine.utilmachines.FrackingTowerEntity;
import com.hbm.port.machine.utilmachines.UtilMachinesRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the {@code Library.chargeTEFromItems} / {@code chargeItemsFromTE} port
 * ({@link BatterySlots}): exact original discharge/charge amounts, headroom, rate and capacity
 * clamps, creative-battery behaviour, non-battery rejection, and real machine battery slots
 * (autocrafter 20, chemfactory 0, cyclotron 9, precassembler 0, combustion engine 3, turbofan 3,
 * pyro oven 0, fracking tower 0, turret 10) ticking once with no other inputs.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class BatterySlotsGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);
    private static final long LITHIUM_CAPACITY = 180_000_000L;
    private static final long LITHIUM_DISCHARGE = 10_000L;
    private static ItemStack fullLithium() {
        return ItemBatteryPack.makeFullBattery(new ItemStack(BattPackRegistration.BATTERY_PACK_BATTERY_LITHIUM.get()));
    }

    private static ItemStack emptyLithium() {
        return ItemBatteryPack.makeEmptyBattery(new ItemStack(BattPackRegistration.BATTERY_PACK_BATTERY_LITHIUM.get()));
    }

    private static long chargeOf(ItemStack stack) {
        return ((IBatteryItem) stack.getItem()).getCharge(stack);
    }

    @GameTest(template = "empty", batch = "batteryslots1")
    public static void dischargeRateBound(GameTestHelper helper) {
        ItemStack lithium = fullLithium();
        long power = BatterySlots.chargeTEFromItems(lithium, 0L, 1_000_000L);
        if (power != LITHIUM_DISCHARGE || chargeOf(lithium) != LITHIUM_CAPACITY - LITHIUM_DISCHARGE) {
            helper.fail("Discharge gave power=" + power + " charge=" + chargeOf(lithium)); return;
        }
        // Material-version of an empty battery: charge clamps the discharge.
        ItemStack low = fullLithium();
        ((IBatteryItem) low.getItem()).setCharge(low, 500L);
        power = BatterySlots.chargeTEFromItems(low, 0L, 1_000_000L);
        if (power != 500L || chargeOf(low) != 0L || low.isEmpty() || !low.is(BattPackRegistration.BATTERY_PACK_BATTERY_LITHIUM.get())) {
            helper.fail("Charge-clamped discharge gave power=" + power + " charge=" + chargeOf(low)
                    + " stack=" + low); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batteryslots1")
    public static void dischargeHeadroomBoundAndNonBatteryRejected(GameTestHelper helper) {
        ItemStack lithium = fullLithium();
        long power = BatterySlots.chargeTEFromItems(lithium, 999_000L, 1_000_000L);
        if (power != 1_000_000L || chargeOf(lithium) != LITHIUM_CAPACITY - 1_000L) {
            helper.fail("Headroom-clamped discharge gave power=" + power); return;
        }
        // Full buffer: nothing moves.
        power = BatterySlots.chargeTEFromItems(lithium, 1_000_000L, 1_000_000L);
        if (power != 1_000_000L || chargeOf(lithium) != LITHIUM_CAPACITY - 1_000L) {
            helper.fail("A full buffer still discharged"); return;
        }
        ItemStack dirt = new ItemStack(Items.DIRT);
        if (BatterySlots.chargeTEFromItems(dirt, 42L, 1_000_000L) != 42L || !dirt.is(Items.DIRT)) {
            helper.fail("A non-battery stack changed the power"); return;
        }
        if (BatterySlots.chargeTEFromItems(ItemStack.EMPTY, 42L, 1_000_000L) != 42L) {
            helper.fail("An empty stack changed the power"); return;
        }
        NonNullList<ItemStack> slots = NonNullList.withSize(3, ItemStack.EMPTY);
        ItemStack parked = fullLithium();
        slots.set(2, parked);
        if (BatterySlots.chargeTEFromItems(slots, 0, 7L, 1_000_000L) != 7L || chargeOf(parked) != LITHIUM_CAPACITY) {
            helper.fail("The slot-index overload discharged from the wrong slot"); return;
        }
        if (BatterySlots.chargeTEFromItems(slots, 2, 0L, 1_000_000L) != LITHIUM_DISCHARGE) {
            helper.fail("The slot-index overload did not discharge slot 2"); return;
        }
        if (!BatterySlots.isBatteryItem(parked) || BatterySlots.isBatteryItem(dirt) || BatterySlots.isBatteryItem(ItemStack.EMPTY)) {
            helper.fail("isBatteryItem classification is wrong"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batteryslots1")
    public static void chargeItemsRateCapacityClampsAndCreative(GameTestHelper helper) {
        ItemStack empty = emptyLithium();
        long power = BatterySlots.chargeItemsFromTE(empty, 50_000L, 1_000_000L);
        if (power != 0L || chargeOf(empty) != 50_000L) {
            helper.fail("Charge gave power=" + power + " charge=" + chargeOf(empty)); return;
        }
        // Charge-rate clamp (lead pack charges at 10,000 HE/t).
        ItemStack lead = ItemBatteryPack.makeEmptyBattery(new ItemStack(BattPackRegistration.BATTERY_PACK_BATTERY_LEAD.get()));
        power = BatterySlots.chargeItemsFromTE(lead, 500_000L, 1_000_000L);
        if (power != 490_000L || chargeOf(lead) != 10_000L) {
            helper.fail("Rate-clamped charge gave power=" + power + " charge=" + chargeOf(lead)); return;
        }
        // Capacity clamp: only the missing 3,000 HE moves.
        IBatteryItem leadItem = (IBatteryItem) lead.getItem();
        leadItem.setCharge(lead, leadItem.getMaxCharge(lead) - 3_000L);
        power = BatterySlots.chargeItemsFromTE(lead, 50_000L, 1_000_000L);
        if (power != 47_000L || chargeOf(lead) != leadItem.getMaxCharge(lead)) {
            helper.fail("Capacity-clamped charge gave power=" + power + " charge=" + chargeOf(lead)); return;
        }
        if (BatterySlots.chargeItemsFromTE(empty, -5L, 1_000_000L) != 0L
                || BatterySlots.chargeItemsFromTE(empty, 2_000_000L, 1_000_000L) != 1_000_000L
                || chargeOf(empty) != 50_000L) {
            helper.fail("Out-of-range power did not collapse before moving"); return;
        }
        ItemStack dirt = new ItemStack(Items.DIRT);
        if (BatterySlots.chargeItemsFromTE(dirt, 5_000L, 1_000_000L) != 5_000L || !dirt.is(Items.DIRT)) {
            helper.fail("A non-battery stack accepted charge"); return;
        }
        // Creative battery: discharge fills the buffer, charging drains it to zero, charge untouched.
        ItemStack creative = new ItemStack(BatteryRegistration.BATTERY_CREATIVE.get());
        if (BatterySlots.chargeTEFromItems(creative, 123L, 456_789L) != 456_789L) {
            helper.fail("Creative battery did not fill the buffer"); return;
        }
        if (BatterySlots.chargeItemsFromTE(creative, 123L, 456_789L) != 0L
                || ((IBatteryItem) creative.getItem()).getCharge(creative) != Long.MAX_VALUE / 2L) {
            helper.fail("Creative battery charging behaviour is wrong"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batteryslots1")
    public static void autocrafterBatterySlot20(GameTestHelper helper) {
        AutocrafterEntity crafter = place(helper, AmmoPressRegistration.AUTOCRAFTER.get(), AutocrafterEntity.class);
        if (crafter == null) { helper.fail("Missing autocrafter block entity"); return; }
        ItemStack lithium = fullLithium();
        crafter.setItem(AutocrafterEntity.BATTERY_SLOT, lithium);
        crafter.serverTick();
        if (crafter.getPower() != AutocrafterEntity.MAX_POWER || chargeOf(lithium) != LITHIUM_CAPACITY - AutocrafterEntity.MAX_POWER
                || !crafter.getItem(19).isEmpty()) {
            helper.fail("Autocrafter power=" + crafter.getPower() + " charge=" + chargeOf(lithium)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batteryslots1")
    public static void chemFactoryBatterySlot0HeadroomClamp(GameTestHelper helper) {
        ChemFactoryEntity factory = place(helper, ChemFactoryRegistration.machineChemicalFactory(), ChemFactoryEntity.class);
        if (factory == null) { helper.fail("Missing chemical factory block entity"); return; }
        factory.power = 999_000L;
        ItemStack lithium = fullLithium();
        factory.setItem(ChemFactoryEntity.SLOT_BATTERY, lithium);
        factory.tick();
        if (factory.power != 1_000_000L || chargeOf(lithium) != LITHIUM_CAPACITY - 1_000L) {
            helper.fail("ChemFactory power=" + factory.power + " charge=" + chargeOf(lithium)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batteryslots1")
    public static void cyclotronBatterySlot9(GameTestHelper helper) {
        CyclotronEntity cyclotron = place(helper, CyclotronRegistration.MACHINE_CYCLOTRON.get(), CyclotronEntity.class);
        if (cyclotron == null) { helper.fail("Missing cyclotron block entity"); return; }
        ItemStack lithium = fullLithium();
        cyclotron.setItem(CyclotronEntity.SLOT_BATTERY, lithium);
        cyclotron.tick();
        if (cyclotron.power != LITHIUM_DISCHARGE || chargeOf(lithium) != LITHIUM_CAPACITY - LITHIUM_DISCHARGE
                || !cyclotron.getItem(0).isEmpty()) {
            helper.fail("Cyclotron power=" + cyclotron.power + " charge=" + chargeOf(lithium)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batteryslots1")
    public static void precAssBatterySlot0(GameTestHelper helper) {
        PrecAssEntity precAss = place(helper, OrbusPrecassRegistration.MACHINE_PRECASS.get(), PrecAssEntity.class);
        if (precAss == null) { helper.fail("Missing precassembler block entity"); return; }
        ItemStack lithium = fullLithium();
        precAss.setItem(PrecAssEntity.SLOT_BATTERY, lithium);
        precAss.tick();
        if (precAss.power != LITHIUM_DISCHARGE || chargeOf(lithium) != LITHIUM_CAPACITY - LITHIUM_DISCHARGE) {
            helper.fail("PrecAss power=" + precAss.power + " charge=" + chargeOf(lithium)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batteryslots1")
    public static void combustionEngineBatterySlot3Charges(GameTestHelper helper) {
        CombustionEngineEntity engine = place(helper, PowerGenRegistration.MACHINE_COMBUSTION_ENGINE.get(), CombustionEngineEntity.class);
        if (engine == null) { helper.fail("Missing combustion engine block entity"); return; }
        engine.power = 50_000L;
        ItemStack empty = emptyLithium();
        engine.setItem(CombustionEngineEntity.SLOT_BATTERY, empty);
        engine.tick();
        if (engine.power != 0L || chargeOf(empty) != 50_000L) {
            helper.fail("Combustion engine power=" + engine.power + " charge=" + chargeOf(empty)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batteryslots1")
    public static void turbofanBatterySlot3Charges(GameTestHelper helper) {
        TurbofanEntity turbofan = place(helper, PowerGenRegistration.MACHINE_TURBOFAN.get(), TurbofanEntity.class);
        if (turbofan == null) { helper.fail("Missing turbofan block entity"); return; }
        turbofan.power = 50_000L;
        ItemStack empty = emptyLithium();
        turbofan.setItem(TurbofanEntity.SLOT_BATTERY, empty);
        turbofan.tick();
        if (turbofan.power != 0L || chargeOf(empty) != 50_000L) {
            helper.fail("Turbofan power=" + turbofan.power + " charge=" + chargeOf(empty)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batteryslots1")
    public static void pyroOvenBatterySlot0(GameTestHelper helper) {
        PyroOvenEntity oven = place(helper, PyroCokerRegistration.MACHINE_PYROOVEN.get(), PyroOvenEntity.class);
        if (oven == null) { helper.fail("Missing pyro oven block entity"); return; }
        ItemStack lithium = fullLithium();
        oven.setItem(PyroOvenEntity.SLOT_BATTERY, lithium);
        oven.tick();
        if (oven.power != LITHIUM_DISCHARGE || chargeOf(lithium) != LITHIUM_CAPACITY - LITHIUM_DISCHARGE) {
            helper.fail("Pyro oven power=" + oven.power + " charge=" + chargeOf(lithium)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batteryslots1")
    public static void frackingTowerBatterySlot0(GameTestHelper helper) {
        FrackingTowerEntity tower = place(helper, UtilMachinesRegistration.MACHINE_FRACKING_TOWER.get(), FrackingTowerEntity.class);
        if (tower == null) { helper.fail("Missing fracking tower block entity"); return; }
        // Redstone pack discharge rate is 100 HE/t, far below the 5,000 HE/t drill requirement,
        // so the tower stays idle and the whole discharge remains in the buffer.
        ItemStack redstone = ItemBatteryPack.makeFullBattery(new ItemStack(BattPackRegistration.BATTERY_PACK.get()));
        tower.setItem(FrackingTowerEntity.SLOT_BATTERY, redstone);
        tower.tick();
        if (tower.power != 100L || chargeOf(redstone) != 1_800_000L - 100L) {
            helper.fail("Fracking tower power=" + tower.power + " charge=" + chargeOf(redstone)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batteryslots1")
    public static void turretBatterySlot10Cap(GameTestHelper helper) {
        TurretSentryEntity turret = place(helper, Turret2Registration.TURRET_SENTRY.get(), TurretSentryEntity.class);
        if (turret == null) { helper.fail("Missing sentry turret block entity"); return; }
        ItemStack lithium = fullLithium();
        turret.setItem(TurretSentryEntity.SLOT_BATTERY, lithium);
        turret.tick();
        if (turret.power != TurretSentryEntity.MAX_POWER || chargeOf(lithium) != LITHIUM_CAPACITY - TurretSentryEntity.MAX_POWER) {
            helper.fail("Turret power=" + turret.power + " charge=" + chargeOf(lithium)); return;
        }
        helper.succeed();
    }

    private static <T extends BlockEntity> T place(GameTestHelper helper, Block block, Class<T> type) {
        helper.setBlock(POS, block);
        BlockEntity entity = helper.getBlockEntity(POS);
        return type.isInstance(entity) ? type.cast(entity) : null;
    }
}
