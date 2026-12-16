package com.hbm.port.item.battpack;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.machine.battery.BatteryEntity;
import com.hbm.port.machine.battery.BatteryRegistration;
import com.hbm.port.machine.battery.BatterySocketEntity;
import com.hbm.port.machine.chemical.ChemicalPlantRecipe;
import com.hbm.port.machine.chemical.ChemicalPlantRecipes;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Contract tests for the {@code ItemBatteryPack} slice: the twelve flattened item ids in
 * original metadata order, the exact {@code EnumBatteryPack} capacities and rates, the
 * original fresh-stack charge behaviour, integration with the port battery blocks and socket
 * ({@code IBatteryItem} slots), the crafting / chemical-plant / assembly recipes that produce
 * the packs, and the byte-identical original textures with their item models.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class BattPackGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);
    private static final String[] IDS = {
            "battery_pack", "battery_pack_battery_lead", "battery_pack_battery_lithium",
            "battery_pack_battery_sodium", "battery_pack_battery_schrabidium", "battery_pack_battery_quantum",
            "battery_pack_capacitor_copper", "battery_pack_capacitor_gold", "battery_pack_capacitor_niobium",
            "battery_pack_capacitor_tantalum", "battery_pack_capacitor_bismuth", "battery_pack_capacitor_spark"};
    private static final String[] TEXTURES = {
            "battery_redstone", "battery_lead", "battery_lithium", "battery_sodium", "battery_schrabidium",
            "battery_quantum", "capacitor_copper", "capacitor_gold", "capacitor_niobium", "capacitor_tantalum",
            "capacitor_bismuth", "capacitor_spark"};
    private static final long[] CAPACITY = {
            1_800_000L, 18_000_000L, 180_000_000L, 900_000_000L, 4_500_000_000L, 72_000_000_000L,
            600_000L, 6_000_000L, 60_000_000L, 300_000_000L, 1_500_000_000L, 6_000_000_000L};
    private static final long[] CHARGE_RATE = {
            1_000L, 10_000L, 100_000L, 500_000L, 2_500_000L, 10_000_000L,
            1_000L, 10_000L, 100_000L, 500_000L, 2_500_000L, 10_000_000L};
    private static final long[] DISCHARGE_RATE = {
            100L, 1_000L, 10_000L, 50_000L, 250_000L, 1_000_000L,
            1_000L, 10_000L, 100_000L, 500_000L, 2_500_000L, 10_000_000L};
    private static final String[] TEXTURE_SHA256 = {
            "9867ac981f0b9cfc7012d78ee7e77b02ae2a84e051228f36fc94bb53f6afdb6b",
            "919a59aa1139166f75bac8d7993eaf46b61ab81f02037afb4280423d6f80c4cd",
            "82f92ecb0cca96a73a75870d3a7da5ec3ae078c869eb27b02017e6325d6d0fd2",
            "88567807ca193fd7d2c7b0db8d2dd919f7720a6ae5a431528e44ccb6edc79b36",
            "9db99ce784cd49b12eec541c31e63c35fe20c56801e69b07489131be60235c68",
            "647a4bd2c90e23d164411cf745b527e5278f8a7aa19ed1eaee1969cb0564b666",
            "cd074c4d7cb2ae03570cc0cd05ab417a3944ace883ba3b81358f5420ee4b59c9",
            "26381651a7c8748a42c878ee5c8cf6887669ded5bb2ab6817baae322871ee50e",
            "2b2415d061cb80335c3e5f5aefe193881b0997867972aeecd455a91192fa9189",
            "9765b4e636d44ee919b3289f0705bbf879ebacc15c8f49b0c13519503f3d475f",
            "41a0922ceb332e4dacb3941e907e7ba3424e3c2edddc9c918c2c43c6acd63327",
            "369eadbb2d218b95865569e7ff706586012da24949bb2a852d4314734a208276"};

    @GameTest(template = "empty", batch = "batt1")
    public static void registrationsMatchOriginalMetaOrder(GameTestHelper helper) {
        List<RegistryObject<Item>> packs = BattPackRegistration.packs();
        ItemBatteryPack.Variant[] variants = ItemBatteryPack.Variant.values();
        if (packs.size() != 12 || variants.length != 12) { helper.fail("Expected twelve battery packs"); return; }
        for (int i = 0; i < 12; i++) {
            Item item = packs.get(i).get();
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
            if (!BattPackRegistration.id(IDS[i]).equals(key)) {
                helper.fail("Pack " + i + " is registered as " + key + " instead of " + IDS[i]); return;
            }
            if (!(item instanceof ItemBatteryPack pack) || pack.variant() != variants[i]
                    || !pack.variant().id.equals(IDS[i]) || !pack.variant().texture.equals(TEXTURES[i])
                    || pack.variant().ordinal() != i) {
                helper.fail("Pack " + IDS[i] + " does not carry variant " + variants[i]); return;
            }
            if (pack.variant().isCapacitor() != (i > 5)) {
                helper.fail("Pack " + IDS[i] + " has the wrong capacitor flag"); return;
            }
            if (new ItemStack(item).getMaxStackSize() != 1) {
                helper.fail("Pack " + IDS[i] + " does not stack to 1"); return;
            }
            if (!item.getDescriptionId().equals("item.hbm." + IDS[i])) {
                helper.fail("Pack " + IDS[i] + " uses description id " + item.getDescriptionId()); return;
            }
            if (ForgeRegistries.ITEMS.getValue(BattPackRegistration.id(IDS[i])) != item) {
                helper.fail("Pack " + IDS[i] + " is not in the item registry"); return;
            }
        }
        // The capacitor packs are distinct from the MachineCapacitor block items of the same suffix.
        Item copperBlockItem = ForgeRegistries.ITEMS.getValue(BattPackRegistration.id("capacitor_copper"));
        if (copperBlockItem == null || copperBlockItem == BattPackRegistration.BATTERY_PACK_CAPACITOR_COPPER.get()) {
            helper.fail("battery_pack_capacitor_copper collides with the capacitor_copper block item"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batt1")
    public static void capacitiesAndRatesMatchOriginal(GameTestHelper helper) {
        for (int i = 0; i < 12; i++) {
            ItemStack stack = new ItemStack(BattPackRegistration.packs().get(i).get());
            if (!(stack.getItem() instanceof IBatteryItem battery)) {
                helper.fail(IDS[i] + " is not an IBatteryItem"); return;
            }
            if (battery.getMaxCharge(stack) != CAPACITY[i] || battery.getChargeRate(stack) != CHARGE_RATE[i]
                    || battery.getDischargeRate(stack) != DISCHARGE_RATE[i]) {
                helper.fail(IDS[i] + " is " + battery.getMaxCharge(stack) + " / " + battery.getChargeRate(stack)
                        + " / " + battery.getDischargeRate(stack) + " instead of " + CAPACITY[i] + " / "
                        + CHARGE_RATE[i] + " / " + DISCHARGE_RATE[i]); return;
            }
            // Original formulas: batteries charge at discharge*10, capacitors at discharge.
            long expectedCharge = i < 6 ? DISCHARGE_RATE[i] * 10L : DISCHARGE_RATE[i];
            if (CHARGE_RATE[i] != expectedCharge) { helper.fail("Charge-rate table is inconsistent at " + i); return; }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batt1")
    public static void freshPackIsEmptyUntilCharged(GameTestHelper helper) {
        // Original ItemBatteryPack.getCharge initialises an untagged stack to 0 (unlike ItemBattery).
        ItemStack stack = new ItemStack(BattPackRegistration.BATTERY_PACK_BATTERY_LITHIUM.get());
        IBatteryItem lithium = (IBatteryItem) stack.getItem();
        if (lithium.getCharge(stack) != 0L) { helper.fail("A fresh lithium pack is not empty"); return; }
        if (!stack.hasTag() || stack.getTag().getLong("charge") != 0L) {
            helper.fail("getCharge did not initialise the charge tag to 0"); return;
        }
        lithium.chargeBattery(stack, 50_000L);
        if (lithium.getCharge(stack) != 50_000L) { helper.fail("chargeBattery did not add 50000"); return; }
        lithium.dischargeBattery(stack, 10_000L);
        if (lithium.getCharge(stack) != 40_000L) { helper.fail("dischargeBattery did not remove 10000"); return; }
        lithium.setCharge(stack, 123L);
        if (lithium.getCharge(stack) != 123L) { helper.fail("setCharge did not store 123"); return; }
        // Untagged discharge quirk: writes 0.
        ItemStack fresh = new ItemStack(BattPackRegistration.BATTERY_PACK_BATTERY_LEAD.get());
        ((IBatteryItem) fresh.getItem()).dischargeBattery(fresh, 999L);
        if (((IBatteryItem) fresh.getItem()).getCharge(fresh) != 0L) {
            helper.fail("Untagged discharge did not write 0"); return;
        }
        // chargeBattery on an untagged stack stores exactly the amount.
        ItemStack fresh2 = new ItemStack(BattPackRegistration.BATTERY_PACK_CAPACITOR_GOLD.get());
        ((IBatteryItem) fresh2.getItem()).chargeBattery(fresh2, 777L);
        if (((IBatteryItem) fresh2.getItem()).getCharge(fresh2) != 777L) {
            helper.fail("Untagged chargeBattery did not store 777"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batt1")
    public static void emptyAndFullHelpersAndTooltip(GameTestHelper helper) {
        ItemStack empty = ItemBatteryPack.makeEmptyBattery(new ItemStack(BattPackRegistration.BATTERY_PACK_BATTERY_SODIUM.get()));
        ItemStack full = ItemBatteryPack.makeFullBattery(new ItemStack(BattPackRegistration.BATTERY_PACK_BATTERY_SODIUM.get()));
        IBatteryItem battery = (IBatteryItem) empty.getItem();
        if (battery.getCharge(empty) != 0L || battery.getCharge(full) != 900_000_000L) {
            helper.fail("makeEmpty/makeFull sodium charges are wrong"); return;
        }
        // IBatteryItem.emptyBattery agrees with makeEmptyBattery.
        ItemStack emptied = IBatteryItem.emptyBattery(full);
        if (emptied.getItem() != full.getItem() || battery.getCharge(emptied) != 0L) {
            helper.fail("IBatteryItem.emptyBattery does not empty a pack"); return;
        }
        // Creative stacks mirror the original getSubItems (empty then full per variant).
        List<ItemStack> creative = BattPackRegistration.creativeStacks();
        if (creative.size() != 24) { helper.fail("Creative stacks: " + creative.size() + " instead of 24"); return; }
        for (int i = 0; i < 12; i++) {
            ItemStack e = creative.get(i * 2);
            ItemStack f = creative.get(i * 2 + 1);
            IBatteryItem b = (IBatteryItem) e.getItem();
            if (e.getItem() != f.getItem() || b.getCharge(e) != 0L || b.getCharge(f) != CAPACITY[i]) {
                helper.fail("Creative pair " + i + " is not empty/full " + IDS[i]); return;
            }
        }
        // Tooltip: the original five lines; an untagged stack displays full (original quirk).
        List<Component> tooltip = new ArrayList<>();
        ItemStack untagged = new ItemStack(BattPackRegistration.BATTERY_PACK_CAPACITOR_COPPER.get());
        ((ItemBatteryPack) untagged.getItem()).appendHoverText(untagged, null, tooltip, TooltipFlag.Default.NORMAL);
        if (tooltip.size() != 5) { helper.fail("Pack tooltip has " + tooltip.size() + " lines instead of 5"); return; }
        if (!tooltip.get(0).getString().contains("Energy stored:") || !tooltip.get(0).getString().contains("600.0k/600.0kHE (100.0%)")) {
            helper.fail("Untagged copper tooltip line 1 is " + tooltip.get(0).getString()); return;
        }
        if (!tooltip.get(1).getString().equals("Charge rate: 1.0kHE/t")
                || !tooltip.get(2).getString().equals("Discharge rate: 1.0kHE/t")) {
            helper.fail("Capacitor tooltip rates are wrong: " + tooltip.get(1).getString() + " / " + tooltip.get(2).getString()); return;
        }
        if (((ItemBatteryPack) untagged.getItem()).isBarVisible(full)) {
            helper.fail("A full sodium pack still shows its bar"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batt1")
    public static void batteryMachineDischargesAndChargesPack(GameTestHelper helper) {
        helper.setBlock(POS, BatteryRegistration.MACHINE_BATTERY.get());
        BatteryEntity battery = (BatteryEntity) helper.getBlockEntity(POS);
        if (battery == null) { helper.fail("Missing machine_battery block entity"); return; }
        ItemStack lithium = ItemBatteryPack.makeFullBattery(new ItemStack(BattPackRegistration.BATTERY_PACK_BATTERY_LITHIUM.get()));
        battery.setItem(BatteryEntity.SLOT_DISCHARGE, lithium);
        battery.tick();
        // Lithium discharge rate is 10000 HE/t; the 1M battery accepts all of it.
        if (battery.power != 10_000L) { helper.fail("Discharge slot gave power=" + battery.power + " instead of 10000"); return; }
        if (((IBatteryItem) lithium.getItem()).getCharge(lithium) != 180_000_000L - 10_000L) {
            helper.fail("Lithium pack charge after one tick is wrong"); return;
        }
        // Move the stored energy into an empty pack in the charge slot.
        battery.setItem(BatteryEntity.SLOT_DISCHARGE, ItemStack.EMPTY);
        ItemStack empty = ItemBatteryPack.makeEmptyBattery(new ItemStack(BattPackRegistration.BATTERY_PACK_BATTERY_LITHIUM.get()));
        battery.setItem(BatteryEntity.SLOT_CHARGE, empty);
        battery.tick();
        if (battery.power != 0L || ((IBatteryItem) empty.getItem()).getCharge(empty) != 10_000L) {
            helper.fail("Charge slot moved power=" + battery.power + " charge="
                    + ((IBatteryItem) empty.getItem()).getCharge(empty) + " instead of 0/10000"); return;
        }
        // A fresh (empty) pack in the discharge slot contributes nothing.
        battery.setItem(BatteryEntity.SLOT_CHARGE, ItemStack.EMPTY);
        battery.setItem(BatteryEntity.SLOT_DISCHARGE, new ItemStack(BattPackRegistration.BATTERY_PACK.get()));
        battery.tick();
        if (battery.power != 0L) { helper.fail("An empty redstone pack discharged " + battery.power); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batt1")
    public static void batterySocketUsesPackCapacityAndRates(GameTestHelper helper) {
        BatterySocketEntity socket = new BatterySocketEntity(BlockPos.ZERO,
                BatteryRegistration.MACHINE_BATTERY_SOCKET.get().defaultBlockState());
        ItemStack lithium = ItemBatteryPack.makeFullBattery(new ItemStack(BattPackRegistration.BATTERY_PACK_BATTERY_LITHIUM.get()));
        if (!socket.canPlaceItem(BatterySocketEntity.SLOT_BATTERY, lithium)) {
            helper.fail("The socket refuses a battery pack"); return;
        }
        socket.setItem(BatterySocketEntity.SLOT_BATTERY, lithium);
        if (socket.hasSCLoaded()) { helper.fail("A lithium pack counts as a self-charging battery"); return; }
        if (socket.getMaxPower() != 180_000_000L || socket.getPower() != 180_000_000L) {
            helper.fail("Socket lithium power is " + socket.getPower() + "/" + socket.getMaxPower()); return;
        }
        // Default mode 0 (input): receiver speed is the pack charge rate, provider 0.
        if (socket.getReceiverSpeed() != 100_000L || socket.getProviderSpeed() != 0L) {
            helper.fail("Socket input speeds are not 100000/0"); return;
        }
        socket.setRedLow((short) 2);
        if (socket.getProviderSpeed() != 10_000L || socket.getReceiverSpeed() != 0L) {
            helper.fail("Socket output speeds are not 10000/0"); return;
        }
        socket.setPower(50L);
        if (((IBatteryItem) lithium.getItem()).getCharge(lithium) != 50L) {
            helper.fail("Socket setPower did not write the pack charge"); return;
        }
        // Capacitor pack: charge and discharge rates are equal.
        ItemStack spark = ItemBatteryPack.makeFullBattery(new ItemStack(BattPackRegistration.BATTERY_PACK_CAPACITOR_SPARK.get()));
        socket.setItem(BatterySocketEntity.SLOT_BATTERY, spark);
        socket.setRedLow((short) 1);
        if (socket.getMaxPower() != 6_000_000_000L || socket.getReceiverSpeed() != 10_000_000L
                || socket.getProviderSpeed() != 10_000_000L) {
            helper.fail("Socket spark-capacitor values are wrong"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batt1")
    public static void craftingRecipesMatchOriginalPatterns(GameTestHelper helper) {
        CraftingRecipe redstone = crafting(helper, "battery_pack");
        CraftingRecipe copper = crafting(helper, "battery_pack_capacitor_copper");
        if (redstone == null || copper == null) { helper.fail("A battery-pack crafting recipe is missing"); return; }
        ItemStack redstoneResult = redstone.getResultItem(helper.getLevel().registryAccess());
        ItemStack copperResult = copper.getResultItem(helper.getLevel().registryAccess());
        if (!redstoneResult.is(BattPackRegistration.BATTERY_PACK.get()) || redstoneResult.getCount() != 1) {
            helper.fail("Redstone crafting returns " + redstoneResult); return;
        }
        if (!copperResult.is(BattPackRegistration.BATTERY_PACK_CAPACITOR_COPPER.get()) || copperResult.getCount() != 1) {
            helper.fail("Copper crafting returns " + copperResult); return;
        }
        Item plateIron = item(helper, "plate_iron");
        Item plateSteel = item(helper, "plate_steel");
        Item platePolymer = item(helper, "plate_polymer");
        Item blockCopper = item(helper, "block_copper");
        if (itemIsAir(plateIron) || itemIsAir(plateSteel) || itemIsAir(platePolymer) || itemIsAir(blockCopper)) {
            helper.fail("A crafting ingredient item is not registered"); return;
        }
        // "IRI"/"PRP"/"IRI": plates in the corners, the block in slots 1/4/7, polymer at 3/5.
        TransientCraftingContainer grid = grid(helper);
        int[] ironSlots = {0, 2, 6, 8};
        for (int slot : ironSlots) grid.setItem(slot, new ItemStack(plateIron));
        for (int slot : new int[]{1, 4, 7}) grid.setItem(slot, new ItemStack(Items.REDSTONE_BLOCK));
        grid.setItem(3, new ItemStack(platePolymer));
        grid.setItem(5, new ItemStack(platePolymer));
        if (!redstone.matches(grid, helper.getLevel())) { helper.fail("Redstone pack pattern does not match"); return; }
        grid.setItem(4, new ItemStack(blockCopper));
        if (redstone.matches(grid, helper.getLevel())) { helper.fail("Redstone pack matched a copper block centre"); return; }
        TransientCraftingContainer grid2 = grid(helper);
        for (int slot : ironSlots) grid2.setItem(slot, new ItemStack(plateSteel));
        for (int slot : new int[]{1, 4, 7}) grid2.setItem(slot, new ItemStack(blockCopper));
        grid2.setItem(3, new ItemStack(platePolymer));
        grid2.setItem(5, new ItemStack(platePolymer));
        if (!copper.matches(grid2, helper.getLevel())) { helper.fail("Copper capacitor pattern does not match"); return; }
        grid2.setItem(0, new ItemStack(plateIron));
        if (copper.matches(grid2, helper.getLevel())) { helper.fail("Copper capacitor matched an iron plate corner"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batt1")
    public static void chemPlantBatteryRecipesKeepOriginalValues(GameTestHelper helper) {
        ChemicalPlantRecipe lead = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.batterylead");
        if (lead == null) { helper.fail("chem.batterylead is not loaded"); return; }
        if (!lead.getId().toString().equals("hbm:chemical_plant/chem_batterylead")
                || lead.duration() != 100 || lead.power() != 100L || lead.pool() != null) {
            helper.fail("chem.batterylead id/duration/power/pool are wrong"); return;
        }
        if (lead.itemInputCount() != 2 || lead.itemInput(0).count() != 4 || lead.itemInput(1).count() != 4
                || !lead.itemInput(0).ingredient().test(new ItemStack(item(helper, "plate_steel")))
                || !lead.itemInput(1).ingredient().test(new ItemStack(item(helper, "ingot_lead")))) {
            helper.fail("chem.batterylead inputs are not 4 steel plates + 4 lead ingots"); return;
        }
        if (lead.fluidInputCount() != 1 || lead.fluidInput(0).fluid() != HbmFluids.SULFURIC_ACID
                || lead.fluidInput(0).amount() != 8_000 || lead.fluidInput(0).pressure() != 0
                || lead.fluidOutputCount() != 0) {
            helper.fail("chem.batterylead fluids are not 8000 mB sulfuric acid"); return;
        }
        if (lead.itemOutputCount() != 1 || !lead.itemOutput(0).stack().is(BattPackRegistration.BATTERY_PACK_BATTERY_LEAD.get())
                || lead.itemOutput(0).stack().getCount() != 1) {
            helper.fail("chem.batterylead does not output one lead pack"); return;
        }

        ChemicalPlantRecipe lithium = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.batterylithium");
        if (lithium == null) { helper.fail("chem.batterylithium is not loaded"); return; }
        if (lithium.duration() != 100 || lithium.power() != 1_000L || lithium.itemInputCount() != 3
                || lithium.itemInput(0).count() != 12 || lithium.itemInput(1).count() != 8 || lithium.itemInput(2).count() != 4
                || !lithium.itemInput(0).ingredient().test(new ItemStack(item(helper, "powder_lithium")))
                || !lithium.itemInput(1).ingredient().test(new ItemStack(item(helper, "powder_cobalt")))
                || !lithium.itemInput(2).ingredient().test(new ItemStack(item(helper, "ingot_polymer")))
                || !lithium.itemInput(2).ingredient().test(new ItemStack(item(helper, "ingot_bakelite")))) {
            helper.fail("chem.batterylithium inputs are wrong"); return;
        }
        if (lithium.fluidInputCount() != 1 || lithium.fluidInput(0).fluid() != HbmFluids.OXYGEN
                || lithium.fluidInput(0).amount() != 2_000
                || !lithium.itemOutput(0).stack().is(BattPackRegistration.BATTERY_PACK_BATTERY_LITHIUM.get())) {
            helper.fail("chem.batterylithium fluid/output is wrong"); return;
        }

        ChemicalPlantRecipe sodium = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.batterysodium");
        if (sodium == null) { helper.fail("chem.batterysodium is not loaded"); return; }
        if (sodium.duration() != 100 || sodium.power() != 10_000L || sodium.fluidInputCount() != 0
                || sodium.itemInputCount() != 3 || sodium.itemInput(0).count() != 24 || sodium.itemInput(1).count() != 24
                || sodium.itemInput(2).count() != 12
                || !sodium.itemInput(0).ingredient().test(new ItemStack(item(helper, "powder_sodium")))
                || !sodium.itemInput(1).ingredient().test(new ItemStack(item(helper, "powder_iron")))
                || !sodium.itemInput(2).ingredient().test(new ItemStack(item(helper, "ingot_pc")))
                || !sodium.itemInput(2).ingredient().test(new ItemStack(item(helper, "ingot_pvc")))
                || !sodium.itemOutput(0).stack().is(BattPackRegistration.BATTERY_PACK_BATTERY_SODIUM.get())) {
            helper.fail("chem.batterysodium is wrong"); return;
        }
        for (String ported : new String[]{"chem.batterylead", "chem.batterylithium", "chem.batterysodium",
                "chem.batteryschrabidium", "chem.batteryquantum"}) {
            if (ChemicalPlantRecipes.SKIPPED_NAMES.contains(ported)) {
                helper.fail(ported + " is still on the skip list"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batt1")
    public static void assemblyCapacitorAndTeleporterRecipesKeepOriginalValues(GameTestHelper helper) {
        AssemblyRecipe gold = assembly(helper, "battery_pack_capacitor_gold");
        if (gold == null || gold.duration() != 100 || gold.power() != 100L || gold.pool() != null || gold.group() != null) {
            helper.fail("ass.capacitorgold duration/power/pool/group are wrong"); return;
        }
        if (gold.inputCount() != 2 || gold.count(0) != 8 || gold.count(1) != 16
                || !gold.input(0).test(new ItemStack(item(helper, "plate_steel")))
                || !gold.input(1).test(new ItemStack(item(helper, "wire_dense_gold")))
                || !gold.output().is(BattPackRegistration.BATTERY_PACK_CAPACITOR_GOLD.get())
                || gold.output().getCount() != 1) {
            helper.fail("ass.capacitorgold inputs/output are wrong"); return;
        }
        AssemblyRecipe tantalum = assembly(helper, "battery_pack_capacitor_tantalum");
        if (tantalum == null || tantalum.duration() != 100 || tantalum.power() != 10_000L
                || tantalum.inputCount() != 2 || tantalum.count(0) != 16 || tantalum.count(1) != 24
                || !tantalum.input(0).test(new ItemStack(item(helper, "ingot_pc")))
                || !tantalum.input(0).test(new ItemStack(item(helper, "ingot_pvc")))
                || !tantalum.input(1).test(new ItemStack(item(helper, "ingot_tantalium")))
                || !tantalum.output().is(BattPackRegistration.BATTERY_PACK_CAPACITOR_TANTALUM.get())) {
            helper.fail("ass.capacitortantalum is wrong"); return;
        }
        AssemblyRecipe bismuth = assembly(helper, "battery_pack_capacitor_bismuth");
        if (bismuth == null || bismuth.duration() != 100 || bismuth.power() != 25_000L
                || bismuth.inputCount() != 3 || bismuth.count(0) != 24 || bismuth.count(1) != 24 || bismuth.count(2) != 1
                || !bismuth.input(0).test(new ItemStack(item(helper, "ingot_pc")))
                || !bismuth.input(1).test(new ItemStack(item(helper, "ingot_bismuth")))
                || !bismuth.input(2).test(new ItemStack(item(helper, "circuit_chip_quantum")))
                || !bismuth.output().is(BattPackRegistration.BATTERY_PACK_CAPACITOR_BISMUTH.get())) {
            helper.fail("ass.capacitorbismuth is wrong"); return;
        }
        AssemblyRecipe teleporter = assembly(helper, "machine_teleporter");
        if (teleporter == null || teleporter.duration() != 100 || teleporter.power() != 100L
                || teleporter.inputCount() != 5 || teleporter.count(0) != 12 || teleporter.count(1) != 12
                || teleporter.count(2) != 32 || teleporter.count(3) != 1 || teleporter.count(4) != 1
                || !teleporter.input(0).test(new ItemStack(item(helper, "plate_titanium")))
                || !teleporter.input(1).test(new ItemStack(item(helper, "plate_dura_steel")))
                || !teleporter.input(2).test(new ItemStack(item(helper, "wire_fine_gold")))
                || !teleporter.input(3).test(new ItemStack(item(helper, "entanglement_kit")))
                || !teleporter.input(4).test(new ItemStack(BattPackRegistration.BATTERY_PACK_BATTERY_LITHIUM.get()))
                || !teleporter.output().is(item(helper, "machine_teleporter"))) {
            helper.fail("ass.teleporter is wrong"); return;
        }
        // Spark was ported by asmfluid1 once the assembly serializer gained fluid fields.
        AssemblyRecipe spark = assembly(helper, "battery_pack_capacitor_spark");
        if (spark == null || spark.duration() != 100 || spark.power() != 100_000L
                || spark.inputCount() != 4 || spark.count(0) != 12
                || spark.count(1) != 32 || spark.count(2) != 32 || spark.count(3) != 16
                || !spark.input(0).test(new ItemStack(item(helper, "plate_cast_combine_steel")))
                || !spark.input(1).test(new ItemStack(item(helper, "powder_spark_mix")))
                || !spark.input(2).test(new ItemStack(item(helper, "pellet_charged")))
                || !spark.input(3).test(new ItemStack(item(helper, "circuit_chip_quantum")))
                || spark.inputFluid() != HbmFluids.PERFLUOROMETHYL_COLD || spark.inputFluidAmount() != 8_000
                || spark.outputFluid() != HbmFluids.PERFLUOROMETHYL || spark.outputFluidAmount() != 8_000
                || !spark.output().is(BattPackRegistration.BATTERY_PACK_CAPACITOR_SPARK.get())) {
            helper.fail("ass.capacitorspark is wrong"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "batt1")
    public static void assetsExistAndTexturesMatchOriginal(GameTestHelper helper) {
        for (int i = 0; i < 12; i++) {
            String modelText = readText(helper, "/assets/hbm/models/item/" + IDS[i] + ".json");
            // clientitems1: battery packs render through a BEWLR, so their models are
            // builtin/entity with the item texture kept as the particle texture.
            if (modelText == null || !modelText.contains("\"hbm:item/" + TEXTURES[i] + "\"")
                    || !(modelText.contains("minecraft:item/generated")
                            || modelText.contains("minecraft:builtin/entity"))) {
                helper.fail("Item model for " + IDS[i] + " is missing or does not use " + TEXTURES[i]); return;
            }
            String hash = sha256(helper, "/assets/hbm/textures/item/" + TEXTURES[i] + ".png");
            if (hash == null) { helper.fail("Texture for " + IDS[i] + " is missing"); return; }
            if (!TEXTURE_SHA256[i].equals(hash)) {
                helper.fail("Texture " + TEXTURES[i] + " is not byte-identical to the original: " + hash); return;
            }
        }
        helper.succeed();
    }

    private static CraftingRecipe crafting(GameTestHelper helper, String name) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager()
                .byKey(BattPackRegistration.id(name)).orElse(null);
        return recipe instanceof CraftingRecipe crafting ? crafting : null;
    }

    private static AssemblyRecipe assembly(GameTestHelper helper, String name) {
        return helper.getLevel().getRecipeManager().byKey(BattPackRegistration.id("assembly/" + name))
                .filter(candidate -> candidate instanceof AssemblyRecipe)
                .map(candidate -> (AssemblyRecipe) candidate)
                .orElse(null);
    }

    private static Item item(GameTestHelper helper, String name) {
        Item item = ForgeRegistries.ITEMS.getValue(BattPackRegistration.id(name));
        if (item == null) throw new IllegalStateException("Missing registered item hbm:" + name);
        return item;
    }

    private static boolean itemIsAir(Item item) {
        return item == null || item == Items.AIR;
    }

    private static TransientCraftingContainer grid(GameTestHelper helper) {
        return new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public boolean stillValid(net.minecraft.world.entity.player.Player player) { return true; }
            @Override public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int index) {
                return ItemStack.EMPTY;
            }
        }, 3, 3);
    }

    private static String readText(GameTestHelper helper, String path) {
        try (InputStream stream = BattPackGameTests.class.getResourceAsStream(path)) {
            return stream == null ? null : new String(stream.readAllBytes(), StandardCharsets.UTF_8).replace("\uFEFF", "");
        } catch (java.io.IOException exception) {
            helper.fail("Could not read " + path + ": " + exception);
            return null;
        }
    }

    private static String sha256(GameTestHelper helper, String path) {
        try (InputStream stream = BattPackGameTests.class.getResourceAsStream(path)) {
            if (stream == null) return null;
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(stream.readAllBytes()));
        } catch (Exception exception) {
            helper.fail("Could not read " + path + ": " + exception);
            return null;
        }
    }
}
