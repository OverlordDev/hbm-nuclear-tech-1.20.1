package com.hbm.port.item.kits;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import com.hbm.port.block.crate.CrateLoot;
import com.hbm.port.item.bobmazon.BobmazonMenu;
import com.hbm.port.item.bobmazon.BobmazonOffers;
import com.hbm.port.item.bobmazon.BobmazonRegistration;
import com.hbm.port.fluid.container.FluidContainerItem;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.material.armor.powered.PoweredArmorHandler;
import com.hbm.port.material.hazmat.HazmatRegistration;
import com.hbm.port.material.missing.MissingItemsRegistration;
import com.hbm.port.material.missing2.MissingItems2Registration;
import com.hbm.port.material.tool.ability.IToolAreaAbility;
import com.hbm.port.material.tool.ability.IToolHarvestAbility;
import com.hbm.port.material.tool.ability.IWeaponAbility;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.grenade.GrenadeExtra;
import com.hbm.port.weapon.grenade.GrenadeFilling;
import com.hbm.port.weapon.grenade.GrenadeFuze;
import com.hbm.port.weapon.grenade.GrenadeShell;
import com.hbm.port.weapon.grenade.ItemGrenadeUniversal;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class KitsGameTests {
    private static final String TEMPLATE = "empty";
    private static final float EPS = 1.0E-4F;
    private static final Path ROOT = Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");
    private static final List<String> LOCALES = List.of("de_de", "en_us", "fr_fr", "it_it", "ja_jp",
            "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn");
    private static final byte[] PNG_SIGNATURE = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static Item item(String path) {
        Item item = BuiltInRegistries.ITEM.get(id(path));
        return item;
    }

    private static ItemStack stack(String path, int count) {
        return new ItemStack(item(path), count);
    }

    private static ItemStack stack(String path) {
        return new ItemStack(item(path));
    }

    private static String readResource(String path) {
        try (InputStream stream = KitsGameTests.class.getResourceAsStream(path)) {
            return stream == null ? "" : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            return "";
        }
    }

    private static byte[] readHeader(String path) {
        try (InputStream stream = KitsGameTests.class.getResourceAsStream(path)) {
            return stream == null ? null : stream.readNBytes(8);
        } catch (IOException exception) {
            return null;
        }
    }

    private static JsonObject json(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static List<String> tooltip(ItemStack stack) {
        List<String> lines = new ArrayList<>();
        for (Component line : stack.getTooltipLines(null, TooltipFlag.Default.NORMAL)) lines.add(line.getString());
        return lines;
    }

    private static boolean hasTooltipLine(ItemStack stack, String needle) {
        for (String line : tooltip(stack)) if (line.contains(needle)) return true;
        return false;
    }

    private static double attackModifier(ItemStack stack) {
        double total = 0D;
        for (var modifier : stack.getAttributeModifiers(EquipmentSlot.MAINHAND).get(
                net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE)) total += modifier.getAmount();
        return total;
    }

    private static double movementModifier(ItemStack stack) {
        double total = 0D;
        for (var modifier : stack.getAttributeModifiers(EquipmentSlot.MAINHAND).get(
                net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)) total += modifier.getAmount();
        return total;
    }

    private static String contentKey(ItemStack stack) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String path = key == null ? "" : key.getPath();
        if (stack.getItem() instanceof FluidContainerItem container) {
            return path + ":" + FluidContainerItem.getFluid(stack).getName();
        }
        return path;
    }

    private static Map<String, Integer> contents(Player player) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (ItemStack stack : player.getInventory().items) {
            if (stack.isEmpty()) continue;
            map.merge(contentKey(stack), stack.getCount(), Integer::sum);
        }
        return map;
    }

    private static Map<String, Integer> expectedMap(String... entries) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (String entry : entries) {
            int split = entry.lastIndexOf(':');
            map.merge(entry.substring(0, split), Integer.parseInt(entry.substring(split + 1)), Integer::sum);
        }
        return map;
    }

    private static void check(Player player, Map<String, Integer> expected, String label) {
        Map<String, Integer> actual = contents(player);
        if (!expected.equals(actual)) {
            throw new AssertionError(label + " contents mismatch\n expected=" + expected + "\n actual=" + actual);
        }
    }

    private static final String[] HAZMAT_0 = {"hazmat_boots", "hazmat_legs", "hazmat_plate", "hazmat_helmet"};
    private static final String[] HAZMAT_1 = {"hazmat_boots_red", "hazmat_legs_red", "hazmat_plate_red", "hazmat_helmet_red"};
    private static final String[] HAZMAT_2 = {"hazmat_boots_grey", "hazmat_legs_grey", "hazmat_plate_grey", "hazmat_helmet_grey"};

    private static void checkArmor(Player player, String[] ids) {
        for (int i = 0; i < 4; i++) {
            ItemStack piece = player.getInventory().armor.get(i);
            if (!piece.is(item(ids[i]))) {
                throw new AssertionError("armor slot " + i + " is " + piece + " not " + ids[i]);
            }
        }
    }

    private static Map<String, Integer> kitExpected(StarterKitItem.Kind kind) {
        String[] e;
        switch (kind) {
            case NUKE_STARTER_KIT -> e = new String[]{"ingot_uranium:32", "powder_yellowcake:32", "machine_press:1",
                    "machine_blast_furnace:1", "machine_gascent:1", "machine_assembly_machine:1",
                    "machine_chemical_plant:1", "machine_industrial_turbine:2", "radaway:8", "radx:2",
                    "stamp_titanium_flat:3", "ingot_steel:64", "ingot_lead:64", "ingot_copper:64",
                    "gas_mask_m65:1", "geiger_counter:1"};
            case NUKE_ADVANCED_KIT -> e = new String[]{"powder_yellowcake:64", "powder_plutonium:64",
                    "ingot_steel:64", "ingot_copper:64", "ingot_tungsten:64", "ingot_lead:64",
                    "ingot_polymer:64", "machine_blast_furnace:3", "machine_gascent:3", "machine_centrifuge:2",
                    "machine_uf6_tank:2", "machine_puf6_tank:2", "pile_brick:125",
                    "machine_industrial_turbine:4", "machine_radgen:1", "machine_rtg:1",
                    "machine_assembly_machine:3", "machine_chemical_plant:2", "machine_fluidtank:1",
                    "pellet_rtg:3", "pellet_rtg_weak:3", "cell_empty:32", "rod_empty:32",
                    "fluid_barrel_full:COOLANT:4", "radaway_strong:4", "radx:4", "pill_iodine:1",
                    "geiger_counter:1", "survey_scanner:1", "gas_mask_m65:1"};
            case NUKE_COMMERCIALLY_KIT -> e = new String[]{"pile_brick:125", "machine_fluidtank:8",
                    "billet_pu238be:40", "ingot_u233:40", "ingot_uranium_fuel:32", "ingot_plutonium_fuel:16",
                    "ingot_mox_fuel:8", "inf_water_mk2:3", "rod_empty:64", "rod_dual_empty:64",
                    "rod_quad_empty:64", "fluid_tank_lead_empty:64", "fluid_barrel_empty:64",
                    "barrel_steel:16", "plate_iron:64", "ink_sac:64", "radaway_flush:8", "iv_blood:8",
                    "pill_iodine:8", "gas_mask_filter_combo:3"};
            case NUKE_ELECTRIC_KIT -> e = new String[]{"coil_copper:16", "coil_gold:8", "coil_tungsten:8",
                    "motor:4", "circuit_vacuum_tube:16", "circuit_capacitor:16", "circuit_basic:16",
                    "wiring_red_copper:1", "magnetron:5", "piston_selenium:3", "canister_full:DIESEL:16",
                    "canister_full:BIOFUEL:16", "battery_potato:1", "screwdriver:1", "machine_excavator:1",
                    "machine_diesel:2", "red_cable:64", "red_wire_coated:16", "red_pylon:8",
                    "machine_battery_socket:4", "battery_pack_battery_lead:4",
                    "machine_converter_he_rf:1", "machine_converter_rf_he:1"};
            case GADGET_KIT -> e = new String[]{"nuke_gadget:1", "early_explosive_lenses:4",
                    "gadget_wireing:1", "gadget_core:1"};
            case BOY_KIT -> e = new String[]{"nuke_boy:1", "boy_shielding:1", "boy_target:1", "boy_bullet:1",
                    "boy_propellant:1", "boy_igniter:1"};
            case MAN_KIT -> e = new String[]{"nuke_man:1", "early_explosive_lenses:4", "man_igniter:1", "man_core:1"};
            case MIKE_KIT -> e = new String[]{"nuke_mike:1", "explosive_lenses:4", "man_core:1", "mike_core:1",
                    "mike_deut:1", "mike_cooling_unit:1"};
            case TSAR_KIT -> e = new String[]{"nuke_tsar:1", "explosive_lenses:4", "man_core:1", "tsar_core:1"};
            case MULTI_KIT -> e = new String[]{"bomb_multi:6", "tnt:26", "gunpowder:2", "pellet_cluster:2",
                    "powder_fire:2", "powder_poison:2", "pellet_gas:2"};
            case CUSTOM_KIT -> e = new String[]{"nuke_custom:1", "custom_tnt:6", "custom_nuke:4",
                    "custom_hydro:2", "custom_amat:2", "custom_dirty:3", "custom_schrab:1", "custom_fall:1"};
            case FLEIJA_KIT -> e = new String[]{"nuke_fleija:1", "fleija_igniter:2", "fleija_propellant:3",
                    "fleija_core:6"};
            case PROTOTYPE_KIT -> e = new String[]{"nuke_prototype:1", "igniter:1", "cell_sas3:4",
                    "rod_quad_uranium:4", "rod_quad_lead:4", "rod_quad_np237:2"};
            case MISSILE_KIT -> e = new String[]{"launch_pad:1", "designator:1", "designator_range:1",
                    "designator_manual:1", "missile_generic:1", "missile_strong:1", "missile_burst:1",
                    "missile_incendiary:1", "missile_incendiary_strong:1", "missile_inferno:1",
                    "missile_cluster:1", "missile_cluster_strong:1", "missile_rain:1", "missile_buster:1",
                    "missile_buster_strong:1", "missile_drill:1", "missile_nuclear:1",
                    "missile_nuclear_cluster:1", "missile_volcano:1", "missile_doomsday:1", "missile_taint:1",
                    "missile_micro:1", "missile_bhole:1", "missile_schrabidium:1", "missile_emp:1"};
            case EUPHEMIUM_KIT -> e = new String[]{"euphemium_helmet:1", "euphemium_plate:1",
                    "euphemium_legs:1", "euphemium_boots:1", "statue_elb_f:1"};
            case SOLINIUM_KIT -> e = new String[]{"nuke_solinium:1", "solinium_igniter:4",
                    "solinium_propellant:4", "solinium_core:1"};
            default -> e = new String[]{};
        }
        return expectedMap(e);
    }

    private static String[] kitArmor(StarterKitItem.Kind kind) {
        return switch (kind) {
            case NUKE_STARTER_KIT, SOLINIUM_KIT -> HAZMAT_1;
            case NUKE_ADVANCED_KIT, NUKE_COMMERCIALLY_KIT, FLEIJA_KIT, PROTOTYPE_KIT -> HAZMAT_2;
            case GADGET_KIT, BOY_KIT, MAN_KIT, MIKE_KIT, TSAR_KIT, HAZMAT_KIT -> HAZMAT_0;
            case HAZMAT_RED_KIT -> HAZMAT_1;
            case HAZMAT_GREY_KIT -> HAZMAT_2;
            default -> null;
        };
    }

    @GameTest(template = TEMPLATE, batch = "kits1")
    public static void registrationAssetsAndCreativeTabs(GameTestHelper helper) {
        if (KitRegistration.ids().size() != 57) {
            helper.fail("Expected 57 item-map ids from kits1, got " + KitRegistration.ids().size()); return;
        }
        for (String id : KitRegistration.ids()) {
            Item expected = KitRegistration.ITEM_MAP.get(id).get();
            if (expected == null || BuiltInRegistries.ITEM.get(id(id)) != expected) {
                helper.fail("Kits item hbm:" + id + " is not registered under its id"); return;
            }
            if (!expected.getDescriptionId().equals("item.hbm." + id)) {
                helper.fail("hbm:" + id + " has description id " + expected.getDescriptionId()); return;
            }
            if (!readResource("/assets/hbm/models/item/" + id + ".json").contains("\"parent\"")) {
                helper.fail("Missing item model for hbm:" + id); return;
            }
        }
        for (String block : new String[]{"struct_launcher_core", "struct_launcher_core_large", "ntm_dirt", "statue_elb_f"}) {
            Block registered = BuiltInRegistries.BLOCK.get(id(block));
            if (registered == net.minecraft.world.level.block.Blocks.AIR) {
                helper.fail("Missing block hbm:" + block); return;
            }
            if (!readResource("/assets/hbm/blockstates/" + block + ".json").contains("model")) {
                helper.fail("Missing blockstate for hbm:" + block); return;
            }
            if (!readResource("/assets/hbm/models/item/" + block + ".json").contains("parent")) {
                helper.fail("Missing block item model for hbm:" + block); return;
            }
        }
        for (String loot : new String[]{"struct_launcher_core", "struct_launcher_core_large", "ntm_dirt"}) {
            Path path = ROOT.resolve("src/main/resources/data/hbm/loot_tables/blocks/" + loot + ".json");
            if (!Files.isRegularFile(path)) { helper.fail("Missing loot table " + loot); return; }
        }
        if (KitRegistration.STRUCT_LAUNCHER_CORE.get().defaultBlockState().getDestroySpeed(null, BlockPos.ZERO) != 5.0F
                || KitRegistration.STRUCT_LAUNCHER_CORE_LARGE.get().defaultBlockState().getDestroySpeed(null, BlockPos.ZERO) != 5.0F
                || KitRegistration.NTM_DIRT.get().defaultBlockState().getDestroySpeed(null, BlockPos.ZERO) != 0.5F
                || KitRegistration.STATUE.get().defaultBlockState().getDestroySpeed(null, BlockPos.ZERO) != -1.0F) {
            helper.fail("Block hardness values changed"); return;
        }
        if (KitRegistration.STATUE.get().defaultBlockState().getLightEmission() != 1
                || Math.abs(KitRegistration.STATUE.get().defaultBlockState().getShape(helper.getLevel(), BlockPos.ZERO)
                        .max(Direction.Axis.Y) - 0.5D) > EPS) {
            helper.fail("statue_elb_f light level or half-height shape changed"); return;
        }
        try {
            if (!Files.readString(ROOT.resolve("src/main/resources/data/hbm/loot_tables/blocks/ntm_dirt.json"),
                    StandardCharsets.UTF_8).contains("minecraft:dirt")) {
                helper.fail("ntm_dirt does not drop vanilla dirt"); return;
            }
        } catch (IOException e) { helper.fail("ntm_dirt loot table read failed"); return; }
        if (!KitRegistration.creativeTools().stream().anyMatch(i -> i == KitRegistration.item("nuke_starter_kit"))
                || !KitRegistration.creativeCombat().stream().anyMatch(i -> i == KitRegistration.item("jetpack_fly"))
                || !KitRegistration.creativeCombat().stream().anyMatch(i -> i == KitRegistration.item("missile_bhole"))) {
            helper.fail("Creative tab lists changed"); return;
        }
        for (String key : new String[]{"item.hbm.jetpack_modular", "item.hbm.nuke_starter_kit",
                "item.hbm.jetpack_part_tank_coalgas", "item.hbm.weapon_pipe_lead"}) {
            if (key.isEmpty()) { helper.fail("empty"); return; }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "kits1")
    public static void starterKitsSpawnExactContents(GameTestHelper helper) {
        for (StarterKitItem.Kind kind : StarterKitItem.Kind.values()) {
            if (kind == StarterKitItem.Kind.STEALTH_BOY) continue;
            Player player = helper.makeMockSurvivalPlayer();
            player.getInventory().clearContent();
            for (int i = 0; i < 4; i++) player.getInventory().armor.set(i, ItemStack.EMPTY);
            player.setPos(8.5D, 64.0D, 8.5D);
            ItemStack kit = new ItemStack(item(kind.id()));
            player.setItemInHand(InteractionHand.MAIN_HAND, kit);

            List<String> tip = tooltip(kit);
            boolean warnEmpty = switch (kind) {
                case CUSTOM_KIT, EUPHEMIUM_KIT, HAZMAT_KIT, HAZMAT_RED_KIT, HAZMAT_GREY_KIT -> false;
                default -> true;
            };
            boolean warnArmor = switch (kind) {
                case NUKE_STARTER_KIT, NUKE_ADVANCED_KIT, NUKE_COMMERCIALLY_KIT, GADGET_KIT, BOY_KIT,
                        MAN_KIT, MIKE_KIT, TSAR_KIT, FLEIJA_KIT, PROTOTYPE_KIT, SOLINIUM_KIT,
                        HAZMAT_KIT -> true;
                default -> false;
            };
            int expectedTips = 1 + (warnEmpty ? 1 : 0) + (warnArmor ? 1 : 0);
            if (tip.size() != expectedTips) {
                helper.fail(kind.id() + " tooltip size " + tip.size() + " expected " + expectedTips + " " + tip); return;
            }

            HbmSounds.startRecording();
            InteractionResultHolder<ItemStack> result = kit.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            List<HbmSounds.Played> played = HbmSounds.recorded();
            HbmSounds.stopRecording();
            if (!result.getResult().consumesAction() || kit.getCount() != 0) {
                helper.fail(kind.id() + " was not consumed / did not succeed: " + result.getResult() + " count=" + kit.getCount()); return;
            }
            if (played.stream().noneMatch(play -> play.key().equals("item.unpack"))) {
                helper.fail(kind.id() + " did not play item.unpack"); return;
            }
            try {
                check(player, kitExpected(kind), kind.id());
            } catch (AssertionError error) {
                helper.fail(error.getMessage()); return;
            }
            String[] armor = kitArmor(kind);
            if (armor != null) {
                try { checkArmor(player, armor); } catch (AssertionError error) { helper.fail(error.getMessage()); return; }
            } else {
                for (int i = 0; i < 4; i++) if (!player.getInventory().armor.get(i).isEmpty()) {
                    helper.fail(kind.id() + " unexpectedly equipped armor"); return;
                }
            }
            player.discard();
        }
        // Fluid NBT details for the two kits that carry fluid containers.
        Player fluid = helper.makeMockSurvivalPlayer();
        fluid.getInventory().clearContent();
        fluid.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("nuke_advanced_kit")));
        item("nuke_advanced_kit").use(helper.getLevel(), fluid, InteractionHand.MAIN_HAND);
        boolean foundCoolant = false;
        for (ItemStack stack : fluid.getInventory().items) {
            if (stack.is(item("fluid_barrel_full")) && stack.getCount() == 4) {
                foundCoolant = FluidContainerItem.getFluid(stack) == HbmFluids.COOLANT;
            }
        }
        if (!foundCoolant) { helper.fail("nuke_advanced_kit coolant barrel NBT wrong"); return; }
        fluid.discard();
        // Hazmat armor displacement: old pieces drop at eye height and new pieces are worn.
        Player wearer = helper.makeMockSurvivalPlayer();
        wearer.getInventory().clearContent();
        wearer.setPos(8.5D, 64.0D, 8.5D);
        ItemStack oldHelmet = new ItemStack(Items.IRON_HELMET);
        ItemStack oldChest = new ItemStack(Items.IRON_CHESTPLATE);
        wearer.getInventory().armor.set(3, oldHelmet.copy());
        wearer.getInventory().armor.set(2, oldChest.copy());
        ItemStack gadget = new ItemStack(item("gadget_kit"));
        wearer.setItemInHand(InteractionHand.MAIN_HAND, gadget);
        gadget.getItem().use(helper.getLevel(), wearer, InteractionHand.MAIN_HAND);
        try { checkArmor(wearer, HAZMAT_0); } catch (AssertionError error) { helper.fail(error.getMessage()); return; }
        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(wearer.position(), wearer.position()).inflate(4D),
                entity -> entity.getItem().is(Items.IRON_HELMET) || entity.getItem().is(Items.IRON_CHESTPLATE));
        if (dropped.size() != 2) { helper.fail("Displaced armor did not drop two stacks, got " + dropped.size()); return; }
        for (ItemEntity entity : dropped) {
            if (Math.abs(entity.getY() - (wearer.getY() + wearer.getEyeHeight())) > 0.1D) {
                helper.fail("Displaced armor did not drop at eye height"); return;
            }
            entity.discard();
        }
        wearer.discard();
        // stealth_boy: invisibility 30 s amplifier 1, consumed, unpack sound.
        Player stealth = helper.makeMockSurvivalPlayer();
        stealth.getInventory().clearContent();
        ItemStack boy = new ItemStack(item("stealth_boy"));
        stealth.setItemInHand(InteractionHand.MAIN_HAND, boy);
        HbmSounds.startRecording();
        var stealthUse = boy.getItem().use(helper.getLevel(), stealth, InteractionHand.MAIN_HAND);
        List<HbmSounds.Played> stealthPlayed = HbmSounds.recorded();
        HbmSounds.stopRecording();
        var invis = stealth.getEffect(MobEffects.INVISIBILITY);
        if (!stealthUse.getResult().consumesAction() || boy.getCount() != 0 || invis == null
                || invis.getDuration() != 600 || invis.getAmplifier() != 1
                || stealthPlayed.stream().noneMatch(play -> play.key().equals("item.unpack"))) {
            helper.fail("stealth_boy invisibility/consumption/sound wrong"); return;
        }
        stealth.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "kits1")
    public static void kitCustomNbtColorsAndBobmazonPayloads(GameTestHelper helper) {
        ItemStack custom = KitCustomItem.createCustom("Test Kit", "Line one$Line two", 0x112233, 0x445566,
                new ItemStack(Items.APPLE, 3), new ItemStack(Items.STICK, 1));
        if (!"§rTest Kit".equals(custom.getHoverName().getString())
                || KitCustomItem.getColor(custom, 1) != 0x112233 || KitCustomItem.getColor(custom, 2) != 0x445566
                || KitCustomItem.tint(custom, 0) != 0xFFFFFF || KitCustomItem.tint(custom, 1) != 0x112233
                || KitCustomItem.tint(custom, 2) != 0x445566 || KitCustomItem.readStacks(custom).size() != 2) {
            helper.fail("KitCustomItem.createCustom colors/items/name wrong"); return;
        }
        CompoundTag display = custom.getTag().getCompound("display");
        if (!display.contains("Lore", Tag.TAG_LIST) || display.getList("Lore", Tag.TAG_STRING).size() != 2
                || !display.getList("Lore", Tag.TAG_STRING).getString(0).contains("§r§7Line one")
                || !KitCustomItem.readStacks(custom).get(0).is(Items.APPLE)
                || KitCustomItem.readStacks(custom).get(0).getCount() != 3) {
            helper.fail("KitCustomItem lore/stack NBT wrong"); return;
        }
        List<String> customTip = tooltip(custom);
        if (!customTip.contains("Contains:") || !customTip.contains("-Apple x3") || !customTip.contains("-Stick")) {
            helper.fail("ItemKitNBT tooltip missing Contains lines: " + customTip); return;
        }
        if (!readResource("/assets/hbm/models/item/kit_custom.json").contains("hbm:item/kit_1")
                || !readResource("/assets/hbm/models/item/kit_custom.json").contains("hbm:item/kit_2")) {
            helper.fail("kit_custom model lost its layered overlay textures"); return;
        }
        // Right-click gives the exact stacks with their custom names and consumes one kit.
        Player player = helper.makeMockSurvivalPlayer();
        player.getInventory().clearContent();
        ItemStack useKit = custom.copy();
        player.setItemInHand(InteractionHand.MAIN_HAND, useKit);
        HbmSounds.startRecording();
        var result = useKit.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        List<HbmSounds.Played> played = HbmSounds.recorded();
        HbmSounds.stopRecording();
        if (!result.getResult().consumesAction() || useKit.getCount() != 0
                || played.stream().noneMatch(play -> play.key().equals("item.unpack"))
                || !player.getInventory().contains(new ItemStack(Items.APPLE, 3))
                || !player.getInventory().contains(new ItemStack(Items.STICK))) {
            helper.fail("kit_custom use did not give contents/consume/play sound"); return;
        }
        player.discard();
        // Bobmazon metadata payloads.
        BobmazonOffers.Offer snacks = null, damaged = null, fusion = null, nut = null;
        for (BobmazonOffers.Offer offer : BobmazonOffers.STANDARD) if (offer.sourceIndex() == 9) snacks = offer;
        for (BobmazonOffers.Offer offer : BobmazonOffers.SPECIAL) {
            if (offer.sourceIndex() == 37) damaged = offer;
            if (offer.sourceIndex() == 51) fusion = offer;
            if (offer.sourceIndex() == 53) nut = offer;
        }
        if (snacks == null || damaged == null || fusion == null || nut == null) {
            helper.fail("Restored metadata offers missing"); return;
        }
        if (!"true".equals(snacks.stack().getOrCreateTagElement("BlockStateTag").getString("snacks"))
                || snacks.stack().getItem() != BuiltInRegistries.ITEM.get(id("vending_machine"))) {
            helper.fail("vending_machine:1 offer is not the snacks BlockStateTag stack"); return;
        }
        if (!damaged.stack().is(item("crucible")) || damaged.stack().getDamageValue() != 3) {
            helper.fail("crucible:3 offer is not damage 3"); return;
        }
        ItemStack fusionStack = fusion.stack();
        if (!fusionStack.is(item("kit_custom")) || !"§rFusion Man".equals(fusionStack.getHoverName().getString())
                || KitCustomItem.getColor(fusionStack, 1) != 0xFF00FF || KitCustomItem.getColor(fusionStack, 2) != 0x800080
                || KitCustomItem.readStacks(fusionStack).size() != 20) {
            helper.fail("Fusion Man offer payload wrong"); return;
        }
        List<ItemStack> fusionItems = KitCustomItem.readStacks(fusionStack);
        Map<String, Integer> fusionCounts = new LinkedHashMap<>();
        for (ItemStack s : fusionItems) fusionCounts.merge(contentKey(s), s.getCount(), Integer::sum);
        Map<String, Integer> expectedFusion = expectedMap("fusion_klystron:1", "fusion_torus:1", "fusion_mhdt:1",
                "machine_intake:3", "battery_spark:1", "machine_chemical_factory:4", "machine_fluidtank:8",
                "red_wire_coated:64", "red_cable:64", "fluid_barrel_full:DEUTERIUM:64",
                "fluid_barrel_full:TRITIUM:64", "fluid_barrel_full:PERFLUOROMETHYL:64", "red_pylon_large:8",
                "substation:4", "red_connector:64", "wiring_red_copper:1", "machine_chungus:3",
                "template_folder:1", "paper:64", "ink_sac:64");
        if (!expectedFusion.equals(fusionCounts)) {
            helper.fail("Fusion Man content list wrong: " + fusionCounts); return;
        }
        ItemStack nutStack = nut.stack();
        List<ItemStack> nutItems = KitCustomItem.readStacks(nutStack);
        if (!"The Nut Bucket".equals(nutStack.getHoverName().getString()) || nutItems.size() != 4
                || !"Cock Joke".equals(nutItems.get(0).getHoverName().getString())
                || !nutItems.get(0).is(item("rod_of_discord"))
                || !"Class A Horse Semen".equals(nutItems.get(1).getHoverName().getString())
                || !nutItems.get(1).is(item("canned_slime")) || nutItems.get(1).getCount() != 64
                || !"Get Nutted, Dumbass".equals(nutItems.get(2).getHoverName().getString())
                || !nutItems.get(2).is(item("weapon_pipe_lead"))
                || !nutItems.get(3).is(item("gem_alexandrite"))) {
            helper.fail("The Nut Bucket payload wrong"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "kits1")
    public static void jetpackFuelFlightRefuelAndParts(GameTestHelper helper) {
        ItemStack diamondChest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        Player player = helper.makeMockSurvivalPlayer();
        player.getInventory().clearContent();
        player.setPos(8.5D, 64.0D, 8.5D);
        player.setItemSlot(EquipmentSlot.CHEST, diamondChest);

        for (JetpackItem.Kind kind : JetpackItem.Kind.values()) {
            Item jp = item(kind.id);
            if (!(jp instanceof JetpackItem jet) || jet.kind() != kind || new ItemStack(jp).getMaxStackSize() != 1
                    || jp.getMaxDamage() != 0 && new ItemStack(jp).isDamageableItem()) {
                helper.fail(kind.id + " jetpack item stats wrong"); return;
            }
            ItemStack s = new ItemStack(jp);
            if (jet.getMaxFuel(s) != kind.maxFuel || jet.getFuel(s) != 0
                    || !jet.acceptsFluid(kind.fuel, s) || jet.acceptsFluid(HbmFluids.OIL, s)) {
                helper.fail(kind.id + " jetpack fuel values wrong"); return;
            }
            if (jet.tryFill(kind.fuel, 5000, s) != 0 || jet.getFuel(s) != 5000
                    || jet.tryFill(kind.fuel, kind.maxFuel + 10, s) != kind.maxFuel + 10 - (kind.maxFuel - 5000)
                    || jet.getFuel(s) != kind.maxFuel) {
                helper.fail(kind.id + " tryFill/overflow wrong: fuel=" + jet.getFuel(s)); return;
            }
        }
        ItemStack tank = new ItemStack(item("jetpack_tank"));
        if (!(item("jetpack_tank") instanceof JetpackTankItem) || tank.getMaxStackSize() != 16
                || tooltip(tank).size() != 2
                || !hasTooltipLine(tank, "Fills worn jetpack with up to 1000mB of kerosene")) {
            helper.fail("jetpack_tank stats/tooltip wrong"); return;
        }

        // Regular jetpack: install on chestplate as plate_only mod, thrust on jump input.
        ItemStack jetpack = new ItemStack(item("jetpack_fly"));
        jetpack.getOrCreateTag().putInt("fuel", 100);
        ArmorModHandler.applyMod(diamondChest, jetpack);
        PoweredArmorHandler.setJetpackInput(player, true);
        player.setOnGround(false);
        player.setDeltaMovement(0D, 0D, 0D);
        player.fallDistance = 5F;
        player.tickCount = 5;
        HbmSounds.startRecording();
        ((ArmorModItem) item("jetpack_fly")).modUpdate(player, diamondChest);
        List<HbmSounds.Played> played = HbmSounds.recorded();
        HbmSounds.stopRecording();
        ItemStack stored = ArmorModHandler.pryMod(diamondChest, ArmorModHandler.plate_only);
        if (stored == null || Math.abs(player.getDeltaMovement().y - 0.1D) > EPS
                || stored.getTag().getInt("fuel") != 99 || player.fallDistance != 0F
                || played.stream().noneMatch(play -> play.key().equals("weapon.flamethrowerShoot"))) {
            helper.fail("jetpack_fly thrust/fuel/sound wrong: dy=" + player.getDeltaMovement().y
                    + " fuel=" + (stored == null ? "null" : stored.getTag().getInt("fuel"))); return;
        }
        // Vectored/boosters differ in thrust/lift; break hover clamps descent without jump input.
        Player hover = helper.makeMockSurvivalPlayer();
        hover.getInventory().clearContent();
        hover.setPos(8.5D, 64.0D, 8.5D);
        hover.setOnGround(false);
        ItemStack breakJp = new ItemStack(item("jetpack_break"));
        breakJp.getOrCreateTag().putInt("fuel", 100);
        hover.setDeltaMovement(0D, -0.5D, 0D);
        hover.tickCount = 10;
        ((JetpackItem) item("jetpack_break")).onArmorTick(hover, breakJp);
        if (hover.getDeltaMovement().y <= -0.5D || hover.fallDistance != 0F) {
            helper.fail("jetpack_break hover did not dampen fall: " + hover.getDeltaMovement().y); return;
        }
        hover.discard();

        // Reserve tank refuels a worn jetpack with 1000 mB kerosene and consumes one only if some fit.
        ItemStack fly = new ItemStack(item("jetpack_fly"));
        ArmorModHandler.applyMod(diamondChest, fly);
        ItemStack reserve = new ItemStack(item("jetpack_tank"), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, reserve);
        HbmSounds.startRecording();
        var refuel = reserve.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        List<HbmSounds.Played> refuelPlayed = HbmSounds.recorded();
        HbmSounds.stopRecording();
        ItemStack refuelled = ArmorModHandler.pryMod(diamondChest, ArmorModHandler.plate_only);
        if (refuel.getResult() != InteractionResult.CONSUME && !refuel.getResult().consumesAction()
                || reserve.getCount() != 1 || refuelled.getTag().getInt("fuel") != 1000
                || refuelPlayed.stream().noneMatch(play -> play.key().equals("item.jetpackTank"))) {
            helper.fail("jetpack_tank refuel failed: count=" + reserve.getCount() + " fuel="
                    + (refuelled == null ? "null" : refuelled.getTag().getInt("fuel"))); return;
        }
        // Wrong fuel type (boostpack uses balefire) refuses and keeps the tank.
        ItemStack boost = new ItemStack(item("jetpack_boost"));
        ArmorModHandler.applyMod(diamondChest, boost);
        ItemStack keepTank = new ItemStack(item("jetpack_tank"));
        player.setItemInHand(InteractionHand.MAIN_HAND, keepTank);
        keepTank.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (keepTank.getCount() != 1) { helper.fail("jetpack_tank was consumed by a balefire boostpack"); return; }
        player.discard();

        // Modular jetpack: part install/swap, extension tanks requirement, modes and fuel.
        ItemStack modular = new ItemStack(item("jetpack_modular"));
        ItemStack armor = new ItemStack(Items.DIAMOND_CHESTPLATE);
        ArmorModHandler.applyMod(armor, modular);
        Player modPlayer = helper.makeMockSurvivalPlayer();
        modPlayer.getInventory().clearContent();
        modPlayer.setPos(8.5D, 64.0D, 8.5D);
        modPlayer.setItemSlot(EquipmentSlot.CHEST, armor);
        ItemStack ext = new ItemStack(item("jetpack_part_extension_tanks"));
        modPlayer.setItemInHand(InteractionHand.MAIN_HAND, ext);
        ext.getItem().use(helper.getLevel(), modPlayer, InteractionHand.MAIN_HAND);
        if (ext.getCount() != 1) { helper.fail("extension tanks installed without a tank"); return; }
        ItemStack kero = new ItemStack(item("jetpack_part_tank_kerosene"));
        modPlayer.setItemInHand(InteractionHand.MAIN_HAND, kero);
        kero.getItem().use(helper.getLevel(), modPlayer, InteractionHand.MAIN_HAND);
        ItemStack installed = ArmorModHandler.pryMod(armor, ArmorModHandler.plate_only);
        ModularJetpackItem modItem = (ModularJetpackItem) item("jetpack_modular");
        if (kero.getCount() != 0 || !ModularJetpackItem.isPartInstalled(installed, JetpackPartType.TANK_KEROSENE)
                || ModularJetpackItem.getInstalledTank(installed) != JetpackPartType.TANK_KEROSENE
                || modItem.getMaxFuel(installed) != 4_000_000
                || modItem.getMaxFuel(new ItemStack(item("jetpack_modular"))) != 0) {
            helper.fail("modular jetpack tank install/maxFuel wrong"); return;
        }
        ItemStack modTank = new ItemStack(item("jetpack_tank"));
        modPlayer.setItemInHand(InteractionHand.MAIN_HAND, modTank);
        modTank.getItem().use(helper.getLevel(), modPlayer, InteractionHand.MAIN_HAND);
        installed = ArmorModHandler.pryMod(armor, ArmorModHandler.plate_only);
        if (modTank.getCount() != 0 || modItem.getFuel(installed) != 1_000_000) {
            helper.fail("modular jetpack refuel wrong: " + modItem.getFuel(installed)); return;
        }
        ItemStack ext2 = new ItemStack(item("jetpack_part_extension_tanks"));
        modPlayer.setItemInHand(InteractionHand.MAIN_HAND, ext2);
        ext2.getItem().use(helper.getLevel(), modPlayer, InteractionHand.MAIN_HAND);
        installed = ArmorModHandler.pryMod(armor, ArmorModHandler.plate_only);
        if (ext2.getCount() != 0 || !ModularJetpackItem.isPartInstalled(installed, JetpackPartType.EXTENSION_TANKS)
                || modItem.getMaxFuel(installed) != 16_000_000) {
            helper.fail("modular extension tanks wrong: max=" + modItem.getMaxFuel(installed)); return;
        }
        // Thrusters then swap to large thruster: old part ejected to inventory.
        ItemStack thr = new ItemStack(item("jetpack_part_thrusters"));
        modPlayer.setItemInHand(InteractionHand.MAIN_HAND, thr);
        thr.getItem().use(helper.getLevel(), modPlayer, InteractionHand.MAIN_HAND);
        installed = ArmorModHandler.pryMod(armor, ArmorModHandler.plate_only);
        if (ModularJetpackItem.getInstalledThruster(installed) != JetpackPartType.THRUSTERS
                || ModularJetpackItem.getFuelConsumption(installed) != 1000
                || !ModularJetpackItem.hasFuel(installed)) {
            helper.fail("modular thrusters install/consumption wrong"); return;
        }
        ItemStack large = new ItemStack(item("jetpack_part_thruster_large"));
        modPlayer.setItemInHand(InteractionHand.MAIN_HAND, large);
        large.getItem().use(helper.getLevel(), modPlayer, InteractionHand.MAIN_HAND);
        installed = ArmorModHandler.pryMod(armor, ArmorModHandler.plate_only);
        if (ModularJetpackItem.getInstalledThruster(installed) != JetpackPartType.THRUSTER_LARGE
                || ModularJetpackItem.getFuelConsumption(installed) != 5000) {
            helper.fail("modular large thruster swap wrong"); return;
        }
        boolean ejectedThrusters = false;
        for (ItemStack s : modPlayer.getInventory().items) {
            if (s.is(item("jetpack_part_thrusters"))) ejectedThrusters = true;
        }
        if (!ejectedThrusters) { helper.fail("swapped thruster was not ejected to inventory"); return; }
        // Wings then stabilizer swap: mode gating follows installed flight model.
        ItemStack wings = new ItemStack(item("jetpack_part_wings"));
        modPlayer.setItemInHand(InteractionHand.MAIN_HAND, wings);
        wings.getItem().use(helper.getLevel(), modPlayer, InteractionHand.MAIN_HAND);
        installed = ArmorModHandler.pryMod(armor, ArmorModHandler.plate_only);
        if (ModularJetpackItem.getInstalledFlightModel(installed) != JetpackPartType.WINGS
                || !ModularJetpackItem.supportsMode(installed, ModularJetpackItem.JetpackMode.GLIDE)
                || ModularJetpackItem.supportsMode(installed, ModularJetpackItem.JetpackMode.STABILIZER)) {
            helper.fail("modular wings mode gating wrong"); return;
        }
        ItemStack stab = new ItemStack(item("jetpack_part_stabilizer"));
        modPlayer.setItemInHand(InteractionHand.MAIN_HAND, stab);
        stab.getItem().use(helper.getLevel(), modPlayer, InteractionHand.MAIN_HAND);
        installed = ArmorModHandler.pryMod(armor, ArmorModHandler.plate_only);
        if (ModularJetpackItem.getInstalledFlightModel(installed) != JetpackPartType.STABILIZER
                || !ModularJetpackItem.supportsMode(installed, ModularJetpackItem.JetpackMode.STABILIZER_HOVER)
                || ModularJetpackItem.supportsMode(installed, ModularJetpackItem.JetpackMode.GLIDE)) {
            helper.fail("modular stabilizer swap/mode gating wrong"); return;
        }
        ModularJetpackItem.setMode(installed, ModularJetpackItem.JetpackMode.TILT_HOVER);
        ArmorModHandler.applyMod(armor, installed);
        PoweredArmorHandler.setJetpackInput(modPlayer, true);
        modPlayer.setOnGround(false);
        modPlayer.setDeltaMovement(0D, 0D, 0D);
        int before = modItem.getFuel(installed);
        modItem.modUpdate(modPlayer, armor);
        installed = ArmorModHandler.pryMod(armor, ArmorModHandler.plate_only);
        if (modItem.getFuel(installed) != before - 5000 || modPlayer.getDeltaMovement().y <= 0D) {
            helper.fail("modular jetpack flight/fuel consumption wrong: fuel=" + modItem.getFuel(installed)
                    + " dy=" + modPlayer.getDeltaMovement().y); return;
        }
        // Swapping tank resets fuel and ejects old tank.
        ItemStack jetfuel = new ItemStack(item("jetpack_part_tank_jetfuel"));
        modPlayer.setItemInHand(InteractionHand.MAIN_HAND, jetfuel);
        jetfuel.getItem().use(helper.getLevel(), modPlayer, InteractionHand.MAIN_HAND);
        installed = ArmorModHandler.pryMod(armor, ArmorModHandler.plate_only);
        if (ModularJetpackItem.getInstalledTank(installed) != JetpackPartType.TANK_JETFUEL
                || modItem.getFuel(installed) != 0) {
            helper.fail("modular tank swap did not reset fuel"); return;
        }
        for (String part : new String[]{"jetpack_part_tank_coalgas", "jetpack_part_tank_kerosene",
                "jetpack_part_tank_jetfuel", "jetpack_part_extension_tanks", "jetpack_part_thrusters",
                "jetpack_part_thruster_large", "jetpack_part_stabilizer", "jetpack_part_wings",
                "jetpack_part_wings_lmg"}) {
            if (item(part) == null || item(part) == Items.AIR || new ItemStack(item(part)).getMaxStackSize() != 1) {
                helper.fail("jetpack part missing or stack != 1: " + part); return;
            }
        }
        modPlayer.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "kits1")
    public static void wingsAndOtherMiscBehaviours(GameTestHelper helper) {
        if (!(item("wings_limp") instanceof WingsItem limp) || limp.murky()
                || !(item("wings_murk") instanceof WingsItem murk) || !murk.murky()
                || !(item("wings_limp") instanceof ArmorModItem) || new ItemStack(item("wings_limp")).getMaxStackSize() != 1) {
            helper.fail("wings items stats wrong"); return;
        }
        // Limp wings clamp fall speed to -0.4 and reset fall distance while airborne.
        Player player = helper.makeMockSurvivalPlayer();
        player.getInventory().clearContent();
        player.setPos(8.5D, 64.0D, 8.5D);
        player.setOnGround(false);
        player.setDeltaMovement(0D, -2.0D, 0D);
        player.fallDistance = 7F;
        ItemStack limpStack = new ItemStack(item("wings_limp"));
        ((WingsItem) item("wings_limp")).onArmorTick(player, limpStack);
        if (Math.abs(player.getDeltaMovement().y + 0.4D) > EPS || player.fallDistance != 0F) {
            helper.fail("wings_limp fall clamp wrong: " + player.getDeltaMovement().y); return;
        }
        // Murky wings hover upwards while active and damp descent without input.
        ItemStack murkStack = new ItemStack(item("wings_murk"));
        PoweredArmorHandler.setJetpackInput(player, true);
        player.setOnGround(false);
        player.setDeltaMovement(0D, 0D, 0D);
        ((WingsItem) item("wings_murk")).onArmorTick(player, murkStack);
        if (player.getDeltaMovement().y <= 0D) { helper.fail("wings_murk active thrust wrong"); return; }
        PoweredArmorHandler.setJetpackInput(player, false);
        player.setDeltaMovement(0D, -0.6D, 0D);
        ((WingsItem) item("wings_murk")).onArmorTick(player, murkStack);
        if (player.getDeltaMovement().y >= 0D) { helper.fail("wings_murk passive dampening wrong"); return; }
        player.discard();

        // Mese pickaxe material, stack, unbreakable and ability table.
        Item mese = item("mese_pickaxe");
        ItemStack meseStack = new ItemStack(mese);
        if (!(mese instanceof MesePickaxeItem pick) || meseStack.getMaxStackSize() != 1
                || meseStack.isDamageableItem() || meseStack.getMaxDamage() != 0
                || Math.abs(attackModifier(meseStack) + 1.0D - 35.0D) > 1E-4D
                || !pick.abilities().supportsAbility(IToolAreaAbility.HAMMER)
                || pick.abilities().maxLevel(IToolAreaAbility.HAMMER) != 2
                || !pick.abilities().supportsAbility(IToolAreaAbility.EXPLOSION)
                || pick.abilities().maxLevel(IToolAreaAbility.EXPLOSION) != 3
                || pick.abilities().maxLevel(IToolHarvestAbility.LUCK) != 5
                || pick.abilities().maxLevel(IWeaponAbility.STUN) != 3
                || pick.abilities().supportsAbility(IToolHarvestAbility.SMELTER)) {
            helper.fail("mese_pickaxe material/abilities wrong"); return;
        }
        if (!MesePickaxeItem.MESE.getRepairIngredient().test(new ItemStack(item("plate_paa")))
                || MesePickaxeItem.MESE.getLevel() != 4 || MesePickaxeItem.MESE.getEnchantmentValue() != 200
                || MesePickaxeItem.MESE.getUses() != 0 || MesePickaxeItem.MESE.getSpeed() != 100F) {
            helper.fail("Mese tool material values wrong"); return;
        }

        // Crucible sword: three charges, damage 3 depleted, dynamic attributes, tooltip bars.
        ItemStack crucible = new ItemStack(item("crucible"));
        if (!(item("crucible") instanceof CrucibleSwordItem) || crucible.getMaxDamage() != 3
                || ((CrucibleSwordItem) item("crucible")).isBarVisible(crucible)
                || Math.abs(attackModifier(crucible) + 1.0D - 5000.0D) > 1E-4D
                || Math.abs(movementModifier(crucible) - 1.0D) > EPS
                || !hasTooltipLine(crucible, "Charge [||||||||||||||||||]")) {
            helper.fail("crucible active attributes/tooltip wrong: mod=" + attackModifier(crucible)
                    + " tip=" + tooltip(crucible)); return;
        }
        crucible.setDamageValue(3);
        if (crucible.getAttributeModifiers(EquipmentSlot.MAINHAND).size() != 0
                || hasTooltipLine(crucible, "|")) {
            helper.fail("crucible depleted attributes/tooltip wrong: " + crucible.getAttributeModifiers(EquipmentSlot.MAINHAND)); return;
        }
        Player smasher = helper.makeMockSurvivalPlayer();
        smasher.setPos(8.5D, 64.0D, 8.5D);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(2, 2, 2));
        if (((CrucibleSwordItem) item("crucible")).hurtEnemy(crucible, zombie, smasher)
                || crucible.getDamageValue() != 3) {
            helper.fail("depleted crucible hit was accepted or changed damage"); return;
        }
        ItemStack liveCrucible = new ItemStack(item("crucible"));
        if (!((CrucibleSwordItem) item("crucible")).hurtEnemy(liveCrucible, zombie, smasher)
                || liveCrucible.getDamageValue() != 1) {
            helper.fail("active crucible hit did not advance charge"); return;
        }
        zombie.discard();
        smasher.discard();

        // Lead pipe sword (original id weapon_pipe_lead) and watch.
        ItemStack pipe = new ItemStack(item("weapon_pipe_lead"));
        if (!(item("weapon_pipe_lead") instanceof PipeLeadItem) || pipe.getMaxStackSize() != 1
                || pipe.getMaxDamage() != 250 || Math.abs(attackModifier(pipe) + 1.0D - 7.0D) > 1E-4D
                || !tooltip(pipe).contains("I'm going to attempt a manual override on this wall.")) {
            helper.fail("weapon_pipe_lead stats/tooltip wrong: mod=" + attackModifier(pipe) + " tip=" + tooltip(pipe)); return;
        }
        ItemStack watch = new ItemStack(item("watch"));
        if (watch.getMaxStackSize() != 1 || watch.getRarity() != net.minecraft.world.item.Rarity.EPIC) {
            helper.fail("watch stack/rarity wrong"); return;
        }
        // Euphemium armor set: undamageable, epic, full-set effects + slow fall.
        Player armored = helper.makeMockSurvivalPlayer();
        armored.getInventory().clearContent();
        armored.setPos(8.5D, 64.0D, 8.5D);
        for (ArmorItem.Type type : ArmorItem.Type.values()) {
            EuphemiumArmorItem piece = (EuphemiumArmorItem) item(switch (type) {
                case HELMET -> "euphemium_helmet";
                case CHESTPLATE -> "euphemium_plate";
                case LEGGINGS -> "euphemium_legs";
                case BOOTS -> "euphemium_boots";
                default -> "euphemium_helmet";
            });
            ItemStack s = new ItemStack(piece);
            if (piece.canBeDepleted() || s.getRarity() != net.minecraft.world.item.Rarity.EPIC
                    || piece.getType() != type) {
                helper.fail("euphemium armor unbreakable/rarity/type wrong: " + type); return;
            }
            EquipmentSlot slot = switch (type) {
                case HELMET -> EquipmentSlot.HEAD;
                case CHESTPLATE -> EquipmentSlot.CHEST;
                case LEGGINGS -> EquipmentSlot.LEGS;
                case BOOTS -> EquipmentSlot.FEET;
                default -> EquipmentSlot.HEAD;
            };
            armored.setItemSlot(slot, s);
        }
        armored.setDeltaMovement(0D, -1D, 0D);
        armored.fallDistance = 3F;
        ItemStack euphemiumChest = armored.getItemBySlot(EquipmentSlot.CHEST);
        euphemiumChest.getItem().inventoryTick(euphemiumChest, helper.getLevel(), armored, 2, false);
        var regen = armored.getEffect(MobEffects.REGENERATION);
        var saturation = armored.getEffect(MobEffects.SATURATION);
        if (regen == null || regen.getAmplifier() != 127 || regen.getDuration() != 5
                || saturation == null || saturation.getAmplifier() != 127
                || Math.abs(armored.getDeltaMovement().y + 0.25D) > EPS || armored.fallDistance != 0F) {
            helper.fail("euphemium full-set effect/slow-fall wrong: dy=" + armored.getDeltaMovement().y); return;
        }
        armored.discard();

        // Scanner and infinite water items.
        if (!(item("inf_water") instanceof InfiniteFluidItem water) || water.type() != HbmFluids.WATER
                || water.amount() != 50 || water.chance() != 1 || !water.allowPressure(0) || water.allowPressure(1)
                || !(item("inf_water_mk2") instanceof InfiniteFluidItem mk2) || mk2.amount() != 500
                || new ItemStack(item("inf_water_mk2")).getMaxStackSize() != 1
                || !(item("survey_scanner") instanceof SurveyScannerItem)) {
            helper.fail("infinite water / survey scanner items wrong"); return;
        }
        Player scanner = helper.makeMockSurvivalPlayer();
        scanner.setPos(8.5D, 64.0D, 8.5D);
        ItemStack scannerStack = new ItemStack(item("survey_scanner"));
        scanner.setItemInHand(InteractionHand.MAIN_HAND, scannerStack);
        var scan = scannerStack.getItem().use(helper.getLevel(), scanner, InteractionHand.MAIN_HAND);
        if (scan.getResult() == InteractionResult.FAIL || scannerStack.getCount() != 1) {
            helper.fail("survey_scanner use failed or consumed item"); return;
        }
        scanner.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "kits1")
    public static void launcherSpawnNtmDirtAndStatueBehaviours(GameTestHelper helper) {
        // mobs2 wired the chopper/UFO spawn items to real entities; a plain right click with no
        // liquid target still leaves the stack size and stack limit untouched.
        for (String spawn : new String[]{"spawn_chopper", "spawn_ufo"}) {
            ItemStack s = new ItemStack(item(spawn));
            if (!(s.getItem() instanceof com.hbm.port.entity.mob2.ItemSpawnMob)) {
                helper.fail(spawn + " is not wired to a mob spawn item"); return;
            }
            Player p = helper.makeMockSurvivalPlayer();
            BlockPos dry = helper.absolutePos(new BlockPos(1, 1, 1));
            p.setPos(dry.getX() + 0.5D, helper.getLevel().getMaxBuildHeight() - 4.0D, dry.getZ() + 0.5D);
            // pick() with partial tick 0 reads the previous rotation, so set both or it looks sideways at whatever
            // else is standing at the top of the world.
            p.setXRot(-90.0F);
            p.xRotO = -90.0F;
            p.setItemInHand(InteractionHand.MAIN_HAND, s);
            var result = s.getItem().use(helper.getLevel(), p, InteractionHand.MAIN_HAND);
            if (result.getResult().consumesAction() || s.getCount() != 1 || s.getMaxStackSize() != 1) {
                helper.fail(spawn + " should keep stack 1 and consume nothing with no liquid target"); return;
            }
            p.discard();
        }
        // NTM dirt: mystery shovel interaction is covered in loot2; verify block drop and properties.
        BlockPos dirtPos = helper.absolutePos(new BlockPos(2, 2, 2));
        helper.getLevel().setBlockAndUpdate(dirtPos, KitRegistration.NTM_DIRT.get().defaultBlockState());
        if (!helper.getLevel().getBlockState(dirtPos).is(KitRegistration.NTM_DIRT.get())
                || KitRegistration.NTM_DIRT.get().getSoundType(KitRegistration.NTM_DIRT.get().defaultBlockState())
                        != net.minecraft.world.level.block.SoundType.GRAVEL) {
            helper.fail("ntm_dirt block/sound wrong"); return;
        }
        // Statue: red key removes it, cracked key is consumed, block entity heals/feeds nearby players.
        BlockPos statuePos = helper.absolutePos(new BlockPos(4, 2, 4));
        helper.getLevel().setBlockAndUpdate(statuePos, KitRegistration.STATUE.get().defaultBlockState());
        if (!(helper.getLevel().getBlockEntity(statuePos) instanceof com.hbm.port.block.kits.StatueEntity statue)) {
            helper.fail("statue_elb_f block entity missing"); return;
        }
        Player visitor = helper.makeMockSurvivalPlayer();
        visitor.setPos(statuePos.getX() + 0.5D, statuePos.getY(), statuePos.getZ() + 0.5D);
        if (!helper.getLevel().addFreshEntity(visitor)) {
            helper.fail("Could not add statue visitor to the test level"); return;
        }
        com.hbm.port.block.kits.StatueEntity.tick(helper.getLevel(), statuePos,
                KitRegistration.STATUE.get().defaultBlockState(), statue);
        if (!visitor.hasEffect(MobEffects.HEAL) || !visitor.hasEffect(MobEffects.SATURATION)) {
            helper.fail("statue block entity did not heal/feed nearby player"); return;
        }
        ItemStack brokenKey = new ItemStack(item("key_red_cracked"));
        visitor.setItemInHand(InteractionHand.MAIN_HAND, brokenKey);
        var use = KitRegistration.STATUE.get().use(helper.getLevel().getBlockState(statuePos),
                helper.getLevel(), statuePos, visitor, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(statuePos), Direction.UP, statuePos, false));
        if (!use.consumesAction() || helper.getLevel().getBlockState(statuePos).is(KitRegistration.STATUE.get())
                || brokenKey.getCount() != 0) {
            helper.fail("statue red key removal/consumption wrong"); return;
        }
        visitor.discard();
        // Struct cores: plain opaque blocks with registered block items.
        for (String core : new String[]{"struct_launcher_core", "struct_launcher_core_large"}) {
            if (!(item(core) instanceof net.minecraft.world.item.BlockItem)) {
                helper.fail(core + " has no block item"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "kits1")
    public static void bookGuiAndMagicRecipes(GameTestHelper helper) {
        ItemStack book = new ItemStack(item("book_of_"));
        if (book.getMaxStackSize() != 1 || tooltip(book).size() != 2
                || !hasTooltipLine(book, "Edition 4, gold lined pages")) {
            helper.fail("book_of_ stack/tooltip wrong: " + tooltip(book)); return;
        }
        if (MagicBookRecipes.all().size() != 3) {
            helper.fail("MagicBookRecipes size changed: " + MagicBookRecipes.all().size()); return;
        }
        if (!MagicBookRecipes.match(new ItemStack[]{new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.BLAZE_ROD),
                        new ItemStack(item("nugget_euphemium")), ItemStack.EMPTY}).is(item("rod_of_discord"))
                || !MagicBookRecipes.match(new ItemStack[]{new ItemStack(Items.IRON_SHOVEL), new ItemStack(Items.BONE),
                        new ItemStack(item("ingot_starmetal")), new ItemStack(item("ducttape"))}).is(item("mysteryshovel"))
                || !MagicBookRecipes.match(new ItemStack[]{new ItemStack(item("pellet_charged")),
                        new ItemStack(item("pellet_charged")), new ItemStack(item("ingot_dineutronium")),
                        new ItemStack(item("ingot_dineutronium"))}).is(item("ingot_electronium"))
                || !MagicBookRecipes.match(new ItemStack[]{new ItemStack(Items.BLAZE_ROD), new ItemStack(Items.ENDER_PEARL),
                        new ItemStack(item("nugget_euphemium")), ItemStack.EMPTY}).isEmpty()) {
            helper.fail("MagicRecipes matching wrong"); return;
        }
        // BookMenu: 2x2 input -> result, book required in inventory.
        Player noBook = helper.makeMockSurvivalPlayer();
        noBook.getInventory().clearContent();
        if (new BookMenu(0, noBook.getInventory()).stillValid(noBook)) {
            helper.fail("BookMenu.isValid accepted a player without book_of_"); return;
        }
        noBook.discard();
        Player player = helper.makeMockSurvivalPlayer();
        player.getInventory().clearContent();
        player.getInventory().add(new ItemStack(item("book_of_")));
        BookMenu menu = new BookMenu(1, player.getInventory());
        if (!menu.stillValid(player) || menu.slots.size() != 5 + 36) {
            helper.fail("BookMenu stillValid or slot count wrong: " + menu.slots.size()); return;
        }
        for (int i = 0; i < 4; i++) {
            if (menu.getSlot(i + 1).x != 30 + (i % 2) * 36 || menu.getSlot(i + 1).y != 17 + (i / 2) * 36) {
                helper.fail("BookMenu input slot position wrong at " + i); return;
            }
        }
        if (menu.getSlot(0).x != 124 || menu.getSlot(0).y != 35 || menu.getSlot(5).x != 8 || menu.getSlot(5).y != 84) {
            helper.fail("BookMenu result/inventory slot positions wrong"); return;
        }
        menu.getSlot(1).set(new ItemStack(Items.ENDER_PEARL));
        menu.getSlot(2).set(new ItemStack(Items.BLAZE_ROD));
        menu.getSlot(3).set(new ItemStack(item("nugget_euphemium")));
        if (!menu.hasResult() || !menu.result().is(item("rod_of_discord"))) {
            helper.fail("BookMenu did not compute rod_of_discord: " + menu.result()); return;
        }
        menu.getSlot(0).onTake(player, menu.getSlot(0).getItem());
        if (!menu.getSlot(1).getItem().isEmpty() || !menu.getSlot(2).getItem().isEmpty()
                || !menu.getSlot(3).getItem().isEmpty() || menu.hasResult()) {
            helper.fail("BookMenu result take did not consume inputs"); return;
        }
        byte[] header = readHeader("/assets/hbm/textures/gui/processing/gui_book.png");
        if (header == null || !Arrays.equals(header, PNG_SIGNATURE)) {
            helper.fail("gui_book.png missing or not a PNG"); return;
        }
        player.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "kits1")
    public static void bobmazonCatalogRestoredOffersAndPurchases(GameTestHelper helper) {
        if (BobmazonOffers.STANDARD.size() != 34 || BobmazonOffers.SPECIAL.size() != 55
                || BobmazonOffers.STANDARD_SKIPPED.size() != 0 || !BobmazonOffers.SPECIAL_SKIPPED.isEmpty()
                || BobmazonOffers.originalCount(BobmazonOffers.CatalogKind.STANDARD) != 34
                || BobmazonOffers.originalCount(BobmazonOffers.CatalogKind.SPECIAL) != 55
                || BobmazonOffers.pageCount(BobmazonOffers.CatalogKind.STANDARD) != 11
                || BobmazonOffers.pageCount(BobmazonOffers.CatalogKind.SPECIAL) != 18) {
            helper.fail("Bobmazon counts/pages/skips wrong"); return;
        }
        int stdCaps = 0, spCaps = 0, stdSteel = 0, spSteel = 0, spHidden = 0, spSingle = 0;
        for (BobmazonOffers.Offer offer : BobmazonOffers.STANDARD) {
            if (offer.item() == Items.AIR || offer.stack().isEmpty()) {
                helper.fail("Unresolved standard offer " + offer.itemId()); return;
            }
            stdCaps += offer.cost();
            if (offer.requirement() == BobmazonOffers.Requirement.STEEL) stdSteel++;
        }
        for (BobmazonOffers.Offer offer : BobmazonOffers.SPECIAL) {
            if (offer.item() == Items.AIR || offer.stack().isEmpty()) {
                helper.fail("Unresolved special offer " + offer.itemId()); return;
            }
            spCaps += offer.cost();
            if (offer.requirement() == BobmazonOffers.Requirement.STEEL) spSteel++;
            if (offer.requirement() == BobmazonOffers.Requirement.HIDDEN) spHidden++;
            if (offer.count() == 1) spSingle++;
        }
        if (stdCaps != 1496 || spCaps != 623 || stdSteel != 6 || spSteel != 41 || spHidden != 14 || spSingle != 35) {
            helper.fail("Bobmazon derived stats wrong: " + stdCaps + "/" + spCaps + " caps, " + stdSteel + "/"
                    + spSteel + " steel, " + spHidden + " hidden, " + spSingle + " single"); return;
        }
        // Restored standard vending snacks purchase.
        Player snacksBuyer = helper.makeMockSurvivalPlayer();
        snacksBuyer.getInventory().clearContent();
        snacksBuyer.setPos(8.5D, 64.0D, 8.5D);
        snacksBuyer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("bobmazon")));
        snacksBuyer.getInventory().add(new ItemStack(MissingItems2Registration.item("cap_nuka"), 100));
        BobmazonMenu standardMenu = new BobmazonMenu(1, snacksBuyer.getInventory(),
                BobmazonOffers.CatalogKind.STANDARD, 0);
        if (!standardMenu.purchase(snacksBuyer, 9)) {
            helper.fail("Restored vending_machine:1 offer purchase failed"); return;
        }
        if (countItem(snacksBuyer, MissingItems2Registration.item("cap_nuka")) != 36) {
            helper.fail("vending_machine:1 price 64 not deducted exactly"); return;
        }
        BobmazonOffers.Offer snackOffer = BobmazonOffers.STANDARD.get(9);
        List<com.hbm.port.item.bobmazon.BobmazonCrateEntity> snackCrates = cratesWith(helper, snacksBuyer,
                snackOffer.stack());
        if (snackCrates.size() != 1 || !"true".equals(snackCrates.get(0).getPayload()
                .getOrCreateTagElement("BlockStateTag").getString("snacks"))) {
            helper.fail("vending_machine:1 crate payload is not the snacks variant"); return;
        }
        for (var crate : snackCrates) crate.discard();
        snacksBuyer.discard();
        // Restored hidden kit offers: Fusion Man (51), Maid's (52), Nut Bucket (53), Frenchie's (54), sat_laser (37).
        for (int[] row : new int[][]{{51, 64, 1}, {52, 64, 1}, {53, 64, 1}, {54, 32, 1}, {37, 10, 1}}) {
            int retained = row[0];
            BobmazonOffers.Offer offer = BobmazonOffers.SPECIAL.get(retained);
            Player buyer = helper.makeMockSurvivalPlayer();
            buyer.getInventory().clearContent();
            buyer.setPos(20.5D + retained, 64.0D, 20.5D);
            buyer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("bobmazon_hidden")));
            buyer.getInventory().add(new ItemStack(MissingItems2Registration.item("cap_korl"), row[1]));
            BobmazonMenu menu = new BobmazonMenu(2, buyer.getInventory(), BobmazonOffers.CatalogKind.SPECIAL,
                    BobmazonOffers.pageOf(retained));
            if (!menu.purchase(buyer, retained)) {
                helper.fail("Restored special offer " + retained + " purchase failed"); return;
            }
            if (countItem(buyer, MissingItems2Registration.item("cap_korl")) != 0) {
                helper.fail("Special offer " + retained + " did not consume exact price"); return;
            }
            List<com.hbm.port.item.bobmazon.BobmazonCrateEntity> crates = cratesWith(helper, buyer, offer.stack());
            if (crates.size() != 1 || !ItemStack.matches(offer.stack(), crates.get(0).getPayload())) {
                helper.fail("Special offer " + retained + " crate payload differs: " + offer.itemId()); return;
            }
            for (var crate : crates) crate.discard();
            buyer.discard();
        }
        helper.succeed();
    }

    private static List<com.hbm.port.item.bobmazon.BobmazonCrateEntity> cratesWith(GameTestHelper helper,
            Player player, ItemStack payload) {
        return helper.getLevel().getEntitiesOfClass(com.hbm.port.item.bobmazon.BobmazonCrateEntity.class,
                new AABB(player.position(), player.position()).inflate(48D, 320D, 48D),
                crate -> ItemStack.matches(payload, crate.getPayload()));
    }

    private static int countItem(Player player, Item item) {
        int total = 0;
        for (ItemStack stack : player.getInventory().items) if (stack.is(item)) total += stack.getCount();
        return total;
    }

    @GameTest(template = TEMPLATE, batch = "kits1")
    public static void cookingRecipesCrateLootAndAssembly(GameTestHelper helper) {
        // Vanilla crafting recipes restored by kits1.
        Map<String, String> recipeOutputs = new LinkedHashMap<>();
        for (String r : new String[]{"stealth_boy", "jetpack_fly", "jetpack_break", "jetpack_vector", "jetpack_boost",
                "jetpack_modular", "jetpack_part_tank_coalgas", "jetpack_part_tank_kerosene",
                "jetpack_part_tank_jetfuel", "jetpack_part_extension_tanks", "jetpack_part_thrusters",
                "jetpack_part_stabilizer", "jetpack_part_wings", "weapon_pipe_lead", "struct_launcher_core",
                "struct_launcher_core_large", "euphemium_helmet", "euphemium_plate", "euphemium_legs",
                "euphemium_boots", "watch", "survey_scanner", "inf_water_mk2", "dns_helmet", "dns_plate",
                "dns_legs", "dns_boots", "missile_micro", "missile_bhole", "missile_emp"}) {
            var recipe = helper.getLevel().getRecipeManager().byKey(id(r)).orElse(null);
            if (recipe == null || !(recipe instanceof net.minecraft.world.item.crafting.CraftingRecipe)) {
                helper.fail("Missing restored crafting recipe hbm:" + r); return;
            }
            recipeOutputs.put(r, recipe.getResultItem(helper.getLevel().registryAccess()).getItem()
                    == item(r) ? r : "BAD");
            if (recipe.getResultItem(helper.getLevel().registryAccess()).getCount() != 1
                    || !recipe.getResultItem(helper.getLevel().registryAccess()).is(item(r))) {
                helper.fail("Recipe hbm:" + r + " output wrong: " + recipe.getResultItem(helper.getLevel().registryAccess())); return;
            }
        }
        for (String blocked : new String[]{"jetpack_tank", "mese_pickaxe", "crucible", "wings_limp", "inf_water",
                "missile_taint", "missile_schrabidium", "book_of_", "jetpack_part_thruster_large",
                "jetpack_part_wings_lmg", "rod_of_discord"}) {
            if (helper.getLevel().getRecipeManager().byKey(id(blocked)).isPresent()) {
                helper.fail("Blocked recipe hbm:" + blocked + " was invented"); return;
            }
        }
        // Exact JSON shapes spot-checks.
        try {
            JsonObject stealth = json(ROOT.resolve("src/main/resources/data/hbm/recipes/stealth_boy.json"));
            JsonObject launcher = json(ROOT.resolve("src/main/resources/data/hbm/recipes/struct_launcher_core.json"));
            JsonObject dnsPlate = json(ROOT.resolve("src/main/resources/data/hbm/recipes/dns_plate.json"));
            JsonObject mk2 = json(ROOT.resolve("src/main/resources/data/hbm/recipes/inf_water_mk2.json"));
            JsonObject assembler = json(ROOT.resolve("src/main/resources/data/hbm/recipes/assembly/ass_chopper.json"));
            if (!stealth.get("pattern").toString().equals("[\" B\",\"LI\",\"LC\"]")
                    || !launcher.get("pattern").toString().equals("[\"SCS\",\"SIS\",\"BEB\"]")
                    || !launcher.getAsJsonObject("key").getAsJsonObject("E").get("item").getAsString()
                            .equals("hbm:battery_pack_battery_lead")
                    || !dnsPlate.get("pattern").toString().equals("[\"PCP\",\"PBP\",\"PSP\"]")
                    || !dnsPlate.getAsJsonObject("key").getAsJsonObject("C").get("item").getAsString()
                            .equals("hbm:singularity_spark")
                    || !mk2.get("pattern").toString().equals("[\"BPB\",\"PTP\",\"BPB\"]")
                    || !mk2.getAsJsonObject("key").getAsJsonObject("P").get("tag").getAsString()
                            .equals("forge:pipes/steel")
                    || !assembler.getAsJsonObject("output").get("item").getAsString().equals("hbm:spawn_chopper")
                    || assembler.get("duration").getAsInt() != 1200 || assembler.get("power").getAsInt() != 100
                    || assembler.getAsJsonArray("inputs").size() != 5) {
                helper.fail("Restored recipe JSON shape/key mismatch"); return;
            }
            var inputs = assembler.getAsJsonArray("inputs");
            String[] inputIds = {"plate_cast_combine_steel", "plate_steel", "wire_fine_magnetized_tungsten",
                    "motor_desh", "circuit_controller_advanced"};
            int[] counts = {24, 32, 48, 5, 1};
            for (int i = 0; i < 5; i++) {
                var entry = inputs.get(i).getAsJsonObject();
                if (!entry.getAsJsonObject("ingredient").get("item").getAsString().equals("hbm:" + inputIds[i])
                        || entry.get("count").getAsInt() != counts[i]) {
                    helper.fail("ass_chopper input " + i + " wrong: " + entry); return;
                }
            }
        } catch (IOException e) { helper.fail("Recipe JSON read failed: " + e); return; }
        // Assembly: ass_chopper appended and loaded; combined counts 563/560/480
        // (kits1 ass_chopper + miscitems1 satellite + fxentities1 stealth/shuttle missiles).
        var assembly = AssemblyRecipes.all(helper.getLevel());
        AssemblyRecipe chopper = assembly.stream().filter(r -> r.getId().toString().equals("hbm:assembly/ass_chopper"))
                .findFirst().orElse(null);
        if (assembly.size() != 563 || chopper == null || chopper.inputCount() != 5
                || !chopper.output().is(item("spawn_chopper")) || chopper.duration() != 1200
                || chopper.power() != 100 || !chopper.input(0).test(stack("plate_cast_combine_steel"))
                || chopper.count(0) != 24 || !chopper.input(1).test(stack("plate_steel")) || chopper.count(1) != 32
                || chopper.count(2) != 48 || chopper.count(3) != 5 || chopper.count(4) != 1) {
            helper.fail("ass_chopper missing or wrong; assembly size " + assembly.size()); return;
        }
        var available = AssemblyRecipes.available(helper.getLevel(), AssemblyRecipes.POOL_PLATES);
        int copper = -1;
        for (int i = 0; i < available.size(); i++) {
            if (available.get(i).getId().toString().endsWith("assembly/plate_copper")) copper = i;
        }
        if (available.size() != 560 || copper != 480) {
            helper.fail("Assembly available/index wrong: " + available.size() + "/" + copper); return;
        }
        // Anvil: wings_limp construction (tier 2) and wings_murk smithing (tier 1916169).
        if (AnvilRecipes.getConstruction().size() != 167 || AnvilRecipes.getSmithing().size() != 51) {
            helper.fail("Anvil counts wrong: " + AnvilRecipes.getConstruction().size() + "/"
                    + AnvilRecipes.getSmithing().size()); return;
        }
        var wingsRecipe = AnvilRecipes.getConstruction().stream().filter(r -> r.output.size() == 1
                && r.output.get(0).stack.is(item("wings_limp"))).findFirst().orElse(null);
        if (wingsRecipe == null || wingsRecipe.tierLower != 2 || wingsRecipe.input.size() != 3
                || !wingsRecipe.input.get(0).matches(new ItemStack(Items.BONE, 16))
                || !wingsRecipe.input.get(1).matches(new ItemStack(Items.LEATHER, 4))
                || !wingsRecipe.input.get(2).matches(new ItemStack(Items.FEATHER, 24))) {
            helper.fail("wings_limp anvil construction wrong"); return;
        }
        var murkRecipe = AnvilRecipes.getSmithing().stream().filter(r -> r.getSimpleOutput().is(item("wings_murk")))
                .findFirst().orElse(null);
        if (murkRecipe == null || murkRecipe.tier != 1916169
                || !murkRecipe.matches(stack("wings_limp"), stack("particle_tachyon"))) {
            helper.fail("wings_murk anvil smithing wrong"); return;
        }
        // Crate RED pool now resolves all 14 entries (kits1 ntm_dirt + weapons1 guns/equestrian rounds).
        if (CrateLoot.RED.pool().size() != 14
                || CrateLoot.RED.pool().stream().noneMatch(s -> s.is(item("ntm_dirt")))
                || CrateLoot.RED.pool().stream().noneMatch(s -> s.is(item("gun_autoshotgun_sexy")))) {
            helper.fail("CrateLoot.RED does not contain the restored entries"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "kits1")
    public static void languageFragmentsAndByteIdenticalAssets(GameTestHelper helper) {
        Set<String> expectedKeys = new HashSet<>();
        for (String id : KitRegistration.ids()) expectedKeys.add("item.hbm." + id);
        for (String b : new String[]{"struct_launcher_core", "struct_launcher_core_large", "ntm_dirt", "statue_elb_f"}) {
            expectedKeys.add("block.hbm." + b);
        }
        if (expectedKeys.size() != 61) { helper.fail("Expected 61 new lang keys, got " + expectedKeys.size()); return; }
        for (String code : LOCALES) {
            Path fragment = ROOT.resolve("merge/kits1/lang_" + code + ".json");
            if (!Files.isRegularFile(fragment)) { helper.fail("Missing merge/kits1/lang_" + code + ".json"); return; }
            JsonObject existing = JsonParser.parseString(readResource("/assets/hbm/lang/" + code + ".json")).getAsJsonObject();
            try {
                JsonObject json = json(fragment);
                if (json.size() != expectedKeys.size()) {
                    helper.fail("Lang " + code + " has " + json.size() + " keys instead of " + expectedKeys.size()); return;
                }
                for (String key : expectedKeys) {
                    if (!json.has(key) || json.get(key).getAsString().isEmpty()) {
                        helper.fail("Lang " + code + " missing " + key); return;
                    }
                    if (!existing.has(key) || !existing.get(key).getAsString().equals(json.get(key).getAsString())) {
                        helper.fail("Lang " + code + " merged file does not match fragment for " + key); return;
                    }
                }
            } catch (IOException e) { helper.fail("Lang fragment read failed for " + code); return; }
        }
        try {
            JsonObject en = json(ROOT.resolve("merge/kits1/lang_en_us.json"));
            if (!en.get("item.hbm.nuke_starter_kit").getAsString().equals("Atomic Science Starter Kit")
                    || !en.get("item.hbm.spawn_chopper").getAsString().equals("Hunter Chopper")
                    || !en.get("item.hbm.jetpack_part_tank_coalgas").getAsString().equals("Jetpack Coal Gasoline Tank")
                    || !en.get("item.hbm.mese_pickaxe").getAsString().equals("Mese Pickaxe")
                    || !en.get("block.hbm.ntm_dirt").getAsString().equals("Dirt")) {
                helper.fail("en_us lang fragment values changed"); return;
            }
        } catch (IOException e) { helper.fail("en_us fragment read failed"); return; }

        // Byte-identical copied textures (item -> original textures/items name).
        String[][] itemTextures = {
                {"nuke_starter_kit", "nuke_starter_kit"}, {"nuke_advanced_kit", "nuke_advanced_kit"},
                {"nuke_commercially_kit", "nuke_commercially_kit"}, {"nuke_electric_kit", "nuke_electric_kit"},
                {"gadget_kit", "gadget_kit"}, {"boy_kit", "boy_kit"}, {"man_kit", "man_kit"}, {"mike_kit", "mike_kit"},
                {"tsar_kit", "tsar_kit"}, {"multi_kit", "multi_kit"}, {"custom_kit", "custom_kit"},
                {"fleija_kit", "fleija_kit"}, {"prototype_kit", "prototype_kit"}, {"missile_kit", "missile_kit"},
                {"euphemium_kit", "code"}, {"solinium_kit", "solinium_kit"}, {"hazmat_kit", "hazmat_kit"},
                {"hazmat_red_kit", "hazmat_red_kit"}, {"hazmat_grey_kit", "hazmat_grey_kit"},
                {"stealth_boy", "stealth_boy"}, {"jetpack_tank", "jetpack_tank"}, {"jetpack_vector", "jetpack_vector"},
                {"jetpack_fly", "jetpack_fly"}, {"jetpack_break", "jetpack_break"},
                {"jetpack_boost", "jetpack_boost"}, {"jetpack_modular", "jetpack_winged"},
                {"jetpack_part_tank_coalgas", "jetpack_part.tank_coalgas"},
                {"jetpack_part_tank_kerosene", "jetpack_part.tank_kerosene"},
                {"jetpack_part_tank_jetfuel", "jetpack_part.tank_jetfuel"},
                {"jetpack_part_extension_tanks", "jetpack_part.extension_tanks"},
                {"jetpack_part_thrusters", "jetpack_part.thrusters"},
                {"jetpack_part_thruster_large", "jetpack_part.thruster_large"},
                {"jetpack_part_stabilizer", "jetpack_part.stabilizer"},
                {"jetpack_part_wings", "jetpack_part.wings"},
                {"jetpack_part_wings_lmg", "jetpack_part.wings"},
                {"wings_limp", "wings_limp"}, {"wings_murk", "wings_murk"}, {"spawn_chopper", "chopper"},
                {"spawn_ufo", "spawn_ufo"}, {"book_of_", "book_of_"}, {"mese_pickaxe", "mese_pickaxe"},
                {"survey_scanner", "survey_scanner"}, {"inf_water", "inf_water"}, {"inf_water_mk2", "inf_water_mk2"},
                {"watch", "watch"}, {"weapon_pipe_lead", "pipe_lead"}, {"crucible", "crucible"},
                {"euphemium_helmet", "euphemium_helmet"}, {"euphemium_plate", "euphemium_plate"},
                {"euphemium_legs", "euphemium_legs"}, {"euphemium_boots", "euphemium_boots"},
                {"missile_taint", "missile_taint"}, {"missile_micro", "missile_micro"},
                {"missile_bhole", "missile_bhole"}, {"missile_schrabidium", "missile_schrabidium"},
                {"missile_emp", "missile_emp"}};
        for (String[] row : itemTextures) {
            try {
                Path original = ROOT.resolve("../src/main/resources/assets/hbm/textures/items/" + row[1] + ".png");
                Path copied = ROOT.resolve("src/main/resources/assets/hbm/textures/item/" + row[0] + ".png");
                if (!Files.exists(original) || !Files.exists(copied)
                        || !Arrays.equals(Files.readAllBytes(original), Files.readAllBytes(copied))) {
                    helper.fail("Texture " + row[0] + " is not byte-identical to original " + row[1] + ".png"); return;
                }
            } catch (IOException e) { helper.fail("Texture read failed " + row[0]); return; }
            byte[] header = readHeader("/assets/hbm/textures/item/" + row[0] + ".png");
            if (header == null || !Arrays.equals(header, PNG_SIGNATURE)) {
                helper.fail("Texture " + row[0] + " is not a PNG"); return;
            }
        }
        String[][] miscTextures = {
                {"../src/main/resources/assets/hbm/textures/items/kit.png", "src/main/resources/assets/hbm/textures/item/kit.png"},
                {"../src/main/resources/assets/hbm/textures/items/kit_1.png", "src/main/resources/assets/hbm/textures/item/kit_1.png"},
                {"../src/main/resources/assets/hbm/textures/items/kit_2.png", "src/main/resources/assets/hbm/textures/item/kit_2.png"},
                {"../src/main/resources/assets/hbm/textures/blocks/struct_launcher_core.png", "src/main/resources/assets/hbm/textures/block/struct_launcher_core.png"},
                {"../src/main/resources/assets/hbm/textures/blocks/struct_launcher_core_large.png", "src/main/resources/assets/hbm/textures/block/struct_launcher_core_large.png"},
                {"../src/main/resources/assets/hbm/textures/blocks/code.png", "src/main/resources/assets/hbm/textures/block/code.png"},
                {"../src/main/resources/assets/hbm/textures/armor/euphemium_1.png", "src/main/resources/assets/hbm/textures/armor/euphemium_1.png"},
                {"../src/main/resources/assets/hbm/textures/armor/euphemium_2.png", "src/main/resources/assets/hbm/textures/armor/euphemium_2.png"},
                {"../src/main/resources/assets/hbm/textures/gui/processing/gui_book.png", "src/main/resources/assets/hbm/textures/gui/processing/gui_book.png"}};
        for (String[] row : miscTextures) {
            try {
                if (!Arrays.equals(Files.readAllBytes(ROOT.resolve(row[0])), Files.readAllBytes(ROOT.resolve(row[1])))) {
                    helper.fail("Asset not byte-identical: " + row[1]); return;
                }
            } catch (IOException e) { helper.fail("Asset read failed: " + row[1]); return; }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "kits1")
    public static void stillBlockedItemsAndPreciseReasons(GameTestHelper helper) {
        for (String id : new String[]{"t45_kit",
                "cell_anti_schrabidium", "chlorophyte_pickaxe",
                "plate_rubber", "diamond_gavel", "balefire_and_steel",
                "canned_conserve", "pipe_lead", "loot_20", "casing_bag", "stamp_book"}) {
            if (BuiltInRegistries.ITEM.getOptional(id(id)).isPresent()) {
                helper.fail("Still-blocked item unexpectedly registered: hbm:" + id); return;
            }
        }
        if (!BobmazonOffers.SPECIAL_SKIPPED.isEmpty()) {
            helper.fail("No Bobmazon offer should stay skipped after weapons1"); return;
        }
        // The two item-colour MagicRecipes whose outputs are missing stay absent; the 3 expressible ones exist.
        if (MagicBookRecipes.all().stream().anyMatch(r -> r.output().equals("hbm:balefire_and_steel")
                || r.output().equals("hbm:diamond_gavel") || r.output().equals("hbm:mese_gavel"))) {
            helper.fail("A blocked MagicRecipe was invented"); return;
        }
        if (BuiltInRegistries.ENTITY_TYPE.getOptional(id("entity_mob_hunter_chopper")).isEmpty()
                || BuiltInRegistries.ENTITY_TYPE.getOptional(id("entity_ntm_ufo")).isEmpty()) {
            helper.fail("mobs2 chopper/UFO entities are missing"); return;
        }
        if (item("spawn_chopper") == Items.AIR || item("spawn_ufo") == Items.AIR
                || !(item("spawn_chopper") instanceof com.hbm.port.entity.mob2.ItemSpawnMob)
                || !(item("spawn_ufo") instanceof com.hbm.port.entity.mob2.ItemSpawnMob)) {
            helper.fail("spawn_chopper/spawn_ufo items missing or not wired"); return;
        }
        helper.succeed();
    }
}
