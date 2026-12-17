package com.hbm.port.weapon.mods;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.machines4.TableMenu;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.machine.oreproc.OreProcRegistration;
import com.hbm.port.machine.press.PressRecipes;
import com.hbm.port.machine.shredder.ShredderRegistration;
import com.hbm.port.machine.welder.ArcWelderRecipes;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.Guns2Registration;
import com.hbm.port.weapon.Guns3Registration;
import com.hbm.port.weapon.IMagazine;
import com.hbm.port.weapon.ItemGunBase;
import com.hbm.port.weapon.ItemGunBase.GunAnimation;
import com.hbm.port.weapon.ItemGunBase.GunState;
import com.hbm.port.weapon.ItemGunBase.LambdaContext;
import com.hbm.port.weapon.MagazineBelt;
import com.hbm.port.weapon.MagazineStandard;
import com.hbm.port.weapon.Receiver;
import com.hbm.port.weapon.sedna2.ItemGunDrill;
import com.hbm.port.weapon.sedna2.MagazineElectricEngine;
import com.hbm.port.weapon.sedna2.Weapons1Registration;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Game tests for the weaponmods1 slice: all sixty-five flattened {@code weapon_mod_*} items, the
 * Sedna modifier manager (install/eval/mutex/magazine state), the weapon modification table
 * wiring, the restored crafting recipes and the exact recipe-count table.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WeaponMods1GameTests {
    private static final float EPS = 0.01F;

    private static Item item(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
        return item == null || item == Items.AIR ? null : item;
    }

    private static ItemStack mod(String id, GameTestHelper helper) {
        Item item = WeaponModRegistration.item(id);
        helper.assertTrue(item != null, "Missing weapon mod item " + id);
        return new ItemStack(item);
    }

    private static ItemStack gun(String id, GameTestHelper helper) {
        Item item = item(id);
        helper.assertTrue(item instanceof ItemGunBase, "Missing gun item " + id);
        return new ItemStack(item);
    }

    private static GunConfig config(ItemStack stack, int index) {
        return ((ItemGunBase) stack.getItem()).getConfig(stack, index);
    }

    private static Receiver receiver(ItemStack stack) {
        return config(stack, 0).getReceivers(stack)[0];
    }

    private static Receiver receiver(ItemStack stack, int cfg) {
        return config(stack, cfg).getReceivers(stack)[0];
    }

    private static void eq(GameTestHelper helper, float actual, float expected, String what) {
        helper.assertTrue(Math.abs(actual - expected) < EPS, what + ": expected " + expected + ", got " + actual);
    }

    private static void eq(GameTestHelper helper, int actual, int expected, String what) {
        helper.assertTrue(actual == expected, what + ": expected " + expected + ", got " + actual);
    }

    private static void eq(GameTestHelper helper, Object actual, Object expected, String what) {
        helper.assertTrue(expected.equals(actual), what + ": expected " + expected + ", got " + actual);
    }

    private static Player skyPlayer(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 30D, base.getZ() + 0.5D);
        player.setYRot(0F);
        player.setXRot(0F);
        player.getInventory().clearContent();
        return player;
    }

    private static Path mergeDir(GameTestHelper helper) {
        for (Path candidate : new Path[] {Path.of("merge", "weaponmods1"), Path.of("..", "merge", "weaponmods1"),
                Path.of("..", "..", "merge", "weaponmods1")}) {
            if (Files.isDirectory(candidate)) return candidate;
        }
        helper.fail("merge/weaponmods1 directory not found");
        return Path.of("merge", "weaponmods1");
    }

    @GameTest(template = "empty", batch = "weaponmods1")
    public static void registrationIdsEnumsAndCreative(GameTestHelper helper) {
        List<String> expected = new ArrayList<>();
        for (EnumModTest type : EnumModTest.values()) expected.add(type.id());
        for (EnumModGeneric type : EnumModGeneric.values()) expected.add(type.id());
        for (EnumModSpecial type : EnumModSpecial.values()) expected.add(type.id());
        for (EnumModCaliber type : EnumModCaliber.values()) expected.add(type.id());
        helper.assertTrue(expected.size() == 65, "test tables must cover 65 mods, got " + expected.size());
        helper.assertTrue(WeaponModRegistration.itemIds().equals(expected),
                "registration order changed: " + WeaponModRegistration.itemIds());
        helper.assertTrue(WeaponModRegistration.allItems().size() == 65, "allItems size changed");
        // test family (10) stayed out of creative; generic+special+caliber (55) are in COMBAT.
        helper.assertTrue(WeaponModRegistration.creativeItems().size() == 55,
                "creative list must be 55, got " + WeaponModRegistration.creativeItems().size());
        for (String id : expected) {
            Item item = item(id);
            helper.assertTrue(item != null, "Missing registered item hbm:" + id);
            helper.assertTrue(ForgeRegistries.ITEMS.getKey(item).equals(new ResourceLocation(HbmPort.MOD_ID, id)),
                    id + " registered under wrong key");
            helper.assertTrue(item.getDescriptionId().equals("item.hbm." + id), id + " description id changed");
            helper.assertTrue(new ItemStack(item).getMaxStackSize() == 1, id + " must stack to 1");
        }
        for (EnumModTest type : EnumModTest.values()) {
            helper.assertTrue(type.id().equals("weapon_mod_test_" + type.name().toLowerCase(java.util.Locale.ROOT))
                    && type.texture().equals("weapon_mod_test." + type.name().toLowerCase(java.util.Locale.ROOT))
                    && type.langKey().equals("item.hbm." + type.id()) && type.meta() == type.ordinal(), "test enum data " + type);
            helper.assertTrue(!WeaponModRegistration.creativeItems().contains(item(type.id())),
                    "test mod must not be in creative: " + type.id());
        }
        for (EnumModGeneric type : EnumModGeneric.values()) {
            helper.assertTrue(type.texture().equals("weapon_mod_generic." + type.name().toLowerCase(java.util.Locale.ROOT))
                    && type.meta() == type.ordinal(), "generic enum data " + type);
        }
        for (EnumModSpecial type : EnumModSpecial.values()) {
            helper.assertTrue(type.texture().equals("weapon_mod_special." + type.name().toLowerCase(java.util.Locale.ROOT))
                    && type.meta() == type.ordinal(), "special enum data " + type);
        }
        for (EnumModCaliber type : EnumModCaliber.values()) {
            helper.assertTrue(type.texture().equals("weapon_mod_caliber." + type.name().toLowerCase(java.util.Locale.ROOT))
                    && type.meta() == type.ordinal(), "caliber enum data " + type);
        }
        // The four original metadata parents stay unregistered as single items.
        for (String parent : new String[] {"weapon_mod_test", "weapon_mod_generic", "weapon_mod_special", "weapon_mod_caliber"}) {
            helper.assertTrue(item(parent) == null, "parent metadata item must not exist: " + parent);
        }
        // Manager table: 10 test + 18 generic + 33 special instances + 21 caliber instances = 82.
        helper.assertTrue(WeaponModManager.getMod(201) != null && WeaponModManager.getMod(232) != null, "manager not initialised");
        helper.assertTrue(WeaponModManager.idToMod.size() == 82,
                "manager must hold 82 mod instances, got " + WeaponModManager.idToMod.size());
        helper.assertTrue(WeaponModManager.getMod(9999) == null, "unknown mod id must stay absent");
        helper.assertTrue(WeaponModManager.recognizedMods("gun_uzi")
                        .containsAll(List.of("weapon_mod_special_silencer", "weapon_mod_special_stack_mag",
                                "weapon_mod_special_skin_saturnite", "weapon_mod_generic_desh_damage",
                                "weapon_mod_caliber_p45", "weapon_mod_caliber_p22")),
                "gun_uzi recognised mods changed: " + WeaponModManager.recognizedMods("gun_uzi"));
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weaponmods1")
    public static void assetsModelsTexturesAndLangFragments(GameTestHelper helper) throws Exception {
        Path merge = mergeDir(helper).toAbsolutePath().normalize();
        Path originalItems = merge.getParent().getParent().resolve("../src/main/resources/assets/hbm/textures/items").normalize();
        List<String> textures = new ArrayList<>();
        for (EnumModTest type : EnumModTest.values()) textures.add(type.texture());
        for (EnumModGeneric type : EnumModGeneric.values()) textures.add(type.texture());
        for (EnumModSpecial type : EnumModSpecial.values()) textures.add(type.texture());
        for (EnumModCaliber type : EnumModCaliber.values()) textures.add(type.texture());
        helper.assertTrue(textures.size() == 65, "texture table size changed");
        for (String texture : textures) {
            String id = "weapon_mod_" + texture.substring("weapon_mod_".length()).replace('.', '_');
            try (InputStream stream = WeaponMods1GameTests.class.getResourceAsStream("/assets/hbm/models/item/" + id + ".json")) {
                helper.assertTrue(stream != null, "Missing item model for " + id);
                JsonObject model = JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
                helper.assertTrue(model.get("parent").getAsString().equals("minecraft:item/generated")
                                && model.getAsJsonObject("textures").get("layer0").getAsString().equals("hbm:item/" + texture),
                        "Wrong model for " + id + ": " + model);
            }
            byte[] portBytes;
            try (InputStream stream = WeaponMods1GameTests.class.getResourceAsStream("/assets/hbm/textures/item/" + texture + ".png")) {
                helper.assertTrue(stream != null, "Missing texture " + texture);
                portBytes = stream.readAllBytes();
            }
            helper.assertTrue(portBytes.length > 0, "Empty texture " + texture);
            Path original = originalItems.resolve(texture + ".png");
            helper.assertTrue(Files.exists(original), "Original texture not readable for byte comparison: " + original);
            helper.assertTrue(Arrays.equals(portBytes, Files.readAllBytes(original)),
                    "Texture is not byte-identical to the original: " + texture);
        }
        Set<String> expectedKeys = new HashSet<>();
        for (String id : WeaponModRegistration.itemIds()) expectedKeys.add("item.hbm." + id);
        String[] codes = {"de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"};
        for (String code : codes) {
            Path file = merge.resolve("lang_" + code + ".json");
            helper.assertTrue(Files.exists(file), "Missing lang fragment " + file);
            JsonObject lang = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            helper.assertTrue(lang.keySet().equals(expectedKeys) && lang.size() == 65,
                    "Lang fragment " + code + " key set changed (size " + lang.size() + ")");
            for (String key : expectedKeys) {
                helper.assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(),
                        "Blank lang value " + code + " " + key);
            }
        }
        JsonObject en = JsonParser.parseString(Files.readString(merge.resolve("lang_en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject de = JsonParser.parseString(Files.readString(merge.resolve("lang_de_de.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject ja = JsonParser.parseString(Files.readString(merge.resolve("lang_ja_jp.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject fr = JsonParser.parseString(Files.readString(merge.resolve("lang_fr_fr.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        helper.assertTrue(en.get("item.hbm.weapon_mod_special_scope").getAsString().equals("Scope")
                        && en.get("item.hbm.weapon_mod_caliber_p9").getAsString().equals("9mm Conversion Kit")
                        && en.get("item.hbm.weapon_mod_test_override_12_5").getAsString().equals("DAMAGE OVERRIDE (12.5)")
                        && en.get("item.hbm.weapon_mod_generic_wsteel_damage").getAsString().equals("Optimized Weapon Steel Receiver")
                        && !de.get("item.hbm.weapon_mod_special_scope").getAsString().equals("Scope")
                        && ja.get("item.hbm.weapon_mod_special_scope").getAsString().equals("スコープ")
                        && ja.get("item.hbm.weapon_mod_test_damage").getAsString().equals("ダメージアップグレード")
                        && fr.get("item.hbm.weapon_mod_special_scope").getAsString().equals("Scope"),
                "Lang fragment values do not follow original locale / en_US fallback");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weaponmods1")
    public static void testAndGenericModsApplyAndRemove(GameTestHelper helper) {
        ItemStack star = gun("gun_star_f", helper);
        // Base: dmg 12.5, delay 5, rounds 1, durability 375.
        WeaponModManager.install(star, 0, mod("weapon_mod_test_firerate", helper),
                mod("weapon_mod_test_damage", helper), mod("weapon_mod_test_multi", helper));
        eq(helper, receiver(star).getDelayAfterFire(star), 2, "firerate halves 5 to 2");
        eq(helper, receiver(star).getBaseDamage(star), 18.75F, "test damage x1.5");
        eq(helper, receiver(star).getRoundsPerCycle(star), 3, "test multi x3 rounds");
        helper.assertTrue(WeaponModManager.hasUpgrade(star, 0, 0)
                && WeaponModManager.hasUpgrade(star, 0, 1)
                && WeaponModManager.hasUpgrade(star, 0, 2), "test mod ids 0/1/2 missing from NBT");
        int[] ids = star.getTag().getIntArray(WeaponModManager.KEY_MOD_LIST + 0);
        helper.assertTrue(ids.length == 3, "KEY_MOD_LIST_0 must hold 3 ids, got " + Arrays.toString(ids));
        WeaponModManager.uninstall(star, 0);
        eq(helper, receiver(star).getBaseDamage(star), 12.5F, "uninstall restores damage");
        eq(helper, receiver(star).getDelayAfterFire(star), 5, "uninstall restores delay");
        helper.assertTrue(!star.getTag().contains(WeaponModManager.KEY_MOD_LIST + 0), "uninstall must clear KEY_MOD_LIST_0");

        // Priority order: OVERRIDE (SET, evaluated first) then TEST_DAMAGE (MULT_FINAL) => 5 * 1.5.
        ItemStack star2 = gun("gun_star_f", helper);
        WeaponModManager.install(star2, 0, mod("weapon_mod_test_override_5", helper),
                mod("weapon_mod_test_damage", helper));
        eq(helper, receiver(star2).getBaseDamage(star2), 7.5F, "override then test damage must stack 5 -> 7.5");
        WeaponModManager.uninstall(star2, 0);
        WeaponModManager.install(star2, 0, mod("weapon_mod_test_override_20", helper));
        eq(helper, receiver(star2).getBaseDamage(star2), 20F, "override 20 sets damage");

        // Generic material receivers on the pepperbox (iron) and the uzi (desh).
        ItemStack pepper = gun("gun_pepperbox", helper);
        WeaponModManager.install(pepper, 0, mod("weapon_mod_generic_iron_damage", helper),
                mod("weapon_mod_generic_iron_dura", helper));
        eq(helper, receiver(pepper).getBaseDamage(pepper), 5.75F, "iron damage x1.15 on 5");
        eq(helper, config(pepper, 0).getDurability(pepper), 600F, "iron dura x2 on 300");
        // Same-slot mutex: another GENERIC_DAMAGE mod is refused while one is installed.
        helper.assertTrue(!WeaponModManager.isApplicable(pepper, mod("weapon_mod_generic_dura_damage", helper), 0, true),
                "GENERIC_DAMAGE slot mutex must refuse a second damage receiver");
        helper.assertTrue(WeaponModManager.isApplicable(pepper, mod("weapon_mod_generic_iron_damage", helper), 0, false),
                "non-mutex applicability must stay true for an installed generic mod");

        ItemStack uzi = gun("gun_uzi", helper);
        helper.assertTrue(!WeaponModManager.isApplicable(uzi, mod("weapon_mod_generic_iron_damage", helper), 0, false),
                "iron receiver must not apply to the desh uzi");
        WeaponModManager.install(uzi, 0, mod("weapon_mod_generic_desh_damage", helper),
                mod("weapon_mod_generic_desh_dura", helper));
        eq(helper, receiver(uzi).getBaseDamage(uzi), 3.45F, "desh damage x1.15 on 3");
        eq(helper, config(uzi, 0).getDurability(uzi), 6000F, "desh dura x2 on 3000");

        ItemStack chem = gun("gun_chemthrower", helper);
        WeaponModManager.install(chem, 0, mod("weapon_mod_generic_wsteel_dura", helper));
        eq(helper, config(chem, 0).getDurability(chem), 180_000F, "weaponsteel dura x2 on 90000");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weaponmods1")
    public static void specialSoundScopeAndStatMods(GameTestHelper helper) {
        // Silencer.
        ItemStack amat = gun("gun_amat", helper);
        eq(helper, receiver(amat).getFireSound(amat), "hbm:weapon.fire.amat", "amat base sound");
        WeaponModManager.install(amat, 0, mod("weapon_mod_special_silencer", helper));
        eq(helper, receiver(amat).getFireSound(amat), "hbm:weapon.silencerShoot", "amat silencer sound");
        ItemStack star = gun("gun_star_f", helper);
        WeaponModManager.install(star, 0, mod("weapon_mod_special_silencer", helper));
        eq(helper, receiver(star).getFireSound(star), "hbm:weapon.fire.silenced", "star silencer sound");
        helper.assertTrue(!WeaponModManager.isApplicable(gun("gun_lasrifle", helper),
                mod("weapon_mod_special_silencer", helper), 0, false), "silencer must not apply to the lasrifle");

        // Scope textures per gun family.
        ItemStack heavy = gun("gun_heavy_revolver", helper);
        WeaponModManager.install(heavy, 0, mod("weapon_mod_special_scope", helper));
        eq(helper, config(heavy, 0).getScopeTexture(heavy), "textures/misc/scope_44.png", "heavy revolver scope");
        helper.assertTrue(config(heavy, 0).getHideCrosshair(heavy), "scope hides crosshair");
        ItemStack carbine = gun("gun_carbine", helper);
        WeaponModManager.install(carbine, 0, mod("weapon_mod_special_scope", helper));
        eq(helper, config(carbine, 0).getScopeTexture(carbine), "textures/misc/scope_bolt.png", "carbine scope");
        ItemStack thrower = gun("gun_charge_thrower", helper);
        WeaponModManager.install(thrower, 0, mod("weapon_mod_special_scope", helper));
        eq(helper, config(thrower, 0).getScopeTexture(thrower), "textures/misc/scope_tool.png", "utility scope");
        helper.assertTrue(!WeaponModManager.isApplicable(amat, mod("weapon_mod_special_scope", helper), 0, false),
                "scope must not apply to the amat");

        // Greasegun modernization kit.
        ItemStack grease = gun("gun_greasegun", helper);
        WeaponModManager.install(grease, 0, mod("weapon_mod_special_greasegun", helper));
        eq(helper, config(grease, 0).getDurability(grease), 9000F, "greasegun kit durability x3");
        eq(helper, receiver(grease).getBaseDamage(grease), 5F, "greasegun kit damage +2");
        eq(helper, receiver(grease).getInnateSpread(grease), 0F, "greasegun kit removes innate spread");
        eq(helper, receiver(grease).getDelayAfterFire(grease), 2, "greasegun kit halves delay 4 -> 2");

        // Saturnite skin on the uzi.
        ItemStack uzi = gun("gun_uzi", helper);
        WeaponModManager.install(uzi, 0, mod("weapon_mod_special_skin_saturnite", helper));
        eq(helper, config(uzi, 0).getDurability(uzi), 15_000F, "saturnite skin durability x5");
        eq(helper, receiver(uzi).getBaseDamage(uzi), 6F, "saturnite skin damage +3");

        // Polymer furniture softens G3 recoil deviations to 0.125 gaussian.
        ItemStack g3 = gun("gun_g3", helper);
        WeaponModManager.install(g3, 0, mod("weapon_mod_special_furniture_black", helper));
        eq(helper, receiver(g3).getRecoilPitchDeviation(g3), 0.125F, "polymer furniture pitch deviation");
        eq(helper, receiver(g3).getRecoilYawDeviation(g3), 0.125F, "polymer furniture yaw deviation");

        // Choke on the SPAS-12 halves ammo spread.
        ItemStack spas = gun("gun_spas12", helper);
        WeaponModManager.install(spas, 0, mod("weapon_mod_special_choke", helper));
        eq(helper, receiver(spas).getAmmoSpread(spas), 0.5F, "choke halves ammo spread");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weaponmods1")
    public static void lasrifleMinigunAndBayonetMods(GameTestHelper helper) {
        // Laser rifle beam splitter.
        ItemStack laser = gun("gun_lasrifle", helper);
        WeaponModManager.install(laser, 0, mod("weapon_mod_special_las_shotgun", helper));
        eq(helper, receiver(laser).getBaseDamage(laser), 17.5F, "las shotgun damage x0.35");
        eq(helper, receiver(laser).getSplitProjectiles(laser), 3F, "las shotgun split x3");
        eq(helper, receiver(laser).getInnateSpread(laser), 3F, "las shotgun innate spread +3");
        eq(helper, receiver(laser).getHipfireSpread(laser), 0F, "las shotgun hipfire spread 0");
        eq(helper, config(laser, 0).getCrosshair(laser), "L_CIRCLE", "las shotgun crosshair");

        // Extended capacitor: capacity 24 -> 36, damage x1.05.
        ItemStack laser2 = gun("gun_lasrifle", helper);
        WeaponModManager.install(laser2, 0, mod("weapon_mod_special_las_capacitor", helper));
        eq(helper, receiver(laser2).getBaseDamage(laser2), 52.5F, "las capacitor damage x1.05");
        eq(helper, receiver(laser2).getMagazine(laser2).getCapacity(laser2), 36, "las capacitor capacity 24 -> 36");

        // Automatic receiver: delay 5, full auto, x0.66 damage, scope removed.
        ItemStack laser3 = gun("gun_lasrifle", helper);
        WeaponModManager.install(laser3, 0, mod("weapon_mod_special_las_auto", helper));
        eq(helper, receiver(laser3).getBaseDamage(laser3), 33F, "las auto damage x0.66");
        eq(helper, receiver(laser3).getDelayAfterFire(laser3), 5, "las auto delay 5");
        helper.assertTrue(receiver(laser3).getRefireOnHold(laser3), "las auto must refire on hold");
        helper.assertTrue(config(laser3, 0).getScopeTexture(laser3) == null, "las auto removes scope texture");
        // The three laser mods occupy RECEIVER/BARREL/UNDERBARREL and must not mutex each other;
        // a second RECEIVER mod is refused.
        helper.assertTrue(!WeaponModManager.isApplicable(laser3,
                mod("weapon_mod_special_las_auto", helper), 0, true), "RECEIVER slot mutex must refuse");

        // Minigun speed mods share the SPEED slot.
        ItemStack mini = gun("gun_minigun", helper);
        WeaponModManager.install(mini, 0, mod("weapon_mod_special_speedup", helper));
        eq(helper, receiver(mini).getRoundsPerCycle(mini), 3, "minigun speedup rounds x3");
        eq(helper, receiver(mini).getInnateSpread(mini), 0.015F, "minigun speedup spread x1.5");
        helper.assertTrue(!WeaponModManager.isApplicable(mini,
                mod("weapon_mod_special_slowdown", helper), 0, true), "SPEED slot mutex must refuse slowdown");
        ItemStack mini2 = gun("gun_minigun", helper);
        WeaponModManager.install(mini2, 0, mod("weapon_mod_special_slowdown", helper));
        eq(helper, receiver(mini2).getDelayAfterFire(mini2), 2, "slowdown doubles delay 1 -> 2");
        eq(helper, receiver(mini2).getInnateSpread(mini2), 0F, "slowdown removes innate spread");

        // Shredder/autoshotgun speedup halves delay and dry delay.
        ItemStack auto = gun("gun_autoshotgun", helper);
        WeaponModManager.install(auto, 0, mod("weapon_mod_special_speedup", helper));
        eq(helper, receiver(auto).getDelayAfterFire(auto), 5, "shredder speedup delay 10 -> 5");
        eq(helper, receiver(auto).getDelayAfterDryFire(auto), 5, "shredder speedup dry delay 10 -> 5");
        ItemStack mk108 = gun("gun_mk108", helper);
        WeaponModManager.install(mk108, 0, mod("weapon_mod_special_speedup", helper));
        eq(helper, receiver(mk108).getDelayAfterFire(mk108), 5, "mk108 speedup delay 10 -> 5");

        // N-I-4-N-I coins: distinct slots, no stat change.
        ItemStack ni = gun("gun_n_i_4_n_i", helper);
        WeaponModManager.install(ni, 0, mod("weapon_mod_special_nickel", helper),
                mod("weapon_mod_special_doubloons", helper));
        helper.assertTrue(WeaponModManager.hasUpgrade(ni, 0, WeaponModManager.ID_NI4NI_NICKEL)
                && WeaponModManager.hasUpgrade(ni, 0, WeaponModManager.ID_NI4NI_DOUBLOONS), "coin mods installed");
        eq(helper, receiver(ni).getBaseDamage(ni), 35F, "coin mods must not change damage");

        // Bayonet press-secondary on the MAS-36 (smack behaviour) and Carbine data.
        Player player = skyPlayer(helper);
        ItemStack mas = gun("gun_mas36", helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, mas);
        WeaponModManager.install(mas, 0, mod("weapon_mod_special_bayonet", helper));
        eq(helper, config(mas, 0).getInspectDuration(mas), 30, "bayonet inspect duration 30");
        helper.assertTrue(!config(mas, 0).getInspectCancel(mas), "bayonet disables inspect cancel");
        ItemGunBase.setState(mas, 0, GunState.IDLE);
        ItemGunBase.setLastAnim(mas, 0, GunAnimation.CYCLE);
        ItemGunBase.setIsAiming(mas, true);
        LambdaContext ctx = new LambdaContext(config(mas, 0), player, player.getInventory(), 0);
        helper.assertTrue(config(mas, 0).getPressSecondary(mas) != null, "bayonet must install a secondary press");
        config(mas, 0).getPressSecondary(mas).accept(mas, ctx);
        helper.assertTrue(ItemGunBase.getState(mas, 0) == GunState.DRAWING
                        && ItemGunBase.getTimer(mas, 0) == 30
                        && ItemGunBase.getLastAnim(mas, 0) == GunAnimation.INSPECT
                        && !ItemGunBase.getIsAiming(mas), "smack press must start the inspect state");
        ItemStack carbine = gun("gun_carbine", helper);
        WeaponModManager.install(carbine, 0, mod("weapon_mod_special_bayonet", helper));
        eq(helper, config(carbine, 0).getInspectDuration(carbine), 30, "carbine bayonet inspect 30");
        helper.assertTrue(config(carbine, 0).getPressSecondary(carbine) != null, "carbine bayonet secondary press");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weaponmods1")
    public static void sawedOffFamilyAndPanzerschreckFire(GameTestHelper helper) {
        // Double barrel hacksaw: BARREL slot shared with the choke.
        ItemStack dbl = gun("gun_double_barrel", helper);
        WeaponModManager.install(dbl, 0, mod("weapon_mod_special_saw", helper));
        eq(helper, receiver(dbl).getBaseDamage(dbl), 40.5F, "sawed-off damage x1.35 on 30");
        eq(helper, receiver(dbl).getAmmoSpread(dbl), 1.5F, "sawed-off ammo spread x1.5");
        eq(helper, receiver(dbl).getInnateSpread(dbl), 0.025F, "sawed-off innate spread floor 0.025");
        helper.assertTrue(!WeaponModManager.isApplicable(dbl, mod("weapon_mod_special_choke", helper), 0, true),
                "BARREL slot mutex must refuse the choke after the saw");

        // Maresleg hacksaw also shortens the draw.
        ItemStack mares = gun("gun_maresleg", helper);
        WeaponModManager.install(mares, 0, mod("weapon_mod_special_saw", helper));
        eq(helper, config(mares, 0).getDrawDuration(mares), 5, "maresleg saw draw 5");
        eq(helper, receiver(mares).getBaseDamage(mares), 21.6F, "maresleg saw damage x1.35 on 16");

        // G3 hacksaw removes the stock: draw 5 only.
        ItemStack g3 = gun("gun_g3", helper);
        WeaponModManager.install(g3, 0, mod("weapon_mod_special_saw", helper));
        eq(helper, config(g3, 0).getDrawDuration(g3), 5, "g3 saw draw 5");
        eq(helper, receiver(g3).getBaseDamage(g3), 5F, "g3 saw must not change damage");

        // Panzerschreck shield removal: draw 5 and the backblast fire hook.
        Player player = skyPlayer(helper);
        ItemStack panzer = gun("gun_panzerschreck", helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, panzer);
        WeaponModManager.install(panzer, 0, mod("weapon_mod_special_saw", helper));
        eq(helper, config(panzer, 0).getDrawDuration(panzer), 5, "panzerschreck saw draw 5");
        Receiver receiver = receiver(panzer);
        helper.assertTrue(receiver.getOnFire(panzer) != null, "panzerschreck saw must install the fire hook");
        float healthBefore = player.getHealth();
        LambdaContext ctx = new LambdaContext(config(panzer, 0), player, player.getInventory(), 0);
        receiver.getOnFire(panzer).accept(panzer, ctx);
        helper.assertTrue(player.getRemainingFireTicks() >= 100,
                "panzerschreck backblast must set 100 fire ticks, got " + player.getRemainingFireTicks());
        helper.assertTrue(player.getHealth() < healthBefore,
                "panzerschreck backblast must damage the shooter (" + healthBefore + " -> " + player.getHealth() + ")");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weaponmods1")
    public static void stackMagazineAndSpeedloader(GameTestHelper helper) {
        // Stacked magazine preserves the loaded count when the type is unchanged.
        ItemStack uzi = gun("gun_uzi", helper);
        MagazineStandard.setMagType(uzi, 0, BulletConfig.CONFIGS.indexOf(Guns3Registration.P9_SP));
        MagazineStandard.setMagCount(uzi, 0, 20);
        WeaponModManager.install(uzi, 0, mod("weapon_mod_special_stack_mag", helper));
        IMagazine mag = receiver(uzi).getMagazine(uzi);
        eq(helper, mag.getCapacity(uzi), 45, "stack mag capacity 30 -> 45");
        eq(helper, mag.getAmount(uzi, null), 20, "stack mag must preserve a compatible loaded count");
        helper.assertTrue(mag.getType(uzi, null) == Guns3Registration.P9_SP, "stack mag keeps the loaded type");
        WeaponModManager.uninstall(uzi, 0);
        eq(helper, receiver(uzi).getMagazine(uzi).getCapacity(uzi), 30, "uninstall restores capacity 30");
        eq(helper, receiver(uzi).getMagazine(uzi).getAmount(uzi, null), 20,
                "direct uninstall leaves the loaded count in place (original restore only runs inside install)");

        ItemStack aberrator = gun("gun_aberrator", helper);
        WeaponModManager.install(aberrator, 0, mod("weapon_mod_special_stack_mag", helper));
        eq(helper, receiver(aberrator).getMagazine(aberrator).getCapacity(aberrator), 7, "aberrator stack mag 5 -> 7");
        ItemStack grease = gun("gun_greasegun", helper);
        WeaponModManager.install(grease, 0, mod("weapon_mod_special_stack_mag", helper));
        eq(helper, receiver(grease).getMagazine(grease).getCapacity(grease), 45, "greasegun stack mag 30 -> 45");

        // Liberator speedloader: single-reload becomes the shared full-reload magazine.
        ItemStack liberator = gun("gun_liberator", helper);
        List<BulletConfig> liberatorAccepted = ((MagazineStandard) receiver(liberator).getMagazine(liberator)).acceptedBullets;
        MagazineStandard.setMagType(liberator, 0, BulletConfig.CONFIGS.indexOf(Guns2Registration.G12));
        MagazineStandard.setMagCount(liberator, 0, 3);
        WeaponModManager.install(liberator, 0, mod("weapon_mod_special_speedloader", helper));
        IMagazine libMag = receiver(liberator).getMagazine(liberator);
        helper.assertTrue(libMag == WeaponModLiberatorSpeedloader.MAG, "speedloader must return the shared MAG");
        eq(helper, libMag.getCapacity(liberator), 4, "speedloader capacity 4");
        helper.assertTrue(libMag instanceof MagazineStandard, "speedloader magazine must be a MagazineStandard");
        MagazineStandard libStd = (MagazineStandard) libMag;
        helper.assertTrue(!libStd.incremental, "speedloader magazine must be full-reload");
        eq(helper, libMag.getAmount(liberator, null), 3, "speedloader preserves the loaded count");
        helper.assertTrue(libStd.acceptedBullets.equals(liberatorAccepted),
                "speedloader must copy the liberator accepted shells");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weaponmods1")
    public static void caliberConversionsAndMagAnnihilation(GameTestHelper helper) {
        // Henry .45 conversion annihilates a .44-loaded magazine.
        ItemStack henry = gun("gun_henry", helper);
        MagazineStandard.setMagType(henry, 0, BulletConfig.CONFIGS.indexOf(Guns2Registration.M44_SP));
        MagazineStandard.setMagCount(henry, 0, 10);
        WeaponModManager.install(henry, 0, mod("weapon_mod_caliber_p45", helper));
        eq(helper, receiver(henry).getBaseDamage(henry), 10F, "henry p45 base damage 10");
        IMagazine mag = receiver(henry).getMagazine(henry);
        eq(helper, mag.getCapacity(henry), 28, "henry p45 capacity 28");
        eq(helper, mag.getAmount(henry, null), 0, "caliber change must annihilate loaded .44 rounds");
        helper.assertTrue(mag instanceof MagazineStandard standard && standard.incremental
                        && standard.acceptedBullets.equals(List.of(Weapons1Registration.P45_SP, Weapons1Registration.P45_FMJ,
                                Weapons1Registration.P45_JHP, Weapons1Registration.P45_AP, Weapons1Registration.P45_DU)),
                "henry p45 accepted configs changed");
        WeaponModManager.uninstall(henry, 0);
        eq(helper, receiver(henry).getMagazine(henry).getCapacity(henry), 14, "uninstall restores henry capacity 14");
        eq(helper, receiver(henry).getBaseDamage(henry), 10F, "uninstall restores henry damage");

        ItemStack uzi = gun("gun_uzi", helper);
        WeaponModManager.install(uzi, 0, mod("weapon_mod_caliber_p22", helper));
        eq(helper, receiver(uzi).getBaseDamage(uzi), 3F, "uzi p22 base damage 3");
        eq(helper, receiver(uzi).getMagazine(uzi).getCapacity(uzi), 40, "uzi p22 capacity 40");
        helper.assertTrue(receiver(uzi).getMagazine(uzi).getType(uzi, null) == Weapons1Registration.P22_SP, "uzi p22 first type");

        ItemStack lag = gun("gun_lag", helper);
        WeaponModManager.install(lag, 0, mod("weapon_mod_caliber_m44", helper));
        eq(helper, receiver(lag).getBaseDamage(lag), 25F, "lag m44 base damage 25");
        eq(helper, receiver(lag).getMagazine(lag).getCapacity(lag), 13, "lag m44 capacity 13");

        ItemStack carbine = gun("gun_carbine", helper);
        WeaponModManager.install(carbine, 0, mod("weapon_mod_caliber_r556", helper));
        eq(helper, receiver(carbine).getBaseDamage(carbine), 15F, "carbine r556 damage 15");
        eq(helper, receiver(carbine).getMagazine(carbine).getCapacity(carbine), 20, "carbine r556 capacity 20");

        ItemStack g3 = gun("gun_g3", helper);
        WeaponModManager.install(g3, 0, mod("weapon_mod_caliber_r762", helper));
        eq(helper, receiver(g3).getBaseDamage(g3), 5F, "g3 r762 damage 5");
        eq(helper, receiver(g3).getMagazine(g3).getCapacity(g3), 24, "g3 r762 capacity 24");

        ItemStack henryBmg = gun("gun_henry", helper);
        WeaponModManager.install(henryBmg, 0, mod("weapon_mod_caliber_bmg50", helper));
        eq(helper, receiver(henryBmg).getMagazine(henryBmg).getCapacity(henryBmg), 5, "henry bmg50 capacity 5");
        eq(helper, receiver(henryBmg).getBaseDamage(henryBmg), 10F, "henry bmg50 damage 10");

        ItemStack star = gun("gun_star_f", helper);
        WeaponModManager.install(star, 0, mod("weapon_mod_caliber_p9", helper));
        eq(helper, receiver(star).getBaseDamage(star), 15F, "star p9 damage 15");
        eq(helper, receiver(star).getMagazine(star).getCapacity(star), 12, "star p9 capacity 12");

        // Belt-fed conversion: the minigun keeps its belt, gains 5.56 configs.
        ItemStack mini = gun("gun_minigun", helper);
        WeaponModManager.install(mini, 0, mod("weapon_mod_caliber_r556", helper));
        IMagazine belt = receiver(mini).getMagazine(mini);
        helper.assertTrue(belt instanceof MagazineBelt, "minigun r556 must stay belt-fed");
        eq(helper, receiver(mini).getBaseDamage(mini), 6F, "minigun r556 damage 6");
        helper.assertTrue(!WeaponModManager.isApplicable(mini, mod("weapon_mod_caliber_p9", helper), 0, false),
                "p9 caliber must not apply to the minigun");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weaponmods1")
    public static void drillBitsEnginesAndFortune(GameTestHelper helper) {
        ItemStack drill = gun("gun_drill", helper);
        ItemGunDrill drillItem = (ItemGunDrill) drill.getItem();
        WeaponModManager.install(drill, 0, mod("weapon_mod_special_drill_hss", helper));
        eq(helper, receiver(drill).getBaseDamage(drill), 12.5F, "hss bit damage x1.25");
        eq(helper, ItemGunDrill.getDTNegation(drill), 3F, "hss DT negation 3");
        eq(helper, ItemGunDrill.getPiercing(drill), 0.15F, "hss piercing 0.15");
        eq(helper, ItemGunDrill.getHarvestLevel(drill), 3, "hss harvest level");
        eq(helper, (float) ItemGunDrill.getReach(drill), 5F, "hss reach unchanged");

        ItemStack drill2 = gun("gun_drill", helper);
        WeaponModManager.install(drill2, 0, mod("weapon_mod_special_drill_tcalloy", helper));
        eq(helper, receiver(drill2).getBaseDamage(drill2), 20F, "tcalloy bit damage x2");
        eq(helper, ItemGunDrill.getDTNegation(drill2), 7.5F, "tcalloy DT 7.5");
        eq(helper, (float) ItemGunDrill.getReach(drill2), 10F, "tcalloy reach x2");
        eq(helper, ItemGunDrill.getAoe(drill2), 3, "tcalloy AoE 3");
        eq(helper, ItemGunDrill.getHarvestLevel(drill2), 4, "tcalloy harvest level");

        ItemStack drill3 = gun("gun_drill", helper);
        WeaponModManager.install(drill3, 0, mod("weapon_mod_special_drill_saturnite", helper));
        eq(helper, receiver(drill3).getBaseDamage(drill3), 30F, "saturnite bit damage x3");
        eq(helper, ItemGunDrill.getHarvestLevel(drill3), 5, "saturnite harvest level");

        // Diesel engine replaces the fuel tank and annihilates gasoline.
        ItemStack diesel = gun("gun_drill", helper);
        ItemGunDrill dieselItem = (ItemGunDrill) diesel.getItem();
        dieselItem.tryFill(HbmFluids.GASOLINE, 100, diesel);
        dieselItem.tryFill(HbmFluids.GASOLINE, 100, diesel);
        eq(helper, dieselItem.getFill(diesel), 100, "gasoline fill before engine swap");
        WeaponModManager.install(diesel, 0, mod("weapon_mod_special_engine_diesel", helper));
        IMagazine dieselMag = receiver(diesel).getMagazine(diesel);
        helper.assertTrue(dieselMag == WeaponModEngine.ENGINE_DIESEL, "diesel engine magazine instance");
        eq(helper, receiver(diesel).getDelayAfterFire(diesel), 15, "diesel engine delay 15");
        eq(helper, dieselItem.getFill(diesel), 0, "engine swap must annihilate gasoline");
        helper.assertTrue(dieselItem.acceptsFluid(HbmFluids.DIESEL, diesel)
                && dieselItem.acceptsFluid(HbmFluids.DIESEL_CRACK, diesel)
                && dieselItem.acceptsFluid(HbmFluids.LIGHTOIL, diesel)
                && !dieselItem.acceptsFluid(HbmFluids.GASOLINE, diesel), "diesel engine accepted fuels");
        eq(helper, dieselItem.tryFill(HbmFluids.DIESEL, 100, diesel), 50, "diesel fill returns leftover 50");
        eq(helper, dieselItem.getFill(diesel), 50, "diesel fill amount");

        // Electric engine: battery charging through IBatteryItem, 1000 HE per use.
        Player player = skyPlayer(helper);
        ItemStack electric = gun("gun_drill", helper);
        ItemGunDrill electricItem = (ItemGunDrill) electric.getItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, electric);
        WeaponModManager.install(electric, 0, mod("weapon_mod_special_engine_electric", helper));
        IMagazine electricMag = receiver(electric).getMagazine(electric);
        helper.assertTrue(electricMag instanceof MagazineElectricEngine, "electric engine magazine type");
        eq(helper, electricMag.getCapacity(electric), 1_000_000, "electric engine capacity");
        eq(helper, receiver(electric).getDelayAfterFire(electric), 15, "electric engine delay 15");
        IBatteryItem battery = (IBatteryItem) electric.getItem();
        helper.assertTrue(battery.getMaxCharge(electric) == 1_000_000L, "electric max charge");
        battery.chargeBattery(electric, 5_000L);
        helper.assertTrue(battery.getCharge(electric) == 5_000L, "electric charge after chargeBattery");
        helper.assertTrue(electricItem.tryFill(HbmFluids.GASOLINE, 100, electric) == 0,
                "liquid tryFill with no liquid engine returns 0 (original quirk)");
        player.setXRot(-90F);
        player.setOldPosAndRot();
        LambdaContext ctx = new LambdaContext(config(electric, 0), player, player.getInventory(), 0);
        ItemGunDrill.doStandardFire(electric, ctx);
        helper.assertTrue(battery.getCharge(electric) == 4_000L,
                "electric drill use must consume 1000 HE, charge is " + battery.getCharge(electric));
        battery.dischargeBattery(electric, 1_500L);
        helper.assertTrue(battery.getCharge(electric) == 2_500L, "electric discharge");
        battery.setCharge(electric, 42L);
        helper.assertTrue(battery.getCharge(electric) == 42L, "electric setCharge");
        WeaponModManager.uninstall(electric, 0);
        helper.assertTrue(battery.getCharge(electric) == 0L && battery.getMaxCharge(electric) == 0L,
                "uninstalling the electric engine must remove battery behaviour");

        // Canisters on the base liquid engine preserve the fill and triple capacity.
        ItemStack canisters = gun("gun_drill", helper);
        ItemGunDrill canisterItem = (ItemGunDrill) canisters.getItem();
        canisterItem.tryFill(HbmFluids.GASOLINE, 100, canisters);
        canisterItem.tryFill(HbmFluids.GASOLINE, 100, canisters);
        WeaponModManager.install(canisters, 0, mod("weapon_mod_special_canisters", helper));
        eq(helper, receiver(canisters).getMagazine(canisters).getCapacity(canisters), 12_000, "canisters capacity x3");
        eq(helper, canisterItem.getFill(canisters), 100, "canisters preserve the fill");

        // Magnet / Sifter fortune hooks on install and uninstall.
        ItemStack magnet = gun("gun_drill", helper);
        magnet.enchant(Enchantments.BLOCK_FORTUNE, 1);
        WeaponModManager.install(magnet, 0, mod("weapon_mod_special_magnet", helper));
        eq(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, magnet), 3,
                "magnet adds +2 fortune to an existing level 1");
        WeaponModManager.install(magnet, 0, mod("weapon_mod_special_magnet", helper));
        eq(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, magnet), 3,
                "reinstall must not stack fortune twice");
        WeaponModManager.uninstall(magnet, 0);
        eq(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, magnet), 1,
                "magnet uninstall restores fortune 1");
        ItemStack sifter = gun("gun_drill", helper);
        WeaponModManager.install(sifter, 0, mod("weapon_mod_special_sifter", helper),
                mod("weapon_mod_special_magnet", helper));
        eq(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, sifter), 3,
                "sifter + magnet give fortune 3 from scratch");
        WeaponModManager.uninstall(sifter, 0);
        eq(helper, EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, sifter), 0,
                "fortune upgrades uninstall back to zero");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weaponmods1")
    public static void weaponTableMenuFlow(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        BlockPos base = helper.absolutePos(new BlockPos(1, 2, 1));
        player.setPos(base.getX() + 0.5D, base.getY() + 5D, base.getZ() + 0.5D);
        player.getInventory().clearContent();
        TableMenu menu = new TableMenu(1, player.getInventory(), false);
        helper.assertTrue(menu.slots.size() == 44 && menu.getSlot(6).x == 152 && menu.getSlot(43).y == 216,
                "weapon table layout changed");
        ItemStack star = gun("gun_star_f", helper);
        helper.assertTrue(menu.getSlot(7).mayPlace(star)
                && !menu.getSlot(7).mayPlace(new ItemStack(Items.BOW)), "host slot must accept guns only");
        menu.getSlot(7).set(star);
        helper.assertTrue(!menu.getSlot(0).mayPlace(mod("weapon_mod_generic_steel_damage", helper)),
                "star f must refuse the steel receiver");
        helper.assertTrue(menu.getSlot(0).mayPlace(mod("weapon_mod_generic_wsteel_damage", helper)),
                "star f must accept the weaponsteel receiver");
        menu.getSlot(0).set(mod("weapon_mod_generic_wsteel_damage", helper));
        eq(helper, receiver(star).getBaseDamage(star), 14.375F, "table preview-installs the damage receiver");
        menu.getSlot(1).set(mod("weapon_mod_generic_wsteel_dura", helper));
        eq(helper, config(star, 0).getDurability(star), 750F, "table preview-installs the durability receiver");
        helper.assertTrue(!menu.getSlot(2).mayPlace(mod("weapon_mod_generic_wsteel_damage", helper)),
                "table must enforce the GENERIC_DAMAGE mutex");

        // Taking the gun out (shift-click) consumes the mods into its NBT, original onPickupFromSlot.
        menu.quickMoveStack(player, 7);
        ItemStack taken = null;
        for (ItemStack slotStack : player.getInventory().items) {
            if (slotStack.is(item("gun_star_f"))) taken = slotStack;
        }
        helper.assertTrue(taken != null && WeaponModManager.hasUpgrade(taken, 0, 108)
                && WeaponModManager.hasUpgrade(taken, 0, 109), "taking the gun out must keep installed mods");
        helper.assertTrue(menu.getSlot(0).getItem().isEmpty() && menu.getSlot(1).getItem().isEmpty(),
                "consumed mods must leave the table slots");
        // Putting it back reloads the installed upgrades into the slots.
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            if (player.getInventory().items.get(i) == taken) player.getInventory().setItem(i, ItemStack.EMPTY);
        }
        menu.getSlot(7).set(taken);
        helper.assertTrue(menu.getSlot(0).getItem().is(item("weapon_mod_generic_wsteel_damage"))
                && menu.getSlot(1).getItem().is(item("weapon_mod_generic_wsteel_dura")),
                "placing a modded gun must reload its upgrade slots");
        eq(helper, receiver(taken).getBaseDamage(taken), 14.375F, "modded gun stats survive the round trip");

        // Configuration switching keeps per-config mod lists apart.
        TableMenu menu2 = new TableMenu(2, player.getInventory(), false);
        ItemStack akimbo = gun("gun_star_f_akimbo", helper);
        menu2.getSlot(7).set(akimbo);
        menu2.getSlot(0).set(mod("weapon_mod_generic_wsteel_damage", helper));
        eq(helper, receiver(akimbo, 0).getBaseDamage(akimbo), 14.375F, "akimbo config 0 modded");
        eq(helper, receiver(akimbo, 1).getBaseDamage(akimbo), 12.5F, "akimbo config 1 unmodded");
        helper.assertTrue(menu2.clickMenuButton(player, 1) && menu2.config.get() == 1, "config switch to 1");
        helper.assertTrue(menu2.getSlot(0).getItem().isEmpty(), "config 1 must start with empty mod slots");
        menu2.getSlot(0).set(mod("weapon_mod_generic_wsteel_damage", helper));
        eq(helper, receiver(akimbo, 1).getBaseDamage(akimbo), 14.375F, "akimbo config 1 modded");
        helper.assertTrue(menu2.clickMenuButton(player, 0) && menu2.config.get() == 0, "config switch back to 0");
        helper.assertTrue(menu2.getSlot(0).getItem().is(item("weapon_mod_generic_wsteel_damage")),
                "config 0 mods must reload after switching back");

        // Closing the menu strips only the current config's mods (original onContainerClosed quirk).
        menu2.removed(player);
        helper.assertTrue(!akimbo.getTag().contains(WeaponModManager.KEY_MOD_LIST + 0)
                        && akimbo.getTag().contains(WeaponModManager.KEY_MOD_LIST + 1),
                "closing the table must strip only the current config's mods");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weaponmods1")
    public static void recipesIngredientsAndCounts(GameTestHelper helper) {
        String[] present = {
                "weapon_mod_generic_iron_damage", "weapon_mod_generic_iron_dura", "weapon_mod_generic_steel_damage",
                "weapon_mod_generic_steel_dura", "weapon_mod_generic_dura_damage", "weapon_mod_generic_dura_dura",
                "weapon_mod_generic_desh_damage", "weapon_mod_generic_desh_dura", "weapon_mod_generic_wsteel_damage",
                "weapon_mod_generic_wsteel_dura", "weapon_mod_generic_ferro_damage", "weapon_mod_generic_ferro_dura",
                "weapon_mod_generic_tcalloy_damage", "weapon_mod_generic_tcalloy_dura", "weapon_mod_generic_bigmt_damage",
                "weapon_mod_generic_bigmt_dura", "weapon_mod_generic_bronze_damage", "weapon_mod_generic_bronze_dura",
                "weapon_mod_special_scope", "weapon_mod_special_saw", "weapon_mod_special_speedloader",
                "weapon_mod_special_slowdown", "weapon_mod_special_speedup", "weapon_mod_special_stack_mag",
                "weapon_mod_special_bayonet", "weapon_mod_special_las_shotgun", "weapon_mod_special_las_capacitor",
                "weapon_mod_special_drill_hss", "weapon_mod_special_drill_weaponsteel", "weapon_mod_special_drill_tcalloy",
                "weapon_mod_special_drill_saturnite", "weapon_mod_special_engine_diesel", "weapon_mod_special_engine_aviation",
                "weapon_mod_special_engine_electric", "weapon_mod_special_engine_turbo", "weapon_mod_special_magnet",
                "weapon_mod_special_sifter", "weapon_mod_special_canisters"};
        helper.assertTrue(present.length == 38, "recipe table must list 38 recipes");
        for (String id : present) {
            Recipe<?> recipe = helper.getLevel().getRecipeManager()
                    .byKey(new ResourceLocation(HbmPort.MOD_ID, id)).orElse(null);
            helper.assertTrue(recipe != null, "Missing crafting recipe hbm:" + id);
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            helper.assertTrue(result.is(item(id)) && result.getCount() == 1 && !recipe.isIncomplete(),
                    "Recipe hbm:" + id + " result changed: " + result);
            for (var ingredient : recipe.getIngredients()) {
                if (ingredient.isEmpty()) continue;
                helper.assertTrue(ingredient.getItems().length > 0, "Unresolved ingredient in hbm:" + id);
                for (ItemStack candidate : ingredient.getItems()) {
                    helper.assertTrue(!candidate.isEmpty() && candidate.getItem() != Items.AIR,
                            "AIR ingredient in hbm:" + id);
                }
            }
        }
        // Recipes still blocked by the unported gun-part chain stay absent (never invented).
        String[] absent = {
                "weapon_mod_special_silencer", "weapon_mod_special_choke", "weapon_mod_special_furniture_green",
                "weapon_mod_special_furniture_black", "weapon_mod_special_greasegun", "weapon_mod_special_skin_saturnite",
                "weapon_mod_special_las_auto", "weapon_mod_special_nickel", "weapon_mod_special_doubloons",
                "weapon_mod_caliber_p9", "weapon_mod_caliber_p45", "weapon_mod_caliber_p22", "weapon_mod_caliber_m357",
                "weapon_mod_caliber_m44", "weapon_mod_caliber_r556", "weapon_mod_caliber_r762", "weapon_mod_caliber_bmg50",
                "weapon_mod_test_firerate", "weapon_mod_test_damage", "weapon_mod_test_multi",
                "weapon_mod_test_override_20"};
        for (String id : absent) {
            helper.assertTrue(helper.getLevel().getRecipeManager()
                    .byKey(new ResourceLocation(HbmPort.MOD_ID, id)).isEmpty(), "Blocked recipe was invented: hbm:" + id);
        }
        // Exact shaped scope pattern crafts in a 3x3 grid.
        TransientCraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        }, 3, 3);
        ItemStack plate = new ItemStack(item("plate_steel"));
        ItemStack plastic = new ItemStack(item("ingot_polymer"));
        ItemStack pane = new ItemStack(Items.GLASS_PANE);
        grid.setItem(0, plate); grid.setItem(1, plastic); grid.setItem(2, plate);
        grid.setItem(3, pane); grid.setItem(5, pane);
        grid.setItem(6, plate); grid.setItem(7, plastic); grid.setItem(8, plate);
        Recipe<?> scopeRecipe = helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation(HbmPort.MOD_ID, "weapon_mod_special_scope")).orElse(null);
        helper.assertTrue(scopeRecipe != null && ((CraftingRecipe) scopeRecipe).matches(grid, helper.getLevel()),
                "scope recipe does not match its original pattern");
        helper.assertTrue(scopeRecipe.getResultItem(helper.getLevel().registryAccess()).is(item("weapon_mod_special_scope")),
                "scope recipe result changed");

        // Recipe-table counts (unchanged by this slice except the 38 crafting JSONs above).
        helper.assertTrue(AnvilRecipes.getConstruction().size() == 170 && AnvilRecipes.getSmithing().size() == 51,
                "anvil counts changed: " + AnvilRecipes.getConstruction().size() + "/" + AnvilRecipes.getSmithing().size());
        helper.assertTrue(PressRecipes.recipeCount() == 40, "press count changed: " + PressRecipes.recipeCount());
        helper.assertTrue(helper.getLevel().getRecipeManager()
                        .getAllRecipesFor(OreProcRegistration.CRYSTALLIZER_TYPE.get()).size() == 329,
                "crystallizer count changed");
        helper.assertTrue(helper.getLevel().getRecipeManager()
                        .getAllRecipesFor(ShredderRegistration.SHREDDER_TYPE.get()).size() == 165,
                "shredder count changed");
        // fxentities1 (merged after this slice's base) adds ass_stealthmissile + ass_shuttlemissile:
        // base 559/556/478 and combined-main 563/560/480 are both accepted, keyed on their presence.
        boolean fxMerged = helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation(HbmPort.MOD_ID, "assembly/ass_stealthmissile")).isPresent()
                && helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation(HbmPort.MOD_ID, "assembly/ass_shuttlemissile")).isPresent();
        int expectedAll = fxMerged ? 563 : 559;
        int expectedAvailable = fxMerged ? 560 : 556;
        int expectedCopper = fxMerged ? 480 : 478;
        var available = AssemblyRecipes.available(helper.getLevel(), AssemblyRecipes.POOL_PLATES);
        int copper = -1;
        for (int i = 0; i < available.size(); i++) {
            if (available.get(i).getId().toString().endsWith("assembly/plate_copper")) copper = i;
        }
        helper.assertTrue(AssemblyRecipes.all(helper.getLevel()).size() == expectedAll
                        && available.size() == expectedAvailable && copper == expectedCopper,
                "assembly counts/index are " + AssemblyRecipes.all(helper.getLevel()).size() + "/"
                        + available.size() + "/" + copper + " instead of " + expectedAll + "/"
                        + expectedAvailable + "/" + expectedCopper + " (fxentities1 merged: " + fxMerged + ")");
        int arcWelder = ArcWelderRecipes.all(helper.getLevel()).size();
        helper.assertTrue(arcWelder == 30 || arcWelder == 32,
                "arc welder count is " + arcWelder + " (base 30, combined main 32)");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weaponmods1")
    public static void persistenceTooltipAndBoundaries(GameTestHelper helper) {
        // NBT save/load round-trip keeps ids and modded stats.
        ItemStack uzi = gun("gun_uzi", helper);
        WeaponModManager.install(uzi, 0, mod("weapon_mod_special_skin_saturnite", helper),
                mod("weapon_mod_special_silencer", helper));
        CompoundTag saved = uzi.save(new CompoundTag());
        ItemStack loaded = ItemStack.of(saved);
        helper.assertTrue(loaded.is(item("gun_uzi")) && WeaponModManager.hasUpgrade(loaded, 0, WeaponModManager.ID_UZI_SATURN)
                && WeaponModManager.hasUpgrade(loaded, 0, WeaponModManager.ID_SILENCER), "NBT round-trip lost the mods");
        eq(helper, receiver(loaded).getBaseDamage(loaded), 6F, "loaded uzi damage +3");
        eq(helper, receiver(loaded).getFireSound(loaded), "hbm:weapon.fire.silenced", "loaded uzi silencer sound");
        ItemStack copy = uzi.copy();
        helper.assertTrue(WeaponModManager.hasUpgrade(copy, 0, WeaponModManager.ID_UZI_SATURN), "copy() keeps the mods");

        // Tooltip lists the installed upgrades (yellow) and the modded base damage.
        List<Component> lines = new ArrayList<>();
        uzi.getItem().appendHoverText(uzi, helper.getLevel(), lines, TooltipFlag.Default.NORMAL);
        List<String> text = lines.stream().map(Component::getString).toList();
        helper.assertTrue(text.stream().anyMatch(line -> line.contains(mod("weapon_mod_special_skin_saturnite", helper).getHoverName().getString())),
                "tooltip must list the saturnite skin: " + text);
        helper.assertTrue(text.stream().anyMatch(line -> line.contains(mod("weapon_mod_special_silencer", helper).getHoverName().getString())),
                "tooltip must list the silencer: " + text);
        helper.assertTrue(text.stream().anyMatch(line -> line.contains("6")), "tooltip must show modded damage 6: " + text);

        // Unknown ids in NBT are inert (original eval skips them).
        ItemStack star = gun("gun_star_f", helper);
        star.getOrCreateTag().putIntArray(WeaponModManager.KEY_MOD_LIST + 0, new int[] {9999});
        eq(helper, receiver(star).getBaseDamage(star), 12.5F, "unknown mod id must not change damage");
        ItemStack[] upgrades = WeaponModManager.getUpgradeItems(star, 0);
        helper.assertTrue(upgrades.length == 1 && upgrades[0] == null, "unknown id must resolve to a null upgrade slot");

        // Installing nothing / on non-guns is a no-op and never crashes.
        ItemStack plain = gun("gun_star_f", helper);
        WeaponModManager.install(plain, 0);
        helper.assertTrue(!plain.hasTag() || !plain.getTag().contains(WeaponModManager.KEY_MOD_LIST + 0),
                "empty install must stay a no-op");
        ItemStack dirt = new ItemStack(Items.DIRT);
        WeaponModManager.install(dirt, 0, mod("weapon_mod_test_damage", helper));
        helper.assertTrue(!dirt.hasTag() || !dirt.getTag().contains(WeaponModManager.KEY_MOD_LIST + 0),
                "installing on a non-gun must be a no-op");
        helper.assertTrue(!WeaponModManager.isApplicable(plain, ItemStack.EMPTY, 0, false),
                "empty mod stack must not be applicable");
        helper.assertTrue(!WeaponModManager.isApplicable(ItemStack.EMPTY,
                mod("weapon_mod_test_damage", helper), 0, false), "empty gun must not accept mods");

        // Lang-only legacy name variants were never registered items and stay absent.
        for (String id : new String[] {"gun_am180_silenced", "gun_cryocannon", "gun_cryolator_ammo", "gun_detonator",
                "gun_g3_a3", "gun_g3_infiltrator", "gun_greasegun_m3", "gun_heavy_revolver_scoped",
                "gun_maresleg_short", "gun_star_f_silenced", "gun_uzi_richter", "weapon_mod_test_caliber"}) {
            helper.assertTrue(item(id) == null, "Lang-only id was invented as an item: " + id);
        }
        // Table block + recipe exist from the machines4 slice and now work with real mods.
        helper.assertTrue(item("machine_weapon_table") != null, "weapon table block item missing");
        helper.assertTrue(helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation(HbmPort.MOD_ID, "machine_weapon_table")).isPresent(), "weapon table recipe missing");
        helper.succeed();
    }

    private WeaponMods1GameTests() { }
}
