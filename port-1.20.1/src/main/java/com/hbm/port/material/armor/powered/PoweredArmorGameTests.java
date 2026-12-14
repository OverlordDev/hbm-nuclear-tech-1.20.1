package com.hbm.port.material.armor.powered;

import com.hbm.port.HbmPort;
import com.hbm.port.material.armor.ArmorAbilities;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the powered armor family: registration, the exact {@code ArmorFSBPowered}
 * capacity/rate/consumption/drain table, NBT round-trips, the HEV battery charger, the per-tick
 * drain, the BJ ion jetpack and glider, the DNT jet/glider/sneak descend, the DNT damage immunity,
 * the steam suit tank and its four recipes.
 *
 * <p>All numbers come from {@code ModItemsArmor}; none is read back from the item under test for
 * the expected value.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class PoweredArmorGameTests {
    private record Piece(String name, ArmorItem.Type type, EquipmentSlot slot) { }

    private record SetDef(String id, long maxPower, long chargeRate, long consumption, long drain,
            int enchantment, String repair, double radResist, boolean hardLanding, boolean reinforced,
            List<Piece> pieces) { }

    private static final List<SetDef> SETS = List.of(
            set("t51", 1_000_000L, 10_000L, 1_000L, 5L, 0, "plate_armor_titanium", 1.0D, true, false),
            set("ajr", 2_500_000L, 10_000L, 2_000L, 25L, 0, "plate_armor_ajr", 1.3D, true, false),
            set("ajro", 2_500_000L, 10_000L, 2_000L, 25L, 0, "plate_armor_ajr", 1.3D, true, false),
            set("rpa", 2_500_000L, 10_000L, 2_000L, 25L, 0, "plate_armor_ajr", 2.0D, true, false),
            set("ncrpa", 2_500_000L, 10_000L, 2_000L, 25L, 0, "plate_armor_ajr", 1.7D, true, true),
            set("bj", 10_000_000L, 10_000L, 1_000L, 100L, 0, "plate_armor_lunar", 1.0D, true, false),
            set("envsuit", 100_000L, 1_000L, 250L, 0L, 10, "plate_armor_hev", 1.0D, false, true),
            set("hev", 1_000_000L, 10_000L, 2_500L, 0L, 0, "plate_armor_hev", 2.3D, false, false),
            set("fau", 10_000_000L, 10_000L, 2_500L, 0L, 0, "plate_armor_fau", 4.0D, true, false),
            set("dns", 1_000_000_000L, 1_000_000L, 100_000L, 115L, 0, "plate_armor_dnt", 5.0D, true, false));

    private static SetDef set(String id, long max, long rate, long consumption, long drain, int enchantment,
            String repair, double radResist, boolean hardLanding, boolean reinforced) {
        return new SetDef(id, max, rate, consumption, drain, enchantment, repair, radResist, hardLanding,
                reinforced, List.of(
                new Piece(id + "_helmet", ArmorItem.Type.HELMET, EquipmentSlot.HEAD),
                new Piece(id + "_plate", ArmorItem.Type.CHESTPLATE, EquipmentSlot.CHEST),
                new Piece(id + "_legs", ArmorItem.Type.LEGGINGS, EquipmentSlot.LEGS),
                new Piece(id + "_boots", ArmorItem.Type.BOOTS, EquipmentSlot.FEET)));
    }

    private static final int[] DEFENSE = {3, 8, 6, 3};
    private static final int[] DURABILITY = {1650, 2400, 2250, 1950};

    @GameTest(template = "empty")
    public static void poweredArmorItemsRegistered(GameTestHelper helper) {
        if (PoweredArmorRegistration.itemIds().size() != 46 || PoweredArmorRegistration.creativeItems().size() != 46) {
            helper.fail("Expected 46 powered armor entries, got " + PoweredArmorRegistration.itemIds().size());
            return;
        }
        for (SetDef set : SETS) {
            for (Piece piece : set.pieces) {
                if (!checkArmor(helper, piece, set)) return;
            }
        }
        if (!(PoweredArmorRegistration.item("bj_plate_jetpack") instanceof ArmorItem jetpack)
                || jetpack.getType() != ArmorItem.Type.CHESTPLATE) {
            helper.fail("bj_plate_jetpack is not a chestplate");
            return;
        }
        Item battery = PoweredArmorRegistration.item("hev_battery");
        if (battery == null || !(battery instanceof HevBatteryItem)
                || new ItemStack(battery).getMaxStackSize() != 4) {
            helper.fail("hev_battery is not the 150k HE four-stack charger");
            return;
        }
        if (new HashSet<>(PoweredArmorRegistration.creativeItems()).size() != 46) {
            helper.fail("Powered armor creative entries are not unique");
            return;
        }
        helper.succeed();
    }

    private static boolean checkArmor(GameTestHelper helper, Piece piece, SetDef set) {
        Item item = PoweredArmorRegistration.item(piece.name);
        if (item == null || BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", piece.name)) != item) {
            helper.fail("Missing powered armor item " + piece.name);
            return false;
        }
        if (!(item instanceof PoweredArmorItem armor)) {
            helper.fail(piece.name + " is not a PoweredArmorItem");
            return false;
        }
        if (armor.getType() != piece.type || armor.getEquipmentSlot() != piece.slot) {
            helper.fail(piece.name + " is in the wrong armor slot");
            return false;
        }
        if (new ItemStack(item).getMaxStackSize() != 1) {
            helper.fail(piece.name + " does not stack to one");
            return false;
        }
        if (armor.set() != PoweredArmorRegistration.set(set.id)) {
            helper.fail(piece.name + " is not bound to the " + set.id + " set");
            return false;
        }
        return true;
    }

    @GameTest(template = "empty")
    public static void poweredArmorEnergyValuesMatchOriginal(GameTestHelper helper) {
        for (SetDef set : SETS) {
            PoweredArmorSet spec = PoweredArmorRegistration.set(set.id);
            if (spec.maxPower() != set.maxPower || spec.chargeRate() != set.chargeRate
                    || spec.consumption() != set.consumption || spec.drain() != set.drain) {
                helper.fail("Energy fields changed for " + set.id);
                return;
            }
            for (Piece piece : set.pieces) {
                PoweredArmorItem item = (PoweredArmorItem) PoweredArmorRegistration.item(piece.name);
                ItemStack stack = new ItemStack(item);
                if (item.getMaxCharge(stack) != set.maxPower || item.getChargeRate(stack) != set.chargeRate
                        || item.getDischargeRate(stack) != 0L) {
                    helper.fail("Battery rates changed for " + piece.name);
                    return;
                }
                if (item.getCharge(stack) != set.maxPower || !item.isArmorEnabled(stack)
                        || item.isBarVisible(stack)) {
                    helper.fail(piece.name + " does not start full");
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void poweredArmorNbtRoundTrip(GameTestHelper helper) {
        ItemStack stack = new ItemStack(PoweredArmorRegistration.item("ajr_plate"));
        PoweredArmorItem item = (PoweredArmorItem) stack.getItem();
        stack.getOrCreateTag().putLong(PoweredArmorItem.CHARGE_TAG, 777L);
        CompoundTag saved = stack.save(new CompoundTag());
        ItemStack loaded = ItemStack.of(saved);
        if (((PoweredArmorItem) loaded.getItem()).getCharge(loaded) != 777L) {
            helper.fail("charge does not survive a save/load round trip");
            return;
        }
        item.setCharge(stack, item.getMaxCharge(stack) + 1_000L);
        if (item.getCharge(stack) != item.getMaxCharge(stack)) {
            helper.fail("getCharge no longer caps at the maximum");
            return;
        }
        item.setCharge(stack, item.getMaxCharge(stack));
        item.dischargeBattery(stack, item.getMaxCharge(stack));
        if (item.getCharge(stack) != 0L || item.isArmorEnabled(stack)) {
            helper.fail("discharge does not stop at zero");
            return;
        }
        item.chargeBattery(stack, 50L);
        if (item.getCharge(stack) != 50L) {
            helper.fail("chargeBattery did not add to the empty battery");
            return;
        }
        item.dischargeBattery(stack, 100L);
        if (item.getCharge(stack) != 0L) {
            helper.fail("discharge went below zero");
            return;
        }
        item.setCharge(stack, 0L);
        if (!item.isBarVisible(stack) || item.getBarWidth(stack) != 0) {
            helper.fail("a piece at zero should show an empty bar");
            return;
        }
        item.setCharge(stack, item.getMaxCharge(stack) / 2L);
        if (!item.isBarVisible(stack) || item.getBarWidth(stack) < 6 || item.getBarWidth(stack) > 7) {
            helper.fail("half charge should show half of the 13-pixel bar");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void poweredArmorHevBatteryChargesWornSet(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        if (HevBatteryItem.CHARGE != 150_000L) {
            helper.fail("hev_battery is not 150,000 HE");
            return;
        }
        ItemStack battery = new ItemStack(PoweredArmorRegistration.item("hev_battery"), 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, battery);
        battery.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (battery.getCount() != 4) {
            helper.fail("hev_battery was consumed without a full set");
            return;
        }
        wear(player, "ajr", 0L);
        battery.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        battery = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (battery.getCount() != 3 || !allCharges(player, "ajr", 150_000L)) {
            helper.fail("hev_battery did not charge every piece by 150,000 HE");
            return;
        }
        battery.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        battery = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (battery.getCount() != 2 || !allCharges(player, "ajr", 300_000L)) {
            helper.fail("hev_battery does not stack its charge");
            return;
        }
        ((PoweredArmorItem) PoweredArmorRegistration.item("ajr_plate")).setCharge(
                player.getItemBySlot(EquipmentSlot.CHEST), 2_499_000L);
        battery.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof PoweredArmorItem plate
                && plate.getCharge(player.getItemBySlot(EquipmentSlot.CHEST)) != plate.getMaxCharge(
                player.getItemBySlot(EquipmentSlot.CHEST))) {
            helper.fail("hev_battery overcharged a piece past its maximum");
            return;
        }
        if (!checkRecipe(helper, "hev_battery", new String[]{" W ", "IEI", "ICI"},
                Map.of('W', "wire_fine_gold", 'I', "plate_polymer", 'E', "minecraft:redstone",
                        'C', "powder_cobalt"),
                Map.of("wire_fine_gold", 1, "plate_polymer", 4, "minecraft:redstone", 1,
                        "powder_cobalt", 1), 4)) return;
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void poweredArmorDrainPerTick(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        wear(player, "ajr", 1_000L);
        PoweredArmorHandler.drainWornPowered(player);
        if (!allCharges(player, "ajr", 975L)) {
            helper.fail("a full AJR set should drain 25 HE per piece per tick");
            return;
        }
        for (int tick = 0; tick < 38; tick++) PoweredArmorHandler.drainWornPowered(player);
        if (!allCharges(player, "ajr", 25L)) {
            helper.fail("AJR drain is not linear");
            return;
        }
        PoweredArmorHandler.drainWornPowered(player);
        PoweredArmorHandler.drainWornPowered(player);
        if (!allCharges(player, "ajr", 0L)) {
            helper.fail("a drained set did not stop at zero");
            return;
        }
        wear(player, "ajr", 500L);
        PoweredArmorHandler.tickDrain(player);
        if (!allCharges(player, "ajr", 500L)) {
            helper.fail("creative mode must not drain the suit");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void poweredArmorJetpackThrustAndFallProtection(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        wear(player, "bj", 10_000L);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PoweredArmorRegistration.item("bj_plate_jetpack")));
        player.setOnGround(false);
        player.setDeltaMovement(0D, 0D, 0D);
        player.fallDistance = 12F;
        for (int tick = 0; tick < 4; tick++) PoweredArmorHandler.applyFlight(player, true);
        if (Math.abs(player.getDeltaMovement().y - 0.4D) > 1.0E-6D || player.fallDistance != 0F) {
            helper.fail("BJ ion jetpack did not thrust to 0.4 and reset the fall distance");
            return;
        }
        PoweredArmorHandler.applyFlight(player, true);
        if (Math.abs(player.getDeltaMovement().y - 0.4D) > 1.0E-6D) {
            helper.fail("BJ ion jetpack thrust is not capped at 0.4");
            return;
        }
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PoweredArmorRegistration.item("bj_plate")));
        player.setDeltaMovement(0D, 0D, 0D);
        PoweredArmorHandler.applyFlight(player, true);
        if (Math.abs(player.getDeltaMovement().y) > 1.0E-6D) {
            helper.fail("the plain BJ chestplate must not fly");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void poweredArmorJetpackStopsWhenEmpty(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        wear(player, "bj", 90L);
        ItemStack jetpack = new ItemStack(PoweredArmorRegistration.item("bj_plate_jetpack"));
        ((PoweredArmorItem) jetpack.getItem()).setCharge(jetpack, 90L);
        player.setItemSlot(EquipmentSlot.CHEST, jetpack);
        player.setOnGround(false);
        player.setDeltaMovement(0D, 0D, 0D);
        PoweredArmorHandler.setJetpackInput(player, true);
        PoweredArmorHandler.drainWornPowered(player);
        PoweredArmorHandler.applyFlight(player, true);
        if (!allCharges(player, "bj", 0L) || Math.abs(player.getDeltaMovement().y) > 1.0E-6D) {
            helper.fail("a set that drained to zero still thrust");
            return;
        }
        player.fallDistance = 8F;
        PoweredArmorHandler.applyFlight(player, true);
        if (player.fallDistance != 8F) {
            helper.fail("an unpowered jetpack still reset the fall distance");
            return;
        }
        PoweredArmorHandler.setJetpackInput(player, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void poweredArmorBjGlide(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        wear(player, "bj", 10_000L);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(PoweredArmorRegistration.item("bj_plate_jetpack")));
        player.setShiftKeyDown(true);
        player.setOnGround(false);
        player.setDeltaMovement(0D, -1D, 0D);
        player.fallDistance = 10F;
        PoweredArmorHandler.applyFlight(player, false);
        Vec3 motion = player.getDeltaMovement();
        if (Math.abs(motion.y + 0.6D) > 1.0E-6D || Math.abs(motion.z - 0.4D) > 1.0E-6D
                || player.fallDistance != 10F) {
            helper.fail("BJ glider did not apply the -0.4 vertical boost and look-vector push");
            return;
        }
        player.setDeltaMovement(0D, -0.05D, 0D);
        PoweredArmorHandler.applyFlight(player, false);
        if (Math.abs(player.getDeltaMovement().y + 0.05D) > 1.0E-6D) {
            helper.fail("BJ glider must ignore a fall slower than -0.08");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void poweredArmorDntHoverAndGlide(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        wear(player, "dns", 10_000_000L);
        player.setOnGround(false);
        player.setDeltaMovement(0D, -2D, 0D);
        player.zza = 1F;
        player.fallDistance = 20F;
        PoweredArmorHandler.applyFlight(player, false);
        Vec3 motion = player.getDeltaMovement();
        if (Math.abs(motion.y + 1.6D) > 1.0E-6D || Math.abs(motion.z - 0.25D) > 1.0E-6D
                || player.fallDistance != 0F) {
            helper.fail("DNT glider did not cap the fall at 0.4 and add the 0.25 look boost");
            return;
        }
        player.setDeltaMovement(0D, -0.05D, 0D);
        player.zza = 0F;
        PoweredArmorHandler.applyFlight(player, false);
        if (Math.abs(player.getDeltaMovement().y) > 1.0E-6D) {
            helper.fail("DNT glider did not stop a slow fall");
            return;
        }
        player.setDeltaMovement(0D, 0D, 0D);
        PoweredArmorHandler.applyFlight(player, true);
        if (Math.abs(player.getDeltaMovement().y - 0.2D) > 1.0E-6D) {
            helper.fail("DNT jet did not add 0.2");
            return;
        }
        player.setDeltaMovement(0D, 0.5D, 0D);
        PoweredArmorHandler.applyFlight(player, true);
        if (Math.abs(player.getDeltaMovement().y - 0.7D) > 1.0E-6D) {
            helper.fail("DNT jet does not stop at 0.6");
            return;
        }
        player.setShiftKeyDown(true);
        player.setDeltaMovement(0D, 0D, 0D);
        PoweredArmorHandler.applyFlight(player, false);
        if (Math.abs(player.getDeltaMovement().y + 0.1D) > 1.0E-6D) {
            helper.fail("DNT sneak descend did not subtract 0.1");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void poweredArmorDntDamageImmunity(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        DamageSource explosion = new DamageSource(helper.getLevel().registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.EXPLOSION));
        DamageSource generic = player.damageSources().generic();
        PoweredArmorSet dnt = PoweredArmorRegistration.DNS;
        if (PoweredArmorHandler.isImmuneTo(dnt, explosion)
                || !PoweredArmorHandler.isImmuneTo(dnt, generic)) {
            helper.fail("DNT immunity should cancel everything except explosions");
            return;
        }
        if (Math.abs(PoweredArmorHandler.adjustHurt(dnt, explosion, 1_000F) - 1F) > 1.0E-4F
                || PoweredArmorHandler.adjustHurt(dnt, generic, 1_000F) != 0F) {
            helper.fail("DNT damage adjustment is not 0.001x explosions and 0 otherwise");
            return;
        }
        if (PoweredArmorHandler.isImmuneTo(PoweredArmorRegistration.AJR, generic)
                || Math.abs(PoweredArmorHandler.adjustHurt(PoweredArmorRegistration.AJR, generic, 7F) - 7F)
                > 1.0E-6F) {
            helper.fail("the immunity leaked to another set");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void poweredArmorStatsAndAbilities(GameTestHelper helper) {
        for (SetDef set : SETS) {
            HbmArmorMaterialView material = new HbmArmorMaterialView(set.id);
            if (!material.matches(helper, set)) return;
            ArmorAbilities abilities = PoweredArmorRegistration.set(set.id).abilities();
            if (Math.abs(abilities.radiationResistance() - set.radResist) > 1.0E-6D
                    || abilities.hardLanding() != set.hardLanding
                    || abilities.reinforcedChest() != set.reinforced) {
                helper.fail("Full-set abilities changed for " + set.id);
                return;
            }
            for (Piece piece : set.pieces) {
                ArmorItem armor = (ArmorItem) PoweredArmorRegistration.item(piece.name);
                int index = piece.type.ordinal();
                if (armor.getDefense() != DEFENSE[index] || armor.getMaxDamage() != DURABILITY[index]) {
                    helper.fail("Armor stats changed for " + piece.name);
                    return;
                }
                String expectedLayer = piece.slot == EquipmentSlot.LEGS ? "starmetal_2" : "starmetal_1";
                String actual = ((PoweredArmorItem) armor).getArmorTexture(new ItemStack(armor), null,
                        piece.slot, null);
                if (!("hbm:textures/armor/" + expectedLayer + ".png").equals(actual)) {
                    helper.fail("Wrong armor layer for " + piece.name);
                    return;
                }
            }
        }
        helper.succeed();
    }

    /** Reads the material through the registration without repeating its concrete field list. */
    private record HbmArmorMaterialView(String id) {
        boolean matches(GameTestHelper helper, SetDef set) {
            var material = PoweredArmorRegistration.material(id);
            if (material == null || material.getDurabilityMultiplier() != 150
                    || material.getEnchantmentValue() != set.enchantment || material.getToughness() != 0F
                    || material.getKnockbackResistance() != 0F) {
                helper.fail("Armor material changed for " + id);
                return false;
            }
            Item repair = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", set.repair));
            Ingredient ingredient = material.getRepairIngredient();
            if (repair == Items.AIR || ingredient.isEmpty() || !ingredient.test(new ItemStack(repair))
                    || ingredient.test(new ItemStack(Items.DIRT))) {
                helper.fail("Repair ingredient changed for " + id);
                return false;
            }
            return true;
        }
    }

    @GameTest(template = "empty")
    public static void poweredArmorSteamSuit(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        for (Piece piece : SETS.get(0).pieces) {
            String name = "steamsuit_" + piece.name.substring(piece.name.indexOf('_') + 1);
            Item item = PoweredArmorRegistration.item(name);
            if (!(item instanceof DeshArmorItem armor) || armor.getMaxFuel() != 64_000
                    || armor.getFillRate() != 500 || armor.getConsumption() != 50 || armor.getDrain() != 1) {
                helper.fail(name + " is not the original 64,000/500/50/1 steam tank");
                return;
            }
            ItemStack stack = new ItemStack(item);
            if (armor.getFuel(stack) != 64_000) {
                helper.fail(name + " does not start with a full steam tank");
                return;
            }
            armor.drain(stack);
            if (armor.getFuel(stack) != 63_999) {
                helper.fail(name + " drain is not 1");
                return;
            }
            if (armor.getArmorTexture(stack, null, piece.slot, null) == null) {
                helper.fail(name + " has no armor layer");
                return;
            }
        }
        ItemStack chest = new ItemStack(PoweredArmorRegistration.item("steamsuit_plate"));
        var modifiers = chest.getAttributeModifiers(EquipmentSlot.CHEST);
        boolean found = modifiers.entries().stream().anyMatch(entry ->
                entry.getKey() == Attributes.MOVEMENT_SPEED
                && Math.abs(entry.getValue().getAmount() + 0.025D) < 1.0E-9D
                && entry.getValue().getOperation() == AttributeModifier.Operation.MULTIPLY_BASE);
        if (!found) {
            helper.fail("the steam suit lost its -0.025 movement speed modifier");
            return;
        }
        wear(player, "dns", 100L);
        if (!checkRecipe(helper, "steamsuit_helmet", new String[]{"DCD", "CXC", " F "},
                Map.of('D', "ingot_desh", 'C', "plate_copper", 'X', "steel_helmet", 'F', "gas_mask_filter"),
                Map.of("ingot_desh", 2, "plate_copper", 3, "steel_helmet", 1, "gas_mask_filter", 1), 1)) return;
        if (!checkRecipe(helper, "steamsuit_plate", new String[]{"C C", "DXD", "CFC"},
                Map.of('D', "ingot_desh", 'C', "plate_copper", 'X', "steel_plate", 'F', "tank_steel"),
                Map.of("ingot_desh", 2, "plate_copper", 4, "steel_plate", 1, "tank_steel", 1), 1)) return;
        if (!checkRecipe(helper, "steamsuit_legs", new String[]{"CCC", "DXD", "C C"},
                Map.of('D', "ingot_desh", 'C', "plate_copper", 'X', "steel_legs"),
                Map.of("ingot_desh", 2, "plate_copper", 5, "steel_legs", 1), 1)) return;
        if (!checkRecipe(helper, "steamsuit_boots", new String[]{"C C", "DXD"},
                Map.of('D', "ingot_desh", 'C', "plate_copper", 'X', "steel_boots"),
                Map.of("ingot_desh", 2, "plate_copper", 2, "steel_boots", 1), 1)) return;
        helper.succeed();
    }

    private static boolean checkRecipe(GameTestHelper helper, String name, String[] pattern,
            Map<Character, String> keys, Map<String, Integer> counts, int resultCount) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name)).orElse(null);
        if (!(recipe instanceof ShapedRecipe shaped)) {
            helper.fail("Missing shaped recipe " + name);
            return false;
        }
        if (shaped.getWidth() != pattern[0].length() || shaped.getHeight() != pattern.length) {
            helper.fail("Wrong pattern size for " + name);
            return false;
        }
        TransientCraftingContainer grid = grid(keys, pattern);
        if (!shaped.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + name + " does not match its own pattern");
            return false;
        }
        ItemStack result = shaped.assemble(grid, helper.getLevel().registryAccess());
        if (result.getItem() != PoweredArmorRegistration.item(name) || result.getCount() != resultCount) {
            helper.fail("Wrong result for " + name);
            return false;
        }
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            ItemStack ingredientStack = stack(entry.getKey());
            int found = 0;
            for (Ingredient ingredient : shaped.getIngredients()) {
                if (ingredient.test(ingredientStack)) found++;
            }
            if (found != entry.getValue()) {
                helper.fail("Recipe " + name + " uses " + entry.getKey() + " " + found + " times, expected "
                        + entry.getValue());
                return false;
            }
        }
        TransientCraftingContainer wrong = grid(keys, pattern);
        wrong.setItem(0, new ItemStack(Items.DIRT));
        if (shaped.matches(wrong, helper.getLevel())) {
            helper.fail("Recipe " + name + " accepted dirt");
            return false;
        }
        return true;
    }

    private static TransientCraftingContainer grid(Map<Character, String> keys, String[] pattern) {
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        TransientCraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
        for (int row = 0; row < pattern.length; row++) {
            for (int col = 0; col < pattern[row].length(); col++) {
                char key = pattern[row].charAt(col);
                if (key == ' ') continue;
                grid.setItem(col + row * 3, stack(keys.get(key)));
            }
        }
        return grid;
    }

    private static ItemStack stack(String id) {
        ResourceLocation location = id.contains(":") ? new ResourceLocation(id) : new ResourceLocation("hbm", id);
        return new ItemStack(BuiltInRegistries.ITEM.get(location));
    }

    private static void wear(Player player, String set, long charge) {
        for (SetDef def : SETS) {
            if (!def.id.equals(set)) continue;
            for (Piece piece : def.pieces) {
                ItemStack stack = new ItemStack(PoweredArmorRegistration.item(piece.name));
                ((PoweredArmorItem) stack.getItem()).setCharge(stack, charge);
                player.setItemSlot(piece.slot, stack);
            }
            return;
        }
        throw new IllegalArgumentException("Unknown powered set " + set);
    }

    private static boolean allCharges(Player player, String set, long expected) {
        for (SetDef def : SETS) {
            if (!def.id.equals(set)) continue;
            for (Piece piece : def.pieces) {
                ItemStack stack = player.getItemBySlot(piece.slot);
                if (!(stack.getItem() instanceof PoweredArmorItem item)
                        || item.getCharge(stack) != expected) return false;
            }
            return true;
        }
        return false;
    }
}
