package com.hbm.port.item.bobmazon;

import com.hbm.port.HbmPort;
import com.hbm.port.item.food.FoodRegistration;
import com.hbm.port.machine.satellite.SatelliteRegistration;
import com.hbm.port.material.missing2.MissingItems2Registration;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the Bobmazon catalog: registration, the exact retained offer table, page
 * mapping, cap payment, crate spawn at y = 300 with the original -0.5 x 4 motion, the impact drop,
 * the {@code page} NBT round trip, the count table and the original crafting recipe.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class BobmazonGameTests {
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
    private static final float EPSILON = 1.0E-4F;

    private record Expect(String id, int count, BobmazonOffers.Requirement requirement, int cost,
                          int rating, int sourceIndex) { }

    private static final Expect[] STANDARD_TABLE = {
            new Expect("minecraft:torch", 64, BobmazonOffers.Requirement.NONE, 2, 0, 0),
            new Expect("hbm:definitelyfood", 16, BobmazonOffers.Requirement.NONE, 4, 0, 1),
            new Expect("hbm:nitra", 4, BobmazonOffers.Requirement.CHEMICS, 16, 0, 2),
            // loot2: gun oil (source 3) and matchstick (source 5) restored in source order.
            new Expect("hbm:gun_kit_1", 1, BobmazonOffers.Requirement.ASSEMBLY, 16, 0, 3),
            new Expect("hbm:geiger_counter", 1, BobmazonOffers.Requirement.NONE, 16, 0, 4),
            new Expect("hbm:matchstick", 16, BobmazonOffers.Requirement.STEEL, 2, 0, 5),
            new Expect("hbm:blueprint_folder", 1, BobmazonOffers.Requirement.ASSEMBLY, 64, 0, 6),
            new Expect("hbm:blueprint_folder_discover", 1, BobmazonOffers.Requirement.OIL, 256, 0, 7),
            // recipes2b: vending machine (source 8; source 9 has no flattened variant), flowers,
            // extended concretes, snowglobes and plushies.
            new Expect("hbm:vending_machine", 1, BobmazonOffers.Requirement.CHEMICS, 64, 0, 8),
            new Expect("hbm:vending_machine", 1, BobmazonOffers.Requirement.CHEMICS, 64, 0, 9),
            new Expect("minecraft:jungle_sapling", 1, BobmazonOffers.Requirement.STEEL, 12, 9, 10),
            new Expect("hbm:plant_flower", 1, BobmazonOffers.Requirement.STEEL, 16, 5, 11),
            new Expect("hbm:plant_flower_tobacco", 1, BobmazonOffers.Requirement.STEEL, 16, 9, 12),
            new Expect("hbm:plant_flower_nightshade", 1, BobmazonOffers.Requirement.STEEL, 16, 3, 13),
            new Expect("hbm:plant_flower_weed", 1, BobmazonOffers.Requirement.STEEL, 4, 10, 14),
            new Expect("hbm:plant_flower_cd0", 1, BobmazonOffers.Requirement.NUCLEAR, 64, 8, 15),
            new Expect("hbm:concrete_colored_ext", 16, BobmazonOffers.Requirement.CHEMICS, 4, 0, 16),
            new Expect("hbm:concrete_colored_ext_machine_stripe", 16, BobmazonOffers.Requirement.CHEMICS, 4, 0, 16),
            new Expect("hbm:concrete_colored_ext_indigo", 16, BobmazonOffers.Requirement.CHEMICS, 4, 0, 16),
            new Expect("hbm:concrete_colored_ext_purple", 16, BobmazonOffers.Requirement.CHEMICS, 4, 0, 16),
            new Expect("hbm:concrete_colored_ext_pink", 16, BobmazonOffers.Requirement.CHEMICS, 4, 0, 16),
            new Expect("hbm:concrete_colored_ext_hazard", 16, BobmazonOffers.Requirement.CHEMICS, 4, 0, 16),
            new Expect("hbm:concrete_colored_ext_sand", 16, BobmazonOffers.Requirement.CHEMICS, 4, 0, 16),
            new Expect("hbm:concrete_colored_ext_bronze", 16, BobmazonOffers.Requirement.CHEMICS, 4, 0, 16),
            new Expect("hbm:snowglobe", 1, BobmazonOffers.Requirement.CHEMICS, 128, 0, 17),
            new Expect("hbm:snowglobe_rivetcity", 1, BobmazonOffers.Requirement.CHEMICS, 128, 0, 17),
            new Expect("hbm:snowglobe_tenpennytower", 1, BobmazonOffers.Requirement.CHEMICS, 128, 0, 17),
            new Expect("hbm:snowglobe_lucky38", 1, BobmazonOffers.Requirement.CHEMICS, 128, 0, 17),
            new Expect("hbm:snowglobe_sierramadre", 1, BobmazonOffers.Requirement.CHEMICS, 128, 0, 17),
            new Expect("hbm:snowglobe_prydwen", 1, BobmazonOffers.Requirement.CHEMICS, 128, 0, 17),
            new Expect("hbm:plushie_yomi", 1, BobmazonOffers.Requirement.OIL, 16, 10, 18),
            new Expect("hbm:plushie_numbernine", 1, BobmazonOffers.Requirement.OIL, 16, 10, 18),
            new Expect("hbm:plushie_hundun", 1, BobmazonOffers.Requirement.OIL, 16, 0, 18),
            new Expect("hbm:plushie_derg", 1, BobmazonOffers.Requirement.OIL, 16, 0, 18)};

    private static final Expect[] SPECIAL_TABLE = {
            new Expect("minecraft:iron_ingot", 64, BobmazonOffers.Requirement.STEEL, 1, 0, 0),
            new Expect("hbm:ingot_steel", 64, BobmazonOffers.Requirement.STEEL, 1, 0, 1),
            new Expect("hbm:ingot_copper", 64, BobmazonOffers.Requirement.STEEL, 1, 0, 2),
            new Expect("hbm:ingot_red_copper", 64, BobmazonOffers.Requirement.STEEL, 1, 0, 3),
            new Expect("hbm:ingot_titanium", 64, BobmazonOffers.Requirement.STEEL, 1, 0, 4),
            new Expect("hbm:ingot_tungsten", 64, BobmazonOffers.Requirement.STEEL, 1, 0, 5),
            new Expect("hbm:ingot_cobalt", 64, BobmazonOffers.Requirement.STEEL, 1, 0, 6),
            new Expect("hbm:ingot_desh", 64, BobmazonOffers.Requirement.STEEL, 1, 0, 7),
            new Expect("hbm:ingot_tantalium", 64, BobmazonOffers.Requirement.STEEL, 5, 0, 8),
            new Expect("hbm:ingot_bismuth", 16, BobmazonOffers.Requirement.STEEL, 5, 0, 9),
            new Expect("hbm:ingot_schrabidium", 16, BobmazonOffers.Requirement.STEEL, 5, 0, 10),
            // oreproc2: ingot_euphemium retained (source 11, STEEL, 16 caps, stack of 8).
            new Expect("hbm:ingot_euphemium", 8, BobmazonOffers.Requirement.STEEL, 16, 0, 11),
            new Expect("hbm:ingot_dineutronium", 1, BobmazonOffers.Requirement.STEEL, 16, 0, 12),
            // recipes2b: ingot_starmetal (source 13, STEEL, 8 caps).
            new Expect("hbm:ingot_starmetal", 16, BobmazonOffers.Requirement.STEEL, 8, 0, 13),
            new Expect("hbm:ingot_semtex", 16, BobmazonOffers.Requirement.STEEL, 1, 0, 14),
            new Expect("hbm:ingot_u235", 16, BobmazonOffers.Requirement.STEEL, 1, 0, 15),
            new Expect("hbm:ingot_pu239", 16, BobmazonOffers.Requirement.STEEL, 1, 0, 16),
            // loot2: ammo container, gun oil, repair kit, loot crates, chainsteel, brittle spade.
            new Expect("hbm:ammo_container", 16, BobmazonOffers.Requirement.STEEL, 5, 0, 17),
            // kits1 + weapons1: all 55 special offers, including source 52 Maid's and source 54 Frenchie's kits.
            new Expect("hbm:nuke_starter_kit", 1, BobmazonOffers.Requirement.STEEL, 5, 0, 18),
            new Expect("hbm:nuke_advanced_kit", 1, BobmazonOffers.Requirement.STEEL, 5, 0, 19),
            new Expect("hbm:nuke_commercially_kit", 1, BobmazonOffers.Requirement.STEEL, 5, 0, 20),
            new Expect("hbm:boy_kit", 1, BobmazonOffers.Requirement.STEEL, 5, 0, 21),
            new Expect("hbm:prototype_kit", 1, BobmazonOffers.Requirement.STEEL, 10, 0, 22),
            new Expect("hbm:missile_kit", 1, BobmazonOffers.Requirement.STEEL, 5, 0, 23),
            new Expect("hbm:jetpack_vector", 1, BobmazonOffers.Requirement.STEEL, 2, 0, 24),
            new Expect("hbm:jetpack_tank", 1, BobmazonOffers.Requirement.STEEL, 2, 0, 25),
            new Expect("hbm:gun_kit_1", 1, BobmazonOffers.Requirement.STEEL, 1, 0, 26),
            new Expect("hbm:gun_kit_2", 1, BobmazonOffers.Requirement.STEEL, 3, 0, 27),
            new Expect("hbm:struct_launcher_core", 1, BobmazonOffers.Requirement.STEEL, 3, 0, 28),
            new Expect("hbm:struct_launcher_core_large", 1, BobmazonOffers.Requirement.STEEL, 3, 0, 29),
            new Expect("hbm:struct_launcher", 40, BobmazonOffers.Requirement.STEEL, 7, 0, 30),
            new Expect("hbm:struct_scaffold", 11, BobmazonOffers.Requirement.STEEL, 7, 0, 31),
            new Expect("hbm:loot_10", 1, BobmazonOffers.Requirement.STEEL, 2, 0, 32),
            new Expect("hbm:loot_15", 1, BobmazonOffers.Requirement.STEEL, 2, 0, 33),
            new Expect("hbm:loot_misc", 1, BobmazonOffers.Requirement.STEEL, 2, 0, 34),
            new Expect("hbm:crate_can", 1, BobmazonOffers.Requirement.STEEL, 1, 0, 35),
            new Expect("hbm:crate_ammo", 1, BobmazonOffers.Requirement.STEEL, 2, 0, 36),
            new Expect("hbm:crucible", 1, BobmazonOffers.Requirement.STEEL, 10, 0, 37),
            new Expect("hbm:spawn_chopper", 1, BobmazonOffers.Requirement.STEEL, 10, 0, 38),
            new Expect("hbm:spawn_worm", 1, BobmazonOffers.Requirement.STEEL, 10, 0, 39),
            new Expect("hbm:spawn_ufo", 1, BobmazonOffers.Requirement.STEEL, 10, 0, 40),
            new Expect("hbm:sat_laser", 1, BobmazonOffers.Requirement.HIDDEN, 8, 0, 41),
            new Expect("hbm:sat_gerald", 1, BobmazonOffers.Requirement.HIDDEN, 32, 0, 42),
            new Expect("hbm:billet_yharonite", 4, BobmazonOffers.Requirement.HIDDEN, 16, 0, 43),
            new Expect("hbm:ingot_chainsteel", 1, BobmazonOffers.Requirement.HIDDEN, 16, 0, 44),
            new Expect("hbm:ingot_electronium", 1, BobmazonOffers.Requirement.HIDDEN, 16, 0, 45),
            new Expect("hbm:book_of_", 1, BobmazonOffers.Requirement.HIDDEN, 16, 0, 46),
            new Expect("hbm:mese_pickaxe", 1, BobmazonOffers.Requirement.HIDDEN, 16, 0, 47),
            new Expect("hbm:mysteryshovel", 1, BobmazonOffers.Requirement.HIDDEN, 16, 0, 48),
            new Expect("hbm:ntm_dirt", 1, BobmazonOffers.Requirement.HIDDEN, 16, 0, 49),
            new Expect("hbm:euphemium_kit", 1, BobmazonOffers.Requirement.HIDDEN, 64, 0, 50),
            new Expect("hbm:kit_custom", 1, BobmazonOffers.Requirement.HIDDEN, 64, 0, 51),
            new Expect("hbm:kit_custom", 1, BobmazonOffers.Requirement.HIDDEN, 64, 0, 52),
            new Expect("hbm:kit_custom", 1, BobmazonOffers.Requirement.HIDDEN, 64, 0, 53),
            new Expect("hbm:kit_custom", 1, BobmazonOffers.Requirement.HIDDEN, 32, 0, 54)};

    @GameTest(template = "empty")
    public static void catalogAndCrateAreRegistered(GameTestHelper helper) {
        Item catalog = BuiltInRegistries.ITEM.get(id("bobmazon"));
        Item hidden = BuiltInRegistries.ITEM.get(id("bobmazon_hidden"));
        if (catalog != BobmazonRegistration.CATALOG.get() || hidden != BobmazonRegistration.HIDDEN_CATALOG.get()) {
            helper.fail("The Bobmazon catalog items are not registered under their original ids"); return;
        }
        if (!catalog.getDescriptionId().equals("item.hbm.bobmazon")
                || !hidden.getDescriptionId().equals("item.hbm.bobmazon_hidden")) {
            helper.fail("A catalog item uses the wrong translation key"); return;
        }
        if (new ItemStack(catalog).getMaxStackSize() != 1 || new ItemStack(hidden).getMaxStackSize() != 1) {
            helper.fail("A catalog item is not stack size 1"); return;
        }
        if (BuiltInRegistries.ENTITY_TYPE.getOptional(id("entity_bobmazon_delivery")).isEmpty()) {
            helper.fail("The delivery crate entity is not registered as entity_bobmazon_delivery"); return;
        }
        if (BuiltInRegistries.MENU.getOptional(id("bobmazon")).isEmpty()) {
            helper.fail("The Bobmazon menu is not registered"); return;
        }
        if (BobmazonRegistration.CRATE.get().getDimensions().width != 1F
                || BobmazonRegistration.CRATE.get().getDimensions().height != 3F) {
            helper.fail("The delivery crate is not the original 1 x 3 hitbox"); return;
        }
        if (!readResource("/assets/hbm/models/item/bobmazon.json").contains("\"hbm:item/bobmazon\"")
                || !readResource("/assets/hbm/models/item/bobmazon_special.json").contains("\"hbm:item/bobmazon_special\"")) {
            helper.fail("A catalog item model is missing or points at the wrong texture"); return;
        }
        if (!Arrays.equals(readHeader("/assets/hbm/textures/item/bobmazon.png"), PNG_SIGNATURE)
                || !Arrays.equals(readHeader("/assets/hbm/textures/item/bobmazon_special.png"), PNG_SIGNATURE)
                || !Arrays.equals(readHeader("/assets/hbm/textures/gui/gui_bobmazon.png"), PNG_SIGNATURE)) {
            helper.fail("A catalog texture is missing or is not a PNG"); return;
        }
        List<Component> hiddenTooltip = new ItemStack(hidden).getTooltipLines(null, TooltipFlag.Default.NORMAL);
        if (hiddenTooltip.size() != 3
                || !hiddenTooltip.get(1).getString().equals("For a guide on how to obtain this, visit https://bit.ly/2TPgcqT")
                || !hiddenTooltip.get(2).getString().equals("No tricks this time, i promise.")) {
            helper.fail("The hidden catalog lost its original two tooltip lines"); return;
        }
        if (new ItemStack(catalog).getTooltipLines(null, TooltipFlag.Default.NORMAL).size() != 1) {
            helper.fail("The normal catalog gained tooltip lines"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void offerTableMatchesTheOriginalValues(GameTestHelper helper) {
        assertTable(helper, BobmazonOffers.STANDARD, STANDARD_TABLE);
        assertTable(helper, BobmazonOffers.SPECIAL, SPECIAL_TABLE);
        if (BobmazonOffers.originalCount(BobmazonOffers.CatalogKind.STANDARD) != 34
                || BobmazonOffers.originalCount(BobmazonOffers.CatalogKind.SPECIAL) != 55) {
            helper.fail("The original 34 standard / 55 special offer counts are not preserved"); return;
        }
        if (BobmazonOffers.pageCount(BobmazonOffers.CatalogKind.STANDARD) != 11
                || BobmazonOffers.pageCount(BobmazonOffers.CatalogKind.SPECIAL) != 18) {
            helper.fail("The page counts do not follow the original (size - 1) / 3 formula"); return;
        }
        for (int i = 0; i < BobmazonOffers.STANDARD.size(); i++) {
            if (BobmazonOffers.pageOf(i) != i / 3) {
                helper.fail("Standard offer " + i + " is on the wrong page"); return;
            }
        }
        for (int i = 0; i < BobmazonOffers.SPECIAL.size(); i++) {
            if (BobmazonOffers.pageOf(i) != i / 3) {
                helper.fail("Special offer " + i + " is on the wrong page"); return;
            }
        }
        if (!BobmazonOffers.STANDARD.get(0).itemId().equals("minecraft:torch")
                || !BobmazonOffers.STANDARD.get(3).itemId().equals("hbm:gun_kit_1")
                || !BobmazonOffers.STANDARD.get(4).itemId().equals("hbm:geiger_counter")
                || !BobmazonOffers.STANDARD.get(5).itemId().equals("hbm:matchstick")
                || !BobmazonOffers.STANDARD.get(8).itemId().equals("hbm:vending_machine")
                || !BobmazonOffers.STANDARD.get(9).itemId().equals("hbm:vending_machine")
                || !BobmazonOffers.STANDARD.get(10).itemId().equals("minecraft:jungle_sapling")) {
            helper.fail("The retained standard offers are not in the original relative order"); return;
        }
        if (!BobmazonOffers.SPECIAL.get(0).itemId().equals("minecraft:iron_ingot")
                || !BobmazonOffers.SPECIAL.get(16).itemId().equals("hbm:ingot_pu239")
                || !BobmazonOffers.SPECIAL.get(18).itemId().equals("hbm:nuke_starter_kit")
                || !BobmazonOffers.SPECIAL.get(33).itemId().equals("hbm:loot_15")
                || !BobmazonOffers.SPECIAL.get(51).itemId().equals("hbm:kit_custom")
                || !BobmazonOffers.SPECIAL.get(52).itemId().equals("hbm:kit_custom")
                || !BobmazonOffers.SPECIAL.get(53).variant().equals("nut_bucket")
                || !BobmazonOffers.SPECIAL.get(54).variant().equals("frenchie_kit")) {
            helper.fail("The retained special offers are not in the original relative order"); return;
        }
        if (BobmazonOffers.STANDARD.get(10).ratingBar() != 35 || BobmazonOffers.STANDARD.get(9).ratingBar() != -1
                || BobmazonOffers.STANDARD.get(0).ratingBar() != -1) {
            helper.fail("The original rating * 4 - 1 bar width changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void purchaseSpawnsTheCrateAndConsumesCaps(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        player.setPos(8.5D, 64D, 8.5D);
        ItemStack catalog = new ItemStack(BobmazonRegistration.CATALOG.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, catalog);
        player.getInventory().add(new ItemStack(MissingItems2Registration.item("cap_nuka"), 20));

        BobmazonMenu menu = new BobmazonMenu(1, player.getInventory(),
                BobmazonOffers.CatalogKind.STANDARD, 0);
        if (!menu.purchase(player, 1)) { helper.fail("The MRE offer was refused with 20 caps"); return; }
        if (count(player, MissingItems2Registration.item("cap_nuka")) != 16) {
            helper.fail("The 4 cap MRE price was not deducted exactly"); return;
        }
        List<BobmazonCrateEntity> crates = cratesWith(helper, player,
                new ItemStack(FoodRegistration.item("definitelyfood"), 16));
        if (crates.size() != 1) { helper.fail("Expected one 16 x MRE delivery crate, got " + crates.size()); return; }
        BobmazonCrateEntity crate = crates.get(0);
        if (!ItemStack.matches(new ItemStack(FoodRegistration.item("definitelyfood"), 16),
                crate.getPayload())) {
            helper.fail("The crate payload is not the exact 16 x MRE offer"); return;
        }
        if (Math.abs(crate.getY() - 300D) > EPSILON) {
            helper.fail("The crate did not spawn at the original y = 300: " + crate.getY()); return;
        }
        crate.tick();
        if (Math.abs(crate.getY() - 298D) > EPSILON
                || Math.abs(crate.getDeltaMovement().y + 0.5D) > EPSILON) {
            helper.fail("The crate does not fall 4 x -0.5 blocks per tick: " + crate.getY()); return;
        }
        crate.discard();

        BobmazonMenu pageMenu = new BobmazonMenu(2, player.getInventory(), BobmazonOffers.CatalogKind.STANDARD, 0);
        if (!pageMenu.clickMenuButton(player, BobmazonMenu.PAGE_BUTTON_BASE + 1)) {
            helper.fail("The next page button was refused"); return;
        }
        if (pageMenu.page() != 1 || CatalogItem.getPage(catalog, BobmazonOffers.CatalogKind.STANDARD) != 1) {
            helper.fail("The page button did not update the page and the NBT tag"); return;
        }
        pageMenu.clickMenuButton(player, BobmazonMenu.PAGE_BUTTON_BASE + 99);
        if (pageMenu.page() != 11) {
            helper.fail("The page button did not clamp past the last page"); return;
        }
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void paymentAndCatalogKindAreEnforced(GameTestHelper helper) {
        Player poor = helper.makeMockSurvivalPlayer();
        poor.setPos(48.5D, 64D, 48.5D);
        poor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BobmazonRegistration.CATALOG.get()));
        BobmazonMenu menu = new BobmazonMenu(1, poor.getInventory(), BobmazonOffers.CatalogKind.STANDARD, 0);
        if (menu.purchase(poor, 0)) { helper.fail("A torch was sold without any caps"); return; }
        if (!cratesWith(helper, poor, new ItemStack(Items.TORCH, 64)).isEmpty()) {
            helper.fail("A refused purchase spawned a crate"); return;
        }
        if (menu.purchase(poor, 999)) { helper.fail("An out-of-range offer index was accepted"); return; }
        poor.discard();

        Player creative = helper.makeMockPlayer();
        creative.setPos(88.5D, 64D, 88.5D);
        creative.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BobmazonRegistration.CATALOG.get()));
        BobmazonMenu creativeMenu = new BobmazonMenu(1, creative.getInventory(), BobmazonOffers.CatalogKind.STANDARD, 0);
        if (!creativeMenu.purchase(creative, 0)) { helper.fail("Creative mode was charged for a free offer"); return; }
        List<BobmazonCrateEntity> creativeCrates = cratesWith(helper, creative, new ItemStack(Items.TORCH, 64));
        if (creativeCrates.size() != 1) { helper.fail("The creative purchase did not spawn exactly one crate"); return; }
        creativeCrates.get(0).discard();
        creative.discard();

        Player hidden = helper.makeMockSurvivalPlayer();
        hidden.setPos(8.5D, 64D, 88.5D);
        hidden.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BobmazonRegistration.HIDDEN_CATALOG.get()));
        hidden.getInventory().add(new ItemStack(MissingItems2Registration.item("cap_korl"), 8));
        BobmazonMenu hiddenMenu = new BobmazonMenu(1, hidden.getInventory(), BobmazonOffers.CatalogKind.SPECIAL, 2);
        if (!hiddenMenu.purchase(hidden, 41)) { helper.fail("The 8 cap Orbital Death Ray was refused"); return; }
        if (count(hidden, MissingItems2Registration.item("cap_korl")) != 0) {
            helper.fail("The 8 cap price was not paid exactly"); return;
        }
        List<BobmazonCrateEntity> hiddenCrates = cratesWith(helper, hidden,
                new ItemStack(SatelliteRegistration.SAT_LASER.get()));
        if (hiddenCrates.size() != 1 || !hiddenCrates.get(0).getPayload().is(SatelliteRegistration.SAT_LASER.get())) {
            helper.fail("The hidden catalog crate does not contain the exact sat_laser payload"); return;
        }
        for (BobmazonCrateEntity crate : hiddenCrates) crate.discard();
        hidden.discard();

        Player wrongCatalog = helper.makeMockSurvivalPlayer();
        wrongCatalog.setPos(88.5D, 64D, 8.5D);
        wrongCatalog.setItemInHand(InteractionHand.MAIN_HAND,
                new ItemStack(BobmazonRegistration.HIDDEN_CATALOG.get()));
        wrongCatalog.getInventory().add(new ItemStack(MissingItems2Registration.item("cap_quantum"), 64));
        BobmazonMenu standardMenu = new BobmazonMenu(1, wrongCatalog.getInventory(),
                BobmazonOffers.CatalogKind.STANDARD, 0);
        if (standardMenu.purchase(wrongCatalog, 0)) {
            helper.fail("A standard menu accepted the hidden catalog as payment authorization"); return;
        }
        wrongCatalog.discard();
        helper.succeed();
    }

    private static List<BobmazonCrateEntity> cratesWith(GameTestHelper helper, Player player, ItemStack payload) {
        return helper.getLevel().getEntitiesOfClass(BobmazonCrateEntity.class,
                        new AABB(player.position(), player.position()).inflate(48D, 320D, 48D))
                .stream().filter(crate -> ItemStack.matches(payload, crate.getPayload())).toList();
    }

    @GameTest(template = "empty")
    public static void crateImpactDropsTheExactPayload(GameTestHelper helper) {
        BlockPos base = helper.absolutePos(new BlockPos(2, 3, 2));
        Level level = helper.getLevel();
        level.setBlockAndUpdate(base, Blocks.STONE.defaultBlockState());
        ItemStack payload = new ItemStack(MissingItems2Registration.item("nitra"), 7);
        BobmazonCrateEntity crate = new BobmazonCrateEntity(level,
                base.getX() + 0.5D, base.getY() + 1D, base.getZ() + 0.5D, payload);
        if (!level.addFreshEntity(crate)) { helper.fail("The test crate was not added to the level"); return; }
        for (int i = 0; i < 16 && !crate.isRemoved(); i++) crate.tick();
        if (!crate.isRemoved()) { helper.fail("The crate never impacted the platform"); return; }
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class,
                new AABB(base).inflate(8D, 8D, 8D), entity -> ItemStack.matches(payload, entity.getItem()));
        if (drops.size() != 1) {
            helper.fail("Expected exactly one payload drop, got " + drops.size() + "; crateRemoved=" + crate.isRemoved());
            return;
        }
        ItemEntity drop = drops.get(0);
        if (!ItemStack.matches(payload, drop.getItem())) {
            helper.fail("The impact drop is not the exact 7 x nitra payload: " + drop.getItem()); return;
        }
        if (Math.abs(drop.getY() - (base.getY() + 1.5D)) > EPSILON || Math.abs(drop.getX() - (base.getX() + 0.5D)) > EPSILON) {
            helper.fail("The payload did not drop two blocks above the impact point"); return;
        }
        drop.discard();
        level.setBlockAndUpdate(base, Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pageNbtRoundTripsAndClamps(GameTestHelper helper) {
        ItemStack stack = new ItemStack(BobmazonRegistration.CATALOG.get());
        if (CatalogItem.getPage(stack, BobmazonOffers.CatalogKind.STANDARD) != 0) {
            helper.fail("A fresh catalog does not start on page 0"); return;
        }
        CatalogItem.setPage(stack, BobmazonOffers.CatalogKind.STANDARD, 1);
        if (CatalogItem.getPage(stack, BobmazonOffers.CatalogKind.STANDARD) != 1) {
            helper.fail("The page tag was not written"); return;
        }
        CompoundTag saved = stack.save(new CompoundTag());
        ItemStack loaded = ItemStack.of(saved);
        if (CatalogItem.getPage(loaded, BobmazonOffers.CatalogKind.STANDARD) != 1) {
            helper.fail("The page tag did not survive an item NBT round trip"); return;
        }
        CatalogItem.setPage(stack, BobmazonOffers.CatalogKind.STANDARD, 99);
        if (CatalogItem.getPage(stack, BobmazonOffers.CatalogKind.STANDARD) != 11) {
            helper.fail("The standard page was not clamped to the last page"); return;
        }
        CatalogItem.setPage(stack, BobmazonOffers.CatalogKind.SPECIAL, 99);
        if (CatalogItem.getPage(stack, BobmazonOffers.CatalogKind.SPECIAL) != 18) {
            helper.fail("The special page was not clamped to 18"); return;
        }
        CatalogItem.setPage(stack, BobmazonOffers.CatalogKind.SPECIAL, -3);
        if (CatalogItem.getPage(stack, BobmazonOffers.CatalogKind.SPECIAL) != 0) {
            helper.fail("A negative page was not clamped to 0"); return;
        }
        if (!saved.getCompound("tag").contains(CatalogItem.TAG_PAGE)) {
            helper.fail("The page is not stored in the original-simple page tag"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void countTableMatchesThePortedCatalog(GameTestHelper helper) {
        int standard = BobmazonOffers.STANDARD.size();
        int special = BobmazonOffers.SPECIAL.size();
        int standardSkipped = 0;
        int specialSkipped = 0;
        int standardCaps = 0;
        int specialCaps = 0;
        int standardSteel = 0;
        int specialSteel = 0;
        int specialHidden = 0;
        for (BobmazonOffers.Offer offer : BobmazonOffers.STANDARD) {
            standardCaps += offer.cost();
            if (offer.requirement() == BobmazonOffers.Requirement.STEEL) standardSteel++;
        }
        for (BobmazonOffers.Offer offer : BobmazonOffers.SPECIAL) {
            specialCaps += offer.cost();
            if (offer.requirement() == BobmazonOffers.Requirement.STEEL) specialSteel++;
            if (offer.requirement() == BobmazonOffers.Requirement.HIDDEN) specialHidden++;
        }
        for (BobmazonOffers.Skipped skipped : BobmazonOffers.STANDARD_SKIPPED) standardSkipped += skipped.offers();
        for (BobmazonOffers.Skipped skipped : BobmazonOffers.SPECIAL_SKIPPED) specialSkipped += skipped.offers();
        if (standard != 34 || special != 55 || standardSkipped != 0 || specialSkipped != 0
                || standard + standardSkipped != 34 || special + specialSkipped != 55) {
            helper.fail("Catalog count table is " + standard + "+" + standardSkipped + " standard and "
                    + special + "+" + specialSkipped + " special"); return;
        }
        if (standardCaps != 1496 || specialCaps != 623 || standardSteel != 6 || specialSteel != 41 || specialHidden != 14) {
            helper.fail("Catalog cost/requirement table is " + standardCaps + "/" + specialCaps
                    + " caps, " + standardSteel + "/" + specialSteel + " steel, " + specialHidden + " hidden"); return;
        }
        int oneStack = 0;
        for (BobmazonOffers.Offer offer : BobmazonOffers.offers(BobmazonOffers.CatalogKind.SPECIAL)) {
            if (offer.count() == 1) oneStack++;
        }
        if (oneStack != 35) { helper.fail("Special single-item offers are not 35"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipeUsesTheOriginalIngredients(GameTestHelper helper) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(id("bobmazon")).orElse(null);
        if (recipe == null) { helper.fail("The original Bobmazon recipe is missing"); return; }
        if (recipe.getType() != RecipeType.CRAFTING || !(recipe instanceof ShapelessRecipe shapeless)) {
            helper.fail("The Bobmazon recipe is not a shapeless crafting recipe"); return;
        }
        if (!shapeless.getResultItem(helper.getLevel().registryAccess())
                .is(BobmazonRegistration.CATALOG.get()) || shapeless.getResultItem(helper.getLevel().registryAccess()).getCount() != 1) {
            helper.fail("The Bobmazon recipe does not craft one Bobmazon"); return;
        }
        List<Ingredient> ingredients = shapeless.getIngredients();
        if (ingredients.size() != 4 || !matches(ingredients, Items.BOOK) || !matches(ingredients, Items.GOLD_NUGGET)
                || !matches(ingredients, Items.STRING) || !matches(ingredients, Items.LAPIS_LAZULI)) {
            helper.fail("The recipe is not the original book + gold nugget + string + lapis recipe"); return;
        }
        helper.succeed();
    }

    private static void assertTable(GameTestHelper helper, List<BobmazonOffers.Offer> offers, Expect[] expected) {
        if (offers.size() != expected.length) {
            helper.fail("Offer table has " + offers.size() + " entries instead of " + expected.length); return;
        }
        for (int i = 0; i < expected.length; i++) {
            Expect row = expected[i];
            BobmazonOffers.Offer offer = offers.get(i);
            Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(row.id()));
            if (item == Items.AIR || offer.item() != item) {
                helper.fail("Offer " + i + " is not " + row.id()); return;
            }
            if (offer.stack().getCount() != row.count()) {
                helper.fail("Offer " + i + " gives " + offer.stack().getCount() + " instead of " + row.count()); return;
            }
            if (offer.requirement() != row.requirement() || offer.cost() != row.cost()
                    || offer.rating() != row.rating() || offer.ratingBar() != row.rating() * 4 - 1
                    || offer.sourceIndex() != row.sourceIndex()) {
                helper.fail("Offer " + i + " (" + row.id() + ") changed price, requirement or rating"); return;
            }
            if (!offer.comment().equals("No Ratings") || !offer.author().isEmpty()) {
                helper.fail("Offer " + i + " lost the original default comment"); return;
            }
        }
    }

    private static boolean matches(List<Ingredient> ingredients, Item item) {
        for (Ingredient ingredient : ingredients) {
            if (ingredient.test(new ItemStack(item))) return true;
        }
        return false;
    }

    private static int count(Player player, Item item) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item)) count += stack.getCount();
        }
        return count;
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static String readResource(String path) {
        try (InputStream stream = BobmazonGameTests.class.getResourceAsStream(path)) {
            return stream == null ? "" : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            return "";
        }
    }

    private static byte[] readHeader(String path) {
        try (InputStream stream = BobmazonGameTests.class.getResourceAsStream(path)) {
            return stream == null ? null : stream.readNBytes(8);
        } catch (IOException exception) {
            return null;
        }
    }

    private BobmazonGameTests() { }
}
