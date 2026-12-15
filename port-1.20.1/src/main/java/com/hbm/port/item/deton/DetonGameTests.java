package com.hbm.port.item.deton;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.block.bomb.ChargeBlockEntity;
import com.hbm.port.block.bomb.ExplosivesRegistration;
import com.hbm.port.block.bomb.PrimedExplosiveEntity;
import com.hbm.port.block.bomb.nuke.NukeLoreItem;
import com.hbm.port.block.bombs2.Bombs2Registration;
import com.hbm.port.entity.glyphid.EntityGlyphidNuclear;
import com.hbm.port.entity.glyphid.Glyphid2Registration;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.material.tool.special.SpecialToolType;
import com.hbm.port.weapon.EnumAmmo;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the deton1 slice: det cord / det charge blocks, ingot_semtex, the throwable
 * stick of dynamite, the flame items, the defuser (real right-clicks through the special-tool
 * dispatch plus the creeper / glyphid entity interactions) and the unblocked recipes.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class DetonGameTests {

    @GameTest(template = "empty", batch = "deton1")
    public static void detonationBlocksAndItemsKeepOriginalValues(GameTestHelper helper) throws IOException {
        ServerLevel level = helper.getLevel();
        checkDetBlock(helper, "det_cord", true);
        checkDetBlock(helper, "det_charge", false);
        if (DetExplosiveBlock.POP_FUSE != 0 || DetCordBlock.EXPLOSION_STRENGTH != 1.5F
                || DetChargeBlock.BLAST_RADIUS != 15F || DetChargeBlock.RESOLUTION != 64) {
            helper.fail("A detonation constant changed"); return;
        }
        Item semtex = registryItem("ingot_semtex");
        if (!(semtex instanceof NukeLoreItem) || new ItemStack(semtex).getMaxStackSize() != 64
                || semtex.getFoodProperties() == null || semtex.getFoodProperties().getNutrition() != 4
                || Float.compare(semtex.getFoodProperties().getSaturationModifier(), 5.0F) != 0
                || semtex.getFoodProperties().canAlwaysEat()) {
            helper.fail("ingot_semtex is not ItemLemon(4, 5, true)"); return;
        }
        if (!new ItemStack(semtex).is(tag("ingots/plastic_explosive"))
                || !new ItemStack(registryItem("ingot_c4")).is(tag("ingots/plastic_explosive"))) {
            helper.fail("The plastic-explosive ingot tag is wrong"); return;
        }
        Item stick = registryItem("stick_dynamite");
        if (!(stick instanceof StickDynamiteItem) || new ItemStack(stick).getMaxStackSize() != 16
                || StickDynamiteItem.FUSE_SECONDS != 3 || StickDynamiteItem.FUSE_TICKS != 60
                || StickDynamiteItem.BLAST_RADIUS != 5F || StickDynamiteItem.ENTITY_DAMAGE != 15F) {
            helper.fail("stick_dynamite lost its ItemGrenadeDynamite(3) values"); return;
        }
        for (String flame : new String[]{"flame_pony", "flame_conspiracy", "flame_politics", "flame_opinion"}) {
            Item item = registryItem(flame);
            if (!(item instanceof NukeLoreItem) || new ItemStack(item).getMaxStackSize() != 64) {
                helper.fail(flame + " is not a plain lore item"); return;
            }
            if (!checkItemAsset(helper, flame, flame)) return;
        }
        Item defuser = registryItem("defuser");
        if (!(defuser instanceof DefuserItem) || new ItemStack(defuser).getMaxStackSize() != 1
                || defuser.getMaxDamage() != 100
                || SpecialToolType.getType(new ItemStack(defuser)) != SpecialToolType.DEFUSER) {
            helper.fail("defuser is not the DEFUSER special tool with 100 durability"); return;
        }
        if (SpecialToolType.getType(new ItemStack(stick)) != null) {
            helper.fail("stick_dynamite must not resolve as a special tool"); return;
        }
        if (DetonRegistration.creativeItems().size() != 9) {
            helper.fail("Expected 9 creative entries, got " + DetonRegistration.creativeItems().size()); return;
        }
        for (String id : new String[]{"ingot_semtex", "stick_dynamite", "defuser"}) {
            if (!checkItemAsset(helper, id, id)) return;
        }
        for (String texture : new String[]{"det_cord", "det_charge"}) {
            if (!isPng("/assets/hbm/textures/block/" + texture + ".png")) {
                helper.fail("Missing block texture " + texture); return;
            }
        }
        if (BuiltInRegistries.ENTITY_TYPE.get(id("entity_grenade_bouncy_generic")) != DetonRegistration.DYNAMITE_ENTITY.get()
                || DetonRegistration.DYNAMITE_ENTITY.get().getDimensions().width != 0.25F
                || DetonRegistration.DYNAMITE_ENTITY.get().getDimensions().height != 0.25F) {
            helper.fail("The bouncy grenade entity is not registered with its original size"); return;
        }
        // IDetConnectible query, as the original cord renderer used it.
        BlockPos p = site(level, 0);
        level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(p.east(), DetonRegistration.DET_CORD.get().defaultBlockState());
        level.setBlockAndUpdate(p.east(2), DetonRegistration.DET_CHARGE.get().defaultBlockState());
        if (!IDetConnectible.isConnectible(level, p.east(), Direction.EAST)
                || !IDetConnectible.isConnectible(level, p.east(2), Direction.WEST)
                || IDetConnectible.isConnectible(level, p, Direction.EAST)) {
            helper.fail("IDetConnectible answers changed"); return;
        }
        level.removeBlock(p, false);
        level.removeBlock(p.east(), false);
        level.removeBlock(p.east(2), false);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "deton1")
    public static void defuserToolValuesAndCraftingRemainder(GameTestHelper helper) {
        ItemStack stack = new ItemStack(registryItem("defuser"));
        DefuserItem defuser = (DefuserItem) stack.getItem();
        if (!defuser.hasCraftingRemainingItem(stack)) {
            helper.fail("The defuser lost its crafting container item"); return;
        }
        ItemStack remainder = defuser.getCraftingRemainingItem(stack.copy());
        if (!remainder.is(defuser) || remainder.getDamageValue() != 1 || stack.getDamageValue() != 0) {
            helper.fail("Crafting with the defuser must return it with one extra damage point"); return;
        }
        if (defuser.isValidRepairItem(stack, new ItemStack(Items.IRON_INGOT))
                || defuser.isValidRepairItem(new ItemStack(Items.IRON_INGOT), stack)) {
            helper.fail("The defuser must stay unrepairable (setNoRepair)"); return;
        }
        if (defuser.toolType() != SpecialToolType.DEFUSER) {
            helper.fail("The defuser dispatches the wrong tool type"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "deton1")
    public static void defuserDisarmsAndDismantlesCharge(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos p = site(level, 1);
        level.setBlockAndUpdate(p.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(p, ExplosivesRegistration.CHARGE_C4.get().defaultBlockState());
        if (!(level.getBlockEntity(p) instanceof ChargeBlockEntity charge)) {
            helper.fail("The charge block entity was not created"); return;
        }
        charge.timer = 100;
        charge.started = true;
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(registryItem("defuser"));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        DefuserItem defuser = (DefuserItem) stack.getItem();
        var hit = new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false);
        if (!defuser.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction()) {
            helper.fail("The defuser right-click on a started charge did nothing"); return;
        }
        if (charge.started || !level.getBlockState(p).is(ExplosivesRegistration.CHARGE_C4.get())
                || stack.getDamageValue() != 1) {
            helper.fail("The defuser must only disarm a started charge and wear one point"); return;
        }
        if (!defuser.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction()) {
            helper.fail("The second defuser right-click did nothing"); return;
        }
        List<ItemEntity> drops = near(level, p, ItemEntity.class);
        boolean dropped = drops.stream().anyMatch(drop -> drop.getItem().is(ExplosivesRegistration.CHARGE_C4_ITEM.get())
                && drop.getItem().getCount() == 1);
        drops.forEach(Entity::discard);
        level.removeBlock(p.below(), false);
        player.discard();
        if (!level.isEmptyBlock(p) || !dropped || stack.getDamageValue() != 2) {
            helper.fail("The defuser must dismantle an unstarted charge into its item"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "deton1")
    public static void defuserDismantlesFissureCrashedAndTnt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos fissure = site(level, 2);
        level.setBlockAndUpdate(fissure, Bombs2Registration.FISSURE_BOMB.get().defaultBlockState());
        if (!useDefuser(helper, level, fissure, 1)) return;
        if (!level.isEmptyBlock(fissure) || !near(level, fissure, ItemEntity.class).stream()
                .anyMatch(drop -> drop.getItem().is(Bombs2Registration.FISSURE_BOMB.get().asItem()))) {
            helper.fail("The defuser must dismantle the fissure bomb into its item"); return;
        }
        near(level, fissure, ItemEntity.class).forEach(Entity::discard);

        BlockPos crashed = site(level, 3);
        level.setBlockAndUpdate(crashed, Bombs2Registration.CRASHED_BOMB.get().defaultBlockState());
        if (!useDefuser(helper, level, crashed, 1)) return;
        if (!level.isEmptyBlock(crashed) || !near(level, crashed, ItemEntity.class).stream()
                .anyMatch(drop -> drop.getItem().is(registryItem("egg_balefire_shard")))) {
            helper.fail("The defuser must salvage the dud (type 0: one balefire shard)"); return;
        }
        near(level, crashed, ItemEntity.class).forEach(Entity::discard);

        BlockPos tnt = site(level, 4);
        level.setBlockAndUpdate(tnt, ExplosivesRegistration.TNT.get().defaultBlockState());
        if (!useDefuser(helper, level, tnt, 1)) return;
        if (!level.isEmptyBlock(tnt) || !near(level, tnt, ItemEntity.class).stream()
                .anyMatch(drop -> drop.getItem().is(ExplosivesRegistration.TNT_ITEM.get()))) {
            helper.fail("The defuser must dismantle TNT into its item (BlockTNTBase.onScrew)"); return;
        }
        near(level, tnt, ItemEntity.class).forEach(Entity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "deton1")
    public static void detCordAndDetChargeExplodeLikeOriginal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // det_cord: neighbouring redstone, vanilla fire explosion of strength 1.5.
        BlockPos cord = site(level, 5);
        level.setBlockAndUpdate(cord.east(), Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(cord, DetonRegistration.DET_CORD.get().defaultBlockState());
        level.setBlockAndUpdate(cord.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        // The vanilla fire explosion may leave fire in the cord cell; that still proves it fired.
        boolean cordGone = level.isEmptyBlock(cord) || level.getBlockState(cord).is(Blocks.FIRE);
        boolean dirtGone = level.isEmptyBlock(cord.east());
        level.removeBlock(cord.below(), false);
        clearFire(level, cord);
        if (!cordGone) {
            helper.fail("det_cord did not explode on the neighbouring redstone signal"); return;
        }
        if (!dirtGone) {
            helper.fail("det_cord explosion did not destroy the neighbouring dirt"); return;
        }
        // det_charge: detonator entry point, radius 15 destruction around it.
        BlockPos charge = site(level, 6);
        level.setBlockAndUpdate(charge.east(), Blocks.OAK_PLANKS.defaultBlockState());
        level.setBlockAndUpdate(charge, DetonRegistration.DET_CHARGE.get().defaultBlockState());
        ((BombBlock) DetonRegistration.DET_CHARGE.get()).explode(level, charge);
        boolean chargeGone = level.isEmptyBlock(charge);
        boolean planksGone = level.isEmptyBlock(charge.east());
        if (!chargeGone || !planksGone) {
            helper.fail("det_charge must be removed and destroy the neighbouring planks"); return;
        }
        // Chain behaviour: both blocks prime a zero-fuse entity when caught in an explosion.
        BlockPos chainCord = site(level, 7);
        level.setBlockAndUpdate(chainCord, DetonRegistration.DET_CORD.get().defaultBlockState());
        DetonRegistration.DET_CORD.get().wasExploded(level, chainCord, null);
        var cordPrimed = near(level, chainCord, PrimedExplosiveEntity.class);
        cordPrimed.forEach(Entity::discard);
        level.removeBlock(chainCord, false);
        BlockPos chainCharge = site(level, 8);
        level.setBlockAndUpdate(chainCharge, DetonRegistration.DET_CHARGE.get().defaultBlockState());
        DetonRegistration.DET_CHARGE.get().wasExploded(level, chainCharge, null);
        var chargePrimed = near(level, chainCharge, PrimedExplosiveEntity.class);
        chargePrimed.forEach(Entity::discard);
        level.removeBlock(chainCharge, false);
        if (cordPrimed.stream().noneMatch(e -> e.fuse == 0 && e.getBomb() == DetonRegistration.DET_CORD.get())
                || chargePrimed.stream().noneMatch(e -> e.fuse == 0 && e.getBomb() == DetonRegistration.DET_CHARGE.get())) {
            helper.fail("Both det blocks must chain-prime with fuse 0"); return;
        }
        if (((DetCordBlock) DetonRegistration.DET_CORD.get()).detonatorTriggerable()
                || !((DetChargeBlock) DetonRegistration.DET_CHARGE.get()).detonatorTriggerable()) {
            helper.fail("Only det_charge may be detonator-triggerable (IBomb)"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "deton1")
    public static void semtexStickFlameItemsAndCraftingRecipes(GameTestHelper helper) {
        var manager = helper.getLevel().getRecipeManager();
        String[][] table = {
                {"det_cord", "det_cord", "4"}, {"det_charge", "det_charge", "1"},
                {"det_nuke", "det_nuke", "1"}, {"det_miner_12", "det_miner", "12"},
                {"flame_pony", "flame_pony", "1"}, {"flame_politics", "flame_politics", "1"},
                {"flame_opinion", "flame_opinion", "1"}, {"flame_war", "flame_war", "1"},
                {"defuser", "defuser", "1"}, {"ingot_semtex", "ingot_semtex", "3"},
                {"stick_dynamite", "stick_dynamite", "4"}, {"stick_tnt", "stick_tnt", "4"},
                {"stick_semtex", "stick_semtex", "4"}, {"stick_c4", "stick_c4", "4"},
                {"tnt_ntm", "tnt_ntm", "1"}, {"dynamite", "dynamite", "1"},
                {"semtex", "semtex", "1"}, {"c4", "c4", "1"},
                {"charge_dynamite", "charge_dynamite", "1"}, {"charge_miner", "charge_miner", "1"},
                {"charge_semtex", "charge_semtex", "1"}, {"charge_c4", "charge_c4", "1"},
                {"ammo_arty_phosphorus_multi", "ammo_arty_phosphorus_multi", "1"},
                {"ammo_arty_mini_nuke_multi", "ammo_arty_mini_nuke_multi", "1"},
                {"solid_fuel_presto_triplet_bf", "solid_fuel_presto_triplet_bf", "1"},
                {"block_semtex", "block_semtex", "1"}, {"ingot_semtex_from_block", "ingot_semtex", "9"},
                {"block_c4", "block_c4", "1"}, {"ingot_c4_from_block", "ingot_c4", "9"}};
        for (String[] row : table) {
            var recipe = manager.byKey(id(row[0])).orElse(null);
            if (recipe == null) { helper.fail("Missing crafting recipe " + row[0]); return; }
            var result = recipe.getResultItem(helper.getLevel().registryAccess());
            if (!result.is(registryItem(row[1])) || result.getCount() != Integer.parseInt(row[2])) {
                helper.fail(row[0] + " crafts " + result + " instead of " + row[1] + " x" + row[2]); return;
            }
        }
        if (!anyIngredient(helper, "defuser", "ingot_polymer") || !anyIngredient(helper, "defuser", "plate_steel")
                || !anyIngredient(helper, "defuser", "ingot_bakelite")) {
            helper.fail("The defuser recipe lost its plastic/steel-plate inputs"); return;
        }
        if (!anyIngredient(helper, "det_charge", "det_cord") || !anyIngredient(helper, "det_charge", "ingot_semtex")
                || !anyIngredient(helper, "det_charge", "ingot_c4") || !anyIngredient(helper, "det_charge", "plate_steel")) {
            helper.fail("The det_charge recipe lost an input"); return;
        }
        if (!anyIngredient(helper, "flame_war", "flame_pony") || !anyIngredient(helper, "flame_war", "flame_conspiracy")
                || !anyIngredient(helper, "flame_war", "flame_politics") || !anyIngredient(helper, "flame_war", "flame_opinion")) {
            helper.fail("The Flame War recipe lost a flame item"); return;
        }
        if (!anyIngredient(helper, "ammo_arty_phosphorus_multi", "det_cord")
                || !anyIngredient(helper, "ammo_arty_mini_nuke_multi", "det_cord")
                || !anyIngredient(helper, "ammo_arty_phosphorus_multi", "ingot_phosphorus")
                || !anyIngredient(helper, "solid_fuel_presto_triplet_bf", "ingot_c4")) {
            helper.fail("An arty/presto recipe lost a deton input"); return;
        }
        if (!anyIngredient(helper, "ingot_semtex", "niter") || !anyIngredient(helper, "stick_dynamite", "safety_fuse")
                || !anyIngredient(helper, "stick_dynamite", "ball_dynamite")
                || !anyIngredient(helper, "stick_tnt", "det_cord") || !anyIngredient(helper, "stick_semtex", "ingot_semtex")) {
            helper.fail("A stick/semtex recipe lost an input"); return;
        }
        if (StickDynamiteItem.FUSE_TICKS != 60) {
            helper.fail("The dynamite fuse changed"); return;
        }
        checkStickThrow(helper);
    }

    @GameTest(template = "empty", batch = "deton1")
    public static void assemblyRecipesKeepOriginalValues(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AssemblyRecipe lenses = assemblyRecipe(helper, "explosive_lenses");
        if (lenses.duration() != 400 || lenses.power() != 100L || lenses.inputCount() != 5
                || lenses.count(0) != 8 || lenses.count(1) != 4 || lenses.count(2) != 2
                || lenses.count(3) != 16 || lenses.count(4) != 2
                || !lenses.input(0).test(new ItemStack(registryItem("plate_aluminium")))
                || !lenses.input(1).test(new ItemStack(registryItem("ingot_semtex")))
                || !lenses.input(1).test(new ItemStack(registryItem("ingot_c4")))
                || !lenses.input(2).test(new ItemStack(registryItem("neutron_reflector")))
                || !lenses.input(3).test(new ItemStack(registryItem("ball_tatb")))
                || !lenses.input(4).test(new ItemStack(registryItem("ingot_rubber")))
                || !lenses.output().is(registryItem("explosive_lenses"))) {
            helper.fail("ass.explosivelenses2 does not carry the original values"); return;
        }
        AssemblyRecipe he = assemblyRecipe(helper, "ammo_himars_standard_he");
        if (he.duration() != 100 || he.power() != 100L || he.inputCount() != 6
                || he.count(0) != 24 || he.count(1) != 24 || he.count(2) != 48
                || he.count(3) != 18 || he.count(4) != 48 || he.count(5) != 6
                || !he.input(1).test(new ItemStack(registryItem("ingot_polymer")))
                || !he.input(3).test(new ItemStack(registryItem("ingot_c4")))
                || !he.input(4).test(new ItemStack(registryItem("ball_tnt")))
                || !he.input(5).test(new ItemStack(registryItem("circuit_basic")))
                || !he.output().is(registryItem("ammo_himars_standard_he"))) {
            helper.fail("ass.himarssmallhe does not carry the original values"); return;
        }
        AssemblyRecipe taint = assemblyRecipe(helper, "mp_warhead_10_taint");
        if (taint.duration() != 100 || taint.power() != 100L || taint.inputCount() != 4
                || taint.count(0) != 1 || taint.count(1) != 12 || taint.count(2) != 2 || taint.count(3) != 12
                || !taint.input(2).test(new ItemStack(registryItem("det_cord")))
                || taint.inputFluid() != HbmFluids.fromName("WATZ") || taint.inputFluidAmount() != 1000
                || !taint.output().is(registryItem("mp_warhead_10_taint"))) {
            helper.fail("ass.mpw10taint does not carry the original values"); return;
        }
        AssemblyRecipe cloud = assemblyRecipe(helper, "mp_warhead_10_cloud");
        if (cloud.duration() != 100 || cloud.power() != 100L || cloud.inputCount() != 4
                || cloud.count(3) != 16 || !cloud.input(2).test(new ItemStack(registryItem("det_cord")))
                || !cloud.output().is(registryItem("mp_warhead_10_cloud"))) {
            helper.fail("ass.mpw10cloud does not carry the original values"); return;
        }
        if (level.getRecipeManager().byKey(id("assembly/early_explosive_lenses")).isPresent()
                || level.getRecipeManager().byKey(id("assembly/mine_naval")).isPresent()) {
            helper.fail("ass.explosivelenses1 / ass.minenaval must stay absent (BIGMT plate / steel pipe)"); return;
        }
        if (AssemblyRecipes.all(level).size() != 527
                || AssemblyRecipes.available(level, AssemblyRecipes.POOL_PLATES).size() != 524) {
            helper.fail("Assembly counts are " + AssemblyRecipes.all(level).size() + "/"
                    + AssemblyRecipes.available(level, AssemblyRecipes.POOL_PLATES).size()
                    + " instead of 527/524"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "deton1")
    public static void defuserEntityInteractionsMatchOriginal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(registryItem("defuser"));
        DefuserItem defuser = (DefuserItem) stack.getItem();

        // Ticking structure column: far-site chunks are not entity-accessible to queries.
        BlockPos creeperPos = helper.absolutePos(new BlockPos(1, 1, 1));
        Creeper creeper = new Creeper(EntityType.CREEPER, level);
        creeper.moveTo(creeperPos.getX() + 0.5D, creeperPos.getY(), creeperPos.getZ() + 0.5D, 0F, 0F);
        level.addFreshEntity(creeper);
        var result = defuser.interactLivingEntity(stack, player, creeper, InteractionHand.MAIN_HAND);
        java.util.List<ItemEntity> creepDrops = near(level, creeperPos, ItemEntity.class);
        boolean fuseDropped = creepDrops.stream()
                .anyMatch(drop -> drop.getItem().is(registryItem("safety_fuse")));
        String creepDropText = creepDrops.stream().map(drop -> drop.getItem().toString()).toList().toString();
        creepDrops.forEach(Entity::discard);
        float creeperHealth = creeper.getHealth();
        creeper.discard();
        if (!result.consumesAction()) {
            helper.fail("Creeper castration did not consume the interaction (result=" + result + ")"); return;
        }
        if (creeper.getSwellDir() != -1) {
            helper.fail("Creeper swell dir is " + creeper.getSwellDir() + " instead of -1"); return;
        }
        if (!creeper.getPersistentData().getBoolean("hfr_defused")) {
            helper.fail("Creeper lost its hfr_defused tag"); return;
        }
        if (!fuseDropped) {
            StringBuilder allDrops = new StringBuilder();
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof ItemEntity itemEntity) {
                    allDrops.append(itemEntity.getItem()).append('@').append(itemEntity.blockPosition()).append(';');
                }
            }
            helper.fail("Castrated creeper dropped no safety_fuse; nearby drops=" + creepDropText
                    + " allItemEntities=" + allDrops
                    + " creeperPos=" + creeper.blockPosition() + " site=" + creeperPos); return;
        }
        if (Math.abs(creeperHealth - (creeper.getMaxHealth() - 1F)) > 0.01F) {
            helper.fail("Castrated creeper health is " + creeperHealth + " instead of max-1"); return;
        }
        if (stack.getDamageValue() != 0) {
            helper.fail("Entity interaction must not wear the defuser"); return;
        }

        BlockPos glyphPos = creeperPos.above(10);
        EntityGlyphidNuclear john = Glyphid2Registration.GLYPHID_NUCLEAR.get().create(level);
        john.moveTo(glyphPos.getX() + 0.5D, glyphPos.getY(), glyphPos.getZ() + 0.5D, 0F, 0F);
        level.addFreshEntity(john);
        john.deathTicks = 3;
        Zombie victim = new Zombie(EntityType.ZOMBIE, level);
        victim.moveTo(glyphPos.east().getX() + 0.5D, glyphPos.getY(), glyphPos.getZ() + 0.5D, 0F, 0F);
        level.addFreshEntity(victim);
        level.setBlockAndUpdate(glyphPos.west(), Blocks.OAK_PLANKS.defaultBlockState());
        var glyphResult = defuser.interactLivingEntity(stack, player, john, InteractionHand.MAIN_HAND);
        boolean demoDropped = near(level, glyphPos, ItemEntity.class).stream()
                .anyMatch(drop -> drop.getItem().is(EnumAmmo.NUKE_DEMO.asItem()));
        boolean planksIntact = level.getBlockState(glyphPos.west()).is(Blocks.OAK_PLANKS);
        float victimHealth = victim.getHealth();
        near(level, glyphPos, ItemEntity.class).forEach(Entity::discard);
        victim.discard();
        level.removeBlock(glyphPos.west(), false);
        if (!glyphResult.consumesAction() || !john.isRemoved() || !demoDropped || !planksIntact
                || victimHealth >= victim.getMaxHealth() - 5F) {
            helper.fail("The dying-glyphid defuser branch does not match the original"); return;
        }

        BlockPos alivePos = creeperPos.above(20);
        EntityGlyphidNuclear alive = Glyphid2Registration.GLYPHID_NUCLEAR.get().create(level);
        alive.moveTo(alivePos.getX() + 0.5D, alivePos.getY(), alivePos.getZ() + 0.5D, 0F, 0F);
        level.addFreshEntity(alive);
        var aliveResult = defuser.interactLivingEntity(stack, player, alive, InteractionHand.MAIN_HAND);
        boolean aliveDropped = near(level, alivePos, ItemEntity.class).stream()
                .anyMatch(drop -> drop.getItem().is(EnumAmmo.NUKE_DEMO.asItem()));
        alive.discard();
        if (!aliveResult.consumesAction() || aliveDropped) {
            helper.fail("A living glyphid must answer the defuser without exploding"); return;
        }
        player.discard();
        helper.succeed();
    }

    /* ------------------------------------------------------------------ helpers */

    private static void checkDetBlock(GameTestHelper helper, String id, boolean cord) {
        Block block = registryBlock(id);
        if (block == Blocks.AIR) { helper.fail("Missing block " + id); return; }
        if (cord ? !(block instanceof DetCordBlock) : !(block instanceof DetChargeBlock)) {
            helper.fail(id + " has the wrong block class"); return;
        }
        if (block.getExplosionResistance() != 0F
                || block.defaultBlockState().getDestroySpeed(helper.getLevel(), BlockPos.ZERO) != 0.1F) {
            helper.fail(id + " lost its original hardness 0.1 / resistance 0"); return;
        }
        var drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(),
                helper.absolutePos(BlockPos.ZERO), null);
        if (drops.size() != 1 || !drops.get(0).is(block.asItem())) {
            helper.fail(id + " lost its self-drop loot table"); return;
        }
    }

    /** One real defuser right-click through {@code SpecialToolItem.useOn}; expects exactly the damage. */
    private static boolean useDefuser(GameTestHelper helper, ServerLevel level, BlockPos pos, int expectedDamage) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(registryItem("defuser"));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var result = ((DefuserItem) stack.getItem()).useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        boolean ok = result.consumesAction() && stack.getDamageValue() == expectedDamage;
        if (!ok) helper.fail("The defuser right-click on " + pos + " did not apply with one damage point");
        player.discard();
        return ok;
    }

    private static void checkStickThrow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(registryItem("stick_dynamite"), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        ((StickDynamiteItem) stack.getItem()).use(level, player, InteractionHand.MAIN_HAND);
        List<DynamiteStickEntity> thrown = level.getEntitiesOfClass(DynamiteStickEntity.class,
                new AABB(player.position(), player.position()).inflate(4D));
        if (thrown.isEmpty() || stack.getCount() != 1) {
            helper.fail("Throwing must spawn the entity and consume one stick"); return;
        }
        DynamiteStickEntity entity = thrown.get(0);
        BlockPos p = site(level, 12);
        BlockPos wall = p.offset(3, 0, 0);
        level.setBlockAndUpdate(wall, Blocks.OAK_PLANKS.defaultBlockState());
        entity.setPos(wall.getX() - 0.6D, wall.getY() + 0.5D, wall.getZ() + 0.5D);
        entity.setDeltaMovement(new Vec3(1.2D, 0D, 0D));
        entity.tick();
        boolean bounced = entity.getDeltaMovement().x < 0D;
        level.removeBlock(wall, false);
        if (!bounced) {
            helper.fail("The dynamite stick must bounce off walls (bounce mod 0.5)"); return;
        }
        entity.timer = 0;
        Vec3 center = p.getCenter();
        level.setBlockAndUpdate(p.west(), Blocks.OAK_PLANKS.defaultBlockState());
        Zombie victim = new Zombie(EntityType.ZOMBIE, level);
        victim.moveTo(p.east().getX() + 0.5D, p.getY(), p.getZ() + 0.5D, 0F, 0F);
        level.addFreshEntity(victim);
        for (int i = 1; i < StickDynamiteItem.FUSE_TICKS; i++) {
            entity.setPos(center.x, center.y, center.z);
            entity.setDeltaMovement(Vec3.ZERO);
            entity.tick();
            if (entity.isRemoved()) {
                helper.fail("The dynamite stick exploded before tick 60"); return;
            }
        }
        if (entity.timer != StickDynamiteItem.FUSE_TICKS - 1) {
            helper.fail("The dynamite timer does not count original ticks"); return;
        }
        entity.setPos(center.x, center.y, center.z);
        entity.setDeltaMovement(Vec3.ZERO);
        entity.tick();
        boolean planksIntact = level.getBlockState(p.west()).is(Blocks.OAK_PLANKS);
        boolean hurt = victim.getHealth() <= victim.getMaxHealth() - 10F;
        victim.discard();
        level.removeBlock(p.west(), false);
        player.discard();
        if (!entity.isRemoved() || !planksIntact || !hurt) {
            helper.fail("The dynamite explosion must hurt entities only (no block processor) at tick 60");
            return;
        }
        helper.succeed();
    }

    private static boolean anyIngredient(GameTestHelper helper, String recipePath, String itemPath) {
        var recipe = helper.getLevel().getRecipeManager().byKey(id(recipePath)).orElse(null);
        if (recipe == null) return false;
        ItemStack probe = new ItemStack(registryItem(itemPath));
        return recipe.getIngredients().stream().anyMatch(ingredient -> ingredient.test(probe));
    }

    private static AssemblyRecipe assemblyRecipe(GameTestHelper helper, String name) {
        return (AssemblyRecipe) helper.getLevel().getRecipeManager()
                .byKey(id("assembly/" + name))
                .filter(candidate -> candidate instanceof AssemblyRecipe)
                .orElseThrow(() -> new IllegalStateException("Missing assembly recipe " + name));
    }

    private static void clearFire(ServerLevel level, BlockPos around) {
        for (BlockPos pos : BlockPos.betweenClosed(around.offset(-2, -1, -2), around.offset(2, 2, 2))) {
            if (level.getBlockState(pos).is(Blocks.FIRE)) level.removeBlock(pos, false);
        }
    }

    private static boolean checkItemAsset(GameTestHelper helper, String id, String texture) throws IOException {
        if (!isPng("/assets/hbm/textures/item/" + texture + ".png")) {
            helper.fail("Missing texture " + texture + " for " + id);
            return false;
        }
        String model = readText("/assets/hbm/models/item/" + id + ".json");
        if (model == null || !model.contains("\"layer0\": \"hbm:item/" + texture + "\"")) {
            helper.fail("Wrong item model for " + id);
            return false;
        }
        return true;
    }

    private static <T extends Entity> List<T> near(ServerLevel level, BlockPos pos, Class<T> type) {
        return level.getEntitiesOfClass(type, new AABB(pos).inflate(4D), Entity::isAlive);
    }

    private static BlockPos site(ServerLevel level, int index) {
        BlockPos pos = new BlockPos(12000 + 128 * index, 208, 12000);
        level.getChunkAt(pos);
        return pos;
    }

    private static boolean isPng(String path) throws IOException {
        byte[] header = new byte[8];
        try (InputStream in = DetonGameTests.class.getResourceAsStream(path)) {
            if (in == null || in.read(header) != 8) return false;
        }
        return java.util.Arrays.equals(header, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
    }

    private static String readText(String path) throws IOException {
        try (InputStream in = DetonGameTests.class.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    private static Block registryBlock(String path) {
        return BuiltInRegistries.BLOCK.get(id(path));
    }

    private static Item registryItem(String path) {
        return BuiltInRegistries.ITEM.get(id(path));
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation("forge", path));
    }
}
