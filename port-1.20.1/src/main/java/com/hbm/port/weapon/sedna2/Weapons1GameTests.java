package com.hbm.port.weapon.sedna2;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.client.items1.GunSpec;
import com.hbm.port.client.items1.GunSpecs;
import com.hbm.port.machine.ammopress.AmmoPressRecipes;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.machine.turret.TurretAmmo;
import com.hbm.port.weapon.BeamBulletEntity;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.BulletConfig.Airdrop;
import com.hbm.port.weapon.BulletConfig.BeamImpact;
import com.hbm.port.weapon.BulletConfig.DamageClass;
import com.hbm.port.weapon.BulletConfig.ImpactEffect;
import com.hbm.port.weapon.EnumAmmo;
import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.Guns2Registration;
import com.hbm.port.weapon.IMagazine;
import com.hbm.port.weapon.ItemAmmo;
import com.hbm.port.weapon.ItemGunBase;
import com.hbm.port.weapon.ItemGunBase.GunAnimation;
import com.hbm.port.weapon.ItemGunBase.GunState;
import com.hbm.port.weapon.ItemGunBase.LambdaContext;
import com.hbm.port.weapon.ItemGunBase.WeaponQuality;
import com.hbm.port.weapon.ItemGunStandard;
import com.hbm.port.weapon.MagazineBelt;
import com.hbm.port.weapon.MagazineStandard;
import com.hbm.port.weapon.Receiver;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Weapons1GameTests {
    private static final float EPS = 1.0E-4F;
    private static final double EPS_D = 1.0E-9D;

    private static final String[] GUN_IDS = {
            "gun_debug", "gun_henry_counter", "gun_flaregun", "gun_am180", "gun_liberator",
            "gun_congolake", "gun_spas12", "gun_star_f", "gun_star_f_akimbo", "gun_mk108",
            "gun_chemthrower", "gun_amat", "gun_amat_subtlety", "gun_amat_penance", "gun_m2",
            "gun_autoshotgun", "gun_autoshotgun_shredder", "gun_autoshotgun_sexy", "gun_autoshotgun_heretic",
            "gun_minigun_lacunae", "gun_minigun_hell", "gun_hangman", "gun_aberrator", "gun_aberrator_eott",
            "gun_double_barrel", "gun_double_barrel_sacred_dragon", "gun_fireext", "gun_charge_thrower", "gun_drill"};

    private static final String[] NEW_AMMO_IDS = {
            "ammo_p22_sp", "ammo_p22_fmj", "ammo_p22_jhp", "ammo_p22_ap", "ammo_bmg50_he", "ammo_bmg50_sm",
            "ammo_g26_flare", "ammo_g26_flare_supply", "ammo_g26_flare_weapon", "ammo_g40_heat",
            "ammo_g40_demo", "ammo_g40_inc", "ammo_g40_phosphorus", "ammo_g10", "ammo_g10_shrapnel",
            "ammo_g10_du", "ammo_g10_slug", "ammo_g10_explosive", "ammo_p45_sp", "ammo_p45_fmj",
            "ammo_p45_jhp", "ammo_p45_ap", "ammo_p45_du", "ammo_ct_hook", "ammo_ct_mortar",
            "ammo_ct_mortar_charge", "ammo_m44_equestrian", "ammo_g12_equestrian", "ammo_bmg50_equestrian",
            "ammo_p35_800", "ammo_bmg50_black", "ammo_p35_800_bl", "ammo_debug", "ammo_fireext",
            "ammo_fireext_foam", "ammo_fireext_sand"};

    private static Item item(String id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", id));
        return item == null || item == Items.AIR ? null : item;
    }

    private static BulletConfig bc(String name) {
        if ("null".equals(name)) return null;
        for (Class<?> owner : new Class<?>[] {Weapons1Registration.class, Guns2Registration.class, TurretAmmo.class}) {
            try {
                Field field = owner.getField(name);
                Object value = field.get(null);
                if (value instanceof BulletConfig config) return config;
            } catch (NoSuchFieldException ignored) {
                // try the next holder
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalArgumentException("Unknown bullet config " + name);
    }

    private static List<BulletConfig> bcs(String list) {
        if ("-".equals(list) || list.isEmpty()) return List.of();
        List<BulletConfig> out = new ArrayList<>();
        for (String name : list.split(",")) out.add(bc(name));
        return out;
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

    private static ItemStack held(Player player, Item item) {
        ItemStack stack = new ItemStack(item);
        player.getInventory().selected = 0;
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return stack;
    }

    private static void close(GameTestHelper helper, String message) {
        helper.fail(message);
    }

    /** The per-part animation slice: barrels spin only while firing and the minigun keeps them. */
    @GameTest(template = "empty", batch = "weapons1")
    public static void barrelSpinAdvancesOnlyWhileFiring(GameTestHelper helper) {
        if (com.hbm.port.weapon.GunPartAnimation.advanceSpin(0, false, 1F) != 0
                || com.hbm.port.weapon.GunPartAnimation.advanceSpin(0, true, 0.25F) != 180
                || com.hbm.port.weapon.GunPartAnimation.advanceSpin(350, true, 0.1F) != 62
                || com.hbm.port.weapon.GunPartAnimation.advanceSpin(-10, false, 1F) != 350) {
            close(helper, "barrel spin math changed");
            return;
        }
        GunSpec minigun = GunSpecs.forId("gun_minigun");
        if (minigun == null || minigun.parts == null
                || !java.util.Arrays.asList(minigun.parts).contains("Barrels")) {
            close(helper, "the minigun must keep its animated Barrels part");
            return;
        }
        helper.succeed();
    }

    /** A held gun denies left-click mining; any other item keeps the vanilla behaviour. */
    @GameTest(template = "empty", batch = "weapons1")
    public static void heldGunsBlockLeftClickMining(GameTestHelper helper) {
        Player player = skyPlayer(helper);
        held(player, item("gun_debug"));
        var gunClick = new net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock(
                player, helper.absolutePos(BlockPos.ZERO), net.minecraft.core.Direction.UP);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(gunClick);
        if (!gunClick.isCanceled()) {
            close(helper, "a held gun must cancel left-click block breaking");
            return;
        }
        held(player, Items.DIAMOND_PICKAXE);
        var toolClick = new net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock(
                player, helper.absolutePos(BlockPos.ZERO), net.minecraft.core.Direction.UP);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(toolClick);
        if (toolClick.isCanceled()) {
            close(helper, "a pickaxe must still be able to break blocks");
            return;
        }
        helper.succeed();
    }

    /** The sprite rectangles of {@code Crosshair}, copied from the original enum. */
    @GameTest(template = "empty", batch = "weapons1")
    public static void crosshairTableMatchesOriginal(GameTestHelper helper) {
        String[] table = {
                "NONE|0|0|0", "CROSS|1|55|16", "CIRCLE|19|55|16", "SEMI|37|55|16", "KRUCK|55|55|16",
                "DUAL|1|73|16", "SPLIT|19|73|16", "CLASSIC|37|73|16", "BOX|55|73|16",
                "L_CROSS|0|90|32", "L_KRUCK|32|90|32", "L_CLASSIC|64|90|32", "L_CIRCLE|96|90|32",
                "L_SPLIT|0|122|32", "L_ARROWS|32|122|32", "L_BOX|64|122|32", "L_CIRCUMFLEX|96|122|32",
                "L_RAD|0|154|32", "L_MODERN|32|154|32", "L_BOX_OUTLINE|64|154|32"};
        for (String row : table) {
            String[] f = row.split("\\|");
            var crosshair = com.hbm.port.weapon.Crosshair.valueOf(f[0]);
            if (crosshair.x != Integer.parseInt(f[1]) || crosshair.y != Integer.parseInt(f[2])
                    || crosshair.size != Integer.parseInt(f[3])) {
                close(helper, "crosshair sprite changed: " + row);
                return;
            }
        }
        if (com.hbm.port.weapon.Crosshair.values().length != table.length
                || com.hbm.port.weapon.Crosshair.byName("L_CLASSIC") != com.hbm.port.weapon.Crosshair.L_CLASSIC
                || com.hbm.port.weapon.Crosshair.byName(null) != com.hbm.port.weapon.Crosshair.NONE
                || com.hbm.port.weapon.Crosshair.byName("bogus") != com.hbm.port.weapon.Crosshair.NONE) {
            close(helper, "crosshair lookup changed");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weapons1")
    public static void weapons1RegistrationIdsAndCreativeItems(GameTestHelper helper) {
        Set<String> expected = new HashSet<>();
        expected.addAll(Arrays.asList(GUN_IDS));
        expected.addAll(Arrays.asList(NEW_AMMO_IDS));
        List<String> ids = Weapons1Registration.itemIds();
        if (ids.size() != 65 || !new HashSet<>(ids).equals(expected) || Weapons1Registration.creativeItems().size() != 65) {
            close(helper, "Tenth weapon slice must register 29 guns + 36 ammo items in its creative list, got " + ids.size());
            return;
        }
        for (String id : ids) {
            Item item = item(id);
            if (item == null || item == Items.AIR) { close(helper, "Missing registered item hbm:" + id); return; }
            ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
            if (key == null || !key.equals(new ResourceLocation("hbm", id))) {
                close(helper, "Item " + id + " registered under " + key); return;
            }
            if (!item.getDescriptionId().equals("item.hbm." + id)) {
                close(helper, id + " description id is " + item.getDescriptionId()); return;
            }
        }
        if (EnumAmmo.values().length != 110) {
            close(helper, "Expected 110 EnumAmmo values, got " + EnumAmmo.values().length); return;
        }
        for (EnumAmmo ammo : new EnumAmmo[] {EnumAmmo.BMG50_SP, EnumAmmo.BMG50_FMJ, EnumAmmo.BMG50_JHP,
                EnumAmmo.BMG50_AP, EnumAmmo.BMG50_DU, EnumAmmo.G40_HE, EnumAmmo.P22_SP, EnumAmmo.BMG50_HE,
                EnumAmmo.G26_FLARE, EnumAmmo.G10_DU, EnumAmmo.P45_DU, EnumAmmo.CT_HOOK, EnumAmmo.M44_EQUESTRIAN,
                EnumAmmo.G12_EQUESTRIAN, EnumAmmo.BMG50_EQUESTRIAN, EnumAmmo.P35_800, EnumAmmo.BMG50_BLACK,
                EnumAmmo.P35_800_BL}) {
            Item item = item(ammo.itemId());
            if (!(item instanceof ItemAmmo ammoItem) || ammoItem.getAmmoType() != ammo
                    || ammoItem != ammo.asItem() || new ItemStack(item).getMaxStackSize() != 64) {
                close(helper, "Ammo item " + ammo.itemId() + " is not the canonical stack-64 ItemAmmo"); return;
            }
        }
        for (String id : new String[] {"ammo_debug", "ammo_fireext", "ammo_fireext_foam", "ammo_fireext_sand"}) {
            Item item = item(id);
            if (item == null || item instanceof ItemAmmo || new ItemStack(item).getMaxStackSize() != 64) {
                close(helper, id + " is not a plain stack-64 item"); return;
            }
        }
        for (String id : new String[] {"weapon_mod_test", "weapon_mod_generic", "weapon_mod_special", "weapon_mod_caliber"}) {
            if (item(id) != null) { close(helper, "Deferred mod item hbm:" + id + " was registered"); return; }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weapons1")
    public static void weapons1AmmoEnumValuesAndStackRules(GameTestHelper helper) {
        Object[][] rows = {
                {EnumAmmo.P22_SP, "p22_sp", "item.ammo_standard.p22_sp.name", "ammo_p22_sp"},
                {EnumAmmo.P22_FMJ, "p22_fmj", "item.ammo_standard.p22_fmj.name", "ammo_p22_fmj"},
                {EnumAmmo.P22_JHP, "p22_jhp", "item.ammo_standard.p22_jhp.name", "ammo_p22_jhp"},
                {EnumAmmo.P22_AP, "p22_ap", "item.ammo_standard.p22_ap.name", "ammo_p22_ap"},
                {EnumAmmo.BMG50_SP, "bmg50_sp", "item.ammo_standard.bmg50_sp.name", "ammo_bmg50_sp"},
                {EnumAmmo.BMG50_FMJ, "bmg50_fmj", "item.ammo_standard.bmg50_fmj.name", "ammo_bmg50_fmj"},
                {EnumAmmo.BMG50_JHP, "bmg50_jhp", "item.ammo_standard.bmg50_jhp.name", "ammo_bmg50_jhp"},
                {EnumAmmo.BMG50_AP, "bmg50_ap", "item.ammo_standard.bmg50_ap.name", "ammo_bmg50_ap"},
                {EnumAmmo.BMG50_DU, "bmg50_du", "item.ammo_standard.bmg50_du.name", "ammo_bmg50_du"},
                {EnumAmmo.BMG50_HE, "bmg50_he", "item.ammo_standard.bmg50_he.name", "ammo_bmg50_he"},
                {EnumAmmo.BMG50_SM, "bmg50_sm", "item.ammo_standard.bmg50_sm.name", "ammo_bmg50_sm"},
                {EnumAmmo.G26_FLARE, "g26_flare", "item.ammo_standard.g26_flare.name", "ammo_g26_flare"},
                {EnumAmmo.G26_FLARE_SUPPLY, "g26_flare_supply", "item.ammo_standard.g26_flare_supply.name", "ammo_g26_flare_supply"},
                {EnumAmmo.G26_FLARE_WEAPON, "g26_flare_weapon", "item.ammo_standard.g26_flare_weapon.name", "ammo_g26_flare_weapon"},
                {EnumAmmo.G40_HE, "g40_he", "item.ammo_standard.g40_he.name", "ammo_g40_he"},
                {EnumAmmo.G40_HEAT, "g40_heat", "item.ammo_standard.g40_heat.name", "ammo_g40_heat"},
                {EnumAmmo.G40_DEMO, "g40_demo", "item.ammo_standard.g40_demo.name", "ammo_g40_demo"},
                {EnumAmmo.G40_INC, "g40_inc", "item.ammo_standard.g40_inc.name", "ammo_g40_inc"},
                {EnumAmmo.G40_PHOSPHORUS, "g40_phosphorus", "item.ammo_standard.g40_phosphorus.name", "ammo_g40_phosphorus"},
                {EnumAmmo.G10, "g10", "item.ammo_standard.g10.name", "ammo_g10"},
                {EnumAmmo.G10_SHRAPNEL, "g10_shrapnel", "item.ammo_standard.g10_shrapnel.name", "ammo_g10_shrapnel"},
                {EnumAmmo.G10_DU, "g10_du", "item.ammo_standard.g10_du.name", "ammo_g10_du"},
                {EnumAmmo.G10_SLUG, "g10_slug", "item.ammo_standard.g10_slug.name", "ammo_g10_slug"},
                {EnumAmmo.G10_EXPLOSIVE, "g10_explosive", "item.ammo_standard.g10_explosive.name", "ammo_g10_explosive"},
                {EnumAmmo.P45_SP, "p45_sp", "item.ammo_standard.p45_sp.name", "ammo_p45_sp"},
                {EnumAmmo.P45_FMJ, "p45_fmj", "item.ammo_standard.p45_fmj.name", "ammo_p45_fmj"},
                {EnumAmmo.P45_JHP, "p45_jhp", "item.ammo_standard.p45_jhp.name", "ammo_p45_jhp"},
                {EnumAmmo.P45_AP, "p45_ap", "item.ammo_standard.p45_ap.name", "ammo_p45_ap"},
                {EnumAmmo.P45_DU, "p45_du", "item.ammo_standard.p45_du.name", "ammo_p45_du"},
                {EnumAmmo.CT_HOOK, "ct_hook", "item.ammo_standard.ct_hook.name", "ammo_ct_hook"},
                {EnumAmmo.CT_MORTAR, "ct_mortar", "item.ammo_standard.ct_mortar.name", "ammo_ct_mortar"},
                {EnumAmmo.CT_MORTAR_CHARGE, "ct_mortar_charge", "item.ammo_standard.ct_mortar_charge.name", "ammo_ct_mortar_charge"},
                {EnumAmmo.M44_EQUESTRIAN, "m44_equestrian", "item.ammo_secret.m44_equestrian.name", "ammo_secret.m44_equestrian"},
                {EnumAmmo.G12_EQUESTRIAN, "g12_equestrian", "item.ammo_secret.g12_equestrian.name", "ammo_secret.g12_equestrian"},
                {EnumAmmo.BMG50_EQUESTRIAN, "bmg50_equestrian", "item.ammo_secret.bmg50_equestrian.name", "ammo_secret.bmg50_equestrian"},
                {EnumAmmo.P35_800, "p35_800", "item.ammo_secret.p35_800.name", "ammo_secret.p35_800"},
                {EnumAmmo.BMG50_BLACK, "bmg50_black", "item.ammo_secret.bmg50_black.name", "ammo_secret.bmg50_black"},
                {EnumAmmo.P35_800_BL, "p35_800_bl", "item.ammo_secret.p35_800_bl.name", "ammo_secret.p35_800_bl"}
        };
        for (Object[] row : rows) {
            EnumAmmo ammo = (EnumAmmo) row[0];
            if (!ammo.id.equals(row[1]) || !ammo.langKey().equals(row[2]) || !ammo.texture().equals(row[3])
                    || ammo.maxStack() != 64 || !ammo.itemId().equals("ammo_" + ammo.id)) {
                close(helper, "EnumAmmo." + ammo.name() + " id/lang/texture/stack changed"); return;
            }
            if (!EnumAmmo.byId((String) row[1]).equals(ammo)) { close(helper, "EnumAmmo.byId lost " + row[1]); return; }
        }
        if (EnumAmmo.G40_HE.ordinal() >= EnumAmmo.P22_SP.ordinal()
                || EnumAmmo.CT_MORTAR_CHARGE.ordinal() >= EnumAmmo.M44_EQUESTRIAN.ordinal()) {
            close(helper, "EnumAmmo append order changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weapons1")
    public static void weapons1GunConfigsExact(GameTestHelper helper) {
        String[] coreRows = {
                "gun_debug|ItemGunStandard|DEBUG|null|0|1|600|15|23|L_CLASSIC|true|true|false|false|false|-",
                "gun_henry_counter|ItemGunCounter|CORRUPTED|null|0|1|30000|15|23|L_CIRCUMFLEX|true|true|false|true|false|-",
                "gun_flaregun|ItemGunStandard|A_SIDE|G26_FLARE|3|1|100|7|39|L_CIRCUMFLEX|true|true|false|false|false|-",
                "gun_am180|ItemGunStandard|A_SIDE|P22_SP|35|1|4425|15|38|CIRCLE|true|true|false|false|false|-",
                "gun_liberator|ItemGunStandard|A_SIDE|G12|12|1|200|20|21|L_CIRCLE|true|true|false|true|false|-",
                "gun_congolake|ItemGunStandard|A_SIDE|G40_HE|8|1|400|7|39|L_CIRCUMFLEX|true|true|true|true|false|-",
                "gun_spas12|ItemGunStandard|A_SIDE|G12|16|1|600|20|39|L_CIRCLE|true|true|true|true|false|-",
                "gun_star_f|ItemGunStandard|A_SIDE|P22_SP|15|1|375|15|38|CIRCLE|true|true|false|false|false|-",
                "gun_star_f_akimbo|ItemGunStandard|B_SIDE|P22_SP|30|2|375|15|38|CIRCLE|true|true|false|false|false|-",
                "gun_mk108|ItemGunStandard|A_SIDE|G40_HE|50|1|5000|20|65|L_CIRCUMFLEX|false|true|false|false|false|-",
                "gun_chemthrower|ItemGunChemthrower|A_SIDE|null|0|1|90000|10|17|L_CIRCLE|true|true|false|false|false|-",
                "gun_amat|ItemGunStandard|A_SIDE|BMG50_SP|7|1|350|20|50|CIRCLE|true|true|false|false|false|textures/misc/scope_amat.png",
                "gun_amat_subtlety|ItemGunStandard|LEGENDARY|BMG50_JHP|7|1|1000|20|50|CIRCLE|true|true|false|false|false|textures/misc/scope_amat.png",
                "gun_amat_penance|ItemGunStandard|LEGENDARY|BMG50_JHP|7|1|5000|20|50|CIRCLE|true|true|false|false|true|textures/misc/scope_penance.png",
                "gun_m2|ItemGunStandard|A_SIDE|BMG50_FMJ|25|1|3000|10|31|L_CIRCLE|true|true|false|false|false|-",
                "gun_autoshotgun|ItemGunStandard|A_SIDE|G12|20|1|2000|10|33|L_CIRCLE|true|true|false|false|false|-",
                "gun_autoshotgun_shredder|ItemGunStandard|B_SIDE|G12|20|1|2000|10|33|L_CIRCLE|true|true|false|false|false|-",
                "gun_autoshotgun_sexy|ItemGunStandard|LEGENDARY|G12_MAGNUM|50|1|5000|20|65|L_CIRCLE|false|false|false|true|false|-",
                "gun_autoshotgun_heretic|ItemGunStandard|DEBUG|G10|50|1|0|20|65|L_CIRCLE|false|false|false|true|false|-",
                "gun_minigun_lacunae|ItemGunStandard|LEGENDARY|ENERGY_LACUNAE|15|1|50000|20|20|L_CIRCLE|true|true|false|false|false|-",
                "gun_minigun_hell|ItemGunStandard|CORRUPTED|null|0|1|500000|20|20|L_CIRCLE|true|true|false|false|false|-",
                "gun_hangman|ItemGunStandard|LEGENDARY|M44_FMJ|16|1|600|10|31|CIRCLE|true|false|false|false|false|-",
                "gun_aberrator|ItemGunStandard|SECRET|null|0|1|2000|10|26|CIRCLE|true|true|false|false|false|-",
                "gun_aberrator_eott|ItemGunStandard|SECRET|null|0|2|2000|10|26|CIRCLE|true|true|false|false|false|-",
                "gun_double_barrel|ItemGunStandard|SPECIAL|G10|6|1|1000|10|39|L_CIRCLE|true|true|false|false|false|-",
                "gun_double_barrel_sacred_dragon|ItemGunStandard|B_SIDE|G10_DU|6|1|6000|10|39|L_CIRCLE|true|true|false|false|false|-",
                "gun_fireext|ItemGunStandard|UTILITY|null|0|1|5000|10|55|L_CIRCLE|false|true|true|false|false|-",
                "gun_charge_thrower|ItemGunChargeThrower|UTILITY|CT_MORTAR|3|1|3000|10|55|L_CIRCUMFLEX|false|true|true|false|false|-",
                "gun_drill|ItemGunDrill|UTILITY|null|0|1|3000|10|55|L_CIRCUMFLEX|false|true|false|false|false|-"};
        if (coreRows.length != 29) { close(helper, "core table must cover 29 guns"); return; }
        for (String row : coreRows) {
            String[] f = row.split("\\|", -1);
            String id = f[0];
            Item item = item(id);
            if (item == null || !(item instanceof ItemGunBase gun) || !(item instanceof ItemGunStandard standard)) {
                close(helper, id + " is not an ItemGunStandard"); return;
            }
            if (!item.getClass().getSimpleName().equals(f[1]) || gun.quality != WeaponQuality.valueOf(f[2])
                    || standard.defaultAmmo != bc(f[3]) || standard.defaultAmmoAmount != Integer.parseInt(f[4])
                    || gun.getConfigCount() != Integer.parseInt(f[5])) {
                close(helper, id + " class/quality/default ammo/config count changed"); return;
            }
            ItemStack stack = new ItemStack(item);
            for (int c = 0; c < gun.getConfigCount(); c++) {
                GunConfig config = gun.getConfig(stack, c);
                String expectedScope = "-".equals(f[15]) ? null : f[15];
                if (Math.abs(config.getDurability(stack) - Float.parseFloat(f[6])) > EPS
                        || config.getDrawDuration(stack) != Integer.parseInt(f[7])
                        || config.getInspectDuration(stack) != Integer.parseInt(f[8])
                        || !String.valueOf(config.getCrosshair(stack)).equals(f[9])
                        || config.getHideCrosshair(stack) != Boolean.parseBoolean(f[10])
                        || config.getInspectCancel(stack) != Boolean.parseBoolean(f[11])
                        || config.getReloadChangesType(stack) != Boolean.parseBoolean(f[12])
                        || config.getReloadSequential(stack) != Boolean.parseBoolean(f[13])
                        || config.getThermalSights(stack) != Boolean.parseBoolean(f[14])
                        || !java.util.Objects.equals(config.getScopeTexture(stack), expectedScope)) {
                    close(helper, id + " gun config " + c + " core fields changed"); return;
                }
                if (!com.hbm.port.weapon.Crosshair.byName(f[9]).name().equals(f[9])) {
                    close(helper, id + " crosshair is not in the port table: " + f[9]); return;
                }
            }
        }
        String[] recRows = {
                "gun_debug#0#0|10|14|14|1|false|false|true|false|false|0|46|46|0|0|23|hbm:weapon.44Shoot|1|1|0|1|0.025|0.75|-0.0625|-0.3125|0|0|0|0|Standard|0|12|false|false|DEBUG_BULLET",
                "gun_debug#0#1|5|14|14|1|false|false|true|false|false|0|46|46|0|0|23|hbm:weapon.44Shoot|1|1|0|1|0.025|0.75|-0.0625|-0.3125|0|0|0|0|Standard|1|12|false|false|DEBUG_SHOT",
                "gun_henry_counter#0#0|50|20|20|1|false|false|true|false|false|0|25|11|14|8|45|hbm:weapon.fire.rifle|1|0.75|0|1|0|0.75|-0.0625|-0.1875|5|0|0|1|Standard|0|14|true|false|REBAR",
                "gun_flaregun#0#0|15|20|20|1|false|false|true|false|false|0|28|28|0|0|33|hbm:weapon.hkShoot|1|1|0|1|0.025|0.75|-0.0625|-0.1875|10|0|0|1.5|Standard|0|1|true|false|G26_FLARE,G26_FLARE_SUPPLY,G26_FLARE_WEAPON",
                "gun_star_f#0#0|12.5|5|17|1|false|false|true|false|false|0|40|40|0|0|32|hbm:weapon.fire.pistolLight|1|1|0.01|1|0.025|1|-0.09375|-0.1875|2.5|0|0|0.5|Standard|0|15|false|false|P22_SP,P22_FMJ,P22_JHP,P22_AP",
                "gun_star_f_akimbo#0#0|12.5|5|17|1|false|false|true|false|false|0|40|40|0|0|32|hbm:weapon.fire.pistolLight|1|1|0.01|1|0.025|1|-0.09375|0.25|2.5|0|0|0.5|Standard|0|15|false|false|P22_SP,P22_FMJ,P22_JHP,P22_AP",
                "gun_star_f_akimbo#1#0|12.5|5|17|1|false|false|true|false|false|0|40|40|0|0|32|hbm:weapon.fire.pistolLight|1|1|0.01|1|0.025|1|-0.09375|-0.25|2.5|0|0|0.5|Standard|1|15|false|false|P22_SP,P22_FMJ,P22_JHP,P22_AP",
                "gun_am180#0#0|2|1|10|1|true|false|true|false|false|0|66|66|0|0|30|hbm:weapon.fire.greaseGun|1|1|0.01|1|0.025|1|-0.09375|-0.1875|0|0.25|0|0.25|Standard|0|177|false|false|P22_SP,P22_FMJ,P22_JHP,P22_AP",
                "gun_congolake#0#0|20|24|24|1|false|false|true|false|false|0|16|16|16|0|0|hbm:weapon.glShoot|1|1|0|1|0.025|0.75|-0.0625|-0.1875|10|0|0|1.5|Standard|0|4|true|false|G40_HE,G40_HEAT,G40_DEMO,G40_INC,G40_PHOSPHORUS",
                "gun_mk108#0#0|25|10|10|1|true|false|true|true|false|0|135|135|0|0|25|hbm:weapon.fire.mk108|1|1|0|1|0.025|0.75|-0.125|-0.125|1|1|0|1|Standard|0|30|false|false|G40_HE,G40_HEAT,G40_DEMO,G40_INC,G40_PHOSPHORUS",
                "gun_chemthrower#0#0|0|1|1|1|true|false|true|false|false|0|0|0|0|0|0|-|1|1|0|1|0|0.75|-0.0625|-0.25|0|0|0|0|Fluid|0|3000|false|false|-",
                "gun_amat#0#0|30|25|25|1|false|false|true|false|false|0|51|51|0|0|43|hbm:weapon.fire.amat|1|1|0|1|0.05|1|-0.09375|-0.25|12.5|0|0|1|Standard|0|7|false|false|BMG50_SP,BMG50_FMJ,BMG50_JHP,BMG50_AP,BMG50_DU,BMG50_SM,BMG50_HE",
                "gun_amat_subtlety#0#0|50|25|25|1|false|false|true|false|false|0|51|51|0|0|43|hbm:weapon.fire.amat|1|1|0|1|0.05|1|-0.09375|-0.25|12.5|0|0|1|Standard|0|7|false|false|BMG50_EQUESTRIAN,BMG50_SP,BMG50_FMJ,BMG50_JHP,BMG50_AP,BMG50_DU,BMG50_SM,BMG50_HE",
                "gun_amat_penance#0#0|45|25|25|1|false|false|true|false|false|0|51|51|0|0|43|hbm:weapon.silencerShoot|1|1|0|1|0|1|-0.09375|-0.25|12.5|0|0|1|Standard|0|7|false|false|BMG50_SP,BMG50_FMJ,BMG50_JHP,BMG50_AP,BMG50_DU,BMG50_SM,BMG50_HE,BMG50_BLACK",
                "gun_m2#0#0|7.5|2|10|1|true|false|true|false|false|0|0|0|0|0|0|hbm:turret.chekhov_fire|1|1|0.005|1|0.025|1|-0.15625|-0.25|0|0.5|0|0.5|Belt|-1|0|false|false|BMG50_SP,BMG50_FMJ,BMG50_JHP,BMG50_AP,BMG50_DU,BMG50_HE",
                "gun_autoshotgun#0#0|48|10|10|1|true|true|true|true|false|0|44|44|0|0|19|hbm:weapon.fire.shotgunAuto|1|1|0|1|0.025|0.75|-0.125|-0.25|1.5|1.5|0|0.5|Standard|0|20|false|false|G12_BP,G12_BP_MAGNUM,G12_BP_SLUG,G12,G12_SLUG,G12_FLECHETTE,G12_MAGNUM,G12_EXPLOSIVE,G12_PHOSPHORUS,G12_ANTHRAX",
                "gun_autoshotgun_shredder#0#0|50|10|10|1|true|true|true|true|false|0|44|44|0|0|19|hbm:weapon.fire.shotgunAuto|1|1|0|1|0.025|0.75|-0.125|-0.25|1.5|1.5|0|0.5|Belt|-1|0|false|false|G12_SHREDDER,G12_SHREDDER_SLUG,G12_SHREDDER_FLECHETTE,G12_SHREDDER_MAGNUM,G12_SHREDDER_EXPLOSIVE,G12_SHREDDER_PHOSPHORUS,G12_SHREDDER_ANTHRAX",
                "gun_autoshotgun_sexy#0#0|64|4|4|1|true|false|true|true|false|0|110|110|0|0|19|hbm:weapon.fire.shotgunAuto|1|1|0|1|0.025|0.75|-0.125|-0.25|0|0.5|0|0.5|Standard|0|100|false|false|G12_EQUESTRIAN_BJ,G12_BP,G12_BP_MAGNUM,G12_BP_SLUG,G12,G12_SLUG,G12_FLECHETTE,G12_MAGNUM,G12_EXPLOSIVE,G12_PHOSPHORUS",
                "gun_autoshotgun_heretic#0#0|100|3|3|1|true|false|true|true|true|0|110|110|0|0|19|hbm:weapon.fire.shotgunAuto|1|1|0|1|0.025|0.75|-0.125|-0.25|0|0.5|0|0.5|Standard|0|250|false|false|G10,G10_SHRAPNEL,G10_DU,G10_SLUG,G10_EXPLOSIVE",
                "gun_minigun_lacunae#0#0|12|1|15|1|true|false|true|false|false|0|15|15|0|0|0|hbm:weapon.fire.laserGatling|1|1|0.01|1|0.025|1|-0.15625|-0.25|0|0|0|0|Standard|0|200|false|false|ENERGY_LACUNAE,ENERGY_LACUNAE_OVERCHARGE,ENERGY_LACUNAE_IR",
                "gun_minigun_hell#0#0|25|2|15|1|true|false|true|false|false|0|0|0|0|0|0|hbm:weapon.calShoot|1|1.5|0.01|1|0.025|1|-0.15625|-0.25|0|0.5|0|0.5|Belt|-1|0|false|false|HELL_PELLET",
                "gun_hangman#0#0|25|10|10|1|false|false|true|false|false|0|46|46|0|0|23|hbm:weapon.44Shoot|1|1|0|1|0.025|1|-0.15625|-0.25|5|0|0|1|Standard|0|8|false|false|M44_BP,M44_SP,M44_FMJ,M44_JHP,M44_AP,M44_EXPRESS",
                "gun_aberrator#0#0|100|13|21|1|false|false|true|false|true|0|51|51|0|0|0|hbm:weapon.fire.aberrator|1|1|0|1|0.025|0.75|-0.09375|-0.1875|10|0|0|1.5|Standard|0|5|false|false|P35_800,P35_800_BL",
                "gun_aberrator_eott#0#0|100|13|21|1|false|false|true|false|true|0|51|51|0|0|0|hbm:weapon.fire.aberrator|1|1|0|1|0|0.75|-0.09375|0.1875|10|0|0|1.5|Standard|0|5|false|false|P35_800,P35_800_BL",
                "gun_aberrator_eott#1#0|100|13|21|1|false|false|true|false|true|0|51|51|0|0|0|hbm:weapon.fire.aberrator|1|1|0|1|0|0.75|-0.09375|-0.1875|10|0|0|1.5|Standard|1|5|false|false|P35_800,P35_800_BL",
                "gun_liberator#0#0|16|20|20|4|false|false|true|false|false|0|25|15|7|0|45|hbm:weapon.fire.shotgunAlt|1|1|0|1|0.025|0.75|-0.0625|-0.1875|5|0|0|1.5|Standard|0|4|true|false|G12_BP,G12_BP_MAGNUM,G12_BP_SLUG,G12,G12_SLUG,G12_FLECHETTE,G12_MAGNUM,G12_EXPLOSIVE,G12_PHOSPHORUS,G12_ANTHRAX",
                "gun_spas12#0#0|32|20|20|1|false|false|true|false|false|5|10|10|10|0|36|hbm:weapon.shotgunShoot|1|1|0|1|0|0.75|-0.0625|-0.1875|10|0|0|1.5|Standard|0|8|true|false|G12_BP,G12_BP_MAGNUM,G12_BP_SLUG,G12,G12_SLUG,G12_FLECHETTE,G12_MAGNUM,G12_EXPLOSIVE,G12_PHOSPHORUS,G12_ANTHRAX",
                "gun_double_barrel#0#0|30|10|10|2|false|false|true|false|false|0|41|41|0|0|0|hbm:weapon.fire.shotgun|1|0.9|0|1|0.025|0.75|-0.0625|-0.1875|10|0|0|1.5|Standard|0|2|false|true|G10,G10_SHRAPNEL,G10_DU,G10_SLUG,G10_EXPLOSIVE",
                "gun_double_barrel_sacred_dragon#0#0|45|10|10|2|false|false|true|false|false|0|41|41|0|0|0|hbm:weapon.fire.shotgun|1|0.9|0|1.35|0.025|0.75|-0.0625|-0.1875|10|0|0|1.5|Standard|0|2|false|true|G10,G10_SHRAPNEL,G10_DU,G10_SLUG,G10_EXPLOSIVE",
                "gun_fireext#0#0|0|1|0|1|true|false|true|false|false|0|20|20|0|0|0|hbm:weapon.extinguisher|1|1|0|1|0|1|-0.15625|-0.25|0|0|0|0|Standard|0|300|false|false|FEXT_WATER,FEXT_FOAM,FEXT_SAND",
                "gun_charge_thrower#0#0|10|4|10|1|true|false|true|false|false|0|60|60|0|0|0|hbm:weapon.fire.grenade|1|1|0|1|0|1|-0.15625|-0.25|10|0|0|1.5|Standard|0|1|false|false|CT_HOOK,CT_MORTAR,CT_MORTAR_CHARGE",
                "gun_drill#0#0|10|20|30|1|true|false|true|false|false|0|0|0|0|0|0|-|1|1|0|1|0.025|1|-0.15625|-0.25|0|0|0|0|Engine|0|4000|false|false|-"};
        for (String row : recRows) {
            String[] f = row.split("\\|", -1);
            String[] key = f[0].split("#");
            ItemStack stack = new ItemStack(item(key[0]));
            ItemGunBase gun = (ItemGunBase) stack.getItem();
            GunConfig config = gun.getConfig(stack, Integer.parseInt(key[1]));
            Receiver r = config.getReceivers(stack)[Integer.parseInt(key[2])];
            float dmg = Float.parseFloat(f[1]);
            int delay = Integer.parseInt(f[2]);
            int dry = Integer.parseInt(f[3]);
            int rounds = Integer.parseInt(f[4]);
            boolean[] flags = {Boolean.parseBoolean(f[5]), Boolean.parseBoolean(f[6]),
                    Boolean.parseBoolean(f[7]), Boolean.parseBoolean(f[8]), Boolean.parseBoolean(f[9])};
            int rPre = Integer.parseInt(f[10]);
            int rBegin = Integer.parseInt(f[11]);
            int rCycle = Integer.parseInt(f[12]);
            int rEnd = Integer.parseInt(f[13]);
            int rPost = Integer.parseInt(f[14]);
            int jam = Integer.parseInt(f[15]);
            String sound = "-".equals(f[16]) ? null : f[16];
            float vol = Float.parseFloat(f[17]);
            float pitch = Float.parseFloat(f[18]);
            float spread = Float.parseFloat(f[19]);
            float spreadAmmo = Float.parseFloat(f[20]);
            float spreadHip = Float.parseFloat(f[21]);
            double offF = Double.parseDouble(f[22]);
            double offH = Double.parseDouble(f[23]);
            double offS = Double.parseDouble(f[24]);
            float recPM = Float.parseFloat(f[25]);
            float recPD = Float.parseFloat(f[26]);
            float recYM = Float.parseFloat(f[27]);
            float recYD = Float.parseFloat(f[28]);
            String magKind = f[29];
            int magIndex = Integer.parseInt(f[30]);
            int magCap = Integer.parseInt(f[31]);
            boolean incremental = Boolean.parseBoolean(f[32]);
            boolean reloadOnEmpty = Boolean.parseBoolean(f[33]);
            List<BulletConfig> ammo = bcs(f[34]);
            IMagazine mag = r.getMagazine(stack);
            if (Math.abs(r.getBaseDamage(stack) - dmg) > EPS || r.getDelayAfterFire(stack) != delay
                    || r.getDelayAfterDryFire(stack) != dry || r.getRoundsPerCycle(stack) != rounds
                    || r.getRefireOnHold(stack) != flags[0] || r.getRefireAfterDry(stack) != flags[1]
                    || r.getDoesDryFire(stack) != flags[2] || r.getDoesDryFireAfterAuto(stack) != flags[3]
                    || r.getIgnoresWear(stack) != flags[4]
                    || r.getReloadPreDuration(stack) != rPre || r.getReloadBeginDuration(stack) != rBegin
                    || r.getReloadCycleDuration(stack) != rCycle || r.getReloadEndDuration(stack) != rEnd
                    || r.getReloadPostDuration(stack) != rPost || r.getJamDuration(stack) != jam
                    || !java.util.Objects.equals(r.getFireSound(stack), sound)
                    || Math.abs(r.getFireVolume(stack) - vol) > EPS || Math.abs(r.getFirePitch(stack) - pitch) > EPS
                    || Math.abs(r.getInnateSpread(stack) - spread) > EPS
                    || Math.abs(r.getAmmoSpread(stack) - spreadAmmo) > EPS
                    || Math.abs(r.getHipfireSpread(stack) - spreadHip) > EPS
                    || Math.abs(r.getDurabilitySpread(stack) - 0.125F) > EPS
                    || Math.abs(r.getOffsetForward(stack) - offF) > EPS_D
                    || Math.abs(r.getOffsetHeight(stack) - offH) > EPS_D
                    || Math.abs(r.getOffsetSide(stack) - offS) > EPS_D
                    || Math.abs(r.getScopedOffsetForward(stack) - offF) > EPS_D
                    || Math.abs(r.getScopedOffsetHeight(stack) - offH) > EPS_D
                    || Math.abs(r.getScopedOffsetSide(stack)) > EPS_D
                    || Math.abs(r.getRecoilPitchMean(stack) - recPM) > EPS
                    || Math.abs(r.getRecoilPitchDeviation(stack) - recPD) > EPS
                    || Math.abs(r.getRecoilYawMean(stack) - recYM) > EPS
                    || Math.abs(r.getRecoilYawDeviation(stack) - recYD) > EPS
                    || r.getReloadOnEmpty(stack) != reloadOnEmpty) {
                close(helper, f[0] + " receiver fields changed"); return;
            }
            switch (magKind) {
                case "Standard" -> {
                    if (!(mag instanceof MagazineStandard m) || m.index != magIndex || m.capacity != magCap
                            || m.incremental != incremental || !m.acceptedConfigs().equals(ammo)) {
                        close(helper, f[0] + " standard magazine changed"); return;
                    }
                }
                case "Belt" -> {
                    if (!(mag instanceof MagazineBelt m) || m.getCapacity(stack) != 0
                            || !m.acceptedBullets.equals(ammo)) {
                        close(helper, f[0] + " belt magazine changed"); return;
                    }
                }
                case "Fluid" -> {
                    if (!(mag instanceof MagazineFluid m) || m.index != magIndex || m.capacity != magCap
                            || !ammo.isEmpty()) {
                        close(helper, f[0] + " fluid magazine changed"); return;
                    }
                }
                case "Engine" -> {
                    if (!(mag instanceof MagazineLiquidEngine m) || m.index != magIndex || m.capacity != magCap
                            || m.acceptedTypes.size() != 4 || m.acceptedTypes.get(0) != HbmFluids.GASOLINE
                            || m.acceptedTypes.get(1) != HbmFluids.GASOLINE_LEADED
                            || m.acceptedTypes.get(2) != HbmFluids.COALGAS
                            || m.acceptedTypes.get(3) != HbmFluids.COALGAS_LEADED || !ammo.isEmpty()) {
                        close(helper, f[0] + " liquid engine magazine changed"); return;
                    }
                }
                default -> { close(helper, f[0] + " unknown magazine kind " + magKind); return; }
            }
        }
        helper.succeed();
    }

    private static void checkBullet(GameTestHelper helper, BulletConfig cfg, EnumAmmo ammo, String ammoId,
            String expectedItemId, float dmgMult, int life, float vel, float spread, double grav,
            int projMin, int projMax, ImpactEffect impact, boolean beam, BeamImpact beamImpact,
            DamageClass damageClass) {
        Item ammoItem = ammoId != null ? item(ammoId) : (ammo != null ? ammo.item() : null);
        if (cfg.ammoType != ammo || !java.util.Objects.equals(cfg.ammoId, ammoId) || cfg.getAmmoItem() != ammoItem
                || Math.abs(cfg.damageMult - dmgMult) > EPS || cfg.expires != life
                || Math.abs(cfg.velocity - vel) > EPS || Math.abs(cfg.spread - spread) > EPS
                || Math.abs(cfg.gravity - grav) > EPS_D || cfg.projectilesMin != projMin || cfg.projectilesMax != projMax
                || cfg.impactEffect != impact || cfg.beam != beam || cfg.beamImpact != beamImpact
                || cfg.damageClass != damageClass) {
            close(helper, "Bullet config " + cfg.id + " base fields changed"); return;
        }
        if (Math.abs(cfg.dmgMin - 1F) > EPS || Math.abs(cfg.dmgMax - 1F) > EPS
                || !cfg.impactsEntities || cfg.blackPowder || cfg.rocket || cfg.flamer != BulletConfig.FlamerType.NONE
                || cfg.selfDamageDelay != 2) {
            close(helper, "Bullet config " + cfg.id + " universal defaults changed"); return;
        }
    }

    @GameTest(template = "empty", batch = "weapons1")
    public static void weapons1BulletConfigsExact(GameTestHelper helper) {
        checkBullet(helper, Weapons1Registration.DEBUG_BULLET, null, "ammo_debug", "ammo_debug",
                1F, 30, 10F, 0.01F, 0.0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        if (Math.abs(Weapons1Registration.DEBUG_BULLET.ricochetAngle - 45F) > EPS) { close(helper, "debug bullet ricochet"); return; }
        checkBullet(helper, Weapons1Registration.DEBUG_SHOT, null, "ammo_debug", "ammo_debug",
                1F, 30, 10F, 0.05F, 0.0D, 6, 6, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        if (Math.abs(Weapons1Registration.DEBUG_SHOT.ricochetAngle - 45F) > EPS) { close(helper, "debug shot ricochet"); return; }

        checkBullet(helper, Weapons1Registration.P22_SP, EnumAmmo.P22_SP, null, "ammo_p22_sp", 1F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.P22_FMJ, EnumAmmo.P22_FMJ, null, "ammo_p22_fmj", 0.8F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.P22_JHP, EnumAmmo.P22_JHP, null, "ammo_p22_jhp", 1.5F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.P22_AP, EnumAmmo.P22_AP, null, "ammo_p22_ap", 1.25F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        if (Weapons1Registration.P22_SP.knockbackMult != 0F || Weapons1Registration.P22_FMJ.knockbackMult != 0F
                || Math.abs(Weapons1Registration.P22_FMJ.armorThresholdNegation - 1F) > EPS
                || Math.abs(Weapons1Registration.P22_FMJ.armorPiercingPercent - 0.1F) > EPS
                || Math.abs(Weapons1Registration.P22_JHP.headshotMult - 1.5F) > EPS
                || Math.abs(Weapons1Registration.P22_JHP.armorPiercingPercent + 0.25F) > EPS
                || !Weapons1Registration.P22_AP.doesPenetrate || Weapons1Registration.P22_AP.damageFalloffByPen
                || Math.abs(Weapons1Registration.P22_AP.armorThresholdNegation - 2.5F) > EPS
                || Math.abs(Weapons1Registration.P22_AP.armorPiercingPercent - 0.15F) > EPS) {
            close(helper, "P22 bullet extras changed"); return;
        }

        checkBullet(helper, Weapons1Registration.G10, EnumAmmo.G10, null, "ammo_g10", 0.1F, 30, 10F, 0.035F, 0D, 10, 10, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.G10_SHRAPNEL, EnumAmmo.G10_SHRAPNEL, null, "ammo_g10_shrapnel", 0.1F, 30, 10F, 0.035F, 0D, 10, 10, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.G10_DU, EnumAmmo.G10_DU, null, "ammo_g10_du", 0.25F, 30, 10F, 0.035F, 0D, 10, 10, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.G10_SLUG, EnumAmmo.G10_SLUG, null, "ammo_g10_slug", 1F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.G10_EXPLOSIVE, EnumAmmo.G10_EXPLOSIVE, null, "ammo_g10_explosive", 0.25F, 30, 10F, 0.035F, 0D, 10, 10, ImpactEffect.TINY_EXPLODE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        if (Math.abs(Weapons1Registration.G10.ricochetAngle - 15F) > EPS || Math.abs(Weapons1Registration.G10.armorThresholdNegation - 5F) > EPS
                || Math.abs(Weapons1Registration.G10_SHRAPNEL.ricochetAngle - 90F) > EPS || Weapons1Registration.G10_SHRAPNEL.maxRicochetCount != 15
                || !Weapons1Registration.G10_DU.doesPenetrate || Weapons1Registration.G10_DU.damageFalloffByPen || Math.abs(Weapons1Registration.G10_DU.armorThresholdNegation - 10F) > EPS
                || Math.abs(Weapons1Registration.G10_DU.armorPiercingPercent - 0.2F) > EPS || !Weapons1Registration.G10_SLUG.doesPenetrate
                || Math.abs(Weapons1Registration.G10_SLUG.armorThresholdNegation - 10F) > EPS || Math.abs(Weapons1Registration.G10_SLUG.armorPiercingPercent - 0.1F) > EPS
                || Math.abs(Weapons1Registration.G10_EXPLOSIVE.wear - 3F) > EPS) {
            close(helper, "G10 bullet extras changed"); return;
        }

        checkBullet(helper, Weapons1Registration.G12_EQUESTRIAN_BJ, EnumAmmo.G12_EQUESTRIAN, null, "ammo_g12_equestrian", 0F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.EQUESTRIAN_BOAT, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.G12_EQUESTRIAN_TKR, EnumAmmo.G12_EQUESTRIAN, null, "ammo_g12_equestrian", 0F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        BulletConfig[] subs = {Weapons1Registration.G12_SUB, Weapons1Registration.G12_SUB_SLUG, Weapons1Registration.G12_SUB_FLECHETTE,
                Weapons1Registration.G12_SUB_MAGNUM, Weapons1Registration.G12_SUB_EXPLOSIVE, Weapons1Registration.G12_SUB_PHOSPHORUS, Weapons1Registration.G12_SUB_ANTHRAX};
        BulletConfig[] beams = {Weapons1Registration.G12_SHREDDER, Weapons1Registration.G12_SHREDDER_SLUG, Weapons1Registration.G12_SHREDDER_FLECHETTE,
                Weapons1Registration.G12_SHREDDER_MAGNUM, Weapons1Registration.G12_SHREDDER_EXPLOSIVE, Weapons1Registration.G12_SHREDDER_PHOSPHORUS, Weapons1Registration.G12_SHREDDER_ANTHRAX};
        EnumAmmo[] baseAmmo = {EnumAmmo.G12, EnumAmmo.G12_SLUG, EnumAmmo.G12_FLECHETTE, EnumAmmo.G12_MAGNUM, EnumAmmo.G12_EXPLOSIVE, EnumAmmo.G12_PHOSPHORUS, EnumAmmo.G12_ANTHRAX};
        float[] baseMult = {1F / 8F, 1F, 1F / 8F, 2F / 4F, 2.5F, 1F / 8F, 0.5F / 8F};
        int[] baseProj = {8, 1, 8, 4, 1, 8, 8};
        for (int i = 0; i < 7; i++) {
            BulletConfig sub = subs[i], beam = beams[i];
            if (sub.ammoType != baseAmmo[i]
                    || Math.abs(sub.velocity - 0.5F) > EPS || sub.expires != 50 || Math.abs(sub.ricochetAngle - 90F) > EPS
                    || sub.maxRicochetCount != 3 || sub.damageClass != DamageClass.PLASMA || sub.beam) {
                close(helper, "Shredder submunition " + sub.id + " changed"); return;
            }
            if (beam.ammoType != baseAmmo[i] || !beam.beam || beam.expires != 5
                    || Math.abs(beam.damageMult - baseMult[i] * baseProj[i]) > EPS
                    || beam.damageClass != DamageClass.LASER || beam.shredderSubmunition != sub) {
                close(helper, "Shredder beam config " + beam.id + " changed"); return;
            }
        }

        checkBullet(helper, Weapons1Registration.G26_FLARE, EnumAmmo.G26_FLARE, null, "ammo_g26_flare", 1F, 100, 2F, 0F, 0.015D, 1, 1, ImpactEffect.IGNITE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.G26_FLARE_SUPPLY, EnumAmmo.G26_FLARE_SUPPLY, null, "ammo_g26_flare_supply", 1F, 100, 2F, 0F, 0.015D, 1, 1, ImpactEffect.IGNITE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.G26_FLARE_WEAPON, EnumAmmo.G26_FLARE_WEAPON, null, "ammo_g26_flare_weapon", 1F, 100, 2F, 0F, 0.015D, 1, 1, ImpactEffect.IGNITE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        if (Weapons1Registration.G26_FLARE.airdrop != Airdrop.NONE || Weapons1Registration.G26_FLARE_SUPPLY.airdrop != Airdrop.SUPPLIES
                || Weapons1Registration.G26_FLARE_WEAPON.airdrop != Airdrop.WEAPONS) {
            close(helper, "G26 flare airdrop tags changed"); return;
        }

        checkBullet(helper, Weapons1Registration.G40_HE, EnumAmmo.G40_HE, null, "ammo_g40_he", 1F, 200, 2F, 0F, 0.035D, 1, 1, ImpactEffect.G40_HE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.G40_HEAT, EnumAmmo.G40_HEAT, null, "ammo_g40_heat", 0.5F, 200, 2F, 0F, 0.035D, 1, 1, ImpactEffect.G40_HEAT, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.G40_DEMO, EnumAmmo.G40_DEMO, null, "ammo_g40_demo", 0.75F, 200, 2F, 0F, 0.035D, 1, 1, ImpactEffect.G40_DEMO, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.G40_INC, EnumAmmo.G40_INC, null, "ammo_g40_inc", 0.75F, 200, 2F, 0F, 0.035D, 1, 1, ImpactEffect.G40_INC, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.G40_PHOSPHORUS, EnumAmmo.G40_PHOSPHORUS, null, "ammo_g40_phosphorus", 0.75F, 200, 2F, 0F, 0.035D, 1, 1, ImpactEffect.G40_PHOSPHORUS, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);

        checkBullet(helper, Weapons1Registration.P45_SP, EnumAmmo.P45_SP, null, "ammo_p45_sp", 1F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.P45_FMJ, EnumAmmo.P45_FMJ, null, "ammo_p45_fmj", 0.8F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.P45_JHP, EnumAmmo.P45_JHP, null, "ammo_p45_jhp", 1.5F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.P45_AP, EnumAmmo.P45_AP, null, "ammo_p45_ap", 1.25F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.P45_DU, EnumAmmo.P45_DU, null, "ammo_p45_du", 2.5F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        if (Math.abs(Weapons1Registration.P45_FMJ.armorThresholdNegation - 2F) > EPS || Math.abs(Weapons1Registration.P45_JHP.armorPiercingPercent + 0.25F) > EPS
                || !Weapons1Registration.P45_AP.doesPenetrate || Weapons1Registration.P45_AP.damageFalloffByPen
                || Math.abs(Weapons1Registration.P45_AP.armorThresholdNegation - 5F) > EPS || Math.abs(Weapons1Registration.P45_DU.armorThresholdNegation - 15F) > EPS
                || !Weapons1Registration.P45_DU.doesPenetrate || Math.abs(Weapons1Registration.P45_DU.armorPiercingPercent - 0.25F) > EPS) {
            close(helper, "P45 bullet extras changed"); return;
        }

        checkBullet(helper, TurretAmmo.BMG50_SP, EnumAmmo.BMG50_SP, null, "ammo_bmg50_sp", 1F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, TurretAmmo.BMG50_FMJ, EnumAmmo.BMG50_FMJ, null, "ammo_bmg50_fmj", 0.8F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, TurretAmmo.BMG50_JHP, EnumAmmo.BMG50_JHP, null, "ammo_bmg50_jhp", 1.5F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, TurretAmmo.BMG50_AP, EnumAmmo.BMG50_AP, null, "ammo_bmg50_ap", 1.25F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, TurretAmmo.BMG50_DU, EnumAmmo.BMG50_DU, null, "ammo_bmg50_du", 1.5F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.BMG50_HE, EnumAmmo.BMG50_HE, null, "ammo_bmg50_he", 1.75F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.BMG50_HE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.BMG50_SM, EnumAmmo.BMG50_SM, null, "ammo_bmg50_sm", 2.5F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.BMG50_BLACK, EnumAmmo.BMG50_BLACK, null, "ammo_bmg50_black", 1.5F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.BMG50_EQUESTRIAN, EnumAmmo.BMG50_EQUESTRIAN, null, "ammo_bmg50_equestrian", 0F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.EQUESTRIAN_BUILDING, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        if (TurretAmmo.BMG50_FMJ.doesPenetrate || Math.abs(TurretAmmo.BMG50_FMJ.armorThresholdNegation - 7F) > EPS
                || Math.abs(TurretAmmo.BMG50_FMJ.armorPiercingPercent - 0.1F) > EPS || Math.abs(TurretAmmo.BMG50_JHP.headshotMult - 1.5F) > EPS
                || Math.abs(TurretAmmo.BMG50_JHP.armorPiercingPercent + 0.25F) > EPS || !TurretAmmo.BMG50_AP.doesPenetrate
                || TurretAmmo.BMG50_AP.damageFalloffByPen || Math.abs(TurretAmmo.BMG50_AP.armorThresholdNegation - 17.5F) > EPS
                || Math.abs(TurretAmmo.BMG50_AP.armorPiercingPercent - 0.15F) > EPS || !TurretAmmo.BMG50_DU.doesPenetrate
                || TurretAmmo.BMG50_DU.damageFalloffByPen || Math.abs(TurretAmmo.BMG50_DU.armorThresholdNegation - 21F) > EPS
                || Math.abs(TurretAmmo.BMG50_DU.armorPiercingPercent - 0.25F) > EPS
                || Math.abs(Weapons1Registration.BMG50_HE.wear - 3F) > EPS
                || Math.abs(Weapons1Registration.BMG50_SM.wear - 10F) > EPS || !Weapons1Registration.BMG50_SM.doesPenetrate
                || Weapons1Registration.BMG50_SM.damageFalloffByPen || Math.abs(Weapons1Registration.BMG50_SM.armorThresholdNegation - 30F) > EPS
                || Math.abs(Weapons1Registration.BMG50_SM.armorPiercingPercent - 0.35F) > EPS
                || Math.abs(Weapons1Registration.BMG50_BLACK.wear - 5F) > EPS || !Weapons1Registration.BMG50_BLACK.isSpectral
                || Math.abs(Weapons1Registration.BMG50_BLACK.headshotMult - 3F) > EPS || !Weapons1Registration.BMG50_BLACK.doesPenetrate) {
            close(helper, "BMG50 bullet extras changed"); return;
        }

        checkBullet(helper, Weapons1Registration.P35_800, EnumAmmo.P35_800, null, "ammo_p35_800", 1F, 3, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, true, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.P35_800_BL, EnumAmmo.P35_800_BL, null, "ammo_p35_800_bl", 1F, 3, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, true, BeamImpact.BLACK, DamageClass.PHYSICAL);
        if (Math.abs(Weapons1Registration.P35_800.armorPiercingPercent - 0.5F) > EPS || Math.abs(Weapons1Registration.P35_800.armorThresholdNegation - 50F) > EPS
                || Weapons1Registration.P35_800_BL.beamImpact != BeamImpact.BLACK) { close(helper, "P35 config changed"); return; }

        checkBullet(helper, Weapons1Registration.M44_EQUESTRIAN_PIP, EnumAmmo.M44_EQUESTRIAN, null, "ammo_m44_equestrian", 0F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.EQUESTRIAN_BOXCAR, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.M44_EQUESTRIAN_MN7, EnumAmmo.M44_EQUESTRIAN, null, "ammo_m44_equestrian", 0F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.EQUESTRIAN_TORPEDO, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.REBAR, null, "bolt_steel", "bolt_steel", 1F, 30, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.EXPLOSIVE);
        if (Math.abs(Weapons1Registration.REBAR.armorThresholdNegation - 35F) > EPS || Math.abs(Weapons1Registration.REBAR.armorPiercingPercent - 0.5F) > EPS
                || Math.abs(Weapons1Registration.REBAR.headshotMult - 2.5F) > EPS || !Weapons1Registration.REBAR.corrupted) {
            close(helper, "rebar config changed"); return;
        }

        checkBullet(helper, Weapons1Registration.ENERGY_LACUNAE, EnumAmmo.CAPACITOR, null, "ammo_capacitor", 1F, 5, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, true, BeamImpact.STANDARD, DamageClass.LASER);
        checkBullet(helper, Weapons1Registration.ENERGY_LACUNAE_OVERCHARGE, EnumAmmo.CAPACITOR_OVERCHARGE, null, "ammo_capacitor_overcharge", 1F, 5, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, true, BeamImpact.STANDARD, DamageClass.LASER);
        checkBullet(helper, Weapons1Registration.ENERGY_LACUNAE_IR, EnumAmmo.CAPACITOR_IR, null, "ammo_capacitor_ir", 1F, 5, 10F, 0F, 0D, 1, 1, ImpactEffect.NONE, true, BeamImpact.FIRE, DamageClass.FIRE);
        if (Weapons1Registration.ENERGY_LACUNAE.ammoReloadCount != 40 || Weapons1Registration.ENERGY_LACUNAE_OVERCHARGE.ammoReloadCount != 40
                || Weapons1Registration.ENERGY_LACUNAE_IR.ammoReloadCount != 40 || !Weapons1Registration.ENERGY_LACUNAE_OVERCHARGE.doesPenetrate) {
            close(helper, "Lacunae energy configs changed"); return;
        }
        checkBullet(helper, Weapons1Registration.HELL_PELLET, null, "nugget_lead", "nugget_lead", 1F, 200, 0.5F, 0.02F, 0D, 1, 1, ImpactEffect.NONE, false, BeamImpact.STANDARD, DamageClass.ELECTRIC);
        if (!Weapons1Registration.HELL_PELLET.corrupted || Math.abs(Weapons1Registration.HELL_PELLET.armorThresholdNegation - 25F) > EPS
                || Math.abs(Weapons1Registration.HELL_PELLET.armorPiercingPercent - 0.5F) > EPS) {
            close(helper, "hell pellet config changed"); return;
        }

        checkBullet(helper, Weapons1Registration.FEXT_WATER, null, "ammo_fireext", "ammo_fireext", 1F, 100, 0.75F, 0.025F, 0.04D, 1, 1, ImpactEffect.FIREEXT_WATER, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.FEXT_FOAM, null, "ammo_fireext_foam", "ammo_fireext_foam", 1F, 100, 0.75F, 0.05F, 0.04D, 1, 1, ImpactEffect.FIREEXT_FOAM, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.FEXT_SAND, null, "ammo_fireext_sand", "ammo_fireext_sand", 1F, 100, 0.75F, 0.05F, 0.04D, 1, 1, ImpactEffect.FIREEXT_SAND, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        if (Weapons1Registration.FEXT_WATER.ammoReloadCount != 300 || Weapons1Registration.FEXT_FOAM.ammoReloadCount != 300
                || Weapons1Registration.FEXT_SAND.ammoReloadCount != 300) {
            close(helper, "fireext reload counts changed"); return;
        }
        checkBullet(helper, Weapons1Registration.CT_HOOK, EnumAmmo.CT_HOOK, null, "ammo_ct_hook", 1F, 6000, 3F, 0F, 0.035D, 1, 1, ImpactEffect.CT_HOOK, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.CT_MORTAR, EnumAmmo.CT_MORTAR, null, "ammo_ct_mortar", 2.5F, 200, 3F, 0F, 0.035D, 1, 1, ImpactEffect.CT_MORTAR, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        checkBullet(helper, Weapons1Registration.CT_MORTAR_CHARGE, EnumAmmo.CT_MORTAR_CHARGE, null, "ammo_ct_mortar_charge", 5F, 200, 3F, 0F, 0.035D, 1, 1, ImpactEffect.CT_MORTAR_CHARGE, false, BeamImpact.STANDARD, DamageClass.PHYSICAL);
        if (!Weapons1Registration.CT_HOOK.doesPenetrate || Weapons1Registration.CT_HOOK.damageFalloffByPen) {
            close(helper, "CT hook penetration changed"); return;
        }
        helper.succeed();
    }

    private static String sha256(byte[] bytes) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
        StringBuilder out = new StringBuilder();
        for (byte b : digest) out.append(String.format("%02x", b));
        return out.toString();
    }

    private static Path mergeDir() {
        for (Path candidate : new Path[] {Path.of("merge", "weapons1"), Path.of("..", "merge", "weapons1"),
                Path.of("..", "..", "merge", "weapons1")}) {
            if (Files.isDirectory(candidate)) return candidate;
        }
        return null;
    }

    @GameTest(template = "empty", batch = "weapons1")
    public static void weapons1RenderSpecsAssetsAndLangFragments(GameTestHelper helper) throws Exception {
        if (GunSpecs.count() != 73) { close(helper, "Expected 73 GunSpecs entries, got " + GunSpecs.count()); return; }
        for (String id : GUN_IDS) {
            GunSpec spec = GunSpecs.forId(id);
            if (spec == null || GunSpecs.forItem(item(id)) != spec) { close(helper, "Missing GunSpec for " + id); return; }
            for (String path : new String[] {spec.model, spec.texture}) {
                try (InputStream stream = Weapons1GameTests.class.getResourceAsStream("/assets/hbm/" + path)) {
                    if (stream == null || stream.readAllBytes().length == 0) {
                        close(helper, "Missing render asset " + path + " for " + id); return;
                    }
                }
            }
            if (spec.textureLeft != null) {
                try (InputStream stream = Weapons1GameTests.class.getResourceAsStream("/assets/hbm/" + spec.textureLeft)) {
                    if (stream == null) { close(helper, "Missing left texture for " + id); return; }
                }
            }
            if (spec.altTexture1 != null) {
                try (InputStream s1 = Weapons1GameTests.class.getResourceAsStream("/assets/hbm/" + spec.altTexture1);
                     InputStream s2 = Weapons1GameTests.class.getResourceAsStream("/assets/hbm/" + spec.altTexture2)) {
                    if (s1 == null || s2 == null) { close(helper, "Missing fireext alternate texture"); return; }
                }
            }
        }
        GunSpec debug = GunSpecs.forId("gun_debug");
        if (debug == null || debug.fpZ != 1F || debug.fpRotY != 90F || debug.otherRotY != 90F
                || Math.abs(debug.aimAy + 0.484375F) > EPS || debug.fpScale != 0.125F
                || !debug.hasPart("Pivot") || !debug.model.endsWith("lilmac.obj")) {
            close(helper, "gun_debug spec changed"); return;
        }
        GunSpec counter = GunSpecs.forId("gun_henry_counter");
        if (counter == null || !counter.model.endsWith("henry.obj") || !counter.texture.endsWith("henry_counter.png")
                || counter.aimRotX != -2.5F || counter.tpScale != 1.75F || counter.invScale != 1.5F) {
            close(helper, "gun_henry_counter spec changed"); return;
        }
        GunSpec fireext = GunSpecs.forId("gun_fireext");
        if (fireext == null || fireext.kind != GunSpec.Kind.FIREEXT || !fireext.model.endsWith("fireext.obj")
                || fireext.altTexture1 == null || !fireext.altTexture1.endsWith("fireext_foam.png")
                || fireext.altTexture2 == null || !fireext.altTexture2.endsWith("fireext_sand.png")) {
            close(helper, "gun_fireext spec changed"); return;
        }
        GunSpec amat = GunSpecs.forId("gun_amat"), penance = GunSpecs.forId("gun_amat_penance");
        if (amat == null || penance == null || amat.invScale != 0.9375F || !amat.hasPart("MuzzleBrake")
                || !amat.hasPart("Scope") || penance.invScale != 0.8175F || penance.invz != -1F
                || penance.hasPart("MuzzleBrake") || !penance.hasPart("Scope")) {
            close(helper, "Amat render specs changed"); return;
        }
        GunSpec doubleBarrel = GunSpecs.forId("gun_double_barrel");
        GunSpec dragon = GunSpecs.forId("gun_double_barrel_sacred_dragon");
        if (doubleBarrel == null || dragon == null || !doubleBarrel.hasPart("Barrel") || dragon.hasPart("Barrel")
                || doubleBarrel.invScale != 1.375F || dragon.invScale != 2F || dragon.invx != -2F
                || !dragon.model.endsWith("sacred_dragon.obj")) {
            close(helper, "Double barrel render specs changed"); return;
        }
        GunSpec hell = GunSpecs.forId("gun_minigun_hell");
        GunSpec charge = GunSpecs.forId("gun_charge_thrower");
        if (hell == null || hell.invScale != 1.125F || hell.invx != -3.5F || charge == null
                || charge.fpScale != 0.5F || Math.abs(charge.aimAx + 0.75F) > EPS
                || Math.abs(charge.aimAz - 1.75F) > EPS || charge.parts == null || !Arrays.asList(charge.parts).equals(List.of("Gun"))) {
            close(helper, "Minigun hell or charge thrower spec changed"); return;
        }
        Object[][] hashes = {
                {"models/weapons/amat.obj", 337658L, "2a5c4bb499186241"},
                {"models/weapons/fireext.obj", 38276L, "a67abc3b997608b8"},
                {"models/weapons/star_f.obj", 60310L, "e3f9c719c3493cd3"},
                {"textures/models/weapons/debug_gun.png", 4269L, "c39cff7e8d149b03"},
                {"textures/models/weapons/fireext_normal.png", 753L, "cf0fa9e132dc348d"},
                {"textures/models/weapons/star_f_elite.png", 4468L, "5a1aae4b56c06c16"},
                {"textures/models/weapons/sexy_heretic.png", 5675L, "ba82119629ec8f3b"},
                {"textures/item/ammo_p22_sp.png", 235L, "6adfea41ef969131"},
                {"textures/item/ammo_secret.p35_800_bl.png", 352L, "41d93c16768b3b24"},
                {"textures/item/ammo_debug.png", 337L, "c6b13a748df3028e"},
                {"textures/item/gun_fireext.png", 281L, "4217f23c60d3d6a9"}};
        for (Object[] row : hashes) {
            try (InputStream stream = Weapons1GameTests.class.getResourceAsStream("/assets/hbm/" + row[0])) {
                if (stream == null) { close(helper, "Missing asset " + row[0]); return; }
                byte[] bytes = stream.readAllBytes();
                if (bytes.length != (long) row[1] || !sha256(bytes).startsWith((String) row[2])) {
                    close(helper, "Asset is not byte-identical to the original: " + row[0]); return;
                }
            }
        }
        for (String id : Weapons1Registration.itemIds()) {
            try (InputStream stream = Weapons1GameTests.class.getResourceAsStream("/assets/hbm/models/item/" + id + ".json")) {
                if (stream == null) { close(helper, "Missing item model JSON for " + id); return; }
                JsonObject model = JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
                String parent = model.get("parent").getAsString();
                String layer0 = model.getAsJsonObject("textures").has("layer0")
                        ? model.getAsJsonObject("textures").get("layer0").getAsString() : null;
                if (id.startsWith("gun_")) {
                    if (!parent.equals("minecraft:builtin/entity")
                            || !model.getAsJsonObject("textures").get("particle").getAsString().equals("hbm:item/gun_darter")) {
                        close(helper, "Gun model JSON is not a builtin/entity model: " + id); return;
                    }
                } else if (!parent.equals("minecraft:item/generated") || layer0 == null
                        || layer0.startsWith("hbm:item/ammo_secret.") != id.matches("ammo_(m44_equestrian|g12_equestrian|bmg50_equestrian|p35_800|bmg50_black|p35_800_bl)")) {
                    close(helper, "Ammo model JSON is wrong: " + id); return;
                }
            }
        }
        Path merge = mergeDir();
        if (merge == null) { close(helper, "merge/weapons1 directory not found"); return; }
        Set<String> expectedLangKeys = new HashSet<>();
        for (String id : Weapons1Registration.itemIds()) expectedLangKeys.add("item.hbm." + id);
        String[] codes = {"de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"};
        for (String code : codes) {
            Path file = merge.resolve("lang_" + code + ".json");
            if (!Files.exists(file)) { close(helper, "Missing lang fragment " + file); return; }
            JsonObject lang = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            if (!lang.keySet().equals(expectedLangKeys)) {
                close(helper, "Lang fragment " + code + " key set " + lang.size() + " != " + expectedLangKeys.size()); return;
            }
            for (String key : expectedLangKeys) {
                if (!lang.has(key) || lang.get(key).getAsString().isBlank()) {
                    close(helper, "Blank lang value " + code + " " + key); return;
                }
            }
        }
        JsonObject en = JsonParser.parseString(Files.readString(merge.resolve("lang_en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject de = JsonParser.parseString(Files.readString(merge.resolve("lang_de_de.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject ja = JsonParser.parseString(Files.readString(merge.resolve("lang_ja_jp.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject fr = JsonParser.parseString(Files.readString(merge.resolve("lang_fr_fr.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        if (!en.get("item.hbm.gun_am180").getAsString().equals(".22 Submachine Gun")
                || !en.get("item.hbm.gun_spas12").getAsString().equals("SPAS-12")
                || !en.get("item.hbm.gun_debug").getAsString().equals("Debug Gun")
                || !en.get("item.hbm.ammo_p22_sp").getAsString().equals(".22 LR Round (Soft Point)")
                || !de.get("item.hbm.gun_am180").getAsString().equals(".22er Maschinenpistole")
                || !ja.get("item.hbm.gun_spas12").getAsString().equals("SPAS-12散弾銃")
                || !fr.get("item.hbm.gun_am180").getAsString().equals(".22 Submachine Gun")) {
            close(helper, "Lang fragment values do not follow original locale / en_US fallback"); return;
        }
        helper.succeed();
    }

    private static TransientCraftingContainer grid() {
        return new TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        }, 3, 3);
    }

    private static ItemStack craft(GameTestHelper helper, String name, ItemStack... slots) {
        Recipe recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name)).orElse(null);
        if (recipe == null) { close(helper, "Missing recipe hbm:" + name); return ItemStack.EMPTY; }
        TransientCraftingContainer container = grid();
        for (int i = 0; i < slots.length && i < 9; i++) {
            if (slots[i] != null && !slots[i].isEmpty()) container.setItem(i, slots[i].copy());
        }
        if (!recipe.matches(container, helper.getLevel())) {
            close(helper, "Recipe hbm:" + name + " does not match its original ingredients"); return ItemStack.EMPTY;
        }
        ItemStack result = recipe.assemble(container, helper.getLevel().registryAccess());
        if (result.isEmpty()) close(helper, "Recipe hbm:" + name + " assembled empty");
        return result;
    }

    private static ItemStack st(String id) { return new ItemStack(item(id)); }
    private static ItemStack st(String id, int count) { return new ItemStack(item(id), count); }
    private static final ItemStack EMPTY = ItemStack.EMPTY;

    @GameTest(template = "empty", batch = "weapons1")
    public static void weapons1CraftingRecipes(GameTestHelper helper) {
        Object[][] recipes = {
                {"gun_b92", 1, "hbm:gun_b92", craft(helper, "gun_b92", st("plate_dineutronium"), st("plate_dineutronium"), st("plate_dineutronium"), st("ingot_starmetal"), st("ingot_starmetal"), st("circuit_bismoid"), EMPTY, EMPTY, st("gun_lasrifle"))},
                {"gun_b92_ammo", 1, "hbm:gun_b92_ammo", craft(helper, "gun_b92_ammo", st("plate_steel"), st("ingot_starmetal"), st("plate_steel"), st("powder_spark_mix"), st("ingot_starmetal"), st("powder_spark_mix"), st("plate_steel"), st("ingot_starmetal"), st("plate_steel"))},
                {"gun_fireext", 1, "hbm:gun_fireext", craft(helper, "gun_fireext", st("pipes_steel"), st("bolt_steel"), EMPTY, EMPTY, st("tank_steel"))},
                {"gun_drill", 1, "hbm:gun_drill", craft(helper, "gun_drill", EMPTY, st("ingot_gunmetal"), st("ingot_rubber"), st("ingot_titanium"), st("block_steel"), st("piston_selenium"), EMPTY, st("ingot_gunmetal"), st("ingot_rubber"))},
                {"gun_pa_melee", 1, "hbm:gun_pa_melee", craft(helper, "gun_pa_melee", EMPTY, st("circuit_basic"), EMPTY, st("motor"), st("wire_dense_gold"), st("motor"))},
                {"gun_pa_ranged", 1, "hbm:gun_pa_ranged", craft(helper, "gun_pa_ranged", st("circuit_basic"), EMPTY, EMPTY, st("wire_dense_gold"), EMPTY, EMPTY, st("ingot_polymer"))},
                {"gun_star_f_akimbo", 1, "hbm:gun_star_f_akimbo", craft(helper, "gun_star_f_akimbo", st("gun_star_f"), st("saturnite_mechanism"), st("gun_star_f"))},
                {"gun_autoshotgun_shredder", 1, "hbm:gun_autoshotgun_shredder", craft(helper, "gun_autoshotgun_shredder", EMPTY, st("saturnite_mechanism"), EMPTY, st("saturnite_mechanism"), st("gun_autoshotgun"), st("saturnite_mechanism"), EMPTY, st("saturnite_mechanism"), EMPTY)},
                {"gun_double_barrel_sacred_dragon", 1, "hbm:gun_double_barrel_sacred_dragon", craft(helper, "gun_double_barrel_sacred_dragon", st("gun_double_barrel"), st("item_secret_selenium_steel"))},
                {"ammo_ct_mortar_charge", 1, "hbm:ammo_ct_mortar_charge", craft(helper, "ammo_ct_mortar_charge", st("ammo_ct_mortar"), st("ammo_ct_mortar"), st("ammo_ct_mortar"), st("ammo_ct_mortar"), st("ammo_ct_mortar"), st("ammo_ct_mortar"), st("ammo_ct_mortar"), st("ducttape"), st("ducttape"))},
                {"ammo_m44_equestrian", 6, "hbm:ammo_m44_equestrian", craft(helper, "ammo_m44_equestrian", st("ammo_m44_jhp"), st("item_secret_selenium_steel"))},
                {"ammo_g12_equestrian", 6, "hbm:ammo_g12_equestrian", craft(helper, "ammo_g12_equestrian", st("ammo_g12"), st("item_secret_selenium_steel"))},
                {"ammo_bmg50_equestrian", 6, "hbm:ammo_bmg50_equestrian", craft(helper, "ammo_bmg50_equestrian", st("ammo_bmg50_fmj"), st("item_secret_selenium_steel"))}        };
        for (Object[] row : recipes) {
            ItemStack result = (ItemStack) row[3];
            String expectedId = (String) row[2];
            if (expectedId.startsWith("hbm:")) expectedId = expectedId.substring(4);
            if (result.isEmpty() || !result.is(item(expectedId)) || result.getCount() != (int) row[1]) {
                close(helper, "Recipe " + row[0] + " output wrong: " + result); return;
            }
        }
        ItemStack tank = st("fluid_tank_full");
        tank.getOrCreateTag().putInt("Fluid", HbmFluids.WATER.getId());
        ItemStack fireext = craft(helper, "ammo_fireext", EMPTY, st("plate_steel"), EMPTY, st("bolt_steel"), tank, st("bolt_steel"), EMPTY, st("plate_steel"), EMPTY);
        if (!fireext.is(item("ammo_fireext")) || fireext.getCount() != 1) { close(helper, "ammo_fireext recipe output wrong"); return; }
        ItemStack foam = craft(helper, "ammo_fireext_foam", EMPTY, st("niter"), EMPTY, st("niter"), st("ammo_fireext"), st("niter"), EMPTY, st("niter"), EMPTY);
        if (!foam.is(item("ammo_fireext_foam")) || foam.getCount() != 1) { close(helper, "ammo_fireext_foam recipe output wrong"); return; }
        ItemStack sand = craft(helper, "ammo_fireext_sand", st("sand_mix"), st("sand_mix"), st("sand_mix"), st("sand_mix"), st("ammo_fireext"), st("sand_mix"), st("sand_mix"), st("sand_mix"), st("sand_mix"));
        if (!sand.is(item("ammo_fireext_sand")) || sand.getCount() != 1) { close(helper, "ammo_fireext_sand recipe output wrong"); return; }
        ItemStack wrongTank = st("fluid_tank_full");
        wrongTank.getOrCreateTag().putInt("Fluid", HbmFluids.DIESEL.getId());
        TransientCraftingContainer bad = grid();
        bad.setItem(1, st("plate_steel")); bad.setItem(3, st("bolt_steel")); bad.setItem(4, wrongTank);
        bad.setItem(5, st("bolt_steel")); bad.setItem(7, st("plate_steel"));
        Recipe fireextRecipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", "ammo_fireext")).orElse(null);
        if (fireextRecipe != null && fireextRecipe.matches(bad, helper.getLevel())) {
            close(helper, "ammo_fireext recipe accepted a non-water tank"); return;
        }
        String[] blockedGunRecipes = {"gun_debug", "gun_flaregun", "gun_am180", "gun_liberator", "gun_congolake",
                "gun_spas12", "gun_star_f", "gun_mk108", "gun_chemthrower", "gun_amat", "gun_amat_subtlety",
                "gun_amat_penance", "gun_m2", "gun_autoshotgun", "gun_autoshotgun_sexy", "gun_autoshotgun_heretic",
                "gun_minigun_lacunae", "gun_minigun_hell", "gun_hangman", "gun_aberrator", "gun_aberrator_eott",
                "gun_double_barrel", "gun_charge_thrower", "gun_henry_counter"};
        for (String absent : blockedGunRecipes) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", absent)).isPresent()) {
                close(helper, "Blocked gun recipe hbm:" + absent + " was invented"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weapons1")
    public static void weapons1AmmoPressAndAssemblyCounts(GameTestHelper helper) {
        if (AmmoPressRecipes.recipeCount() != 92) {
            close(helper, "Expected all 92 original ammo press recipes, got " + AmmoPressRecipes.recipeCount()); return;
        }
        AmmoPressRecipes.Recipe m357 = AmmoPressRecipes.get(AmmoPressRecipes.indexOf("ammo_m357_bp"));
        if (m357 == null || m357.outputCount() != 16 || m357.ingredient(1) == null || m357.ingredient(1).count() != 2
                || !m357.ingredient(1).matches(st("ingot_lead")) || !m357.ingredient(4).matches(new ItemStack(Items.GUNPOWDER))
                || !m357.ingredient(7).matches(st("casing_small")) || m357.ingredient(0) != null) {
            close(helper, "ammo_m357_bp press recipe changed"); return;
        }
        AmmoPressRecipes.Recipe g40inc = AmmoPressRecipes.get(AmmoPressRecipes.indexOf("ammo_g40_inc"));
        ItemStack dieselTank = st("fluid_tank_full");
        dieselTank.getOrCreateTag().putInt("Fluid", HbmFluids.DIESEL.getId());
        ItemStack waterTank = st("fluid_tank_full");
        waterTank.getOrCreateTag().putInt("Fluid", HbmFluids.WATER.getId());
        if (g40inc == null || g40inc.outputCount() != 4 || !g40inc.ingredient(0).matches(dieselTank)
                || g40inc.ingredient(0).matches(waterTank) || !g40inc.ingredient(0).display().is(item("fluid_tank_full"))
                || g40inc.ingredient(0).display().getTag().getInt("Fluid") != HbmFluids.DIESEL.getId()
                || !g40inc.ingredient(1).matches(st("ball_dynamite"))
                || !g40inc.ingredient(4).matches(st("ballistite")) || !g40inc.ingredient(4).matches(st("cordite"))) {
            close(helper, "ammo_g40_inc diesel fluid-tank press recipe changed"); return;
        }
        Object[][] rows = {
                {"ammo_bmg50_sp", 12}, {"ammo_g12_bp", 6}, {"ammo_g12", 6}, {"ammo_g10_explosive", 4},
                {"ammo_g26_flare", 4}, {"ammo_rocket_he", 2}, {"ammo_rocket_inc", 2}, {"ammo_flame_diesel", 1},
                {"ammo_flame_gas", 1}, {"ammo_flame_balefire", 1}, {"ammo_flame_napalm", 1},
                {"ammo_capacitor", 4}, {"ammo_tau_uranium", 16}, {"ammo_ct_hook", 16}, {"ammo_ct_mortar", 4}, {"ammo_dgk", 1}};
        for (Object[] row : rows) {
            int idx = AmmoPressRecipes.indexOf((String) row[0]);
            if (idx < 0) { close(helper, "Missing ammo press output " + row[0]); return; }
            ItemStack out = AmmoPressRecipes.output(AmmoPressRecipes.get(idx));
            if (!out.is(item((String) row[0])) || out.getCount() != (int) row[1]) {
                close(helper, "Ammo press output " + row[0] + " changed"); return;
            }
        }
        if (AmmoPressRecipes.indexOf("ammo_g40_he") != 57 || AmmoPressRecipes.indexOf("ammo_g40_phosphorus") != 61
                || AmmoPressRecipes.indexOf("ammo_dgk") != 91) {
            close(helper, "Ammo press table order changed"); return;
        }
        // Seal the original press-crafting path using a recipe that was blocked before this slice.
        var container = new net.minecraft.world.SimpleContainer(9);
        container.setItem(1, st("ingot_lead", 2));
        container.setItem(4, new ItemStack(Items.GUNPOWDER, 1));
        container.setItem(7, st("casing_small", 1));
        AmmoPressRecipes.Recipe powderRecipe = AmmoPressRecipes.get(AmmoPressRecipes.indexOf("ammo_m357_bp"));
        if (powderRecipe == null || !AmmoPressRecipes.hasIngredients(powderRecipe, container)) {
            close(helper, "Ammo press matcher rejected its own m357_bp ingredients"); return;
        }
        AmmoPressRecipes.consume(powderRecipe, container);
        if (!container.getItem(1).isEmpty() || !container.getItem(4).isEmpty()
                || !container.getItem(7).isEmpty()) {
            close(helper, "Ammo press consume did not shrink the exact ingredients"); return;
        }
        if (AssemblyRecipes.all(helper.getLevel()).size() != 564
                || AssemblyRecipes.available(helper.getLevel(), AssemblyRecipes.POOL_PLATES).size() != 561) {
            close(helper, "Assembly recipe counts changed unexpectedly"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weapons1")
    public static void weapons1FiringReloadAndAutoBehaviour(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = skyPlayer(helper);

        // AM180: auto flag, 1-tick delay, 177 drum, P22 damage 2, spread 0.01, 1 wear.
        ItemStack am180 = held(player, Weapons1Registration.GUN_AM180.get());
        ItemGunStandard am180Gun = (ItemGunStandard) am180.getItem();
        MagazineStandard am180Mag = (MagazineStandard) Weapons1Registration.AM180_CONFIG.getReceivers(am180)[0].getMagazine(am180);
        am180Mag.setType(am180, Weapons1Registration.P22_SP);
        am180Mag.setAmount(am180, 5);
        ItemGunBase.setState(am180, 0, GunState.IDLE);
        am180Gun.use(level, player, InteractionHand.MAIN_HAND);
        List<BulletMK4Entity> bullets = level.getEntitiesOfClass(BulletMK4Entity.class, player.getBoundingBox().inflate(10D), e -> e.getOwner() == player);
        if (am180Mag.getAmount(am180, player.getInventory()) != 4 || bullets.size() != 1
                || bullets.get(0).getBulletConfig() != Weapons1Registration.P22_SP
                || Math.abs(bullets.get(0).getDamage() - 2F) > EPS || Math.abs(ItemGunBase.getWear(am180, 0) - 1F) > EPS
                || ItemGunBase.getState(am180, 0) != GunState.COOLDOWN || ItemGunBase.getTimer(am180, 0) != 1) {
            close(helper, "gun_am180 firing/wear/damage changed"); return;
        }
        bullets.forEach(BulletMK4Entity::discard);
        ItemGunBase.setPrimary(am180, 0, true);
        ItemGunBase.setState(am180, 0, GunState.COOLDOWN);
        ItemGunBase.setTimer(am180, 0, 0);
        am180Gun.tickGunState(am180, level, player, true, 0);
        bullets = level.getEntitiesOfClass(BulletMK4Entity.class, player.getBoundingBox().inflate(10D), e -> e.getOwner() == player);
        if (am180Mag.getAmount(am180, player.getInventory()) != 3 || bullets.size() != 1
                || ItemGunBase.getState(am180, 0) != GunState.COOLDOWN || ItemGunBase.getTimer(am180, 0) != 1) {
            close(helper, "gun_am180 auto refire path changed"); return;
        }
        bullets.forEach(BulletMK4Entity::discard);
        ItemGunBase.setPrimary(am180, 0, false);

        // Shredder belt: draws G12 directly from inventory, fires the beam config and consumes one item.
        player.getInventory().clearContent();
        player.getInventory().setItem(1, st("ammo_g12", 3));
        ItemStack shredder = held(player, Weapons1Registration.GUN_AUTOSHOTGUN_SHREDDER.get());
        ItemGunStandard shredderGun = (ItemGunStandard) shredder.getItem();
        ItemGunBase.setState(shredder, 0, GunState.IDLE);
        shredderGun.use(level, player, InteractionHand.MAIN_HAND);
        List<BeamBulletEntity> beams = level.getEntitiesOfClass(BeamBulletEntity.class, player.getBoundingBox().inflate(12D), e -> e.getOwner() == player);
        if (player.getInventory().getItem(1).getCount() != 2 || beams.size() != 1
                || beams.get(0).getBulletConfig() != Weapons1Registration.G12_SHREDDER
                || Math.abs(ItemGunBase.getWear(shredder, 0) - 1F) > EPS
                || ItemGunBase.getState(shredder, 0) != GunState.COOLDOWN || ItemGunBase.getTimer(shredder, 0) != 10) {
            close(helper, "gun_autoshotgun_shredder belt fire changed"); return;
        }
        beams.forEach(BeamBulletEntity::discard);

        // Fire extinguisher: loaded tank type selects the bullet config and consumes one 300-round tank charge.
        player.getInventory().clearContent();
        ItemStack fireext = held(player, Weapons1Registration.GUN_FIREEXT.get());
        ItemGunStandard fireextGun = (ItemGunStandard) fireext.getItem();
        MagazineStandard fireextMag = (MagazineStandard) Weapons1Registration.FIREEXT_CONFIG.getReceivers(fireext)[0].getMagazine(fireext);
        fireextMag.setType(fireext, Weapons1Registration.FEXT_FOAM);
        fireextMag.setAmount(fireext, 2);
        ItemGunBase.setState(fireext, 0, GunState.IDLE);
        fireextGun.use(level, player, InteractionHand.MAIN_HAND);
        bullets = level.getEntitiesOfClass(BulletMK4Entity.class, player.getBoundingBox().inflate(10D), e -> e.getOwner() == player);
        if (fireextMag.getAmount(fireext, player.getInventory()) != 1 || bullets.size() != 1
                || bullets.get(0).getBulletConfig() != Weapons1Registration.FEXT_FOAM
                || Math.abs(bullets.get(0).getDamage()) > EPS || Math.abs(ItemGunBase.getWear(fireext, 0) - 1F) > EPS) {
            close(helper, "gun_fireext firing changed: mag=" + fireextMag.getAmount(fireext, player.getInventory())
                    + " bullets=" + bullets.size() + " cfg=" + (bullets.isEmpty() ? "none" : bullets.get(0).getBulletConfig().id)
                    + " dmg=" + (bullets.isEmpty() ? -1F : bullets.get(0).getDamage())
                    + " wear=" + ItemGunBase.getWear(fireext, 0)); return;
        }
        bullets.forEach(BulletMK4Entity::discard);

        // SPAS-12: reloadChangeType + single-reload cycles fill 8 shells from the inventory.
        player.getInventory().clearContent();
        player.getInventory().setItem(1, st("ammo_g12", 20));
        ItemStack spas = held(player, Weapons1Registration.GUN_SPAS12.get());
        ItemGunStandard spasGun = (ItemGunStandard) spas.getItem();
        MagazineStandard spasMag = (MagazineStandard) Weapons1Registration.SPAS12_CONFIG.getReceivers(spas)[0].getMagazine(spas);
        ItemGunBase.setState(spas, 0, GunState.IDLE);
        player.setShiftKeyDown(true);
        spasGun.use(level, player, InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
        if (ItemGunBase.getState(spas, 0) != GunState.RELOADING || ItemGunBase.getTimer(spas, 0) != 10) {
            close(helper, "gun_spas12 did not start the original reload"); return;
        }
        for (int i = 0; i < 300 && ItemGunBase.getState(spas, 0) == GunState.RELOADING; i++) {
            spasGun.tickGunState(spas, level, player, true, 0);
        }
        if (spasMag.getAmount(spas, player.getInventory()) != 8 || player.getInventory().getItem(1).getCount() != 12
                || ItemGunBase.getState(spas, 0) != GunState.DRAWING) {
            close(helper, "gun_spas12 reload did not load 8 shells"); return;
        }

        // Double barrel: rounds(2) fires both barrels (2 x 10 pellets) in one trigger pull, then reloadOnEmpty.
        player.getInventory().clearContent();
        ItemStack db = held(player, Weapons1Registration.GUN_DOUBLE_BARREL.get());
        ItemGunStandard dbGun = (ItemGunStandard) db.getItem();
        MagazineStandard dbMag = (MagazineStandard) Weapons1Registration.DOUBLE_BARREL_CONFIG.getReceivers(db)[0].getMagazine(db);
        dbMag.setType(db, Weapons1Registration.G10);
        dbMag.setAmount(db, 2);
        ItemGunBase.setState(db, 0, GunState.IDLE);
        dbGun.use(level, player, InteractionHand.MAIN_HAND);
        bullets = level.getEntitiesOfClass(BulletMK4Entity.class, player.getBoundingBox().inflate(10D), e -> e.getOwner() == player);
        if (dbMag.getAmount(db, player.getInventory()) != 0 || bullets.size() != 20
                || Math.abs(ItemGunBase.getWear(db, 0) - 2F) > EPS || ItemGunBase.getTimer(db, 0) != 10) {
            close(helper, "gun_double_barrel two-round burst changed: bullets=" + bullets.size()
                    + " mag=" + dbMag.getAmount(db, player.getInventory())); return;
        }
        bullets.forEach(BulletMK4Entity::discard);
        player.getInventory().setItem(1, st("ammo_g10", 4));
        ItemGunBase.setState(db, 0, GunState.COOLDOWN);
        ItemGunBase.setTimer(db, 0, 0);
        dbGun.tickGunState(db, level, player, true, 0);
        if (ItemGunBase.getState(db, 0) != GunState.RELOADING || ItemGunBase.getTimer(db, 0) != 41) {
            close(helper, "gun_double_barrel reloadOnEmpty did not start reloading"); return;
        }

        // Minigun hell: belt feeds on lead nuggets and spawns the corrupted hell pellet.
        player.getInventory().clearContent();
        player.getInventory().setItem(1, st("nugget_lead", 2));
        ItemStack hell = held(player, Weapons1Registration.GUN_MINIGUN_HELL.get());
        ItemGunStandard hellGun = (ItemGunStandard) hell.getItem();
        ItemGunBase.setState(hell, 0, GunState.IDLE);
        hellGun.use(level, player, InteractionHand.MAIN_HAND);
        bullets = level.getEntitiesOfClass(BulletMK4Entity.class, player.getBoundingBox().inflate(10D), e -> e.getOwner() == player);
        if (player.getInventory().getItem(1).getCount() != 1 || bullets.size() != 1
                || bullets.get(0).getBulletConfig() != Weapons1Registration.HELL_PELLET
                || Math.abs(ItemGunBase.getWear(hell, 0) - 1F) > EPS) {
            close(helper, "gun_minigun_hell belt fire changed"); return;
        }
        bullets.forEach(BulletMK4Entity::discard);

        // Aberrator: beam round spawns BeamBulletEntity and NOWEAR_FIRE keeps wear at zero.
        player.getInventory().clearContent();
        ItemStack aberrator = held(player, Weapons1Registration.GUN_ABERRATOR.get());
        ItemGunStandard aberratorGun = (ItemGunStandard) aberrator.getItem();
        MagazineStandard aberratorMag = (MagazineStandard) Weapons1Registration.ABERRATOR_CONFIG.getReceivers(aberrator)[0].getMagazine(aberrator);
        aberratorMag.setType(aberrator, Weapons1Registration.P35_800_BL);
        aberratorMag.setAmount(aberrator, 5);
        ItemGunBase.setState(aberrator, 0, GunState.IDLE);
        aberratorGun.use(level, player, InteractionHand.MAIN_HAND);
        beams = level.getEntitiesOfClass(BeamBulletEntity.class, player.getBoundingBox().inflate(12D), e -> e.getOwner() == player);
        if (aberratorMag.getAmount(aberrator, player.getInventory()) != 4 || beams.size() != 1
                || beams.get(0).getBulletConfig() != Weapons1Registration.P35_800_BL
                || Math.abs(ItemGunBase.getWear(aberrator, 0)) > EPS) {
            close(helper, "gun_aberrator beam beam-nowear fire changed"); return;
        }
        beams.forEach(BeamBulletEntity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weapons1")
    public static void weapons1SpecialGunsBehaviour(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = skyPlayer(helper);

        // Henry Counter: display name is the stattrack score and tickUp increments it.
        ItemStack counterStack = new ItemStack(Weapons1Registration.GUN_HENRY_COUNTER.get());
        ItemGunCounter counter = (ItemGunCounter) counterStack.getItem();
        if (!counter.getName(counterStack).getString().equals("0") || ItemGunCounter.getScore(counterStack) != 0) {
            close(helper, "ItemGunCounter fresh name/score is not 0"); return;
        }
        counter.tickUp(counterStack, player);
        counter.tickUp(counterStack, player);
        if (ItemGunCounter.getScore(counterStack) != 2 || !counter.getName(counterStack).getString().equals("2")
                || counterStack.getTag().getInt("stattrack") != 2) {
            close(helper, "ItemGunCounter tickUp/stattrack NBT changed"); return;
        }
        counter.tickUp(counterStack, player);
        if (!counterStack.getHoverName().getString().equals("3")) {
            close(helper, "ItemStack hover name does not use ItemGunCounter.getName"); return;
        }

        // Charge thrower: CT_HOOK records the projectile id in lasthook and reload clears it.
        ItemStack charge = held(player, Weapons1Registration.GUN_CHARGE_THROWER.get());
        ItemGunStandard chargeGun = (ItemGunStandard) charge.getItem();
        MagazineStandard chargeMag = (MagazineStandard) Weapons1Registration.CHARGE_THROWER_CONFIG.getReceivers(charge)[0].getMagazine(charge);
        chargeMag.setType(charge, Weapons1Registration.CT_HOOK);
        chargeMag.setAmount(charge, 1);
        ItemGunBase.setState(charge, 0, GunState.IDLE);
        chargeGun.use(level, player, InteractionHand.MAIN_HAND);
        List<BulletMK4Entity> bullets = level.getEntitiesOfClass(BulletMK4Entity.class, player.getBoundingBox().inflate(10D), e -> e.getOwner() == player);
        if (bullets.size() != 1 || bullets.get(0).getBulletConfig() != Weapons1Registration.CT_HOOK
                || ItemGunChargeThrower.getLastHook(charge) != bullets.get(0).getId()
                || chargeMag.getAmount(charge, player.getInventory()) != 0) {
            close(helper, "gun_charge_thrower CT_HOOK lasthook/wear recording changed"); return;
        }
        ItemGunBase.setState(charge, 0, GunState.RELOADING);
        chargeGun.inventoryTick(charge, level, player, 0, true);
        if (ItemGunChargeThrower.getLastHook(charge) != -1) {
            close(helper, "lasthook was not cleared while RELOADING"); return;
        }
        bullets.forEach(BulletMK4Entity::discard);

        // Chemthrower: IFillableItem helpers, 3 mB consumption, 1 wear, canFire threshold.
        ItemStack chem = held(player, Weapons1Registration.GUN_CHEMTHROWER.get());
        ItemGunChemthrower chemGun = (ItemGunChemthrower) chem.getItem();
        int left = chemGun.tryFill(HbmFluids.WATER, 100, chem);
        if (left != 50 || ItemGunChemthrower.getMagCount(chem) != 50 || ItemGunChemthrower.getMagType(chem) != HbmFluids.WATER.getId()
                || chemGun.getFluidType(chem) != HbmFluids.WATER || !chemGun.providesFluid(HbmFluids.WATER, chem)
                || chemGun.acceptsFluid(HbmFluids.GAS, chem) || chemGun.getFirstFluidType(chem) != HbmFluids.WATER) {
            close(helper, "ItemGunChemthrower 50 mB fill/type rule changed"); return;
        }
        if (chemGun.tryFill(HbmFluids.WATER, 100, chem) != 50 || ItemGunChemthrower.getMagCount(chem) != 100
                || chemGun.tryFill(HbmFluids.WATER, 100, chem) != 50 || ItemGunChemthrower.getMagCount(chem) != 150
                || chemGun.tryEmpty(HbmFluids.WATER, 50, chem) != 50 || chemGun.getFill(chem) != 100) {
            close(helper, "ItemGunChemthrower second fill/empty changed"); return;
        }
        chem.getOrCreateTag().putInt("magcount0", 10);
        ItemGunBase.setState(chem, 0, GunState.IDLE);
        chemGun.use(level, player, InteractionHand.MAIN_HAND);
        if (ItemGunChemthrower.getMagCount(chem) != 7 || Math.abs(ItemGunBase.getWear(chem, 0) - 1F) > EPS
                || ItemGunBase.getState(chem, 0) != GunState.COOLDOWN || ItemGunBase.getTimer(chem, 0) != 1) {
            close(helper, "ItemGunChemthrower fire did not consume 3 mB and 1 wear"); return;
        }
        ItemGunChemthrower.setMagCount(chem, 2);
        ItemGunBase.setState(chem, 0, GunState.IDLE);
        chemGun.use(level, player, InteractionHand.MAIN_HAND);
        if (ItemGunChemthrower.getMagCount(chem) != 2 || ItemGunBase.getState(chem, 0) != GunState.DRAWING
                || ItemGunBase.getLastAnim(chem, 0) != GunAnimation.CYCLE_DRY || Math.abs(ItemGunBase.getWear(chem, 0) - 1F) > EPS) {
            close(helper, "ItemGunChemthrower below-3mB dry fire changed"); return;
        }

        // Drill: fluid fill helpers and the 5 block raycast breaking a 3x3 face for 10 mB, sneak = centre only.
        ItemStack drillStack = held(player, Weapons1Registration.GUN_DRILL.get());
        ItemGunDrill drill = (ItemGunDrill) drillStack.getItem();
        if (drill.tryFill(HbmFluids.DIESEL, 100, drillStack) != 50 || drill.getFill(drillStack) != 50
                || drill.tryFill(HbmFluids.GASOLINE, 100, drillStack) != 50 || drill.getFill(drillStack) != 100
                || drill.getFirstFluidType(drillStack) != HbmFluids.GASOLINE
                || !drill.acceptsFluid(HbmFluids.GASOLINE, drillStack)
                || !drill.acceptsFluid(HbmFluids.GASOLINE_LEADED, drillStack)
                || !drill.acceptsFluid(HbmFluids.COALGAS, drillStack)
                || !drill.acceptsFluid(HbmFluids.COALGAS_LEADED, drillStack)
                || drill.acceptsFluid(HbmFluids.DIESEL, drillStack)) {
            close(helper, "ItemGunDrill fluid fill/accept rules changed"); return;
        }
        drill.tryFill(HbmFluids.COALGAS_LEADED, 100, drillStack);
        if (drill.getFill(drillStack) != 150) { close(helper, "ItemGunDrill third fill changed: " + drill.getFill(drillStack)); return; }
        BlockPos base = helper.absolutePos(new BlockPos(2, 2, 2));
        for (int x = -1; x <= 2; x++) for (int y = 0; y <= 3; y++) for (int z = -1; z <= 3; z++)
            level.setBlockAndUpdate(new BlockPos(base.getX() + x, base.getY() + y, base.getZ() + z), Blocks.AIR.defaultBlockState());
        player.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);
        player.setYRot(0F);
        player.setXRot(10F);
        player.setOldPosAndRot();
        BlockPos target = new BlockPos(base.getX(), base.getY() + 1, base.getZ() + 2);
        BlockPos neighbour = target.east();
        level.setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(neighbour, Blocks.STONE.defaultBlockState());
        LambdaContext drillCtx = new LambdaContext(Weapons1Registration.DRILL_CONFIG, player, player.getInventory(), 0);
        ItemGunDrill.doStandardFire(drillStack, drillCtx);
        if (!level.getBlockState(target).isAir() || !level.getBlockState(neighbour).isAir()
                || drill.getFill(drillStack) != 140 || Math.abs(ItemGunBase.getWear(drillStack, 0)) > EPS) {
            close(helper, "ItemGunDrill 3x3 break or 10 mB consumption changed; target=" + level.getBlockState(target)
                    + " neighbour=" + level.getBlockState(neighbour) + " fill=" + drill.getFill(drillStack)); return;
        }
        level.setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(neighbour, Blocks.STONE.defaultBlockState());
        drill.tryFill(HbmFluids.GASOLINE, 100, drillStack);
        player.setShiftKeyDown(true);
        ItemGunDrill.doStandardFire(drillStack, drillCtx);
        player.setShiftKeyDown(false);
        if (!level.getBlockState(target).isAir() || !level.getBlockState(neighbour).is(Blocks.STONE)
                || drill.getFill(drillStack) != 180) {
            close(helper, "ItemGunDrill sneaking single-block break changed: fill=" + drill.getFill(drillStack)); return;
        }
        // Custom fire through use() runs the drill lambda as well.
        level.setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(neighbour, Blocks.AIR.defaultBlockState());
        ItemGunBase.setState(drillStack, 0, GunState.IDLE);
        drill.use(level, player, InteractionHand.MAIN_HAND);
        if (!level.getBlockState(target).isAir() || drill.getFill(drillStack) != 170
                || ItemGunBase.getState(drillStack, 0) != GunState.COOLDOWN || ItemGunBase.getTimer(drillStack, 0) != 20) {
            close(helper, "ItemGunDrill use() custom fire path changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "weapons1")
    public static void weapons1BlockedContentAndAuditCorrections(GameTestHelper helper) {
        String[] deferredMods = {"weapon_mod_test", "weapon_mod_generic", "weapon_mod_special", "weapon_mod_caliber"};
        for (String id : deferredMods) {
            if (item(id) != null) { close(helper, "Deferred weapon_mod item registered: " + id); return; }
        }
        String[] langOnly = {"gun_am180_silenced", "gun_cryocannon", "gun_cryolator_ammo", "gun_detonator",
                "gun_g3_a3", "gun_g3_infiltrator", "gun_greasegun_m3", "gun_heavy_revolver_scoped",
                "gun_maresleg_short", "gun_star_f_silenced", "gun_uzi_richter"};
        for (String id : langOnly) {
            if (item(id) != null) { close(helper, "Lang-only legacy gun key was invented as an item: " + id); return; }
        }
        String[] legacyFamilies = {"clip_357", "clip_44", "clip_9", "clip_50", "assembly_357", "assembly_44",
                "assembly_9", "assembly_nuke_demo", "primer_357", "primer_44", "casing_357", "casing_44", "casing_50"};
        for (String id : legacyFamilies) {
            if (item(id) != null) { close(helper, "Lang-only casing/clip/assembly key was invented: " + id); return; }
        }
        // The real casing metas and assembly_nuke are already flattened/ported and the press consumes them.
        for (String id : new String[] {"casing_small", "casing_large", "casing_small_steel",
                "casing_large_steel", "casing_shotshell", "casing_buckshot", "casing_buckshot_advanced",
                "assembly_nuke"}) {
            if (item(id) == null || item(id) == Items.AIR) { close(helper, "Expected existing flattened item hbm:" + id); return; }
        }
        if (AmmoPressRecipes.indexOf("ammo_flame_diesel") < 0 || AmmoPressRecipes.indexOf("ammo_g40_inc") < 0
                || AmmoPressRecipes.indexOf("ammo_rocket_inc") < 0 || AmmoPressRecipes.indexOf("ammo_ct_hook") < 0) {
            close(helper, "Previously skipped casing/fluid/CT press recipes are missing"); return;
        }
        helper.succeed();
    }

    private Weapons1GameTests() { }
}
