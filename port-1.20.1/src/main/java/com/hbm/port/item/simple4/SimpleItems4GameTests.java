package com.hbm.port.item.simple4;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.item.kits.InfiniteFluidItem;
import com.hbm.port.item.loot2.HotItem;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.anvil.AnvilSmithingHotRecipe;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.RecordItem;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Game tests for the pinwheel, the dusted steel chain, the discs, the chemistry sets and the containment box. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class SimpleItems4GameTests {
    private static Item item(String id) {
        return SimpleItems4.item(id);
    }

    @GameTest(template = "empty")
    public static void itemsAreRegistered(GameTestHelper helper) {
        for (String id : SimpleItems4.ids()) {
            if (item(id) == null) { helper.fail("Missing " + id); return; }
        }
        for (String id : List.of("chemistry_set", "chemistry_set_boron", "containment_box", "record_lc", "record_ss", "record_vc")) {
            if (new ItemStack(item(id)).getMaxStackSize() != 1) { helper.fail(id + " must not stack"); return; }
        }
        if (new ItemStack(item("ingot_steel_dusted")).getMaxStackSize() != 64) { helper.fail("dusted steel must stack"); return; }
        if (SimpleItems4.ids().size() != 17) { helper.fail("Unexpected item count " + SimpleItems4.ids().size()); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pinwheelIsAnInfiniteChlorineSource(GameTestHelper helper) {
        if (!(item("chlorine_pinwheel") instanceof InfiniteFluidItem pinwheel)
                || pinwheel.type() != HbmFluids.CHLORINE || pinwheel.amount() != 1 || pinwheel.chance() != 2) {
            helper.fail("chlorine_pinwheel must be ItemInfiniteFluid(CHLORINE, 1, 2)"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dustedSteelShrinksItsHeatWindow(GameTestHelper helper) {
        for (int forged = 0; forged < SimpleItems4.DUSTED_LEVELS; forged++) {
            Item dusted = item(SimpleItems4.dustedId(forged));
            if (!(dusted instanceof SimpleItems4.DustedSteelItem steel) || steel.forged() != forged
                    || steel.maxHeat() != 200 - forged * 10) {
                helper.fail("Wrong heat window for forged level " + forged); return;
            }
            ItemStack stack = HotItem.heatUp(new ItemStack(dusted));
            if (stack.getTag().getInt(HotItem.TAG_HEAT) != 200 - forged * 10) { helper.fail("heatUp value at level " + forged); return; }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void forgingChainLeadsToChainsteel(GameTestHelper helper) {
        for (int forged = 0; forged < 10; forged++) {
            Item from = item(SimpleItems4.dustedId(forged));
            Item to = forged == 9 ? ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, "ingot_chainsteel"))
                    : item(SimpleItems4.dustedId(forged + 1));
            AnvilSmithingHotRecipe found = null;
            for (var recipe : AnvilRecipes.getSmithing()) {
                if (recipe instanceof AnvilSmithingHotRecipe hot && recipe.getSimpleOutput().is(to)) found = hot;
            }
            if (found == null) { helper.fail("No smithing recipe into " + to + " at level " + forged); return; }
            ItemStack cold = new ItemStack(from);
            ItemStack warm = HotItem.heatUp(new ItemStack(from), 1D);
            if (found.matches(cold, warm) || !found.matches(warm, warm)) { helper.fail("Hot rule at level " + forged); return; }
            if (!found.getOutput(warm, warm).is(to)) { helper.fail("Wrong output at level " + forged); return; }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chemistrySetsStayInTheGrid(GameTestHelper helper) {
        Item set = item("chemistry_set");
        Item boron = item("chemistry_set_boron");
        ItemStack first = new ItemStack(set);
        if (!set.hasCraftingRemainingItem(first)) { helper.fail("The set must come back from a craft"); return; }
        ItemStack back = set.getCraftingRemainingItem(first);
        if (!back.is(set) || back.getDamageValue() != 1) { helper.fail("One use must cost one damage: " + back); return; }
        ItemStack worn = new ItemStack(set);
        worn.setDamageValue(99);
        if (!set.getCraftingRemainingItem(worn).isEmpty()) { helper.fail("The hundredth use must consume the set"); return; }
        ItemStack unbreakable = new ItemStack(boron);
        ItemStack boronBack = boron.getCraftingRemainingItem(unbreakable);
        if (!boronBack.is(boron) || boronBack.getDamageValue() != 0 || boron.getMaxDamage(unbreakable) != 0) {
            helper.fail("The boron set must never wear out"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void discsPlayTheOriginalTracks(GameTestHelper helper) {
        String[][] expected = {{"record_lc", "music.recordLambdaCore"}, {"record_ss", "music.recordSectorSweep"},
                {"record_vc", "music.recordVortalCombat"}};
        for (String[] row : expected) {
            if (!(item(row[0]) instanceof RecordItem disc)) { helper.fail(row[0] + " is not a record"); return; }
            if (disc.getSound() != HbmSounds.get(row[1])) {
                helper.fail(row[0] + " plays " + disc.getSound().getLocation()); return;
            }
            if (disc.getLengthInTicks() < 2000) { helper.fail(row[0] + " is too short: " + disc.getLengthInTicks()); return; }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void containmentBoxKeepsOneOfEach(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ItemStack box = new ItemStack(item("containment_box"));
        ContainmentBox.Inventory inv = new ContainmentBox.Inventory(player, box);
        inv.setItem(0, new ItemStack(Items.DIAMOND, 5));
        inv.setItem(19, new ItemStack(Items.GOLD_INGOT));
        if (inv.getItem(0).getCount() != 1) { helper.fail("Slots hold one item"); return; }
        ContainmentBox.Inventory again = new ContainmentBox.Inventory(player, box);
        if (!again.getItem(0).is(Items.DIAMOND) || !again.getItem(19).is(Items.GOLD_INGOT) || !again.getItem(7).isEmpty()) {
            helper.fail("The contents must survive in the NBT"); return;
        }
        Item crate = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, "crate_steel"));
        if (again.canPlaceItem(3, new ItemStack(crate)) || !again.canPlaceItem(3, new ItemStack(Items.DIRT))) {
            helper.fail("Storage crates must be refused"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void containmentMenuHasTheOriginalLayout(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ItemStack box = new ItemStack(item("containment_box"));
        player.getInventory().setItem(0, box);
        ContainmentBox.Menu menu = new ContainmentBox.Menu(7, player.getInventory(), new ContainmentBox.Inventory(player, box));
        if (menu.slots.size() != 20 + 36) { helper.fail("Slot count " + menu.slots.size()); return; }
        if (menu.slots.get(0).x != 43 || menu.slots.get(0).y != 18 || menu.slots.get(19).x != 43 + 4 * 18
                || menu.slots.get(19).y != 18 + 3 * 18 || menu.slots.get(20).y != 104 || menu.slots.get(47).y != 162) {
            helper.fail("Slot positions differ from the original"); return;
        }
        player.getInventory().setItem(1, new ItemStack(Items.IRON_INGOT, 3));
        menu.quickMoveStack(player, 47 + 1);
        if (!menu.slots.get(0).getItem().is(Items.IRON_INGOT) || menu.slots.get(0).getItem().getCount() != 1) {
            helper.fail("Shift-click must put one item into the first free slot: " + menu.slots.get(0).getItem()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesExist(GameTestHelper helper) {
        for (String name : List.of("ingot_steel_dusted", "chemistry_set", "chemistry_set_boron", "containment_box",
                "vent_chlorine_seal", "record_lc", "record_ss", "record_vc", "ingot_steel_dusted_heated",
                "ingot_steel_dusted_9_heated")) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, name)).isEmpty()) {
                helper.fail("Missing recipe " + name); return;
            }
        }
        helper.succeed();
    }

    private static ItemStack tank(int fluid) {
        ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, "fluid_tank_full")));
        stack.getOrCreateTag().putInt("Fluid", fluid);
        return stack;
    }

    private static boolean anyIngredient(net.minecraft.world.item.crafting.Recipe<?> recipe, ItemStack... accepted) {
        return recipe.getIngredients().stream().anyMatch(ingredient -> {
            for (ItemStack stack : accepted) if (!ingredient.test(stack)) return false;
            return true;
        });
    }

    @GameTest(template = "empty")
    public static void chemistryRecipesAcceptEitherSetAndTheRightTank(GameTestHelper helper) {
        var manager = helper.getLevel().getRecipeManager();
        ItemStack glass = new ItemStack(item("chemistry_set"));
        ItemStack boron = new ItemStack(item("chemistry_set_boron"));
        for (String name : List.of("ball_dynamite", "ball_tnt", "ingot_c4", "powder_bakelite")) {
            var recipe = manager.byKey(new ResourceLocation(HbmPort.MOD_ID, name));
            if (recipe.isEmpty()) { helper.fail("Missing recipe " + name); return; }
            if (!anyIngredient(recipe.get(), glass, boron)) { helper.fail(name + " must accept both chemistry sets"); return; }
        }
        var tnt = manager.byKey(new ResourceLocation(HbmPort.MOD_ID, "ball_tnt")).get();
        if (!anyIngredient(tnt, tank(20)) || anyIngredient(tnt, tank(21))) { helper.fail("ball_tnt wants the aromatics tank only"); return; }
        var c4 = manager.byKey(new ResourceLocation(HbmPort.MOD_ID, "ingot_c4")).get();
        if (!anyIngredient(c4, tank(21)) || anyIngredient(c4, tank(20))) { helper.fail("ingot_c4 wants the unsaturateds tank only"); return; }
        var express = manager.byKey(new ResourceLocation(HbmPort.MOD_ID, "early1/conveyor_express"));
        if (express.isEmpty() || !anyIngredient(express.get(), tank(64)) || anyIngredient(express.get(), tank(3))) {
            helper.fail("conveyor_express wants the lubricant tank"); return;
        }
        helper.succeed();
    }
}
