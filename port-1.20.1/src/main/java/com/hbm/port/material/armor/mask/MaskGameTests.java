package com.hbm.port.material.armor.mask;

import com.hbm.port.HbmPort;
import com.hbm.port.material.ExtraMaterialsRegistration;
import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.material.hazmat.HazmatRegistration;
import com.hbm.port.material.missing2.MissingItems2Registration;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Game tests for the mask slice: registration, original stats, rad/hazard values, filters + NBT. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class MaskGameTests {
    private static final String[] GAS_MASKS = {"gas_mask_m65", "gas_mask_mono", "gas_mask_olde"};
    private static final String[] PLAIN_MASKS = {"mask_rag", "mask_piss", "asbestos_helmet"};
    private static final String[] FILTERS = {"gas_mask_filter_mono", "gas_mask_filter_combo",
            "gas_mask_filter_rag", "gas_mask_filter_piss"};
    private static final String[] ALL_NEW = {
            "gas_mask_m65", "gas_mask_mono", "gas_mask_olde", "mask_rag", "mask_piss", "asbestos_helmet",
            "gas_mask_filter_mono", "gas_mask_filter_combo", "gas_mask_filter_rag", "gas_mask_filter_piss"};

    @GameTest(template = "empty")
    public static void registrationAndStats(GameTestHelper helper) {
        for (String name : ALL_NEW) {
            Item item = MaskRegistration.item(name);
            if (item == null || BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", name)) != item
                    || !item.getDescriptionId().equals("item.hbm." + name)) {
                helper.fail("Missing or mis-keyed item " + name);
                return;
            }
        }
        for (String name : GAS_MASKS) {
            Item item = MaskRegistration.item(name);
            if (!(item instanceof GasMaskArmorItem mask) || mask.getType() != ArmorItem.Type.HELMET
                    || mask.getEquipmentSlot() != EquipmentSlot.HEAD || mask.getMaxDamage() != 165
                    || mask.getDefense() != 2 || mask.getMaterial().getEnchantmentValue() != 9
                    || mask.getMaterial() != net.minecraft.world.item.ArmorMaterials.IRON
                    || !mask.getMaterial().getRepairIngredient().test(new ItemStack(net.minecraft.world.item.Items.IRON_INGOT))
                    || new ItemStack(item).getMaxStackSize() != 1) {
                helper.fail(name + " lost its original iron helmet stats");
                return;
            }
        }
        checkPlain(helper, "mask_rag", 1650, 1, 0);
        checkPlain(helper, "mask_piss", 1650, 1, 0);
        checkPlain(helper, "asbestos_helmet", 220, 1, 5);
        Item repair = MaskRegistration.material("asbestos").getRepairIngredient().getItems()[0].getItem();
        net.minecraft.world.item.ItemStack[] ragItems =
                MaskRegistration.material("rags").getRepairIngredient().getItems();
        Item ragRepair = ragItems.length == 0 ? Items.AIR : ragItems[0].getItem();
        if (repair != MissingItems2Registration.item("asbestos_cloth")
                || ragRepair != com.hbm.port.item.miscitems.MiscItemsRegistration.item("rag")) {
            helper.fail("Asbestos/rags repair ingredients are wrong");
            return;
        }
        for (String name : FILTERS) {
            Item item = MaskRegistration.item(name);
            if (!(item instanceof MaskFilterItem) || new ItemStack(item).getMaxDamage() != 20000
                    || new ItemStack(item).getMaxStackSize() != 1) {
                helper.fail(name + " is not the original 20000-durability filter");
                return;
            }
        }
        Item base = HazmatRegistration.item("gas_mask_filter");
        if (!(base instanceof MaskFilterItem) || new ItemStack(base).getMaxDamage() != 20000) {
            helper.fail("gas_mask_filter lost its filter behaviour");
            return;
        }
        helper.succeed();
    }

    private static void checkPlain(GameTestHelper helper, String name, int durability, int defense, int enchant) {
        Item item = MaskRegistration.item(name);
        String want = "hbm_" + (name.equals("asbestos_helmet") ? "asbestos" : "rags");
        if (!(item instanceof PlainMaskItem mask) || mask.getType() != ArmorItem.Type.HELMET
                || mask.getMaxDamage() != durability || mask.getDefense() != defense
                || mask.getMaterial().getEnchantmentValue() != enchant
                || mask.getMaterial().getName().equals(want) == false
                || mask.getMaterial().getToughness() != 0F || new ItemStack(item).getMaxStackSize() != 1) {
            helper.fail(name + " has wrong stats: durability " + new ItemStack(item).getMaxDamage()
                    + ", defense " + ((ArmorItem) item).getDefense());
        }
    }

    @GameTest(template = "empty")
    public static void radiationAndHazardValues(GameTestHelper helper) {
        if (!rad(helper, MaskRegistration.item("gas_mask_m65"), 0.095D)) return;
        if (!rad(helper, HazmatRegistration.item("gas_mask"), 0.07D)) return;
        for (String name : new String[]{"gas_mask_mono", "gas_mask_olde", "mask_rag", "mask_piss", "asbestos_helmet"}) {
            if (!rad(helper, MaskRegistration.item(name), 0D)) return;
        }
        if (!rad(helper, HazmatRegistration.item("hazmat_helmet"), 0.12D)) return;
        if (!rad(helper, HazmatRegistration.item("hazmat_helmet_red"), 0.2D)) return;
        if (!rad(helper, HazmatRegistration.item("hazmat_helmet_grey"), 0.4D)) return;
        if (!rad(helper, HazmatRegistration.item("hazmat_paa_helmet"), 0.34D)) return;
        if (!protection(helper, stack(MaskRegistration.item("gas_mask_m65")), Set.of(HazardClass.SAND))) return;
        if (!protection(helper, stack(HazmatRegistration.item("gas_mask")), Set.of(HazardClass.SAND, HazardClass.LIGHT))) return;
        if (!protection(helper, stack(MaskRegistration.item("gas_mask_mono")), Set.of())) return;
        if (!protection(helper, stack(MaskRegistration.item("gas_mask_olde")), Set.of())) return;
        if (!protection(helper, stack(MaskRegistration.item("mask_rag")), Set.of(HazardClass.PARTICLE_COARSE))) return;
        if (!protection(helper, stack(MaskRegistration.item("mask_piss")),
                Set.of(HazardClass.PARTICLE_COARSE, HazardClass.GAS_LUNG))) return;
        if (!protection(helper, stack(MaskRegistration.item("asbestos_helmet")),
                Set.of(HazardClass.SAND, HazardClass.LIGHT))) return;
        if (!protection(helper, stack(HazmatRegistration.item("hazmat_helmet")), Set.of(HazardClass.SAND))) return;
        if (!protection(helper, stack(HazmatRegistration.item("hazmat_paa_helmet")),
                Set.of(HazardClass.SAND, HazardClass.LIGHT))) return;
        ItemStack plate = stack(HazmatRegistration.item("hazmat_plate"));
        if (!MaskProtection.getProtection(plate).isEmpty()) {
            helper.fail("hazmat_plate must not carry mask protection");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void filterProtectionAndBlacklists(GameTestHelper helper) {
        ItemStack combo = stack(MaskRegistration.item("gas_mask_filter_combo"));
        ItemStack m65 = withFilter(MaskRegistration.item("gas_mask_m65"), combo);
        if (!protection(helper, m65, EnumSet.of(HazardClass.SAND, HazardClass.PARTICLE_COARSE,
                HazardClass.PARTICLE_FINE, HazardClass.GAS_LUNG, HazardClass.BACTERIA, HazardClass.GAS_MONOXIDE))) return;
        ItemStack mono = withFilter(MaskRegistration.item("gas_mask_mono"), combo);
        if (!protection(helper, mono, EnumSet.of(HazardClass.PARTICLE_COARSE,
                HazardClass.PARTICLE_FINE, HazardClass.GAS_MONOXIDE))) return;
        ItemStack monoFilter = withFilter(MaskRegistration.item("gas_mask_mono"),
                stack(MaskRegistration.item("gas_mask_filter_mono")));
        if (!protection(helper, monoFilter, EnumSet.of(HazardClass.PARTICLE_COARSE, HazardClass.GAS_MONOXIDE))) return;
        ItemStack olde = withFilter(MaskRegistration.item("gas_mask_olde"),
                stack(MaskRegistration.item("gas_mask_filter_rag")));
        if (!protection(helper, olde, EnumSet.of(HazardClass.PARTICLE_COARSE))) return;
        ItemStack hood = withFilter(HazmatRegistration.item("hazmat_helmet_grey"), combo);
        if (!protection(helper, hood, EnumSet.of(HazardClass.SAND, HazardClass.PARTICLE_COARSE,
                HazardClass.PARTICLE_FINE, HazardClass.GAS_LUNG, HazardClass.GAS_BLISTERING,
                HazardClass.BACTERIA, HazardClass.GAS_MONOXIDE))) return;
        ItemStack base = withFilter(HazmatRegistration.item("gas_mask"),
                stack(HazmatRegistration.item("gas_mask_filter")));
        if (!protection(helper, base, EnumSet.of(HazardClass.SAND, HazardClass.LIGHT,
                HazardClass.PARTICLE_COARSE, HazardClass.PARTICLE_FINE, HazardClass.GAS_LUNG,
                HazardClass.BACTERIA))) return;
        GasMask mask = (GasMask) MaskRegistration.item("gas_mask_mono");
        if (!mask.getBlacklist().equals(Set.of(HazardClass.GAS_LUNG, HazardClass.GAS_BLISTERING, HazardClass.BACTERIA))
                || !((GasMask) MaskRegistration.item("gas_mask_m65")).getBlacklist().equals(Set.of(HazardClass.GAS_BLISTERING))
                || !((GasMask) HazmatRegistration.item("hazmat_helmet")).getBlacklist().isEmpty()
                || ((GasMask) HazmatRegistration.item("hazmat_plate")).isFilterApplicable(new ItemStack(Items.IRON_HELMET), null)) {
            helper.fail("Mask blacklists or filter applicability are wrong");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void filterInstallDamageAndNbt(GameTestHelper helper) {
        GasMask mask = (GasMask) MaskRegistration.item("gas_mask_m65");
        ItemStack stack = new ItemStack(MaskRegistration.item("gas_mask_m65"));
        if (mask.getFilter(stack) != null) {
            helper.fail("A fresh mask must have no filter");
            return;
        }
        mask.installFilter(stack, null);
        if (mask.getFilter(stack) != null) {
            helper.fail("Installing a null filter must be a no-op");
            return;
        }
        ItemStack filter = new ItemStack(MaskRegistration.item("gas_mask_filter_combo"));
        filter.setDamageValue(19900);
        mask.installFilter(stack, filter);
        ItemStack fitted = mask.getFilter(stack);
        if (fitted == null || fitted.getItem() != filter.getItem() || fitted.getDamageValue() != 19900
                || !stack.getTag().contains(GasMaskFilters.FILTER_KEY)) {
            helper.fail("Installed filter did not round-trip through the hfrFilter tag");
            return;
        }
        CompoundTag saved = new CompoundTag();
        stack.save(saved);
        ItemStack loaded = ItemStack.of(saved);
        ItemStack reloaded = mask.getFilter(loaded);
        if (reloaded == null || reloaded.getDamageValue() != 19900) {
            helper.fail("Filter was lost in an NBT save/load round-trip");
            return;
        }
        mask.damageFilter(stack, 50);
        if (mask.getFilter(stack) == null || mask.getFilter(stack).getDamageValue() != 19950) {
            helper.fail("damageFilter did not wear the fitted filter");
            return;
        }
        mask.damageFilter(stack, 100);
        if (mask.getFilter(stack) != null) {
            helper.fail("An over-damaged filter must be removed");
            return;
        }
        mask.installFilter(stack, new ItemStack(MaskRegistration.item("gas_mask_filter_rag")));
        GasMaskFilters.remove(stack);
        if (mask.getFilter(stack) != null || stack.getTag().contains(GasMaskFilters.FILTER_KEY)) {
            helper.fail("removeFilter left the filter behind");
            return;
        }
        ItemStack plain = new ItemStack(MaskRegistration.item("gas_mask_filter_mono"));
        GasMaskFilters.install(plain, new ItemStack(MaskRegistration.item("gas_mask_filter_rag")));
        GasMaskFilters.damage(plain, 5);
        if (GasMaskFilters.get(plain) != null && GasMaskFilters.get(plain).getDamageValue() != 5) {
            helper.fail("Shared filter util damaged the wrong stack");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void filterItemUseAndRecipes(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ItemStack helmet = new ItemStack(MaskRegistration.item("gas_mask_m65"));
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        ItemStack held = new ItemStack(MaskRegistration.item("gas_mask_filter_combo"));
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        GasMask mask = (GasMask) MaskRegistration.item("gas_mask_m65");
        var first = ((MaskFilterItem) held.getItem()).use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (!first.getObject().isEmpty() || mask.getFilter(helmet) == null
                || mask.getFilter(helmet).getItem() != held.getItem()) {
            helper.fail("MaskFilterItem.use did not install into the worn mask");
            return;
        }
        ItemStack second = new ItemStack(MaskRegistration.item("gas_mask_filter_rag"));
        player.setItemInHand(InteractionHand.MAIN_HAND, second);
        var swap = ((MaskFilterItem) second.getItem()).use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (swap.getObject().getItem() != held.getItem()
                || mask.getFilter(helmet).getItem() != second.getItem()) {
            helper.fail("MaskFilterItem.use did not swap the fitted filter back out");
            return;
        }
        player.setShiftKeyDown(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, helmet);
        ((GasMaskArmorItem) helmet.getItem()).use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
        if (mask.getFilter(helmet) != null) {
            helper.fail("Sneak-use did not remove the filter from the mask");
            return;
        }
        String[] recipes = {"gas_mask_m65", "gas_mask_mono", "gas_mask_olde", "mask_rag", "mask_piss",
                "asbestos_helmet", "gas_mask_filter_mono", "gas_mask_filter_combo",
                "gas_mask_filter_rag", "gas_mask_filter_piss"};
        for (String name : recipes) {
            var recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name)).orElse(null);
            if (!(recipe instanceof net.minecraft.world.item.crafting.ShapedRecipe shaped)) {
                helper.fail("Missing shaped recipe " + name);
                return;
            }
            Item result = MaskRegistration.item(name);
            if (!shaped.getResultItem(helper.getLevel().registryAccess()).is(result)) {
                helper.fail("Recipe " + name + " has the wrong result");
                return;
            }
        }
        if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", "gas_mask_filter")).isPresent()) {
            helper.fail("The hazmat slice deliberately leaves the gas_mask_filter recipe absent");
            return;
        }
        if (!checkIngredient(helper, "mask_rag", MissingItems2Registration.item("rag_damp"), 3)) return;
        if (!checkIngredient(helper, "gas_mask_olde", net.minecraft.world.item.Items.LEATHER, 4)) return;
        if (!checkIngredient(helper, "asbestos_helmet", MissingItems2Registration.item("asbestos_cloth"), 5)) return;
        if (!checkIngredient(helper, "asbestos_helmet", ExtraMaterialsRegistration.item("plate_gold"), 1)) return;
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeEntries(GameTestHelper helper) {
        List<Item> creative = MaskRegistration.creativeItems();
        if (creative.size() != ALL_NEW.length || new HashSet<>(creative).size() != ALL_NEW.length) {
            helper.fail("Expected " + ALL_NEW.length + " unique creative entries, got " + creative.size());
            return;
        }
        for (String name : ALL_NEW) {
            if (!creative.contains(MaskRegistration.item(name))) {
                helper.fail("Missing creative entry for " + name);
                return;
            }
        }
        helper.succeed();
    }

    private static ItemStack stack(Item item) {
        return new ItemStack(item);
    }

    private static ItemStack withFilter(Item maskItem, ItemStack filter) {
        ItemStack stack = new ItemStack(maskItem);
        ((GasMask) maskItem).installFilter(stack, filter);
        return stack;
    }

    private static boolean rad(GameTestHelper helper, Item item, double expected) {
        double actual = HazmatRegistration.getRadiationResistance(new ItemStack(item));
        if (Math.abs(actual - expected) > 1E-9) {
            helper.fail(item + " has radiation resistance " + actual + " instead of " + expected);
            return false;
        }
        return true;
    }

    private static boolean protection(GameTestHelper helper, ItemStack stack, Set<HazardClass> expected) {
        Set<HazardClass> actual = MaskProtection.getProtection(stack);
        if (!actual.equals(expected)) {
            helper.fail(stack.getItem() + " protects against " + actual + " instead of " + expected);
            return false;
        }
        return true;
    }

    private static boolean checkIngredient(GameTestHelper helper, String recipeName, Item item, int expected) {
        var recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", recipeName)).orElse(null);
        if (!(recipe instanceof net.minecraft.world.item.crafting.ShapedRecipe shaped)) return false;
        int found = 0;
        for (var ingredient : shaped.getIngredients()) {
            if (ingredient.test(new ItemStack(item))) found++;
        }
        if (found != expected) {
            helper.fail("Recipe " + recipeName + " uses " + item + " " + found + " times, expected " + expected);
            return false;
        }
        return true;
    }
}
