package com.hbm.port.block.jungle;

import com.hbm.port.HbmPort;
import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.entity.mob.EntityRubble;
import com.hbm.port.entity.mob.botprime.EntityBOTPrimeBody;
import com.hbm.port.entity.mob.botprime.EntityBOTPrimeHead;
import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.ArmorAbilityHandler;
import com.hbm.port.weapon.BeamBulletEntity;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.GunRegistration;
import com.hbm.port.weapon.RocketsRegistration;
import com.hbm.port.world.loot.LootGenerator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Jungle2GameTests {
    private static final InteractionHand HAND = InteractionHand.MAIN_HAND;

    private static BlockPos pos(GameTestHelper h) { return h.absolutePos(new BlockPos(1, 1, 1)); }

    private static BlockHitResult hit(BlockPos pos, Direction face) {
        return new BlockHitResult(pos.getCenter(), face, pos, false);
    }

    private static Item item(String name) { return ForgeRegistries.ITEMS.getValue(JungleRegistration.id(name)); }

    private static Block block(String name) { return ForgeRegistries.BLOCKS.getValue(JungleRegistration.id(name)); }

    private static boolean screenClassPresent(String className) {
        return Jungle2GameTests.class.getClassLoader().getResource(className) != null;
    }

    @GameTest(template = "empty", batch = "jungle2")
    public static void redKeyholeWorldgenFeature(GameTestHelper h) {
        var access = h.getLevel().registryAccess();
        var configured = access.registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getOptional(Jungle2Registration.id("stone_keyhole")).orElse(null);
        h.assertTrue(configured != null, "stone_keyhole configured feature");
        h.assertTrue(configured.config() instanceof OreConfiguration, "keyhole is an ore feature");
        OreConfiguration ore = (OreConfiguration) configured.config();
        h.assertTrue(ore.size == 1 && ore.targetStates.size() == 1, "keyhole single block");
        var target = ore.targetStates.get(0);
        h.assertTrue(target.state.is(block("stone_keyhole")), "keyhole replaces with stone_keyhole");
        h.assertTrue(target.target.test(Blocks.STONE.defaultBlockState(), RandomSource.create())
                && !target.target.test(Blocks.DEEPSLATE.defaultBlockState(), RandomSource.create()), "keyhole only replaces stone");
        var placed = access.registryOrThrow(Registries.PLACED_FEATURE)
                .getOptional(Jungle2Registration.id("stone_keyhole")).orElse(null);
        h.assertTrue(placed != null && placed.feature().value() == configured, "keyhole placed feature resolves configured");
        var rarity = placed.placement().stream().filter(modifier -> modifier instanceof RarityFilter)
                .findFirst().orElse(null);
        var height = placed.placement().stream().filter(modifier -> modifier instanceof HeightRangePlacement)
                .findFirst().orElse(null);
        h.assertTrue(rarity != null && height != null, "keyhole rarity and height placement");
        JsonElement rarityJson = RarityFilter.CODEC.encodeStart(JsonOps.INSTANCE, (RarityFilter) rarity).result().orElseThrow();
        JsonElement heightJson = HeightRangePlacement.CODEC.encodeStart(JsonOps.INSTANCE, (HeightRangePlacement) height).result().orElseThrow();
        h.assertTrue(rarityJson.toString().contains("\"chance\":4"), "keyhole rarity 1-in-4: " + rarityJson);
        h.assertTrue(heightJson.toString().contains("\"absolute\":12") && heightJson.toString().contains("\"absolute\":35"), "keyhole heights 12..35: " + heightJson);
        Holder<Biome> plains = access.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS);
        boolean inBiome = plains.value().getGenerationSettings().features().stream()
                .flatMap(set -> set.stream()).anyMatch(entry -> entry.value() == placed);
        h.assertTrue(inBiome, "stone_keyhole biome modifier applied");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "jungle2")
    public static void spikesDamageSourceAndTrap(GameTestHelper h) {
        var level = h.getLevel();
        var source = SpikesDamageType.of(level);
        h.assertTrue(source.getMsgId().equals("spikes"), "spikes message id");
        h.assertTrue(source.is(DamageTypeTags.BYPASSES_ARMOR), "spikes bypasses armor");
        h.assertTrue(!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY), "spikes is not absolute");
        var pos = pos(h);
        var trapPos = pos.above(2);
        var trap = JungleRegistration.TRAP.get().defaultBlockState().setValue(TrappedBrick.META, TrappedBrick.Trap.SPIKES.ordinal());
        level.setBlockAndUpdate(trapPos, trap);
        Zombie zombie = new Zombie(level);
        zombie.setPos(trapPos.getCenter().x, trapPos.getY() + 1, trapPos.getCenter().z);
        level.addFreshEntity(zombie);
        float before = zombie.getHealth();
        trap.getBlock().stepOn(level, trapPos, trap, h.makeMockPlayer());
        h.assertTrue(zombie.getHealth() == before - 10F, "spikes trap dealt 10");
        h.assertTrue(level.getBlockState(trapPos).is(DecoRegistration.BRICK_JUNGLE.get()), "spikes trap reset");
        zombie.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "jungle2")
    public static void corruptedShaftPedestalAndReward(GameTestHelper h) {
        var level = h.getLevel();
        var pos = pos(h).above(60);
        var base = pos.south(4).below(12);
        var state = JungleRegistration.RED.get().defaultBlockState().setValue(RedBrick.META, 15);
        level.setBlockAndUpdate(pos, state);
        RedBrick.corruptedImpact(level, hit(pos, Direction.NORTH));
        var wall = state.setValue(RedBrick.META, 6);
        int walls = 0;
        int air = 0;
        for (var p : BlockPos.betweenClosed(base.offset(-4, 0, -4), base.offset(4, 14, 4))) {
            if (level.getBlockState(p) == wall) walls++;
        }
        for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) for (int y = 1; y <= 13; y++) {
            if (level.isEmptyBlock(base.offset(x, y, z))) air++;
        }
        h.assertTrue(walls == 550, "shaft wall count " + walls);
        h.assertTrue(air == 636, "shaft interior air " + air);
        h.assertTrue(level.getBlockState(pos).isAir(), "entrance destroyed");
        var pedestalPos = base.above();
        h.assertTrue(level.getBlockState(pedestalPos).is(block("pedestal")), "shaft pedestal");
        var rewardTag = level.getBlockEntity(pedestalPos).saveWithoutMetadata().getCompound("item");
        ItemStack reward = ItemStack.of(rewardTag);
        h.assertTrue(isShaftReward(reward), "shaft reward " + reward);
        var first = RedBrick.shaftReward(RandomSource.create(42L));
        var second = RedBrick.shaftReward(RandomSource.create(42L));
        h.assertTrue(ItemStack.isSameItemSameTags(first, second) && first.getCount() == second.getCount(), "shaft reward deterministic");
        Set<String> seen = new HashSet<>();
        for (long seed = 0; seed < 90; seed++) {
            ItemStack roll = RedBrick.shaftReward(RandomSource.create(seed));
            h.assertTrue(isShaftReward(roll), "shaft pool seed " + seed);
            seen.add(roll.getItem().toString() + "x" + roll.getCount());
        }
        h.assertTrue(seen.size() == 3, "shaft pool covers all three entries: " + seen);
        for (var p : BlockPos.betweenClosed(base.offset(-4, 0, -4), base.offset(4, 14, 4))) {
            if (level.getBlockState(p) == wall || p.equals(pedestalPos)) level.removeBlock(p, false);
        }
        h.succeed();
    }

    private static boolean isShaftReward(ItemStack stack) {
        return (stack.is(item("item_secret_aberrator")) && stack.getCount() == 2)
                || (stack.is(item("item_secret_folly")) && stack.getCount() == 2)
                || (stack.is(item("blueprint_folder_secret")) && stack.getCount() == 1);
    }

    @GameTest(template = "empty", batch = "jungle2")
    public static void corruptedLaserBeamBuildsShaft(GameTestHelper h) {
        var level = h.getLevel();
        h.assertTrue(RocketsRegistration.LASER.corrupted, "laser config corrupted");
        h.assertTrue(!GunRegistration.B92_BULLET.corrupted, "ordinary config not corrupted");
        var pos = pos(h).above(30);
        level.setBlockAndUpdate(pos, JungleRegistration.RED.get().defaultBlockState().setValue(RedBrick.META, 15));
        var lane = new java.util.ArrayList<BlockPos>();
        for (int i = 1; i <= 8; i++) {
            lane.add(pos.west(i));
            level.setBlockAndUpdate(pos.west(i), Blocks.AIR.defaultBlockState());
        }
        Player player = h.makeMockPlayer();
        player.setPos(pos.getX() - 6.5, pos.getY(), pos.getZ() + 0.5);
        var beam = new BeamBulletEntity(level, player, RocketsRegistration.LASER, 75F);
        beam.setPos(pos.getX() - 6.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        beam.setRotationsFromVector(new Vec3(1, 0, 0));
        beam.performHitscan(250D);
        var base = pos.east(4).below(12);
        h.assertTrue(level.getBlockState(base.above()).is(block("pedestal")), "beam built the corrupted shaft");
        h.assertTrue(level.getBlockState(base).getBlock() == JungleRegistration.RED.get(), "beam shaft shell");
        for (var lanePos : lane) level.setBlockAndUpdate(lanePos, Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    @GameTest(template = "empty", batch = "jungle2")
    public static void botPrimeCircleSpawnsWorm(GameTestHelper h) {
        var level = h.getLevel();
        var pos = pos(h).above(2);
        var player = h.makeMockPlayer();
        var state = JungleRegistration.CIRCLE.get().defaultBlockState();
        level.setBlockAndUpdate(pos, state);
        player.setItemInHand(HAND, new ItemStack(JungleRegistration.MECH_KEY.get()));
        h.assertTrue(state.use(level, player, HAND, hit(pos, Direction.UP)) == net.minecraft.world.InteractionResult.PASS, "circle returns PASS");
        h.assertTrue(player.getMainHandItem().isEmpty(), "mech key consumed");
        h.assertTrue(level.getBlockState(pos).is(DecoRegistration.BRICK_JUNGLE_CRACKED.get()), "circle cracked");
        var box = new AABB(pos.getX() - 2, 298, pos.getZ() - 2, pos.getX() + 3, 304, pos.getZ() + 3);
        var heads = level.getEntitiesOfClass(EntityBOTPrimeHead.class, box);
        h.assertTrue(heads.size() == 1, "one BOT head, got " + heads.size());
        var head = heads.get(0);
        h.assertTrue(Math.abs(head.getDeltaMovement().y - -1.0) < 1.0E-9, "head falls at speed -1");
        var bodies = level.getEntitiesOfClass(EntityBOTPrimeBody.class, box.inflate(2.0D));
        h.assertTrue(bodies.size() == 74, "74 segments, got " + bodies.size());
        Set<Integer> parts = new HashSet<>();
        for (var body : bodies) {
            parts.add(body.getPartNumber());
            h.assertTrue(body.getHeadID() == head.getId(), "segment head id");
            body.discard();
        }
        h.assertTrue(parts.size() == 74 && parts.contains(0) && parts.contains(73), "part numbers 0-73");
        head.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "jungle2")
    public static void tabletSeedRecipesAndScreen(GameTestHelper h) {
        var level = h.getLevel();
        Item tablet = item("clay_tablet");
        h.assertTrue(tablet instanceof ClayTabletItem && tablet.getMaxStackSize() == 1, "clay tablet item");
        var player = h.makeMockPlayer();
        ItemStack stack = new ItemStack(tablet);
        player.setItemInHand(HAND, stack);
        tablet.use(level, player, HAND);
        Long seed = ClayTabletItem.seedOf(stack);
        h.assertTrue(seed != null, "server stamped tabletSeed");
        tablet.use(level, player, HAND);
        h.assertTrue(seed.equals(ClayTabletItem.seedOf(stack)), "seed kept on reuse");
        h.assertTrue(TabletRecipes.SET0.size() == 11 && TabletRecipes.SET1.size() == 7, "recipe set sizes");
        h.assertTrue(TabletRecipes.revealChance(0) == 0.5F && TabletRecipes.revealChance(1) == 0.25F, "reveal chances");
        var expectedIndex = new Random(seed).nextInt(TabletRecipes.SET0.size());
        var picked = TabletRecipes.pick(new Random(seed), 0);
        h.assertTrue(picked.outputId().equals(TabletRecipes.SET0.get(expectedIndex).outputId()), "seeded pick");
        var keyRecipe = TabletRecipes.SET0.get(0);
        h.assertTrue(keyRecipe.outputId().equals("key_red") && keyRecipe.inputs().length == 9
                && keyRecipe.inputs()[4].id().equals("key_red_cracked")
                && keyRecipe.inputs()[1].id().equals("item_secret_selenium_steel")
                && keyRecipe.inputs()[7].id().equals("gem_alexandrite"), "red key recipe");
        var folly = TabletRecipes.SET1.get(0);
        h.assertTrue(folly.outputId().equals("gun_folly") && folly.extra() == TabletRecipes.Extra.FULL_MOON
                && folly.inputs()[4].id().equals("block_starmetal") && folly.inputs()[4].count() == 64, "folly recipe");
        h.assertTrue(screenClassPresent("com/hbm/port/block/jungle/ClayTabletScreen.class"), "tablet screen class present");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "jungle2")
    public static void bookletCreatePagesAndLoot(GameTestHelper h) {
        var level = h.getLevel();
        Item bookLore = item("book_lore");
        h.assertTrue(bookLore instanceof BookLoreItem && bookLore.getMaxStackSize() == 1, "book lore item");
        ItemStack book = BookLoreItem.createBook("beacon", 12, 0x404040, 0xD637B3);
        var tag = book.getTag();
        h.assertTrue(tag.getString("k").equals("beacon") && tag.getInt("p") == 12
                && tag.getInt("cov_col") == 0x404040 && tag.getInt("tit_col") == 0xD637B3, "beacon book tag");
        BookLoreItem.addArgs(book, 0, "alpha", "beta");
        h.assertTrue(BookLoreItem.pageArgs(book, 0).equals(List.of("alpha", "beta")), "page args");
        h.assertTrue(BookLoreItem.pageArgs(book, 1).isEmpty(), "no page args");
        h.assertTrue(BookLoreItem.maxPage(12) == 5 && BookLoreItem.maxPage(1) == 0 && BookLoreItem.maxPage(3) == 1, "max page spreads");
        h.assertTrue(BookLoreItem.pageKey("beacon", "page.3").equals("book_lore.beacon.page.3"), "page key");
        h.assertTrue(bookLore.getDescriptionId(book).equals("book_lore.beacon.name"), "beacon name key");
        h.assertTrue(bookLore.getDescriptionId(new ItemStack(bookLore)).equals("book_lore.test.name"), "test name fallback");
        Map<String, Integer> labPages = Map.of("bf_bomb_1", 4, "bf_bomb_2", 6, "bf_bomb_3", 6, "bf_bomb_4", 5, "bf_bomb_5", 9);
        ItemStack lab = BookLoreItem.createLabBook(new Random(42L));
        String labKey = lab.getTag().getString("k");
        h.assertTrue(labPages.containsKey(labKey) && lab.getTag().getInt("p") == labPages.get(labKey)
                && lab.getTag().getInt("cov_col") == 0x1E1E1E && lab.getTag().getInt("tit_col") == 0x46EA44, "lab book roll");
        Map<String, Integer> officePages = Map.of("resignation_note", 3, "memo_stocks", 1, "memo_schrab_gsa", 2, "memo_schrab_rd", 4, "memo_schrab_nuke", 3);
        ItemStack office = BookLoreItem.createOfficeBook(new Random(7L));
        String officeKey = office.getTag().getString("k");
        h.assertTrue(officePages.containsKey(officeKey) && office.getTag().getInt("p") == officePages.get(officeKey)
                && office.getTag().getInt("cov_col") == 0x6BC8FF && office.getTag().getInt("tit_col") == 0x0A0A0A, "office book roll");
        h.assertTrue(screenClassPresent("com/hbm/port/block/jungle/BookLoreScreen.class"), "booklet screen class present");
        var pilePos = pos(h).above(4);
        level.setBlockAndUpdate(pilePos, block("deco_loot").defaultBlockState());
        LootGenerator.lootBooklet(level, pilePos, level.random);
        var pile = level.getBlockEntity(pilePos);
        h.assertTrue(pile != null && pile.saveWithoutMetadata().getInt("count") == 1, "lootBooklet piles one book");
        Item secret = item("book_secret");
        h.assertTrue(secret instanceof SecretBookItem && secret.getMaxStackSize() == 64, "secret booklet item");
        List<Component> tooltip = new ArrayList<>();
        secret.appendHoverText(new ItemStack(secret), null, tooltip, TooltipFlag.NORMAL);
        h.assertTrue(tooltip.isEmpty(), "secret booklet has no desc lines");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "jungle2")
    public static void trenchmasterArmorAndLootPile(GameTestHelper h) {
        var level = h.getLevel();
        Map<String, ArmorItem.Type> types = Map.of(
                "trenchmaster_helmet", ArmorItem.Type.HELMET,
                "trenchmaster_plate", ArmorItem.Type.CHESTPLATE,
                "trenchmaster_legs", ArmorItem.Type.LEGGINGS,
                "trenchmaster_boots", ArmorItem.Type.BOOTS);
        Map<ArmorItem.Type, Integer> defense = Map.of(
                ArmorItem.Type.HELMET, 3, ArmorItem.Type.CHESTPLATE, 8, ArmorItem.Type.LEGGINGS, 6, ArmorItem.Type.BOOTS, 3);
        for (var entry : types.entrySet()) {
            Item piece = item(entry.getKey());
            h.assertTrue(piece instanceof TrenchmasterArmorItem, entry.getKey() + " registered");
            var armor = (TrenchmasterArmorItem) piece;
            h.assertTrue(armor.getType() == entry.getValue() && armor.getMaterial() == Jungle2Registration.TRENCH_MATERIAL, entry.getKey() + " type/material");
            h.assertTrue(Jungle2Registration.TRENCH_MATERIAL.getDurabilityMultiplier() == 150
                    && Jungle2Registration.TRENCH_MATERIAL.getDefenseForType(entry.getValue()) == defense.get(entry.getValue())
                    && Jungle2Registration.TRENCH_MATERIAL.getEnchantmentValue() == 0, entry.getKey() + " material values");
            h.assertTrue(!armor.isDamageable(new ItemStack(piece)) && piece.getMaxStackSize() == 1, entry.getKey() + " undamageable");
        }
        h.assertTrue(Jungle2Registration.TRENCH_MATERIAL.getRepairIngredient().test(new ItemStack(item("plate_iron"))), "iron plate repair");
        var abilities = Jungle2Registration.TRENCH_ABILITIES;
        h.assertTrue(abilities.effects().size() == 4
                && abilities.effects().get(0).effect() == net.minecraft.world.effect.MobEffects.DAMAGE_BOOST
                && abilities.effects().get(0).amplifier() == 2
                && abilities.effects().get(1).effect() == net.minecraft.world.effect.MobEffects.DIG_SPEED
                && abilities.effects().get(1).amplifier() == 1
                && abilities.effects().get(2).effect() == net.minecraft.world.effect.MobEffects.JUMP
                && abilities.effects().get(2).amplifier() == 1
                && abilities.effects().get(3).effect() == net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED
                && abilities.effects().get(3).amplifier() == 0
                && abilities.radiationResistance() == 1.0D && abilities.stepSize() == 1
                && abilities.hazardClasses().size() == 8, "trenchmaster abilities");
        var player = h.makeMockPlayer();
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(item("trenchmaster_helmet")));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(item("trenchmaster_plate")));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(item("trenchmaster_legs")));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(item("trenchmaster_boots")));
        h.assertTrue(TrenchmasterArmorHandler.isTrenchMaster(player), "full trenchmaster set");
        h.assertTrue(ArmorAbilities.wornSet(player) == abilities, "worn set abilities");
        ArmorAbilityHandler.applyAbilities(player);
        h.assertTrue(player.getEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST) != null
                && player.getEffect(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST).getAmplifier() == 2
                && player.getEffect(net.minecraft.world.effect.MobEffects.DIG_SPEED).getAmplifier() == 1
                && player.getEffect(net.minecraft.world.effect.MobEffects.JUMP).getAmplifier() == 1
                && player.getEffect(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED).getAmplifier() == 0, "set effects applied");
        List<Component> tooltip = new ArrayList<>();
        item("trenchmaster_plate").appendHoverText(new ItemStack(item("trenchmaster_plate")), null, tooltip, TooltipFlag.NORMAL);
        h.assertTrue(tooltip.stream().anyMatch(line -> line.getString().startsWith("  ")
                && (line.toString().contains("armor.moreAmmo") || line.getString().contains("More Ammo"))), "more ammo tooltip");
        var hurt = new LivingHurtEvent(player, player.damageSources().explosion(player, player), 10F);
        TrenchmasterArmorHandler.onLivingHurt(hurt);
        h.assertTrue(hurt.getAmount() == 0F, "self explosion negated");
        boolean cancelled = false;
        boolean passed = false;
        for (int i = 0; i < 100 && !(cancelled && passed); i++) {
            var attack = new LivingAttackEvent(player, player.damageSources().generic(), 1F);
            TrenchmasterArmorHandler.onLivingAttack(attack);
            cancelled |= attack.isCanceled();
            passed |= !attack.isCanceled();
        }
        h.assertTrue(cancelled && passed, "one-in-three attack cancel");
        var pilePos = pos(h).above(6);
        level.setBlockAndUpdate(pilePos, block("deco_loot").defaultBlockState());
        var pileEntity = level.getBlockEntity(pilePos);
        h.assertTrue(pileEntity instanceof com.hbm.port.block.ladders.LootPile, "loot pile present");
        var pile = (com.hbm.port.block.ladders.LootPile) pileEntity;
        for (String piece : Jungle2Registration.TRENCH_PIECES) pile.addItem(new ItemStack(item(piece)), 0, 0, 0);
        h.assertTrue(pile.items().size() == 4
                && pile.items().get(0).stack().is(item("trenchmaster_helmet"))
                && pile.items().get(1).stack().is(item("trenchmaster_plate"))
                && pile.items().get(2).stack().is(item("trenchmaster_legs"))
                && pile.items().get(3).stack().is(item("trenchmaster_boots")), "armor pile contents");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "jungle2")
    public static void fallingRocksTrapSpawnsRubble(GameTestHelper h) {
        var level = h.getLevel();
        var pos = pos(h).above(3);
        var trap = JungleRegistration.TRAP.get().defaultBlockState()
                .setValue(TrappedBrick.META, TrappedBrick.Trap.FALLING_ROCKS.ordinal());
        level.setBlockAndUpdate(pos, trap);
        h.assertTrue(level.getBlockEntity(pos) instanceof TrapDetector, "rubble detector present");
        // Mock players are not level entities, so the detector's player scan cannot see one;
        // fire the payload directly (the scan-to-trigger wiring is the BE ticker's, tested
        // in the jungle1 batch for detector allocation).
        ((TrapDetector) level.getBlockEntity(pos)).trigger(level, pos, TrappedBrick.Trap.FALLING_ROCKS);
        var rubbles = level.getEntitiesOfClass(EntityRubble.class, new AABB(pos).inflate(2.5D));
        h.assertTrue(rubbles.size() == 9, "nine rubble chunks, got " + rubbles.size());
        Block reinforced = block("reinforced_stone");
        Set<String> spots = new HashSet<>();
        for (var rubble : rubbles) {
            h.assertTrue(rubble.block() == reinforced && rubble.meta() == 0, "reinforced stone meta 0");
            spots.add(Math.round(rubble.getX() * 2) + "," + Math.round(rubble.getZ() * 2));
            rubble.discard();
        }
        h.assertTrue(spots.size() == 9, "3x3 rubble grid");
        h.assertTrue(level.getBlockState(pos).is(DecoRegistration.BRICK_JUNGLE.get()), "trap reset");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "jungle2")
    public static void stillBlockedAbsences(GameTestHelper h) {
        var level = h.getLevel();
        var jungleDungeon = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getOptional(Jungle2Registration.id("jungle_dungeon"));
        h.assertTrue(jungleDungeon.isPresent()
                        && jungleDungeon.get().feature() == com.hbm.port.world.world2.World2Registration.JUNGLE_DUNGEON_FEATURE,
                "cellular jungle dungeon ported by the world2 slice");
        long corrupted = BulletConfig.CONFIGS.stream().filter(config -> config.corrupted).count();
        h.assertTrue(corrupted == 3, "only the laser, hell pellet and rebar configs are corrupted: " + corrupted);
        Item aberratorGun = item("gun_aberrator");
        h.assertTrue(aberratorGun != null && aberratorGun != Items.AIR, "aberrator gun item is ported");
        Block spikesBlock = block("spikes");
        h.assertTrue(spikesBlock != null && spikesBlock != Blocks.AIR, "spikes block is ported by the misc5 slice");
        h.succeed();
    }
}
