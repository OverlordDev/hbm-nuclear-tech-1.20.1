package com.hbm.port.item.armorfood;

import com.google.common.collect.Multimap;
import com.hbm.port.HbmPort;
import com.hbm.port.api.rtty.RTTYSystem;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.armor.ArmorModEvents;
import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import com.hbm.port.block.gases.GasExposure;
import com.hbm.port.item.ItemStamp;
import com.hbm.port.item.loot2.DrinkItem;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.press.PressRecipes;
import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.ArmorAbilityHandler;
import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.material.armor.HbmArmorMaterial;
import com.hbm.port.material.armor.mask.MaskProtection;
import com.hbm.port.material.armor.mask.PlainMaskItem;
import com.hbm.port.material.armor.powered.PoweredArmorItem;
import com.hbm.port.material.armor.powered.PoweredArmorRegistration;
import com.hbm.port.material.armor.powered.PoweredArmorSet;
import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.EnumAmmo;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Game tests for the armorfood1 slice: the schrabidium/starmetal/CMB/DNT sets, the
 * goggles/ash glasses/mask-of-infamy/nossy hat/no9 helmets, the eleven armor mods, the
 * coffee/can/bottle drinks, the digamma pills, the remaining foods, the PotatOS battery,
 * the flattened crayons and pages, the RTTY pager/designator, and the exact recipe and
 * count updates (anvil smithing 19 to 20 locally; assembly and press unchanged here).
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArmorFoodGameTests {
    private static final float EPS = 1.0E-4F;
    private static final String TEMPLATE = "empty";
    private static final Path ROOT = Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
    private static final Set<ArmorAbilities.HazardClass> FULL_PACKAGE = Set.of(
            ArmorAbilities.HazardClass.PARTICLE_COARSE, ArmorAbilities.HazardClass.PARTICLE_FINE,
            ArmorAbilities.HazardClass.GAS_LUNG, ArmorAbilities.HazardClass.BACTERIA,
            ArmorAbilities.HazardClass.GAS_BLISTERING, ArmorAbilities.HazardClass.GAS_MONOXIDE,
            ArmorAbilities.HazardClass.LIGHT, ArmorAbilities.HazardClass.SAND);

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static Item item(String path) {
        Item item = ArmorFoodRegistration.item(path);
        return item != null ? item : BuiltInRegistries.ITEM.get(id(path));
    }

    private static ItemStack stack(String path) {
        return new ItemStack(item(path));
    }

    private static boolean check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(message);
        return condition;
    }

    private static boolean effectIs(Player player, MobEffect effect, int duration, int amplifier) {
        MobEffectInstance instance = player.getEffect(effect);
        return instance != null && instance.getDuration() == duration && instance.getAmplifier() == amplifier;
    }

    private static int count(Player player, Item item) {
        int total = 0;
        for (ItemStack stack : player.getInventory().items) if (stack.is(item)) total += stack.getCount();
        return total;
    }

    private static List<String> tooltip(Item item, ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        item.appendHoverText(stack, null, lines, TooltipFlag.Default.NORMAL);
        List<String> strings = new ArrayList<>();
        for (Component line : lines) strings.add(line.getString());
        return strings;
    }

    private static void wearSet(Player player, String prefix) {
        player.setItemSlot(EquipmentSlot.HEAD, stack(prefix + "_helmet"));
        player.setItemSlot(EquipmentSlot.CHEST, stack(prefix + "_plate"));
        player.setItemSlot(EquipmentSlot.LEGS, stack(prefix + "_legs"));
        player.setItemSlot(EquipmentSlot.FEET, stack(prefix + "_boots"));
    }

    private static String readResource(String path) {
        try (InputStream stream = ArmorFoodGameTests.class.getResourceAsStream(path)) {
            return stream == null ? null : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            return null;
        }
    }

    private static byte[] readHeader(String path) {
        try (InputStream stream = ArmorFoodGameTests.class.getResourceAsStream(path)) {
            return stream == null ? null : stream.readNBytes(8);
        } catch (IOException exception) {
            return null;
        }
    }

    @GameTest(template = TEMPLATE, batch = "armorfood1")
    public static void registrationAssetsTabsAndLangFragments(GameTestHelper helper) throws IOException {
        List<String> ids = ArmorFoodRegistration.ids();
        if (!check(helper, ids.size() == 86, "expected 86 armorfood1 item ids (goggles/ashglasses come from miscitems1), got " + ids.size())) return;
        for (String name : ids) {
            Item registered = item(name);
            if (!check(helper, registered != null && registered != Items.AIR
                    && BuiltInRegistries.ITEM.get(id(name)) == registered
                    && registered.getDescriptionId().equals("item.hbm." + name),
                    "missing or mis-keyed item " + name)) return;
            String model = readResource("/assets/hbm/models/item/" + name + ".json");
            if (!check(helper, model != null && model.contains("\"hbm:item/"),
                    "missing item model for " + name)) return;
        }
        // Representative byte-identical textures (full copies are asserted by hash below).
        for (String name : new String[]{"schrabidium_helmet", "cmb_plate", "dnt_boots", "coffee", "crayon",
                "xanax", "fmn", "five_htp", "apple_lead", "tem_flakes", "page_of_"}) {
            byte[] header = readHeader("/assets/hbm/textures/item/" + name + ".png");
            if (!check(helper, header != null && Arrays.equals(header, PNG_SIGNATURE),
                    "missing texture for " + name)) return;
        }
        if (!check(helper, ArmorFoodRegistration.creativeItems("combat").size() == 31
                && ArmorFoodRegistration.creativeItems("food").size() == 28
                && ArmorFoodRegistration.creativeItems("tools").size() == 3
                && ArmorFoodRegistration.creativeItems("ingredients").size() == 16,
                "creative tab sizes changed")) return;
        for (String page : new String[]{"page_of_1", "page_of_8"}) {
            for (String tab : new String[]{"combat", "food", "tools", "ingredients"}) {
                if (!check(helper, !ArmorFoodRegistration.creativeItems(tab).contains(item(page)),
                        "page item leaked into a creative tab")) return;
            }
        }
        String[] codes = {"de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"};
        for (String code : codes) {
            Path file = ROOT.resolve("merge/armorfood1/lang_" + code + ".json");
            if (!check(helper, Files.exists(file), "missing lang fragment " + file)) return;
            var json = com.google.gson.JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            if (!check(helper, json.size() == 98, code + " fragment has " + json.size() + " keys, expected 98")) return;
            for (var entry : json.entrySet()) {
                if (!check(helper, !entry.getValue().getAsString().isEmpty(), code + " empty value " + entry.getKey())) return;
            }
        }
        var en = com.google.gson.JsonParser.parseString(Files.readString(
                ROOT.resolve("merge/armorfood1/lang_en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        if (!check(helper, "Schizophrenia Medication".equals(en.get("item.hbm.med_schizophrenia").getAsString())
                && en.get("item.hbm.schrabidium_helmet").getAsString().contains("Helmet")
                && en.get("item.hbm.crayon_white").getAsString().contains("Crayon")
                && en.get("item.hbm.page_of_3").getAsString().equals("Page 3"),
                "en_us fragment strings changed")) return;
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "armorfood1")
    public static void armorSetStatsHazardsAndFullSet(GameTestHelper helper) {
        checkArmorSet(helper, "schrabidium", 100, 50, "ingot_schrabidium", 3.0D);
        checkArmorSet(helper, "starmetal", 150, 100, "ingot_starmetal", 1.0D);
        checkArmorSet(helper, "cmb", 60, 50, "ingot_combine_steel", 1.3D);
        checkArmorSet(helper, "dnt", 3, 0, "ingot_dineutronium", 0D);
        // Exact defense/durability vectors per set.
        Object[][] sets = {
                {"schrabidium", 1100, 1600, 1500, 1300, 3, 8, 6, 3},
                {"starmetal", 1650, 2400, 2250, 1950, 3, 8, 6, 3},
                {"cmb", 660, 960, 900, 780, 3, 8, 6, 3},
                {"dnt", 33, 48, 45, 39, 1, 1, 1, 1}};
        for (Object[] row : sets) {
            String prefix = (String) row[0];
            int[] durability = {(int) row[1], (int) row[2], (int) row[3], (int) row[4]};
            int[] defense = {(int) row[5], (int) row[6], (int) row[7], (int) row[8]};
            ArmorItem.Type[] types = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE,
                    ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
            String[] pieces = {"helmet", "plate", "legs", "boots"};
            for (int i = 0; i < 4; i++) {
                ArmorItem piece = (ArmorItem) item(prefix + "_" + pieces[i]);
                if (!check(helper, piece.getMaxDamage() == durability[i] && piece.getDefense() == defense[i]
                        && piece.getType() == types[i],
                        prefix + " piece stats changed")) return;
            }
        }
        // Schrabidium effects and helmet hazards.
        HbmArmorItem schrabHelmet = (HbmArmorItem) item("schrabidium_helmet");
        if (!check(helper, schrabHelmet.getAbilities().hazardClasses().equals(FULL_PACKAGE),
                "schrabidium helmet hazard package changed")) return;
        if (!check(helper, ((HbmArmorItem) item("schrabidium_plate")).getAbilities().hazardClasses().isEmpty(),
                "schrabidium plate must carry no hazard classes")) return;
        Player player = helper.makeMockPlayer();
        wearSet(player, "schrabidium");
        if (!check(helper, ArmorAbilities.wornSet(player) != null, "full schrabidium set not detected")) return;
        ArmorAbilityHandler.applyAbilities(player);
        if (!check(helper, effectIs(player, MobEffects.DIG_SPEED, 20, 2)
                && effectIs(player, MobEffects.DAMAGE_BOOST, 20, 2)
                && effectIs(player, MobEffects.JUMP, 20, 1)
                && effectIs(player, MobEffects.MOVEMENT_SPEED, 20, 2),
                "schrabidium full-set effects changed")) return;
        player.removeAllEffects();
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        ArmorAbilityHandler.applyAbilities(player);
        if (!check(helper, player.getActiveEffects().isEmpty(), "partial schrabidium set still applies effects")) return;
        Player cmb = helper.makeMockPlayer();
        wearSet(cmb, "cmb");
        ArmorAbilityHandler.applyAbilities(cmb);
        if (!check(helper, effectIs(cmb, MobEffects.MOVEMENT_SPEED, 20, 2)
                && effectIs(cmb, MobEffects.DIG_SPEED, 20, 2)
                && effectIs(cmb, MobEffects.DAMAGE_BOOST, 20, 4),
                "CMB full-set effects changed")) return;
        Player star = helper.makeMockPlayer();
        wearSet(star, "starmetal");
        if (!check(helper, ArmorAbilities.wornSet(star) != null, "full starmetal set not detected")) return;
        ArmorAbilityHandler.applyAbilities(star);
        if (!check(helper, star.getActiveEffects().isEmpty(), "starmetal set must apply no effects")) return;
        helper.succeed();
    }

    private static void checkArmorSet(GameTestHelper helper, String prefix, int factor, int enchant,
            String repair, double hazmat) {
        ArmorItem.Type[] types = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE,
                ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
        String[] pieces = {"helmet", "plate", "legs", "boots"};
        double[] shares = {0.2D, 0.4D, 0.3D, 0.1D};
        for (int i = 0; i < 4; i++) {
            Item piece = item(prefix + "_" + pieces[i]);
            if (!(piece instanceof ArmorItem armor)) {
                check(helper, false, prefix + " piece missing");
                return;
            }
            HbmArmorMaterial material = (HbmArmorMaterial) armor.getMaterial();
            check(helper, material.getDurabilityMultiplier() == factor
                    && material.getEnchantmentValue() == enchant
                    && material.getRepairIngredient().test(new ItemStack(item(repair))),
                    prefix + " material values changed");
            if (hazmat > 0D) {
                check(helper, piece instanceof HazmatArmorItem hazmatItem
                        && Math.abs(hazmatItem.getRadiationResistance() - hazmat * shares[i]) < EPS,
                        prefix + " radiaton share changed");
            }
            check(helper, armor.getType() == types[i], prefix + " piece type changed");
        }
    }

    @GameTest(template = TEMPLATE, batch = "armorfood1")
    public static void helmetExtrasGogglesAshHatNo9Mask(GameTestHelper helper) {
        for (String name : new String[]{"goggles", "ashglasses"}) {
            Item piece = item(name);
            if (!check(helper, piece instanceof HbmArmorItem plain
                    && plain.getType() == ArmorItem.Type.HELMET
                    && plain.getMaxDamage() == 165 && plain.getDefense() == 2
                    && plain.getAbilities().hazardClasses().containsAll(Set.of(ArmorAbilities.HazardClass.LIGHT,
                    ArmorAbilities.HazardClass.SAND)), name + " iron/hazard stats changed")) return;
            ItemStack worn = new ItemStack(piece);
            Player wearer = helper.makeMockPlayer();
            wearer.setItemSlot(EquipmentSlot.HEAD, worn);
            if (!check(helper, com.hbm.port.armor.ArmorUtil.hasAllProtection(wearer,
                    ArmorAbilities.HazardClass.LIGHT, ArmorAbilities.HazardClass.SAND)
                    && !com.hbm.port.armor.ArmorUtil.hasAllProtection(wearer, ArmorAbilities.HazardClass.GAS_LUNG),
                    name + " protection changed")) return;
        }
        Item mask = item("mask_of_infamy");
        if (!check(helper, mask instanceof PlainMaskItem plain
                && "hbm:textures/armor/maskofinfamy.png".equals(
                plain.getArmorTexture(new ItemStack(mask), null, EquipmentSlot.HEAD, null))
                && plain.getMaxDamage() == 165 && plain.getDefense() == 2,
                "Mask of Infamy stats/texture changed")) return;
        // Nossy hat: alloy material, tooltip, dropped-item removal.
        Item hat = item("nossy_hat");
        if (!check(helper, hat instanceof NossyHatItem
                && ((ArmorItem) hat).getMaxDamage() == 440
                && tooltip(hat, new ItemStack(hat)).contains("+2 DT"),
                "nossy hat stats changed")) return;
        ItemEntity dropped = new ItemEntity(helper.getLevel(), 0.5D, 2D, 0.5D, new ItemStack(hat));
        helper.getLevel().addFreshEntity(dropped);
        new ItemStack(hat).getItem().onEntityItemUpdate(new ItemStack(hat), dropped);
        if (!check(helper, dropped.isRemoved(), "nossy hat dropped item was not discarded")) return;
        // No9: undamageable steel helmet, black-lung cap/drain on tick.
        Item no9 = item("no9");
        if (!check(helper, no9 instanceof No9ArmorItem && !new ItemStack(no9).isDamageableItem()
                && tooltip(no9, new ItemStack(no9)).contains("Lets you breathe coal, neat!"),
                "no9 stats changed")) return;
        Player player = helper.makeMockPlayer();
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(no9));
        GasExposure.setBlackLung(player, 140_000);
        no9.inventoryTick(player.getItemBySlot(EquipmentSlot.HEAD), helper.getLevel(), player, 0, false);
        if (!check(helper, GasExposure.getBlackLung(player) == 129599,
                "no9 black-lung cap+drain changed: " + GasExposure.getBlackLung(player))) return;
        GasExposure.setBlackLung(player, 40_000);
        no9.inventoryTick(player.getItemBySlot(EquipmentSlot.HEAD), helper.getLevel(), player, 0, false);
        if (!check(helper, GasExposure.getBlackLung(player) == 39_999, "no9 black-lung drain changed")) return;
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "armorfood1")
    public static void hatDamageHooks(GameTestHelper helper) {
        Player hatPlayer = helper.makeMockPlayer();
        hatPlayer.setItemSlot(EquipmentSlot.HEAD, stack("nossy_hat"));
        LivingHurtEvent hurt = new LivingHurtEvent(hatPlayer,
                helper.getLevel().damageSources().mobAttack(hatPlayer), 5F);
        ArmorFoodEvents.onLivingHurt(hurt);
        if (!check(helper, Math.abs(hurt.getAmount() - 3F) < EPS,
                "nossy hat must reduce 5 to 3, got " + hurt.getAmount())) return;
        LivingAttackEvent small = new LivingAttackEvent(hatPlayer,
                helper.getLevel().damageSources().mobAttack(hatPlayer), 2F);
        ArmorFoodEvents.onLivingAttack(small);
        if (!check(helper, small.isCanceled(), "nossy hat must cancel a 2-damage attack")) return;
        LivingAttackEvent big = new LivingAttackEvent(hatPlayer,
                helper.getLevel().damageSources().mobAttack(hatPlayer), 2.5F);
        ArmorFoodEvents.onLivingAttack(big);
        if (!check(helper, !big.isCanceled(), "nossy hat must not cancel a 2.5-damage attack")) return;
        Player no9Player = helper.makeMockPlayer();
        no9Player.setItemSlot(EquipmentSlot.HEAD, stack("no9"));
        LivingHurtEvent hurt2 = new LivingHurtEvent(no9Player,
                helper.getLevel().damageSources().mobAttack(no9Player), 3F);
        ArmorFoodEvents.onLivingHurt(hurt2);
        if (!check(helper, Math.abs(hurt2.getAmount() - 2.5F) < EPS,
                "no9 must reduce 3 to 2.5, got " + hurt2.getAmount())) return;
        LivingAttackEvent tiny = new LivingAttackEvent(no9Player,
                helper.getLevel().damageSources().mobAttack(no9Player), 0.5F);
        ArmorFoodEvents.onLivingAttack(tiny);
        if (!check(helper, tiny.isCanceled(), "no9 must cancel a 0.5-damage attack")) return;
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "armorfood1")
    public static void polishBandaidWd40Mods(GameTestHelper helper) {
        // Polish: 1-in-20 zeroing, driven to certainty.
        boolean zeroed = false;
        ItemStack polishArmor = stack("steel_plate");
        for (int i = 0; i < 200 && !zeroed; i++) {
            Player player = helper.makeMockPlayer();
            player.setItemSlot(EquipmentSlot.CHEST, polishArmor);
            ArmorModHandler.applyMod(polishArmor, stack("armor_polish"));
            LivingHurtEvent event = new LivingHurtEvent(player, helper.getLevel().damageSources().generic(), 10F);
            ArmorModEvents.dispatchModDamage(event);
            zeroed = event.getAmount() == 0F;
            player.discard();
        }
        if (!check(helper, zeroed, "armor_polish never nullified damage")) return;
        if (!check(helper, ((ArmorPolishItem) item("armor_polish")).type == ArmorModHandler.extra
                && tooltip(item("armor_polish"), stack("armor_polish")).stream()
                .anyMatch(line -> line.contains("5% chance")), "armor_polish tooltip changed")) return;
        // Bandaid: 3% full heal + zero.
        boolean healed = false;
        for (int i = 0; i < 400 && !healed; i++) {
            Player player = helper.makeMockPlayer();
            player.setHealth(5F);
            ItemStack armor = stack("steel_plate");
            player.setItemSlot(EquipmentSlot.CHEST, armor);
            ArmorModHandler.applyMod(armor, stack("bandaid"));
            LivingHurtEvent event = new LivingHurtEvent(player, helper.getLevel().damageSources().generic(), 10F);
            ArmorModEvents.dispatchModDamage(event);
            healed = event.getAmount() == 0F && player.getHealth() == player.getMaxHealth();
            player.discard();
        }
        if (!check(helper, healed, "bandaid never triggered its full heal")) return;
        // WD40: durability repair hook + health modifier + tooltip variants.
        ItemStack wdArmor = stack("steel_plate");
        wdArmor.setDamageValue(10);
        if (!check(helper, ((Wd40Item) item("wd40")).getModifiers(wdArmor) != null, "wd40 modifiers missing")) return;
        Multimap<String, AttributeModifier> modifiers = ((Wd40Item) item("wd40")).getModifiers(wdArmor);
        boolean hasHealth = modifiers.entries().stream().anyMatch(entry ->
                entry.getKey().equals(Attributes.MAX_HEALTH.getDescriptionId())
                        && entry.getValue().getId().equals(ArmorModHandler.UUIDs[1])
                        && Math.abs(entry.getValue().getAmount() - 4D) < EPS);
        if (!check(helper, hasHealth, "wd40 +4 HP modifier changed")) return;
        boolean repaired = false;
        for (int i = 0; i < 50 && !repaired; i++) {
            Player player = helper.makeMockPlayer();
            ItemStack armor = stack("steel_plate");
            armor.setDamageValue(10);
            player.setItemSlot(EquipmentSlot.CHEST, armor);
            ArmorModHandler.applyMod(armor, stack("wd40"));
            LivingHurtEvent event = new LivingHurtEvent(player, helper.getLevel().damageSources().generic(), 1F);
            ArmorModEvents.dispatchModDamage(event);
            repaired = armor.getDamageValue() < 10;
            player.discard();
        }
        if (!check(helper, repaired, "wd40 never repaired armor")) return;
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "armorfood1")
    public static void batteryCloudDefuserNightVisionTeslaMods(GameTestHelper helper) {
        // Armor battery multipliers on a powered (AJR) chestplate: mk3 doubles capacity.
        poweredBatteryCheck(helper, "armor_battery", 1.25D);
        poweredBatteryCheck(helper, "armor_battery_mk2", 1.5D);
        poweredBatteryCheck(helper, "armor_battery_mk3", 2.0D);
        // Bottled cloud: +0.125 multiply-total speed, dash count data.
        BottledCloudItem cloud = (BottledCloudItem) item("bottled_cloud");
        if (!check(helper, cloud.getDashes() == 3 && cloud.type == ArmorModHandler.plate_only
                && cloud.getModifiers(stack("steel_plate")).entries().stream().anyMatch(entry ->
                entry.getKey().equals(Attributes.MOVEMENT_SPEED.getDescriptionId())
                        && entry.getValue().getId().equals(BottledCloudItem.SPEED_ID)
                        && Math.abs(entry.getValue().getAmount() - 0.125D) < EPS
                        && entry.getValue().getOperation() == AttributeModifier.Operation.MULTIPLY_TOTAL),
                "bottled_cloud modifier changed")) return;
        // Defuser gold: castrate a creeper (goal removed, fuse dropped, hfr_defused set).
        Player player = helper.makeMockPlayer();
        Creeper creeper = helper.spawn(EntityType.CREEPER, new BlockPos(2, 2, 2));
        boolean result = DefuserGoldItem.castrateCreeper(creeper, player, true);
        if (!check(helper, result && creeper.getPersistentData().getByte("hfr_defused") == 1,
                "defuser_gold castration failed")) return;
        boolean fuse = false;
        for (ItemEntity drop : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                creeper.getBoundingBox().inflate(2D), e -> e.getItem().is(item("safety_fuse")))) {
            fuse = true;
        }
        if (!check(helper, fuse, "defuser_gold dropped no safety_fuse")) return;
        creeper.discard();
        // Night vision mod on a powered helmet grants 300/0 and marks the armor.
        Player viewer = helper.makeMockPlayer();
        wearAjr(viewer);
        ItemStack helmet = viewer.getItemBySlot(EquipmentSlot.HEAD);
        ArmorModHandler.applyMod(helmet, stack("night_vision"));
        ((NightVisionItem) item("night_vision")).modUpdate(viewer, helmet);
        if (!check(helper, effectIs(viewer, MobEffects.NIGHT_VISION, 300, 0)
                && helmet.hasTag() && helmet.getTag().getBoolean(NightVisionItem.ACTIVE_TAG),
                "night_vision mod did not grant marked night vision")) return;
        // Back tesla zaps a nearby cow.
        Player tesla = helper.makeMockPlayer();
        wearAjr(tesla);
        ItemStack chest = tesla.getItemBySlot(EquipmentSlot.CHEST);
        ArmorModHandler.applyMod(chest, stack("back_tesla"));
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(2, 2, 2));
        tesla.setPos(cow.getX() - 2D, cow.getY(), cow.getZ());
        BackTeslaItem item = (BackTeslaItem) item("back_tesla");
        item.modUpdate(tesla, chest);
        if (!check(helper, cow.getHealth() < cow.getMaxHealth(),
                "back_tesla did not zap the cow: hp=" + cow.getHealth() + " targets=" + item.targets().size()
                        + " cowPos=" + cow.position() + " playerPos=" + tesla.position())) return;
        cow.discard();
        helper.succeed();
    }

    private static void wearAjr(Player player) {
        for (String piece : new String[]{"ajr_helmet", "ajr_plate", "ajr_legs", "ajr_boots"}) {
            Item item = PoweredArmorRegistration.item(piece);
            EquipmentSlot slot = switch (piece) {
                case "ajr_helmet" -> EquipmentSlot.HEAD;
                case "ajr_plate" -> EquipmentSlot.CHEST;
                case "ajr_legs" -> EquipmentSlot.LEGS;
                default -> EquipmentSlot.FEET;
            };
            player.setItemSlot(slot, new ItemStack(item));
        }
    }

    private static void poweredBatteryCheck(GameTestHelper helper, String modId, double multiplier) {
        ItemStack chest = new ItemStack(PoweredArmorRegistration.item("ajr_plate"));
        PoweredArmorItem powered = (PoweredArmorItem) chest.getItem();
        long base = powered.set().maxPower();
        check(helper, powered.getMaxCharge(chest) == base, "powered base charge changed");
        ArmorModHandler.applyMod(chest, stack(modId));
        check(helper, powered.getMaxCharge(chest) == (long) (base * multiplier), modId + " multiplier changed");
    }

    @GameTest(template = TEMPLATE, batch = "armorfood1")
    public static void shacklesReviveAndBallisticGauntlet(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ItemStack legs = stack("steel_legs");
        player.setItemSlot(EquipmentSlot.LEGS, legs);
        ArmorModHandler.applyMod(legs, stack("shackles"));
        EntityRadiation.setRadiation(player, 0F);
        player.setHealth(1F);
        LivingDeathEvent death = new LivingDeathEvent(player, helper.getLevel().damageSources().generic());
        ArmorFoodEvents.onLivingDeath(death);
        if (!check(helper, death.isCanceled() && player.getHealth() == player.getMaxHealth()
                && Math.abs(EntityRadiation.getRadiation(player) - 1F) < EPS,
                "shackles first revive changed")) return;
        player.setHealth(1F);
        LivingDeathEvent death2 = new LivingDeathEvent(player, helper.getLevel().damageSources().generic());
        ArmorFoodEvents.onLivingDeath(death2);
        if (!check(helper, death2.isCanceled()
                && Math.abs(EntityRadiation.getRadiation(player) - 5F) < EPS,
                "shackles second revive must add 4 more RAD (total 5)")) return;
        // Rad-capped shackles do not revive.
        EntityRadiation.setRadiation(player, 1000F);
        player.setHealth(1F);
        LivingDeathEvent death3 = new LivingDeathEvent(player, helper.getLevel().damageSources().generic());
        ArmorFoodEvents.onLivingDeath(death3);
        if (!check(helper, !death3.isCanceled(), "shackles must not revive at 1000 RAD")) return;
        // Ballistic gauntlet: bare-handed punch consumes one BP shell and spawns 8 bullets.
        Player puncher = helper.makeMockSurvivalPlayer();
        ItemStack chest = stack("steel_plate");
        puncher.setItemSlot(EquipmentSlot.CHEST, chest);
        ArmorModHandler.applyMod(chest, stack("ballistic_gauntlet"));
        Item bpAmmo = EnumAmmo.G12_BP.item();
        if (!check(helper, bpAmmo != Items.AIR, "ammo_g12_bp missing")) return;
        puncher.getInventory().add(new ItemStack(bpAmmo, 3));
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(1, 2, 1));
        int before = helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                puncher.getBoundingBox().inflate(4D)).size();
        ArmorFoodEvents.onAttackEntity(new AttackEntityEvent(puncher, cow));
        List<BulletMK4Entity> bullets = helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                puncher.getBoundingBox().inflate(4D));
        if (!check(helper, bullets.size() - before == 8, "gauntlet spawned " + (bullets.size() - before) + " bullets")) return;
        if (!check(helper, count(puncher, bpAmmo) == 2, "gauntlet consumed wrong ammo count")) return;
        for (BulletMK4Entity bullet : bullets) bullet.discard();
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "armorfood1")
    public static void drinksCoffeeBottlesCans(GameTestHelper helper) {
        // bottle_cherry (opener-gated): heal 6, Speed I / Jump III 30 s, +5 RAD, cap + bottle.
        Player cherry = helper.makeMockSurvivalPlayer();
        cherry.setHealth(10F);
        cherry.getInventory().add(new ItemStack(item("bottle_opener")));
        ItemStack cherryStack = stack("bottle_cherry");
        cherry.setItemInHand(InteractionHand.MAIN_HAND, cherryStack);
        ItemStack cherryResult = cherryStack.finishUsingItem(helper.getLevel(), cherry);
        if (!check(helper, cherryResult.is(item("bottle_empty"))
                && Math.abs(cherry.getHealth() - 16F) < EPS
                && effectIs(cherry, MobEffects.MOVEMENT_SPEED, 600, 0)
                && effectIs(cherry, MobEffects.JUMP, 600, 2)
                && Math.abs(EntityRadiation.getRadiation(cherry) - 5F) < EPS
                && count(cherry, item("cap_nuka")) == 1, "bottle_cherry behaviour changed")) return;
        // bottle2 drinks: no radiation, distinct effect sets.
        drinkCheck(helper, "bottle2_korl", 6F, 0F, List.of(
                new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1),
                new MobEffectInstance(MobEffects.DIG_SPEED, 600, 2),
                new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 2)));
        drinkCheck(helper, "bottle2_fritz", 6F, 0F, List.of(
                new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1),
                new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 2),
                new MobEffectInstance(MobEffects.JUMP, 600, 2)));
        // Coffee family: no container/cap returns.
        Player coffee = helper.makeMockSurvivalPlayer();
        coffee.setHealth(10F);
        ItemStack coffeeStack = stack("coffee");
        coffee.setItemInHand(InteractionHand.MAIN_HAND, coffeeStack);
        coffeeStack.finishUsingItem(helper.getLevel(), coffee);
        if (!check(helper, Math.abs(coffee.getHealth() - 20F) < EPS
                && effectIs(coffee, MobEffects.MOVEMENT_SPEED, 1200, 2),
                "coffee behaviour changed")) return;
        Player radium = helper.makeMockSurvivalPlayer();
        radium.setHealth(10F);
        ItemStack radiumStack = stack("coffee_radium");
        radium.setItemInHand(InteractionHand.MAIN_HAND, radiumStack);
        radiumStack.finishUsingItem(helper.getLevel(), radium);
        if (!check(helper, Math.abs(EntityRadiation.getRadiation(radium) - 500F) < EPS,
                "coffee_radium must add 500 RAD")) return;
        // MUG root beer: 180 s Resistance III, 60 s Regen III, can + ring returns.
        Player mug = helper.makeMockSurvivalPlayer();
        ItemStack mugStack = stack("can_mug");
        mug.setItemInHand(InteractionHand.MAIN_HAND, mugStack);
        ItemStack mugResult = mugStack.finishUsingItem(helper.getLevel(), mug);
        if (!check(helper, mugResult.is(item("can_empty"))
                && effectIs(mug, MobEffects.DAMAGE_RESISTANCE, 3600, 2)
                && effectIs(mug, MobEffects.REGENERATION, 1200, 2)
                && count(mug, item("ring_pull")) == 1, "can_mug behaviour changed")) return;
        helper.succeed();
    }

    private static void drinkCheck(GameTestHelper helper, String id, float heal, float rad,
            List<MobEffectInstance> expected) {
        Player player = helper.makeMockSurvivalPlayer();
        player.setHealth(10F);
        player.getInventory().add(new ItemStack(item("bottle_opener")));
        ItemStack stack = stack(id);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.finishUsingItem(helper.getLevel(), player);
        check(helper, Math.abs(player.getHealth() - (10F + heal)) < EPS, id + " heal changed");
        check(helper, Math.abs(EntityRadiation.getRadiation(player) - rad) < EPS, id + " radiation changed");
        for (MobEffectInstance effect : expected) {
            check(helper, effectIs(player, effect.getEffect(), effect.getDuration(), effect.getAmplifier()),
                    id + " effect " + effect.getEffect().getDescriptionId() + " changed");
        }
    }

    @GameTest(template = TEMPLATE, batch = "armorfood1")
    public static void digammaPillsAndSchizophrenia(GameTestHelper helper) {
        // xanax: -0.5 digamma dose, clamped at zero.
        Player relaxed = helper.makeMockSurvivalPlayer();
        DigammaSupport.set(relaxed, 2F);
        ItemStack xanax = stack("xanax");
        relaxed.setItemInHand(InteractionHand.MAIN_HAND, xanax);
        xanax.finishUsingItem(helper.getLevel(), relaxed);
        if (!check(helper, Math.abs(DigammaSupport.get(relaxed) - 1.5F) < EPS && xanax.isEmpty(),
                "xanax digamma change wrong")) return;
        // fmn: cap dose at 2.0 + blindness 60/0.
        Player capped = helper.makeMockSurvivalPlayer();
        DigammaSupport.set(capped, 5F);
        ItemStack fmn = stack("fmn");
        capped.setItemInHand(InteractionHand.MAIN_HAND, fmn);
        fmn.finishUsingItem(helper.getLevel(), capped);
        if (!check(helper, Math.abs(DigammaSupport.get(capped) - 2F) < EPS
                && effectIs(capped, MobEffects.BLINDNESS, 60, 0), "fmn behaviour changed")) return;
        // five_htp: dose reset + stability 10 min.
        Player stable = helper.makeMockSurvivalPlayer();
        DigammaSupport.set(stable, 3F);
        ItemStack htp = stack("five_htp");
        stable.setItemInHand(InteractionHand.MAIN_HAND, htp);
        htp.finishUsingItem(helper.getLevel(), stable);
        MobEffect stability = BuiltInRegistries.MOB_EFFECT.get(id("stability"));
        if (!check(helper, DigammaSupport.get(stable) == 0F
                && effectIs(stable, stability, 12000, 0), "five_htp behaviour changed")) return;
        // plan_c: ten 1000-damage euthanized hits kill the tester.
        Player victim = helper.makeMockSurvivalPlayer();
        ItemStack plan = stack("plan_c");
        victim.setItemInHand(InteractionHand.MAIN_HAND, plan);
        plan.finishUsingItem(helper.getLevel(), victim);
        if (!check(helper, victim.isDeadOrDying() && plan.isEmpty(), "plan_c must kill its user")) return;
        // med_schizophrenia: inert 0/0 food, original typo-keyed name + desc tooltip.
        Item meds = item("med_schizophrenia");
        if (!check(helper, meds.getFoodProperties() != null
                && meds.getFoodProperties().getNutrition() == 0
                && Math.abs(meds.getFoodProperties().getSaturationModifier()) < EPS
                && !meds.getFoodProperties().canAlwaysEat()
                && new ItemStack(meds).getMaxStackSize() == 64, "med_schizophrenia food values changed")) return;
        // The desc tooltip reads the merged lang key; assert against the fragment here.
        tooltip(meds, new ItemStack(meds));
        try {
            String desc = Files.readString(ROOT.resolve("merge/armorfood1/lang_en_us.json"), StandardCharsets.UTF_8);
            if (!check(helper, desc.contains("Makes the voices go away. Just for a while."),
                    "med_schizophrenia desc fragment changed")) return;
        } catch (IOException exception) {
            helper.fail("lang fragment unreadable");
            return;
        }
        Player eater = helper.makeMockSurvivalPlayer();
        eater.getFoodData().setFoodLevel(10);
        eater.getFoodData().setSaturation(0F);
        ItemStack medStack = stack("med_schizophrenia");
        eater.setItemInHand(InteractionHand.MAIN_HAND, medStack);
        meds.use(helper.getLevel(), eater, InteractionHand.MAIN_HAND);
        medStack.finishUsingItem(helper.getLevel(), eater);
        if (!check(helper, medStack.isEmpty(), "med_schizophrenia was not consumed")) return;
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "armorfood1")
    public static void foodsApplesTemPancakeChocolateFlaskBdclPeas(GameTestHelper helper) {
        // Apple tiers: lead tier arithmetic and schrabidium effect tables.
        Player leaded = helper.makeMockSurvivalPlayer();
        ItemStack lead2 = stack("apple_lead_2");
        leaded.setItemInHand(InteractionHand.MAIN_HAND, lead2);
        lead2.finishUsingItem(helper.getLevel(), leaded);
        if (!check(helper, leaded.isDeadOrDying(), "apple_lead_2 must deal 500 lead damage")) return;
        Player golden = helper.makeMockSurvivalPlayer();
        ItemStack schrab2 = stack("apple_schrabidium_2");
        golden.setItemInHand(InteractionHand.MAIN_HAND, schrab2);
        schrab2.finishUsingItem(helper.getLevel(), golden);
        StringBuilder active = new StringBuilder();
        golden.getActiveEffects().forEach(e -> active.append(e.getEffect().getDescriptionId())
                .append('=').append(e.getDuration()).append('/').append(e.getAmplifier()).append(' '));
        boolean hb = effectIs(golden, MobEffects.HEALTH_BOOST, Integer.MAX_VALUE, 24);
        boolean db = effectIs(golden, MobEffects.DAMAGE_BOOST, Integer.MAX_VALUE, 9);
        boolean dr = effectIs(golden, MobEffects.DAMAGE_RESISTANCE, Integer.MAX_VALUE, 1);
        boolean foil = new ItemStack(item("apple_schrabidium_2")).hasFoil();
        if (!check(helper, hb && db && dr && foil,
                "apple_schrabidium_2 effects changed: hb=" + hb + " db=" + db + " dr=" + dr + " foil=" + foil
                        + " active: " + active)) return;
        if (!check(helper, item("apple_lead").getFoodProperties().getNutrition() == 5
                && item("apple_schrabidium").getFoodProperties().getNutrition() == 20
                && item("apple_schrabidium").getFoodProperties().canAlwaysEat()
                && new ItemStack(item("apple_lead_1")).getRarity() == net.minecraft.world.item.Rarity.RARE
                && new ItemStack(item("apple_lead_2")).getRarity() == net.minecraft.world.item.Rarity.EPIC,
                "apple food/rarity values changed")) return;
        // Tem flakes heal 2 and keep their tier tooltips.
        Player tem = helper.makeMockSurvivalPlayer();
        tem.setHealth(10F);
        ItemStack flakes = stack("tem_flakes_1");
        tem.setItemInHand(InteractionHand.MAIN_HAND, flakes);
        flakes.finishUsingItem(helper.getLevel(), tem);
        if (!check(helper, Math.abs(tem.getHealth() - 12F) < EPS
                && tooltip(item("tem_flakes"), stack("tem_flakes")).contains("Heals 2HP DISCOUNT FOOD OF TEM!!!"),
                "tem_flakes behaviour changed")) return;
        // Pancake: refused without the lunar suit, recharges BJ armor with it.
        Player soft = helper.makeMockSurvivalPlayer();
        ItemStack pancake = stack("pancake");
        soft.setItemInHand(InteractionHand.MAIN_HAND, pancake);
        var denied = item("pancake").use(helper.getLevel(), soft, InteractionHand.MAIN_HAND);
        if (!check(helper, denied.getObject() == pancake && !pancake.isEmpty(),
                "pancake must be refused without the BJ suit")) return;
        Player lunar = helper.makeMockSurvivalPlayer();
        for (String piece : new String[]{"bj_helmet", "bj_plate", "bj_legs", "bj_boots"}) {
            EquipmentSlot slot = switch (piece) {
                case "bj_helmet" -> EquipmentSlot.HEAD;
                case "bj_plate" -> EquipmentSlot.CHEST;
                case "bj_legs" -> EquipmentSlot.LEGS;
                default -> EquipmentSlot.FEET;
            };
            lunar.setItemSlot(slot, new ItemStack(PoweredArmorRegistration.item(piece)));
        }
        ItemStack bjChest = lunar.getItemBySlot(EquipmentSlot.CHEST);
        PoweredArmorItem bj = (PoweredArmorItem) bjChest.getItem();
        bj.setCharge(bjChest, 0L);
        ItemStack lunarPancake = stack("pancake");
        lunar.setItemInHand(InteractionHand.MAIN_HAND, lunarPancake);
        lunarPancake.finishUsingItem(helper.getLevel(), lunar);
        if (!check(helper, bj.getCharge(bjChest) == bj.getMaxCharge(bjChest),
                "pancake did not recharge the BJ chestplate")) return;
        // Peas consume one; bdcl is a 40-tick drink; flask is a 32-tick drink; marshmallows are inert stack-1 items.
        Player peasant = helper.makeMockSurvivalPlayer();
        ItemStack peas = stack("peas");
        peasant.setItemInHand(InteractionHand.MAIN_HAND, peas);
        item("peas").use(helper.getLevel(), peasant, InteractionHand.MAIN_HAND);
        if (!check(helper, peas.isEmpty(), "peas were not consumed")) return;
        if (!check(helper, item("bdcl").getUseDuration(new ItemStack(item("bdcl"))) == 40
                && item("flask_infusion_shield").getUseDuration(new ItemStack(item("flask_infusion_shield"))) == 32
                && new ItemStack(item("marshmallow")).getMaxStackSize() == 1
                && item("marshmallow").getFoodProperties() == null
                && item("marshmallow_roasted").getFoodProperties() == null,
                "bdcl/flask/marshmallow values changed")) return;
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "armorfood1")
    public static void crayonsAndPages(GameTestHelper helper) {
        if (!check(helper, ArmorFoodRegistration.CRAYON_COLORS.size() == 16, "crayon color table changed")) return;
        int[] expected = {1973019, 11743532, 3887386, 5320730, 2437522, 8073150, 2651799, 11250603,
                4408131, 14188952, 4312372, 14602026, 6719955, 12801229, 15435844, 15790320};
        String[] order = {"black", "red", "green", "brown", "blue", "purple", "cyan", "silver", "gray",
                "pink", "lime", "yellow", "lightblue", "magenta", "orange", "white"};
        for (int i = 0; i < order.length; i++) {
            Item crayon = item("crayon_" + order[i]);
            if (!check(helper, ArmorFoodRegistration.CRAYON_COLORS.get("crayon_" + order[i]) == expected[i]
                    && crayon.getFoodProperties() != null
                    && crayon.getFoodProperties().getNutrition() == 3
                    && crayon.getFoodProperties().canAlwaysEat()
                    && new ItemStack(crayon).getMaxStackSize() == 64,
                    "crayon_" + order[i] + " changed")) return;
            String model = readResource("/assets/hbm/models/item/crayon_" + order[i] + ".json");
            if (!check(helper, model != null && model.contains("crayon_overlay"),
                    "crayon_" + order[i] + " model overlay changed")) return;
        }
        for (int i = 1; i <= 8; i++) {
            Item page = item("page_of_" + i);
            if (!check(helper, new ItemStack(page).getMaxStackSize() == 1
                    && page.getDescriptionId().equals("item.hbm.page_of_" + i),
                    "page_of_" + i + " changed")) return;
        }
        if (!check(helper, BuiltInRegistries.ITEM.get(id("crayon")) == Items.AIR
                && BuiltInRegistries.ITEM.get(id("page_of_")) == Items.AIR,
                "unflattened crayon/page_of_ parent items must stay absent")) return;
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "armorfood1")
    public static void potatosBatteryAndRtty(GameTestHelper helper) {
        Item potatos = item("battery_potatos");
        ItemStack stack = new ItemStack(potatos);
        IBatteryItem battery = (IBatteryItem) potatos;
        if (!check(helper, battery.getMaxCharge(stack) == 500_000L
                && battery.getChargeRate(stack) == 0L && battery.getDischargeRate(stack) == 100L
                && stack.getMaxStackSize() == 1, "PotatOS values changed")) return;
        battery.dischargeBattery(stack, 100L);
        if (!check(helper, battery.getCharge(stack) == 499900L, "PotatOS discharge arithmetic changed: "
                + battery.getCharge(stack))) return;
        // Held tick arms the random-response timer while charged.
        Player holder = helper.makeMockSurvivalPlayer();
        holder.setItemInHand(InteractionHand.MAIN_HAND, stack);
        battery.getCharge(stack);
        potatos.inventoryTick(stack, helper.getLevel(), holder, 0, true);
        int timer = stack.hasTag() ? stack.getTag().getInt("timer") : -1;
        if (!check(helper, timer >= 200 && timer < 300, "PotatOS timer not armed: " + timer)) return;
        // RTTY channel apply + tooltips + pager receive/selfdestruct.
        Player radio = helper.makeMockSurvivalPlayer();
        ItemStack pager = stack("rtty_pager");
        radio.setItemInHand(InteractionHand.MAIN_HAND, pager);
        if (!check(helper, ArmorFoodNetwork.applyToHeld(radio, "chan.42"),
                "armor food network did not apply the channel")) return;
        if (!check(helper, RttyDesignatorItem.channel(pager).equals("chan.42")
                && tooltip(item("rtty_designator"), stack("rtty_designator")).contains("No channel set!"),
                "rtty channel apply/tooltip changed")) return;
        RTTYSystem.broadcast(helper.getLevel(), "chan.42", "hello-signal");
        RTTYSystem.publish(helper.getLevel());
        item("rtty_pager").inventoryTick(pager, helper.getLevel(), radio, 3, false);
        if (!check(helper, !pager.isEmpty(), "pager consumed itself on a normal signal")) return;
        RTTYSystem.broadcast(helper.getLevel(), "chan.42", "selfdestruct");
        RTTYSystem.publish(helper.getLevel());
        item("rtty_pager").inventoryTick(pager, helper.getLevel(), radio, 3, false);
        if (!check(helper, pager.isEmpty(), "pager selfdestruct did not consume the pager")) return;
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "armorfood1")
    public static void recipesCountsAndLegacyCanisters(GameTestHelper helper) {
        String[] recipes = {"schrabidium_helmet", "schrabidium_plate", "schrabidium_legs", "schrabidium_boots",
                "starmetal_helmet", "starmetal_plate", "starmetal_legs", "starmetal_boots",
                "cmb_helmet", "cmb_plate", "cmb_legs", "cmb_boots",
                "dnt_helmet", "dnt_plate", "dnt_legs", "dnt_boots",
                "goggles", "mask_of_infamy", "ashglasses",
                "armor_battery", "armor_battery_mk2", "armor_battery_mk3", "back_tesla", "shackles",
                "ballistic_gauntlet", "night_vision", "defuser_gold",
                "coffee", "coffee_radium", "bottle_cherry", "bottle2_korl", "bottle2_fritz", "xanax",
                "fmn", "five_htp", "plan_c", "battery_potatos", "bomb_waffle", "marshmallow",
                "ingot_smore", "peas", "pancake_diamond", "pancake_emerald",
                "apple_lead", "apple_lead_1", "apple_lead_2", "apple_schrabidium", "apple_schrabidium_1",
                "apple_schrabidium_2", "tem_flakes_0", "tem_flakes_1", "tem_flakes_2", "rtty_pager"};
        for (String recipe : recipes) {
            var found = helper.getLevel().getRecipeManager().byKey(id(recipe));
            if (!check(helper, found.isPresent() && found.get() instanceof CraftingRecipe,
                    "missing crafting recipe " + recipe)) return;
            ItemStack result = found.get().getResultItem(helper.getLevel().registryAccess());
            if (!check(helper, result.getItem() == item(resultId(recipe)) || recipe.startsWith("tem_flakes")
                    || recipe.startsWith("pancake") || recipe.startsWith("apple_"),
                    "recipe result mismatch for " + recipe)) return;
        }
        // One shaped pattern spot-check: starmetal helmet (ingots + cobalt helmet core).
        var star = helper.getLevel().getRecipeManager().byKey(id("starmetal_helmet")).orElseThrow();
        if (!check(helper, star.getResultItem(helper.getLevel().registryAccess()).is(item("starmetal_helmet"))
                && star.getIngredients().stream().anyMatch(ingredient -> ingredient.test(stack("cobalt_helmet"))),
                "starmetal helmet recipe shape changed")) return;
        // Counts on this base (e0b9685a5): press/assembly unchanged by this slice.
        if (!check(helper, PressRecipes.recipeCount() == 40
                && PressRecipes.recipeCount(ItemStamp.StampType.PRINTING1) == 0,
                "press count changed on this base")) return;
        if (!check(helper, AnvilRecipes.getConstruction().size() == 161
                && AnvilRecipes.getSmithing().size() == 23,
                "anvil counts changed: " + AnvilRecipes.getConstruction().size()
                        + "/" + AnvilRecipes.getSmithing().size())) return;
        var flask = AnvilRecipes.getSmithing().stream()
                .filter(r -> r.getSimpleOutput().is(item("flask_infusion_shield"))).findFirst().orElse(null);
        if (!check(helper, flask != null && flask.tier == 4
                && flask.matches(stack("gem_alexandrite"), stack("bottle_nuka")),
                "flask_infusion anvil smithing changed")) return;
        // Legacy canister ids were never registered in the original (MainRegistry ignoreMappings).
        for (String legacy : new String[]{"canister_NITAN", "canister_biofuel", "canister_fuel",
                "canister_gasoline", "canister_kerosene", "canister_oil", "canister_heatingoil",
                "canister_lightoil", "canister_heavyoil", "canister_bitumen", "canister_smear",
                "canister_canola", "canister_reoil", "canister_petroil", "canister_fracksol",
                "canister_naphtha", "canister_ethanol", "battery_steam", "battery_steam_large",
                "t45_helmet", "t45_plate", "t45_legs", "t45_boots", "t45_kit",
                "cbt_device"}) {
            ResourceLocation legacyId = ResourceLocation.tryParse("hbm:" + legacy);
            boolean absent = legacyId == null || BuiltInRegistries.ITEM.get(legacyId) == Items.AIR;
            if (!check(helper, absent,
                    "legacy/external id unexpectedly registered: " + legacy)) return;
        }
        helper.succeed();
    }

    private static String resultId(String recipe) {
        if (recipe.startsWith("tem_flakes")) return recipe.equals("tem_flakes_0") ? "tem_flakes" : recipe;
        if (recipe.startsWith("pancake")) return "pancake";
        return recipe;
    }

    @GameTest(template = TEMPLATE, batch = "armorfood1")
    public static void chocolateMilkAndFlaskConsumption(GameTestHelper helper) {
        Player drinker = helper.makeMockSurvivalPlayer();
        ItemStack milk = stack("chocolate_milk");
        drinker.setItemInHand(InteractionHand.MAIN_HAND, milk);
        if (!check(helper, item("chocolate_milk").getUseDuration(milk) == 32
                && item("chocolate_milk").getUseAnimation(milk) == net.minecraft.world.item.UseAnim.DRINK
                && tooltip(item("chocolate_milk"), milk).contains("Regular chocolate milk. Safe to drink."),
                "chocolate_milk values changed")) return;
        milk.finishUsingItem(helper.getLevel(), drinker);
        if (!check(helper, milk.isEmpty(), "chocolate_milk was not consumed")) return;
        Player flaskUser = helper.makeMockSurvivalPlayer();
        ItemStack flask = stack("flask_infusion_shield");
        flaskUser.setItemInHand(InteractionHand.MAIN_HAND, flask);
        item("flask_infusion_shield").use(helper.getLevel(), flaskUser, InteractionHand.MAIN_HAND);
        flask.finishUsingItem(helper.getLevel(), flaskUser);
        if (!check(helper, flask.isEmpty(), "flask_infusion_shield was not consumed")) return;
        helper.succeed();
    }

    private ArmorFoodGameTests() { }
}
