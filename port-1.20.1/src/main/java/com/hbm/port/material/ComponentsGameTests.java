package com.hbm.port.material;

import com.hbm.port.HbmPort;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ComponentsGameTests {
    @GameTest(template = "empty")
    public static void polymerPlateRecipes(GameTestHelper helper) {
        ItemStack plate = new ItemStack(Components.PLATE_POLYMER.get());
        TagKey<net.minecraft.world.item.Item> tag = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "plates/polymer"));
        if (!plate.is(tag)) {
            helper.fail("Missing forge:plates/polymer tag");
            return;
        }
        checkResult(helper, "plate_polymer_from_asbestos", 16);
        checkResult(helper, "plate_polymer_from_wool", 4);
        checkResult(helper, "plate_polymer_from_brick", 4);
        checkResult(helper, "plate_polymer_from_nether_brick", 4);
        Recipe<?> tank = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", "tank_steel")).orElse(null);
        if (tank == null || !tank.getResultItem(helper.getLevel().registryAccess()).is(Components.TANK_STEEL.get())
                || tank.getResultItem(helper.getLevel().registryAccess()).getCount() != 2) {
            helper.fail("Incorrect steel tank recipe");
            return;
        }
        checkResultItem(helper, "gear_large", Components.GEAR_LARGE.get(), 1);
        checkResultItem(helper, "gear_large_steel", Components.GEAR_LARGE_STEEL.get(), 1);
        ItemStack ironPlate = new ItemStack(Components.PLATE_IRON.get());
        TagKey<net.minecraft.world.item.Item> ironTag = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "plates/iron"));
        if (!ironPlate.is(ironTag)) {
            helper.fail("Missing forge:plates/iron tag");
            return;
        }
        checkResultItem(helper, "plate_iron_from_ingots", Components.PLATE_IRON.get(), 4);
        checkResultItem(helper, "coil_copper_torus_from_iron_plate", com.hbm.port.material.parts.PartsRegistration.item("coil_copper_torus"), 2);
        checkResultItem(helper, "motor_from_iron_plate", com.hbm.port.material.parts.PartsRegistration.item("motor"), 2);
        helper.succeed();
    }

    private static void checkResultItem(GameTestHelper helper, String name, net.minecraft.world.item.Item item, int count) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name)).orElse(null);
        if (recipe == null) {
            helper.fail("Missing recipe " + name);
            return;
        }
        ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
        if (!result.is(item) || result.getCount() != count) helper.fail("Incorrect result for " + name);
    }

    private static void checkResult(GameTestHelper helper, String name, int count) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name)).orElse(null);
        if (recipe == null) {
            helper.fail("Missing recipe " + name);
            return;
        }
        ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
        if (!result.is(Components.PLATE_POLYMER.get()) || result.getCount() != count) {
            helper.fail("Incorrect result for " + name);
        }
    }
}
