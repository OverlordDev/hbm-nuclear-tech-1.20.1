package com.hbm.port.block.rad2;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.item.med.MedRegistration;
import com.hbm.port.radiation.RadiationRegistration;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the six radiation/contamination blocks: exact properties and shapes,
 * drops/tags/assets/lang, balefire's scripted fire/ignition/TNT/entity effects, digamma effects
 * and death, crystal virus spread/hardening, pulsar's radius hardening, digamma matter ageing
 * and taint conversion, falling blocks and entity contact.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Rad2GameTests {
    private static final String TEMPLATE = "rad2_test";
    private static final double EPS = 1.0E-4D;
    private static final String[] IDS = {"balefire", "crystal_pulsar", "crystal_virus",
            "digamma_matter", "fire_digamma", "taint"};
    private static final String[] LOCALES = {"de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl",
            "pt_br", "ru_ru", "uk_ua", "zh_cn"};

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static BlockPos base(GameTestHelper helper) {
        return helper.absolutePos(new BlockPos(12, 4, 12));
    }

    private static String readResource(String path) throws IOException {
        try (InputStream in = Rad2GameTests.class.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static boolean close(float actual, float expected) {
        return Math.abs(actual - expected) <= EPS;
    }

    @GameTest(template = TEMPLATE)
    public static void registrationPropertiesAndShapes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = base(helper);
        Block[] blocks = {Rad2Registration.BALEFIRE.get(), Rad2Registration.CRYSTAL_PULSAR.get(),
                Rad2Registration.CRYSTAL_VIRUS.get(), Rad2Registration.DIGAMMA_MATTER.get(),
                Rad2Registration.FIRE_DIGAMMA.get(), Rad2Registration.TAINT.get()};
        float[] hardness = {0F, 15F, 15F, -1F, 0F, 15F};
        float[] resistance = {0F, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, 18000000F, 150F, 10F};
        int[] lights = {15, 0, 0, 0, 15, 0};
        boolean[] randomly = {true, false, true, false, false, true};
        boolean[] tools = {false, true, true, false, false, true};
        MapColor[] colors = {MapColor.FIRE, MapColor.METAL, MapColor.METAL, MapColor.NONE,
                MapColor.NONE, MapColor.COLOR_GRAY};
        for (int i = 0; i < IDS.length; i++) {
            Block block = blocks[i];
            if (BuiltInRegistries.BLOCK.get(id(IDS[i])) != block
                    || !(BuiltInRegistries.ITEM.get(id(IDS[i])) instanceof BlockItem item)
                    || item.getBlock() != block) {
                helper.fail(IDS[i] + " registration or block item"); return;
            }
            if (!block.getDescriptionId().equals("block.hbm." + IDS[i])) {
                helper.fail(IDS[i] + " description id " + block.getDescriptionId()); return;
            }
            BlockState state = block.defaultBlockState();
            if (state.getDestroySpeed(level, pos) != hardness[i]
                    || block.getExplosionResistance() != resistance[i]
                    || state.getSoundType() != SoundType.STONE
                    || state.getLightEmission() != lights[i]
                    || state.isRandomlyTicking() != randomly[i]
                    || state.requiresCorrectToolForDrops() != tools[i]
                    || state.getMapColor(level, pos) != colors[i]) {
                helper.fail(IDS[i] + " property mismatch"); return;
            }
        }
        for (int i : new int[]{0, 3, 4}) {
            BlockState state = blocks[i].defaultBlockState();
            if (!state.getCollisionShape(level, pos).isEmpty()) {
                helper.fail(IDS[i] + " should have no collision"); return;
            }
        }
        for (int i : new int[]{0, 4}) {
            BlockState state = blocks[i].defaultBlockState();
            VoxelShape shape = state.getShape(level, pos);
            if (shape.min(Direction.Axis.X) != 0D || shape.max(Direction.Axis.X) != 1D
                    || shape.min(Direction.Axis.Y) != 0D || shape.max(Direction.Axis.Y) != 1D
                    || shape.min(Direction.Axis.Z) != 0D || shape.max(Direction.Axis.Z) != 1D) {
                helper.fail(IDS[i] + " selection shape is not the original full cube"); return;
            }
        }
        double firstMinX = Double.NaN;
        boolean changed = false;
        int nonEmpty = 0;
        for (int i = 0; i < 100; i++) {
            VoxelShape shape = blocks[3].defaultBlockState().getShape(level, pos);
            if (shape.isEmpty()) continue;
            nonEmpty++;
            if (shape.min(Direction.Axis.X) < 0D || shape.min(Direction.Axis.Y) < 0D
                    || shape.min(Direction.Axis.Z) < 0D || shape.max(Direction.Axis.X) > 1D
                    || shape.max(Direction.Axis.Y) > 1D || shape.max(Direction.Axis.Z) > 1D
                    || shape.min(Direction.Axis.X) > 0.5D || shape.max(Direction.Axis.X) < 0.5D) {
                helper.fail("digamma_matter shape left the original random bounds"); return;
            }
            double minX = shape.min(Direction.Axis.X);
            if (Double.isNaN(firstMinX)) firstMinX = minX;
            else if (Math.abs(minX - firstMinX) > 1.0E-9D) changed = true;
        }
        if (nonEmpty == 0 || !changed) {
            helper.fail("digamma_matter shape did not vary across queries"); return;
        }
        VoxelShape taintCollision = blocks[5].defaultBlockState().getCollisionShape(level, pos);
        if (!close((float) taintCollision.min(Direction.Axis.Y), 0F)
                || !close((float) taintCollision.max(Direction.Axis.Y), 0.75F)
                || !close((float) taintCollision.min(Direction.Axis.X), 0F)
                || !close((float) taintCollision.max(Direction.Axis.X), 1F)
                || !close((float) taintCollision.max(Direction.Axis.Z), 1F)) {
            helper.fail("taint collision box is not 1 x 0.75 x 1"); return;
        }
        for (int i : new int[]{1, 2}) {
            AABB crystalBox = blocks[i].defaultBlockState().getCollisionShape(level, pos).bounds();
            if (crystalBox.maxX != 1D || crystalBox.maxY != 1D || crystalBox.maxZ != 1D) {
                helper.fail(IDS[i] + " collision is not a full cube"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void dropsAndPickaxeTag(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = base(helper);
        Block[] blocks = {Rad2Registration.BALEFIRE.get(), Rad2Registration.CRYSTAL_PULSAR.get(),
                Rad2Registration.CRYSTAL_VIRUS.get(), Rad2Registration.DIGAMMA_MATTER.get(),
                Rad2Registration.FIRE_DIGAMMA.get(), Rad2Registration.TAINT.get()};
        boolean[] empty = {true, false, false, false, true, true};
        boolean[] pickaxe = {false, true, true, false, false, true};
        ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
        for (int i = 0; i < IDS.length; i++) {
            if (!blocks[i].getLootTable().equals(id("blocks/" + IDS[i]))) {
                helper.fail(IDS[i] + " loot table id " + blocks[i].getLootTable()); return;
            }
            List<ItemStack> drops = Block.getDrops(blocks[i].defaultBlockState(), level, pos, null, null, tool);
            if (empty[i]) {
                if (!drops.isEmpty()) { helper.fail(IDS[i] + " should drop nothing: " + drops); return; }
            } else if (drops.size() != 1 || drops.get(0).getCount() != 1
                    || !drops.get(0).is(blocks[i].asItem())) {
                helper.fail(IDS[i] + " should drop one self: " + drops); return;
            }
            if (blocks[i].defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE) != pickaxe[i]) {
                helper.fail(IDS[i] + " pickaxe tag mismatch"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void assetsAndLangFragments(GameTestHelper helper) throws IOException {
        for (String blockId : IDS) {
            String states = readResource("/assets/hbm/blockstates/" + blockId + ".json");
            if (states == null) { helper.fail("missing blockstate " + blockId); return; }
            JsonObject variants = JsonParser.parseString(states).getAsJsonObject().getAsJsonObject("variants");
            boolean aged = blockId.equals("balefire") || blockId.equals("digamma_matter") || blockId.equals("taint");
            if (variants.size() != (aged ? 16 : 1)) {
                helper.fail(blockId + " variant count " + variants.size()); return;
            }
            if (readResource("/assets/hbm/models/block/" + blockId + ".json") == null
                    || readResource("/assets/hbm/models/item/" + blockId + ".json") == null) {
                helper.fail("missing model for " + blockId); return;
            }
            if (Rad2GameTests.class.getResourceAsStream("/assets/hbm/textures/block/" + blockId + ".png") == null) {
                helper.fail("missing texture for " + blockId); return;
            }
        }
        if (Rad2GameTests.class.getResourceAsStream("/assets/hbm/textures/block/balefire.png.mcmeta") == null
                || Rad2GameTests.class.getResourceAsStream("/assets/hbm/textures/block/fire_digamma.png.mcmeta") == null
                || readResource("/data/hbm/tags/blocks/rad2_mineable.json") == null) {
            helper.fail("missing animated texture metadata or rad2_mineable tag"); return;
        }
        Path merge = Files.isDirectory(Path.of("merge")) ? Path.of("merge") : Path.of("../merge");
        for (String code : LOCALES) {
            Path file = merge.resolve("rad2/lang_" + code + ".json");
            if (!Files.isRegularFile(file)) { helper.fail("missing lang fragment " + file); return; }
            JsonObject lang = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            if (lang.size() != 7) { helper.fail(code + " lang key count " + lang.size()); return; }
            for (String blockId : IDS) {
                if (!lang.has("block.hbm." + blockId)
                        || lang.get("block.hbm." + blockId).getAsString().isBlank()) {
                    helper.fail(code + " missing block.hbm." + blockId); return;
                }
            }
            if (!lang.has("death.attack.digamma")) { helper.fail(code + " missing digamma death message"); return; }
        }
        JsonObject en = JsonParser.parseString(Files.readString(merge.resolve("rad2/lang_en_us.json"))).getAsJsonObject();
        if (!en.get("block.hbm.crystal_virus").getAsString().equals("Dark Crystal")
                || !en.get("block.hbm.fire_digamma").getAsString().equals("Lingering Digamma")
                || !en.get("block.hbm.taint").getAsString().equals("Taint")) {
            helper.fail("English names changed"); return;
        }
        JsonObject pt = JsonParser.parseString(Files.readString(merge.resolve("rad2/lang_pt_br.json"))).getAsJsonObject();
        if (!pt.get("block.hbm.balefire").getAsString().equals("Balefire (DEBUG)")
                || !pt.get("block.hbm.taint").getAsString().equals("Contamina\u00e7\u00e3o")) {
            helper.fail("Portuguese names changed"); return;
        }
        JsonObject fr = JsonParser.parseString(Files.readString(merge.resolve("rad2/lang_fr_fr.json"))).getAsJsonObject();
        if (!fr.get("block.hbm.fire_digamma").getAsString().equals("Lingering Digamma")
                || !fr.get("block.hbm.taint").getAsString().equals("Taint")) {
            helper.fail("French fallback changed"); return;
        }
        JsonObject ja = JsonParser.parseString(Files.readString(merge.resolve("rad2/lang_ja_jp.json"))).getAsJsonObject();
        if (!ja.get("block.hbm.crystal_virus").getAsString().equals("\u95c7\u306e\u7d50\u6676")) {
            helper.fail("Japanese name changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void balefireSupportSchedulingAndExtinguish(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = base(helper);
        Block balefire = Rad2Registration.BALEFIRE.get();
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, balefire.defaultBlockState());
        if (!level.getBlockState(pos).is(balefire)) { helper.fail("supported balefire was removed"); return; }
        if (!level.getBlockTicks().hasScheduledTick(pos, balefire)) {
            helper.fail("balefire on placement did not schedule its first tick"); return;
        }
        BlockState maxAge = balefire.defaultBlockState().setValue(Balefire.AGE, 15);
        level.setBlockAndUpdate(pos, maxAge);
        balefire.tick(maxAge, level, pos, RandomSource.create(1));
        if (level.getBlockState(pos) != maxAge) { helper.fail("age-15 supported balefire changed"); return; }
        level.setBlockAndUpdate(pos.below(), Blocks.AIR.defaultBlockState());
        if (!level.getBlockState(pos).isAir()) {
            helper.fail("balefire was not removed after losing its only support"); return;
        }
        BlockPos unsupported = pos.offset(4, 0, 0);
        level.setBlockAndUpdate(unsupported, balefire.defaultBlockState());
        if (!level.getBlockState(unsupported).isAir()) {
            helper.fail("unsupported balefire survived placement"); return;
        }
        BlockPos ticked = pos.offset(-4, 0, 0);
        level.setBlockAndUpdate(ticked.below(), Blocks.STONE.defaultBlockState());
        BlockState doomed = balefire.defaultBlockState().setValue(Balefire.AGE, 3);
        level.setBlockAndUpdate(ticked, doomed);
        level.setBlock(ticked.below(), Blocks.AIR.defaultBlockState(), 2);
        if (!level.getBlockState(ticked).is(doomed.getBlock())) {
            helper.fail("test setup lost fire"); return;
        }
        balefire.tick(doomed, level, ticked, RandomSource.create(2));
        if (!level.getBlockState(ticked).isAir()) {
            helper.fail("unsupported balefire survived tick"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void balefireIgnitesFlammablesTntAndAir(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = base(helper);
        Block balefire = Rad2Registration.BALEFIRE.get();
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, balefire.defaultBlockState());
        BlockPos plankPos = pos.east();
        level.setBlockAndUpdate(plankPos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(plankPos, Blocks.OAK_PLANKS.defaultBlockState());
        boolean caught = false;
        for (int seed = 0; seed < 1000 && !caught; seed++) {
            level.setBlock(plankPos, Blocks.OAK_PLANKS.defaultBlockState(), 3);
            balefire.tick(level.getBlockState(pos), level, pos, RandomSource.create(seed));
            caught = level.getBlockState(plankPos).is(balefire);
        }
        if (!caught || level.getBlockState(plankPos).getValue(Balefire.AGE) != 1) {
            helper.fail("balefire did not ignite an adjacent flammable block at age + 1"); return;
        }

        BlockPos tntBase = pos.offset(-5, 0, 0);
        level.setBlockAndUpdate(tntBase.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(tntBase, balefire.defaultBlockState());
        BlockPos tntPos = tntBase.east();
        level.setBlockAndUpdate(tntPos.below(), Blocks.STONE.defaultBlockState());
        boolean detonated = false;
        for (int seed = 0; seed < 1000 && !detonated; seed++) {
            level.setBlock(tntPos, Blocks.TNT.defaultBlockState(), 3);
            balefire.tick(level.getBlockState(tntBase), level, tntBase, RandomSource.create(seed));
            List<PrimedTnt> primed = level.getEntitiesOfClass(PrimedTnt.class, new AABB(tntPos).inflate(2));
            if (!primed.isEmpty()) {
                if (!level.getBlockState(tntPos).is(balefire)
                        || level.getBlockState(tntPos).getValue(Balefire.AGE) != 1) {
                    helper.fail("ignited TNT did not become balefire at age + 1"); return;
                }
                primed.forEach(PrimedTnt::discard);
                detonated = true;
            }
        }
        if (!detonated) { helper.fail("balefire never primed adjacent TNT"); return; }

        BlockPos spreadBase = pos.offset(0, 0, 5);
        level.setBlockAndUpdate(spreadBase.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(spreadBase, balefire.defaultBlockState());
        BlockPos targetAir = spreadBase.east();
        BlockPos bookshelf = spreadBase.east(2);
        level.setBlockAndUpdate(targetAir, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(bookshelf, Blocks.BOOKSHELF.defaultBlockState());
        boolean spread = false;
        for (int seed = 0; seed < 1500 && !spread; seed++) {
            level.setBlock(targetAir, Blocks.AIR.defaultBlockState(), 3);
            balefire.tick(level.getBlockState(spreadBase), level, spreadBase, RandomSource.create(seed));
            spread = level.getBlockState(targetAir).is(balefire);
        }
        if (!spread || level.getBlockState(targetAir).getValue(Balefire.AGE) != 1) {
            helper.fail("balefire did not spread into air encouraged by a flammable neighbor"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void balefireEntityEffect(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = base(helper);
        Block balefire = Rad2Registration.BALEFIRE.get();
        level.setBlockAndUpdate(pos, balefire.defaultBlockState());
        Cow cow = new Cow(EntityType.COW, level);
        balefire.entityInside(level.getBlockState(pos), level, pos, cow);
        MobEffectInstance effect = cow.getEffect(RadiationRegistration.RADIATION_EFFECT.get());
        if (cow.getRemainingFireTicks() != 10 * 20) {
            helper.fail("balefire fire ticks " + cow.getRemainingFireTicks()); return;
        }
        if (effect == null || effect.getDuration() != 5 * 20 || effect.getAmplifier() != 9) {
            helper.fail("balefire radiation effect mismatch"); return;
        }
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void digammaFlameSupportAndDigammaDose(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = base(helper);
        Block flame = Rad2Registration.FIRE_DIGAMMA.get();
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, flame.defaultBlockState());
        if (!level.getBlockState(pos).is(flame)) { helper.fail("supported digamma flame missing"); return; }
        level.setBlockAndUpdate(pos.below(), Blocks.AIR.defaultBlockState());
        if (!level.getBlockState(pos).isAir()) {
            helper.fail("digamma flame was not removed when its support disappeared"); return;
        }
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, flame.defaultBlockState());
        BlockState state = level.getBlockState(pos);

        Cow cow = new Cow(EntityType.COW, level);
        flame.entityInside(state, level, pos, cow);
        if (!close(Digamma.get(cow), 0.05F)) { helper.fail("digamma dose " + Digamma.get(cow)); return; }
        AttributeInstance health = cow.getAttribute(Attributes.MAX_HEALTH);
        AttributeModifier modifier = health == null ? null : health.getModifier(Digamma.MODIFIER_ID);
        float expectedMod = (float) Math.pow(0.5D, 0.05D) - 1F;
        if (modifier == null || !close((float) modifier.getAmount(), expectedMod)
                || modifier.getOperation() != AttributeModifier.Operation.MULTIPLY_TOTAL
                || !close(cow.getPersistentData().getFloat(Digamma.NBT_KEY), 0.05F)) {
            helper.fail("digamma max-health modifier mismatch"); return;
        }
        cow.setAbsorptionAmount(50F);
        for (int i = 0; i < 400 && cow.isAlive(); i++) flame.entityInside(state, level, pos, cow);
        if (cow.isAlive() || Digamma.get(cow) < 9.999F || cow.getAbsorptionAmount() != 0F) {
            helper.fail("digamma death threshold/absorption mismatch, dose=" + Digamma.get(cow)); return;
        }
        cow.discard();

        Player player = helper.makeMockSurvivalPlayer();
        player.tickCount = 0;
        flame.entityInside(state, level, pos, player);
        if (Digamma.get(player) != 0F) { helper.fail("digamma flame ignored the 200-tick join grace"); return; }
        player.tickCount = 200;
        flame.entityInside(state, level, pos, player);
        if (!close(Digamma.get(player), 0.05F)) {
            helper.fail("digamma flame did not affect a player after grace"); return;
        }
        player.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void crystalVirusSpreadsAndHardens(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = base(helper);
        Block virus = Rad2Registration.CRYSTAL_VIRUS.get();
        Block hardened = com.hbm.port.block.radiation.RadiationBlocksRegistration.CRYSTAL.get();
        Block pulsar = Rad2Registration.CRYSTAL_PULSAR.get();
        boolean previous = Rad2Registration.ENABLE_VIRUS.get();
        try {
            Rad2Registration.ENABLE_VIRUS.set(true);
            level.setBlockAndUpdate(pos, virus.defaultBlockState());
            level.setBlockAndUpdate(pos.east(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(pos.north(), hardened.defaultBlockState());
            level.setBlockAndUpdate(pos.above(), virus.defaultBlockState());
            level.setBlockAndUpdate(pos.above(2), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(pos.east(2), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(pos.below(2), Blocks.STONE.defaultBlockState());
            BlockState state = level.getBlockState(pos);
            ((CrystalVirus) virus).randomTick(state, level, pos, RandomSource.create(1));
            if (!level.getBlockState(pos.east()).is(virus) || !level.getBlockState(pos.below()).is(virus)
                    || !level.getBlockState(pos).is(hardened)
                    || !level.getBlockState(pos.north()).is(hardened)
                    || !level.getBlockState(pos.above()).is(virus)
                    || !level.getBlockState(pos.west()).isAir()
                    || !level.getBlockState(pos.south()).isAir()) {
                helper.fail("crystal virus spread exclusion/order mismatch"); return;
            }
            BlockPos pulsarBase = pos.offset(0, 0, 5);
            level.setBlockAndUpdate(pulsarBase, virus.defaultBlockState());
            level.setBlockAndUpdate(pulsarBase.east(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(pulsarBase.south(), pulsar.defaultBlockState());
            ((CrystalVirus) virus).randomTick(level.getBlockState(pulsarBase), level, pulsarBase,
                    RandomSource.create(1));
            if (!level.getBlockState(pulsarBase.south()).is(pulsar)
                    || !level.getBlockState(pulsarBase).is(hardened)) {
                helper.fail("crystal virus converted or changed an adjacent pulsating crystal"); return;
            }
            level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos.above(2), Blocks.AIR.defaultBlockState());

            BlockPos offPos = pos.offset(-5, 0, 0);
            level.setBlockAndUpdate(offPos, virus.defaultBlockState());
            level.setBlockAndUpdate(offPos.east(), Blocks.STONE.defaultBlockState());
            Rad2Registration.ENABLE_VIRUS.set(false);
            ((CrystalVirus) virus).randomTick(level.getBlockState(offPos), level, offPos, RandomSource.create(1));
            if (!level.getBlockState(offPos).is(virus) || !level.getBlockState(offPos.east()).is(Blocks.STONE)) {
                helper.fail("crystal virus spread while disabled"); return;
            }
        } finally {
            Rad2Registration.ENABLE_VIRUS.set(previous);
        }
        BlockPos lonely = pos.offset(5, 0, 0);
        level.setBlockAndUpdate(lonely, virus.defaultBlockState());
        ((CrystalVirus) virus).neighborChanged(level.getBlockState(lonely), level, lonely, Blocks.STONE, lonely, false);
        if (!level.getBlockState(lonely).is(hardened)) {
            helper.fail("isolated crystal virus did not harden on neighbor change"); return;
        }
        BlockPos anchored = pos.offset(5, 0, 5);
        level.setBlockAndUpdate(anchored, virus.defaultBlockState());
        level.setBlockAndUpdate(anchored.east(), Blocks.STONE.defaultBlockState());
        ((CrystalVirus) virus).neighborChanged(level.getBlockState(anchored), level, anchored,
                Blocks.STONE, anchored, false);
        if (!level.getBlockState(anchored).is(virus)) {
            helper.fail("crystal virus hardened while touching a solid block"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void crystalPulsarHardensVirusSphere(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = base(helper);
        Block pulsar = Rad2Registration.CRYSTAL_PULSAR.get();
        Block virus = Rad2Registration.CRYSTAL_VIRUS.get();
        Block hardened = com.hbm.port.block.radiation.RadiationBlocksRegistration.CRYSTAL.get();
        level.setBlockAndUpdate(pos, pulsar.defaultBlockState());
        BlockPos insideA = pos.offset(6, 3, 1);
        BlockPos insideB = pos.offset(-6, -3, -1);
        BlockPos insideC = pos.offset(0, 4, 0);
        BlockPos edge = pos.offset(7, 0, 1);
        BlockPos outsideA = pos.offset(-6, 4, 1);
        BlockPos outsideB = pos.offset(0, 0, 10);
        for (BlockPos p : new BlockPos[]{insideA, insideB, insideC, edge, outsideA, outsideB}) {
            level.setBlockAndUpdate(p, virus.defaultBlockState());
        }
        ((CrystalPulsar) pulsar).neighborChanged(level.getBlockState(pos), level, pos, Blocks.STONE, pos, false);
        if (!level.getBlockState(insideA).is(hardened) || !level.getBlockState(insideB).is(hardened)
                || !level.getBlockState(insideC).is(hardened)) {
            helper.fail("pulsar did not harden virus inside xx^2+yy^2+zz^2 < 50"); return;
        }
        if (!level.getBlockState(edge).is(virus) || !level.getBlockState(outsideA).is(virus)
                || !level.getBlockState(outsideB).is(virus)) {
            helper.fail("pulsar hardened virus on/outside the r^2/2 boundary or outside loop"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void digammaMatterExpandsAndExpires(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = base(helper);
        Block matter = Rad2Registration.DIGAMMA_MATTER.get();
        BlockState age0 = matter.defaultBlockState();
        level.setBlockAndUpdate(pos, age0);
        if (!level.getBlockTicks().hasScheduledTick(pos, matter)) {
            helper.fail("digamma_matter onPlace did not schedule a tick"); return;
        }
        ((DigammaMatter) matter).tick(level.getBlockState(pos), level, pos, RandomSource.create(1));
        if (!level.getBlockState(pos).isAir()) { helper.fail("digamma_matter centre not removed"); return; }
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
            int dist = Math.abs(x) + Math.abs(y) + Math.abs(z);
            BlockPos p = pos.offset(x, y, z);
            if (dist == 0) continue;
            if (dist == 3) {
                if (!level.getBlockState(p).isAir()) { helper.fail("corner spread at dist 3"); return; }
            } else if (!level.getBlockState(p).is(matter)
                    || level.getBlockState(p).getValue(DigammaMatter.AGE) != 1) {
                helper.fail("digamma_matter neighbor at dist " + dist + " not age 1"); return;
            }
        }
        BlockPos pos2 = base(helper).offset(0, 0, -6);
        level.setBlockAndUpdate(pos2, age0);
        level.setBlockAndUpdate(pos2.east(), matter.defaultBlockState().setValue(DigammaMatter.AGE, 5));
        ((DigammaMatter) matter).tick(level.getBlockState(pos2), level, pos2, RandomSource.create(1));
        if (!level.getBlockState(pos2.east()).is(matter)
                || level.getBlockState(pos2.east()).getValue(DigammaMatter.AGE) != 5) {
            helper.fail("digamma_matter overwrote existing matter"); return;
        }
        BlockPos pos3 = base(helper).offset(-5, 0, 0);
        BlockState age6 = matter.defaultBlockState().setValue(DigammaMatter.AGE, 6);
        level.setBlockAndUpdate(pos3, age6);
        ((DigammaMatter) matter).tick(age6, level, pos3, RandomSource.create(1));
        if (!level.getBlockState(pos3).isAir()
                || !level.getBlockState(pos3.east()).is(matter)
                || level.getBlockState(pos3.east()).getValue(DigammaMatter.AGE) != 7) {
            helper.fail("digamma_matter age 6 did not spread age 7 and vanish"); return;
        }
        BlockPos pos4 = base(helper).offset(0, 0, 6);
        BlockState age7 = matter.defaultBlockState().setValue(DigammaMatter.AGE, 7);
        level.setBlockAndUpdate(pos4, age7);
        ((DigammaMatter) matter).tick(age7, level, pos4, RandomSource.create(1));
        if (!level.getBlockState(pos4).isAir() || !level.getBlockState(pos4.east()).isAir()) {
            helper.fail("digamma_matter age 7 should vanish without spreading"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void taintConvertsAndSpawnsFalling(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = base(helper);
        Block taint = Rad2Registration.TAINT.get();
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        BlockPos exposed = pos.east();
        BlockPos enclosed = pos.west();
        level.setBlockAndUpdate(enclosed.north(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(enclosed.south(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(enclosed.above(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(enclosed.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(enclosed.west(), Blocks.STONE.defaultBlockState());
        BlockState age12 = taint.defaultBlockState().setValue(BlockTaint.AGE, 12);
        boolean converted = false;
        for (int seed = 0; seed < 300 && !converted; seed++) {
            level.getEntitiesOfClass(FallingBlockEntity.class, new AABB(pos).inflate(6)).forEach(FallingBlockEntity::discard);
            level.setBlockAndUpdate(pos, age12);
            level.setBlockAndUpdate(exposed, Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(enclosed, Blocks.STONE.defaultBlockState());
            ((BlockTaint) taint).randomTick(age12, level, pos, RandomSource.create(seed));
            converted = level.getBlockState(exposed).is(taint)
                    && level.getBlockState(exposed).getValue(BlockTaint.AGE) == 13
                    && level.getBlockState(enclosed).is(taint)
                    && level.getBlockState(enclosed).getValue(BlockTaint.AGE) == 15;
        }
        if (!converted) { helper.fail("taint did not convert exposed (+1) and enclosed (+3) blocks"); return; }
        level.getEntitiesOfClass(FallingBlockEntity.class, new AABB(pos).inflate(6)).forEach(FallingBlockEntity::discard);

        BlockPos skipBase = pos.offset(-8, 0, -8);
        level.setBlockAndUpdate(skipBase.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(skipBase, taint.defaultBlockState());
        level.setBlockAndUpdate(skipBase.east(), Blocks.BEDROCK.defaultBlockState());
        ((BlockTaint) taint).randomTick(level.getBlockState(skipBase), level, skipBase, RandomSource.create(7));
        if (!level.getBlockState(skipBase.east()).is(Blocks.BEDROCK)
                || !level.getBlockState(skipBase.above()).isAir()) {
            helper.fail("taint converted bedrock or air"); return;
        }
        BlockState age15 = taint.defaultBlockState().setValue(BlockTaint.AGE, 15);
        BlockPos maxPos = pos.offset(8, 0, -8);
        level.setBlockAndUpdate(maxPos, age15);
        level.setBlockAndUpdate(maxPos.east(), Blocks.STONE.defaultBlockState());
        ((BlockTaint) taint).randomTick(age15, level, maxPos, RandomSource.create(1));
        if (!level.getBlockState(maxPos).is(age15.getBlock()) || !level.getBlockState(maxPos.east()).is(Blocks.STONE)) {
            helper.fail("taint age 15 changed on random tick"); return;
        }

        BlockPos fallBase = pos.offset(8, 0, 8);
        level.setBlockAndUpdate(fallBase.below(), Blocks.STONE.defaultBlockState());
        BlockPos fallTarget = fallBase.east();
        boolean spawned = false;
        for (int seed = 0; seed < 400 && !spawned; seed++) {
            level.getEntitiesOfClass(FallingBlockEntity.class, new AABB(fallBase).inflate(5)).forEach(FallingBlockEntity::discard);
            level.setBlockAndUpdate(fallBase.below(), Blocks.STONE.defaultBlockState());
            level.setBlockAndUpdate(fallBase, age12);
            level.setBlockAndUpdate(fallTarget, Blocks.STONE.defaultBlockState());
            ((BlockTaint) taint).randomTick(age12, level, fallBase, RandomSource.create(seed));
            List<FallingBlockEntity> falling = level.getEntitiesOfClass(FallingBlockEntity.class,
                    new AABB(fallTarget).inflate(1.5)).stream()
                    .filter(e -> e.blockPosition().equals(fallTarget)).toList();
            if (!falling.isEmpty()) {
                FallingBlockEntity entity = falling.get(0);
                if (!level.getBlockState(fallTarget).is(taint)
                        || level.getBlockState(fallTarget).getValue(BlockTaint.AGE) != 13
                        || !entity.getBlockState().is(taint)
                        || entity.getBlockState().getValue(BlockTaint.AGE) != 13
                        || !entity.dropItem
                        || !level.getBlockTicks().hasScheduledTick(fallTarget, taint)) {
                    helper.fail("taint fall spawn state mismatch: block=" + level.getBlockState(fallTarget)
                            + " entity=" + entity.getBlockState() + " drop=" + entity.dropItem
                            + " scheduled=" + level.getBlockTicks().hasScheduledTick(fallTarget, taint));
                    return;
                }
                if (entity.getX() < fallTarget.getX() || entity.getX() > fallTarget.getX() + 1
                        || entity.getZ() < fallTarget.getZ() || entity.getZ() > fallTarget.getZ() + 1) {
                    helper.fail("taint falling entity not centered on target"); return;
                }
                ((BlockTaint) taint).tick(level.getBlockState(fallTarget), level, fallTarget, RandomSource.create(1));
                if (!level.getBlockState(fallTarget).isAir()) {
                    helper.fail("taint source was not cleared by the one-tick tick"); return;
                }
                entity.discard();
                spawned = true;
            }
        }
        if (!spawned) { helper.fail("taint never spawned a falling block over air"); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void taintContactTooltipAndSlowdown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = base(helper);
        Block taint = Rad2Registration.TAINT.get();
        BlockState state = taint.defaultBlockState().setValue(BlockTaint.AGE, 5);
        level.setBlockAndUpdate(pos, state);
        Cow cow = new Cow(EntityType.COW, level);
        cow.setDeltaMovement(1D, 2D, 3D);
        ((BlockTaint) taint).entityInside(state, level, pos, cow);
        Vec3 motion = cow.getDeltaMovement();
        if (!close((float) motion.x, 0.6F) || !close((float) motion.y, 2F)
                || !close((float) motion.z, 1.8F)) {
            helper.fail("taint motion scaling " + motion); return;
        }
        MobEffectInstance effect = null;
        for (int i = 0; i < 6000 && effect == null; i++) {
            ((BlockTaint) taint).entityInside(state, level, pos, cow);
            effect = cow.getEffect(MedRegistration.TAINT_EFFECT.get());
        }
        if (effect == null || effect.getDuration() != 15 * 20 || effect.getAmplifier() != 15 - 5
                || !effect.getCurativeItems().isEmpty()) {
            helper.fail("taint effect mismatch " + (effect == null ? "missing"
                    : effect.getDuration() + "/" + effect.getAmplifier() + "/" + effect.getCurativeItems().size()));
            return;
        }
        cow.discard();
        List<Component> tooltip = new java.util.ArrayList<>();
        taint.appendHoverText(new ItemStack(taint), level, tooltip, TooltipFlag.NORMAL);
        if (tooltip.size() != 1 || !tooltip.get(0).getString().equals("DO NOT TOUCH, BREATHE OR STARE AT.")) {
            helper.fail("taint tooltip mismatch " + tooltip); return;
        }
        helper.succeed();
    }
}
