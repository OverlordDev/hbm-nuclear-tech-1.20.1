package com.hbm.port.armor;

import com.google.common.collect.Multimap;
import com.hbm.port.HbmPort;
import com.hbm.port.entity.glyphid.EntityGlyphid;
import com.hbm.port.entity.glyphid.EntityGlyphidNuclear;
import com.hbm.port.entity.glyphid.Glyphid2Registration;
import com.hbm.port.entity.glyphid.GlyphidRegistration;
import com.hbm.port.entity.mob.EntityParasiteMaggot;
import com.hbm.port.entity.mob.MobRegistration;
import com.hbm.port.explosion.CombatNetwork;
import com.hbm.port.explosion.EntityProcessorCross;
import com.hbm.port.explosion.EntityProcessorCrossSmooth;
import com.hbm.port.explosion.ExplosionVNT;
import com.hbm.port.material.armor.ArmorRegistration;
import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.material.armor.mask.GasMaskFilters;
import com.hbm.port.material.armor.mask.MaskRegistration;
import io.netty.buffer.Unpooled;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/** Game tests for the combat2 slice: armor-mod hooks, DR JSON config, jackt, maggots, packets. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Combat2GameTests {

    @GameTest(template = "empty", batch = "combat2")
    public static void armorModTickAppliesIronKnockback(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ItemStack plate = new ItemStack(ArmorRegistration.item("steel_plate"));
        ArmorModHandler.applyMod(plate, new ItemStack(CombatRegistration.item("cladding_iron")));
        player.setItemSlot(EquipmentSlot.CHEST, plate);
        double base = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE).getBaseValue();
        ArmorModEvents.tickArmorMods(player);
        double once = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE).getValue();
        ArmorModEvents.tickArmorMods(player);
        double twice = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE).getValue();
        if (Math.abs(once - (base + 0.5D)) > 1.0E-9D || Math.abs(twice - once) > 1.0E-9D) {
            helper.fail("Iron cladding tick gave " + once + "/" + twice + " over base " + base);
            return;
        }
        // Modifier map exactness: chestplate UUID, name, amount, operation.
        Multimap<String, AttributeModifier> mods = ((IronCladdingItem) CombatRegistration.item("cladding_iron"))
                .getModifiers(plate);
        AttributeModifier found = null;
        for (AttributeModifier modifier : mods.values()) found = modifier;
        if (found == null || !found.getId().equals(ArmorModHandler.UUIDs[1])
                || !found.getName().equals("NTM Armor Mod Knockback") || found.getAmount() != 0.5D
                || found.getOperation() != AttributeModifier.Operation.ADDITION) {
            helper.fail("Iron cladding modifier map changed: " + found);
            return;
        }
        // Hurt dispatch reaches modDamage (a no-op for iron) without altering the amount.
        LivingHurtEvent event = new LivingHurtEvent(player, helper.getLevel().damageSources().generic(), 10F);
        ArmorModEvents.dispatchModDamage(event);
        if (event.getAmount() != 10F) {
            helper.fail("Iron cladding modDamage changed the hurt amount");
            return;
        }
        // Unequip and tick: the modifier is removed with the previous piece.
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        ArmorModEvents.tickArmorMods(player);
        double removed = player.getAttribute(Attributes.KNOCKBACK_RESISTANCE).getValue();
        if (Math.abs(removed - base) > 1.0E-9D) {
            helper.fail("Iron cladding modifier survived unequip: " + removed + " vs base " + base);
            return;
        }
        ArmorModEvents.clearTracked(player);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat2")
    public static void armorModTooltipHooksExact(GameTestHelper helper) {
        // Iron cladding item tooltip: white bonus line, blank, applicable lines, slot line.
        List<Component> lines = new ArrayList<>();
        ItemStack iron = new ItemStack(CombatRegistration.item("cladding_iron"));
        iron.getItem().appendHoverText(iron, helper.getLevel(), lines, TooltipFlag.Default.NORMAL);
        List<String> shown = lines.stream().map(Component::getString).toList();
        String raw = lines.toString();
        if (!shown.contains("+0.5 knockback resistance") || !raw.contains("armorMod.applicableTo")
                || !raw.contains("armorMod.all") || !shown.contains("Slot:")
                || !raw.contains("armormod.type.cladding")) {
            helper.fail("Iron cladding tooltip lines wrong: " + shown);
            return;
        }
        // addDesc keeps the original "resistence" spelling.
        List<Component> desc = new ArrayList<>();
        ((ArmorModItem) iron.getItem()).addDesc(desc, iron, new ItemStack(ArmorRegistration.item("steel_plate")));
        if (!desc.get(0).getString().contains("(+0.5 knockback resistence)")) {
            helper.fail("Iron cladding addDesc spelling changed: " + desc.get(0).getString());
            return;
        }
        // Mono attachment: gas line, helmet applicable line, no-filter line, 3 blacklist lines.
        ItemStack mono = new ItemStack(CombatRegistration.item("attachment_mask_mono"));
        List<Component> monoLines = new ArrayList<>();
        mono.getItem().appendHoverText(mono, helper.getLevel(), monoLines, TooltipFlag.Default.NORMAL);
        List<String> monoShown = monoLines.stream().map(c -> c.getString()).toList();
        long blacklist = monoShown.stream().filter(s -> s.startsWith(" -")).count();
        if (!monoShown.contains("Gas protection") || !monoLines.toString().contains("armorMod.helmets")
                || !monoShown.contains("No filter installed!") || blacklist != 3) {
            helper.fail("Mono attachment tooltip wrong (" + blacklist + " blacklist lines): " + monoShown);
            return;
        }
        // Full attachment with a combo filter: installed-filter block replaces the no-filter line.
        ItemStack full = new ItemStack(CombatRegistration.item("attachment_mask"));
        GasMaskFilters.install(full, new ItemStack(MaskRegistration.item("gas_mask_filter_combo")));
        List<Component> fullLines = new ArrayList<>();
        full.getItem().appendHoverText(full, helper.getLevel(), fullLines, TooltipFlag.Default.NORMAL);
        List<String> fullShown = fullLines.stream().map(Component::getString).toList();
        if (!fullShown.contains("Installed filter:") || fullShown.stream().noneMatch(s -> s.contains("(100%)"))) {
            helper.fail("Full attachment filter tooltip wrong: " + fullShown);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat2")
    public static void drJsonConfigParseApplyReload(GameTestHelper helper) {
        try {
            Path dir = Files.createTempDirectory("hbmArmorCombat2");
            // Custom config fully replaces the tables: jackt PHYS becomes DT 3 / DR 0.5.
            String json = "{\"itemStats\":[[\"hbm:jackt\",{\"category\":[[\"PHYS\",3.0,0.5]]}]],"
                    + "\"setStats\":[],\"entityStats\":[]}";
            Files.writeString(dir.resolve("hbmArmor.json"), json);
            DamageResistanceHandler.init(dir);
            Player player = helper.makeMockPlayer();
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(CombatRegistration.item("jackt")));
            float custom = DamageResistanceHandler.calculateDamage(player,
                    helper.getLevel().damageSources().mobAttack(player), 20F, 0F, 0F);
            if (Math.abs(custom - 8.5F) > 1.0E-4F) {
                helper.fail("Custom jackt DR did not apply: " + custom + " (expected 8.5)");
                DamageResistanceHandler.initDefaults();
                return;
            }
            List<Component> lines = new ArrayList<>();
            DamageResistanceHandler.addInfo(new ItemStack(CombatRegistration.item("jackt")), lines);
            if (lines.stream().map(Component::getString).noneMatch(s -> s.contains("3.0/50%"))) {
                helper.fail("Custom jackt tooltip line missing: " + lines);
                DamageResistanceHandler.initDefaults();
                return;
            }
            // Removing the file restores the defaults (1 / 0.20) and writes the _ template.
            Files.delete(dir.resolve("hbmArmor.json"));
            DamageResistanceHandler.reload(dir);
            float restored = DamageResistanceHandler.calculateDamage(player,
                    helper.getLevel().damageSources().mobAttack(player), 20F, 0F, 0F);
            Path template = dir.resolve("_hbmArmor.json");
            String templateText = Files.exists(template) ? Files.readString(template) : "";
            if (Math.abs(restored - 15.2F) > 1.0E-4F || !templateText.contains("Template file")
                    || !templateText.contains("\"hbm:jackt\"") || !templateText.contains("\"itemStats\"")) {
                helper.fail("Defaults/template after reload wrong: " + restored + " template=" + templateText);
                DamageResistanceHandler.initDefaults();
                return;
            }
            // The template renamed to hbmArmor.json round-trips the default values.
            Files.copy(template, dir.resolve("hbmArmor.json"));
            DamageResistanceHandler.init(dir);
            float roundTripped = DamageResistanceHandler.calculateDamage(player,
                    helper.getLevel().damageSources().mobAttack(player), 20F, 0F, 0F);
            player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            DamageResistanceHandler.initDefaults();
            if (Math.abs(roundTripped - 15.2F) > 1.0E-4F) {
                helper.fail("Template round-trip changed jackt DR: " + roundTripped);
                return;
            }
        } catch (net.minecraft.gametest.framework.GameTestAssertException ex) {
            DamageResistanceHandler.initDefaults();
            throw ex;
        } catch (Exception ex) {
            DamageResistanceHandler.initDefaults();
            helper.fail("DR JSON test threw: " + ex);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat2")
    public static void drTooltipEventOutputExact(GameTestHelper helper) {
        DamageResistanceHandler.initDefaults();
        // Direct addInfo: set block first (header, 4 piece lines, FIRE line), then item block.
        List<Component> lines = new ArrayList<>();
        DamageResistanceHandler.addInfo(new ItemStack(CombatRegistration.item("asbestos_plate")), lines);
        List<String> shown = lines.stream().map(Component::getString).toList();
        if (shown.size() < 6 || !shown.get(0).contains("Resistances when worn in set")
                || !shown.get(5).contains("10.0/90%")) {
            helper.fail("Asbestos addInfo order changed: " + shown);
            return;
        }
        // Through a real ItemTooltipEvent: DR lines land first, collapsed mods line follows.
        ItemStack plate = new ItemStack(CombatRegistration.item("asbestos_plate"));
        ArmorModHandler.applyMod(plate, new ItemStack(CombatRegistration.item("cladding_iron")));
        List<Component> tip = new ArrayList<>(List.of(Component.literal("Asbestos Plate")));
        ItemTooltipEvent event = new ItemTooltipEvent(plate, helper.makeMockPlayer(), tip, TooltipFlag.Default.NORMAL);
        ArmorModEvents.applyTooltip(event, false);
        List<String> tipShown = tip.stream().map(Component::getString).toList();
        if (!tipShown.contains("10.0/90% Fire") && tipShown.stream().noneMatch(s -> s.contains("10.0/90%"))) {
            helper.fail("Tooltip event lacks the DR FIRE line: " + tipShown);
            return;
        }
        if (tipShown.stream().noneMatch(s -> s.contains("to display installed armor mods"))) {
            helper.fail("Collapsed tooltip lacks the mods hint: " + tipShown);
            return;
        }
        // Expanded: Mods header plus the cladding addDesc line (slots 0..7 only, as original).
        List<Component> tip2 = new ArrayList<>();
        ItemTooltipEvent event2 = new ItemTooltipEvent(plate, helper.makeMockPlayer(), tip2, TooltipFlag.Default.NORMAL);
        ArmorModEvents.applyTooltip(event2, true);
        List<String> tip2Shown = tip2.stream().map(Component::getString).toList();
        if (!tip2Shown.contains("Mods:") || tip2Shown.stream().noneMatch(s -> s.contains("knockback resistence"))) {
            helper.fail("Expanded tooltip lacks mod lines: " + tip2Shown);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat2")
    public static void jacktItemsStatsRecipesAssets(GameTestHelper helper) {
        for (String name : new String[] {"jackt", "jackt2"}) {
            Item item = CombatRegistration.item(name);
            if (!(item instanceof HbmArmorItem armor) || armor.getType() != ArmorItem.Type.CHESTPLATE
                    || armor.getMaterial() != ArmorRegistration.STEEL || armor.getDefense() != 8
                    || armor.getEnchantmentValue() != 5 || armor.getToughness() != 0F
                    || !("hbm:textures/armor/" + name + ".png").equals(armor.getArmorTexture(
                            new ItemStack(item), null, EquipmentSlot.CHEST, null))) {
                helper.fail(name + " has wrong original steel chestplate stats");
                return;
            }
        }
        if (CombatRegistration.item("jackt").getDefaultInstance().getMaxDamage()
                != ArmorRegistration.item("steel_plate").getDefaultInstance().getMaxDamage()) {
            helper.fail("Jackt durability differs from the steel chestplate (30x material)");
            return;
        }
        // Byte-identical item and armor textures, generated models present.
        Path root = Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");
        for (String name : new String[] {"jackt", "jackt2"}) {
            Path itemOriginal = root.resolve("../src/main/resources/assets/hbm/textures/items/" + name + ".png");
            Path armorOriginal = root.resolve("../src/main/resources/assets/hbm/textures/armor/" + name + ".png");
            try (var in = Combat2GameTests.class.getResourceAsStream("/assets/hbm/textures/item/" + name + ".png");
                 var inArmor = Combat2GameTests.class.getResourceAsStream("/assets/hbm/textures/armor/" + name + ".png")) {
                if (in == null || inArmor == null || !Files.exists(itemOriginal) || !Files.exists(armorOriginal)
                        || !java.util.Arrays.equals(Files.readAllBytes(itemOriginal), in.readAllBytes())
                        || !java.util.Arrays.equals(Files.readAllBytes(armorOriginal), inArmor.readAllBytes())) {
                    helper.fail(name + " texture missing or not byte-identical");
                    return;
                }
            } catch (java.io.IOException ex) {
                helper.fail(name + " texture check failed: " + ex);
                return;
            }
            if (Combat2GameTests.class.getResourceAsStream("/assets/hbm/models/item/" + name + ".json") == null) {
                helper.fail(name + " item model missing");
                return;
            }
        }
        // Recipes: exact patterns from CraftingManager lines 605-606.
        if (!checkJacktRecipe(helper, "jackt", new String[] {"S", "", "S", "L", "I", "L", "L", "I", "L"})) return;
        if (!checkJacktRecipe(helper, "jackt2", new String[] {"S", "", "S", "L", "I", "L", "I", "I", "I"})) return;
        // DR defaults now resolve against the real items.
        DamageResistanceHandler.initDefaults();
        Player player = helper.makeMockPlayer();
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(CombatRegistration.item("jackt")));
        float jackt = DamageResistanceHandler.calculateDamage(player,
                helper.getLevel().damageSources().mobAttack(player), 20F, 0F, 0F);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(CombatRegistration.item("jackt2")));
        float jackt2 = DamageResistanceHandler.calculateDamage(player,
                helper.getLevel().damageSources().mobAttack(player), 20F, 0F, 0F);
        if (Math.abs(jackt - 15.2F) > 1.0E-4F || Math.abs(jackt2 - 13.5F) > 1.0E-4F) {
            helper.fail("Jackt DR defaults wrong: " + jackt + "/" + jackt2);
            return;
        }
        if (!ArmorUtil.checkArmorPiece(player, CombatRegistration.item("jackt2"), EquipmentSlot.CHEST)) {
            helper.fail("checkForFiend chest-piece half does not see jackt2");
            return;
        }
        helper.succeed();
    }

    private static boolean checkJacktRecipe(GameTestHelper helper, String id, String[] cells) {
        var recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", id));
        if (recipe.isEmpty() || !(recipe.get() instanceof ShapedRecipe shaped)
                || !shaped.getResultItem(helper.getLevel().registryAccess()).is(CombatRegistration.item(id))
                || shaped.getWidth() != 3 || shaped.getHeight() != 3 || shaped.getIngredients().size() != 9) {
            helper.fail(id + " shaped recipe missing or wrong shape");
            return false;
        }
        Item steelPlate = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", "plate_steel"));
        for (int i = 0; i < 9; i++) {
            Ingredient ingredient = shaped.getIngredients().get(i);
            boolean ok = switch (cells[i]) {
                case "S" -> ingredient.test(new ItemStack(steelPlate));
                case "L" -> ingredient.test(new ItemStack(Items.LEATHER));
                case "I" -> ingredient.test(new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", "ingot_rubber"))));
                default -> ingredient.isEmpty();
            };
            if (!ok) {
                helper.fail(id + " recipe cell " + i + " (" + cells[i] + ") mismatch: " + ingredient);
                return false;
            }
        }
        return true;
    }

    @GameTest(template = "empty", batch = "combat2")
    public static void infectedMaggotSpawnBehaviour(GameTestHelper helper) {
        Level level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        // Infected grunt: 2..4 parasite maggots on death.
        EntityGlyphid grunt = helper.spawn(GlyphidRegistration.GLYPHID.get(), new BlockPos(2, 2, 2));
        grunt.setSubtype(EntityGlyphid.TYPE_INFECTED);
        grunt.hurt(level.damageSources().genericKill(), 10000F);
        long maggots = level.getEntitiesOfClass(EntityParasiteMaggot.class, new AABB(pos).inflate(4D)).size();
        level.getEntitiesOfClass(EntityParasiteMaggot.class, new AABB(pos).inflate(4D)).forEach(Entity::discard);
        if (maggots < 2 || maggots > 4) {
            helper.fail("Infected grunt spawned " + maggots + " maggots (expected 2-4)");
            return;
        }
        // Normal grunt: no maggots.
        EntityGlyphid normal = helper.spawn(GlyphidRegistration.GLYPHID.get(), new BlockPos(2, 2, 2));
        normal.hurt(level.damageSources().genericKill(), 10000F);
        long none = level.getEntitiesOfClass(EntityParasiteMaggot.class, new AABB(pos).inflate(4D)).size();
        if (none != 0) {
            helper.fail("Normal grunt spawned " + none + " maggots");
            return;
        }
        // Maggot stats are the original EntityParasiteMaggot values.
        EntityParasiteMaggot maggot = helper.spawn(MobRegistration.PARASITE_MAGGOT.get(), new BlockPos(2, 2, 2));
        if (maggot.getMobType() != MobType.ARTHROPOD || maggot.getMaxHealth() != 8F
                || maggot.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue() != 1.0D
                || maggot.getAttribute(Attributes.ATTACK_DAMAGE).getBaseValue() != 2.0D
                || maggot.getAttribute(Attributes.FOLLOW_RANGE).getBaseValue() != 16.0D
                || maggot.getType().getDimensions().width != 0.3F
                || maggot.getType().getDimensions().height != 0.7F) {
            helper.fail("Parasite maggot stats changed");
            return;
        }
        maggot.discard();
        // Infected nuclear glyphid: 15..20 maggots, no block damage (processors stay null).
        EntityGlyphidNuclear nuclear = helper.spawn(Glyphid2Registration.GLYPHID_NUCLEAR.get(), new BlockPos(2, 2, 2));
        nuclear.setSubtype(EntityGlyphid.TYPE_INFECTED);
        if (nuclear.doesInfectedSpawnMaggots()) {
            helper.fail("Nuclear glyphid must disable the base maggot branch");
            return;
        }
        helper.setBlock(new BlockPos(2, 2, 2), Blocks.DIRT);
        nuclear.explodeNuclear();
        long nuclearMaggots = level.getEntitiesOfClass(EntityParasiteMaggot.class, new AABB(pos).inflate(6D)).size();
        level.getEntitiesOfClass(EntityParasiteMaggot.class, new AABB(pos).inflate(6D)).forEach(Entity::discard);
        if (nuclearMaggots < 15 || nuclearMaggots > 20) {
            helper.fail("Infected nuclear spawned " + nuclearMaggots + " maggots (expected 15-20)");
            return;
        }
        if (!level.getBlockState(pos).is(Blocks.DIRT)) {
            helper.fail("Infected nuclear blast damaged blocks; the original keeps block processors null");
            return;
        }
        nuclear.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat2")
    public static void vntDensityClassesAndCompat(GameTestHelper helper) {
        Level level = helper.getLevel();
        // Open-air density is exactly 1 under the vanilla sampling; a sealed obsidian pocket is 0.
        var cow = helper.spawn(EntityType.COW, new BlockPos(2, 2, 2));
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(2, 4, 2)));
        double open = EntityProcessorCross.getBlockDensity(level, center, cow);
        if (Math.abs(open - 1.0D) > 1.0E-9D) {
            helper.fail("Open-air block density changed: " + open);
            return;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    helper.setBlock(new BlockPos(2 + dx, 2 + dy, 2 + dz), Blocks.OBSIDIAN);
                }
            }
        }
        double sealed = EntityProcessorCross.getBlockDensity(level, center, cow);
        if (sealed != 0.0D) {
            helper.fail("Sealed-pocket block density changed: " + sealed);
            return;
        }
        // Damage-class mapping: msgIds, ENERGY category for the energy classes, none absolute.
        Object[][] classes = {
                {DamageResistanceHandler.DamageClass.PLASMA, "plasma"},
                {DamageResistanceHandler.DamageClass.MICROWAVE, "microwave"},
                {DamageResistanceHandler.DamageClass.SUBATOMIC, "subatomic"},
                {DamageResistanceHandler.DamageClass.LASER, "laser"},
                {DamageResistanceHandler.DamageClass.ELECTRIC, "electricity"},
        };
        for (Object[] entry : classes) {
            DamageSource source = EntityProcessorCrossSmooth.damageSource(level, null,
                    (DamageResistanceHandler.DamageClass) entry[0]);
            if (!source.getMsgId().equals(entry[1])
                    || !DamageResistanceHandler.typeToCategory(source).equals(DamageResistanceHandler.CATEGORY_ENERGY)
                    || DamageResistanceHandler.isAbsolute(source)) {
                helper.fail(entry[1] + " class mapping changed: msg=" + source.getMsgId());
                return;
            }
        }
        // Piercing values: steel set PHYS 2/0.1 on 20 -> 16.2; pierce DT 2 -> 18.
        Player player = helper.makeMockPlayer();
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ArmorRegistration.item("steel_helmet")));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ArmorRegistration.item("steel_plate")));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ArmorRegistration.item("steel_legs")));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ArmorRegistration.item("steel_boots")));
        DamageSource physical = level.damageSources().mobAttack(player);
        float unpierced = DamageResistanceHandler.calculateDamage(player, physical, 20F, 0F, 0F);
        float pierced = DamageResistanceHandler.calculateDamage(player, physical, 20F, 2F, 0F);
        float plasma = DamageResistanceHandler.calculateDamage(player,
                EntityProcessorCrossSmooth.damageSource(level, null, DamageResistanceHandler.DamageClass.PLASMA),
                20F, 0F, 0F);
        if (Math.abs(unpierced - 16.2F) > 1.0E-4F || Math.abs(pierced - 18F) > 1.0E-4F
                || Math.abs(plasma - 20F) > 1.0E-4F) {
            helper.fail("Piercing/category values wrong: " + unpierced + "/" + pierced + "/" + plasma);
            return;
        }
        // Compat explosion: exploder kept, affected blocks/players filled during explode().
        BlockPos blastPos = helper.absolutePos(new BlockPos(4, 2, 4));
        helper.setBlock(new BlockPos(4, 2, 4), Blocks.DIRT);
        ExplosionVNT vnt = new ExplosionVNT(level, blastPos.getX() + 0.5D, blastPos.getY() + 0.5D,
                blastPos.getZ() + 0.5D, 3F, cow);
        vnt.makeStandard();
        vnt.explode();
        if (vnt.compat == null || vnt.compat.getExploder() != cow
                || !vnt.compat.getToBlow().contains(blastPos)) {
            helper.fail("Compat explosion not populated (exploder/toBlow)");
            return;
        }
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat2")
    public static void packetCodecsRoundTrip(GameTestHelper helper) {
        if (!CombatNetwork.isRegistered()) {
            helper.fail("Combat network channel not registered by CombatRegistration");
            return;
        }
        FriendlyByteBuf knock = new FriendlyByteBuf(Unpooled.buffer());
        CombatNetwork.KnockbackMessage kb = new CombatNetwork.KnockbackMessage(1.5F, -2.25F, 0.125F);
        kb.encode(knock);
        CombatNetwork.KnockbackMessage kbBack = new CombatNetwork.KnockbackMessage(knock);
        knock.release();
        if (kbBack.x() != 1.5F || kbBack.y() != -2.25F || kbBack.z() != 0.125F) {
            helper.fail("Knockback codec changed: " + kbBack);
            return;
        }
        List<BlockPos> blocks = List.of(new BlockPos(10, 64, -3), new BlockPos(-5, 60, 7),
                new BlockPos(12, 63, -3));
        FriendlyByteBuf affected = new FriendlyByteBuf(Unpooled.buffer());
        CombatNetwork.AffectedBlocksMessage message = new CombatNetwork.AffectedBlocksMessage(
                10.75D, 64.25D, -3.5D, 7.5F, blocks);
        message.encode(affected);
        CombatNetwork.AffectedBlocksMessage back = CombatNetwork.AffectedBlocksMessage.decode(affected);
        affected.release();
        if (back.size() != 7.5F || !back.blocks().equals(blocks)
                || Math.abs(back.x() - 10.75D) > 1.0E-6D || Math.abs(back.z() + 3.5D) > 1.0E-6D) {
            helper.fail("Affected-blocks codec changed: " + back);
            return;
        }
        FriendlyByteBuf muke = new FriendlyByteBuf(Unpooled.buffer());
        CombatNetwork.AuxMukeMessage mukeMsg = new CombatNetwork.AuxMukeMessage(1.25D, 65.5D, -2.75D, true);
        mukeMsg.encode(muke);
        CombatNetwork.AuxMukeMessage mukeBack = new CombatNetwork.AuxMukeMessage(muke);
        muke.release();
        if (!mukeBack.balefire() || mukeBack.x() != 1.25D || mukeBack.y() != 65.5D || mukeBack.z() != -2.75D) {
            helper.fail("Aux muke codec changed: " + mukeBack);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "combat2")
    public static void stillBlockedAbsenceWithReasons(GameTestHelper helper) {
        // The shimmer fiend weapons are not ported, so both fiend checks fail closed even with
        // the jackt chestplate worn (the chest-piece half itself works, proven in the jackt test).
        for (String weapon : new String[] {"shimmer_sledge", "shimmer_axe"}) {
            if (ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", weapon)) != Items.AIR) {
                helper.fail(weapon + " unexpectedly registered; re-check checkForFiend");
                return;
            }
        }
        Player player = helper.makeMockPlayer();
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(CombatRegistration.item("jackt")));
        if (ArmorUtil.checkForFiend(player) || ArmorUtil.checkForFiend2(player)) {
            helper.fail("Fiend check passed without its shimmer weapon");
            return;
        }
        // resetFlightTime is a documented no-op in 1.20.1 (time-based anti-fly, no counter).
        ArmorUtil.resetFlightTime(player);
        // The muke balefire roll has no polaroid branch in the port: the flag is purely the
        // 1-in-100 roll in EntityGlyphidNuclear; the codec itself round-trips both values.
        if (!BuiltInRegistries.PARTICLE_TYPE.containsKey(new ResourceLocation("hbm", "muke"))
                || !BuiltInRegistries.PARTICLE_TYPE.containsKey(new ResourceLocation("hbm", "muke_bf"))) {
            helper.fail("Muke particle types missing for the aux packet client effect");
            return;
        }
        // No armor-table Screen check exists server-side; the expanded flag is computed client-only.
        if (player.hasEffect(MobEffects.MOVEMENT_SPEED)) {
            helper.fail("Unexpected precondition: mock player carries speed");
            return;
        }
        helper.succeed();
    }
}
