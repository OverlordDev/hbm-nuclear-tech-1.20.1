package com.hbm.port.block.gases;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.material.armor.mask.GasMask;
import com.hbm.port.material.armor.mask.GasMaskFilters;
import com.hbm.port.material.medical.MedicalRegistration;
import com.hbm.port.nuke.NukeRegistration;
import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.radiation.RadiationData;
import com.hbm.port.radiation.RadiationRegistration;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GasesGameTests {
    private static final String TEMPLATE = "gases_test";
    private static final float EPS = 1.0E-4F;
    private static final String[] IDS = {"chlorine_gas", "gas_radon", "gas_radon_dense", "gas_radon_tomb",
            "gas_meltdown", "gas_monoxide", "gas_asbestos", "gas_coal", "gas_flammable", "gas_explosive"};
    private static final float[][] COLORS = {{0.7F, 0.8F, 0.6F}, {0.1F, 0.8F, 0.1F}, {0.1F, 0.5F, 0.1F},
            {0.1F, 0.3F, 0.1F}, {0.1F, 0.4F, 0.1F}, {0.1F, 0.1F, 0.1F}, {0.6F, 0.6F, 0.5F},
            {0.2F, 0.2F, 0.2F}, {0.8F, 0.8F, 0.2F}, {0.8F, 0.8F, 0.2F}};
    private static final String[] EN_NAMES = {"Chlorine Gas", "Radon Gas", "Dense Radon Gas", "Tomb Gas",
            "Meltdown Gas", "Carbon Monoxide", "Airborne Asbestos Particles", "Airborne Coal Dust",
            "Flammable Gas", "Explosive Gas"};
    private static final String[] LOCALES = {"de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br",
            "ru_ru", "uk_ua", "zh_cn"};
    private static final String[] EXTRA_LANG = {"death.attack.asbestos", "death.attack.blacklung",
            "death.attack.monoxide", "info.asbestos", "info.coaldust"};

    private GasesGameTests() { }

    private interface RandomCheck {
        boolean test(RandomSource random);
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static BlockPos base(GameTestHelper helper) {
        return helper.absolutePos(new BlockPos(8, 4, 8));
    }

    /** Game test structures sit at y = -60, so sky checks use a position above the surface in the same area. */
    private static BlockPos skyPos(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        int x = origin.getX() + 6;
        int z = origin.getZ() + 6;
        int surface = helper.getLevel().getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        return new BlockPos(x, Math.max(80, surface + 20), z);
    }

    private static Item item(String name) {
        return ForgeRegistries.ITEMS.getValue(id(name));
    }

    private static Block[] blocks() {
        return new Block[]{GasesRegistration.CHLORINE_GAS.get(), GasesRegistration.GAS_RADON.get(),
                GasesRegistration.GAS_RADON_DENSE.get(), GasesRegistration.GAS_RADON_TOMB.get(),
                GasesRegistration.GAS_MELTDOWN.get(), GasesRegistration.GAS_MONOXIDE.get(),
                GasesRegistration.GAS_ASBESTOS.get(), GasesRegistration.GAS_COAL.get(),
                GasesRegistration.GAS_FLAMMABLE.get(), GasesRegistration.GAS_EXPLOSIVE.get()};
    }

    private static String readResource(String path) throws IOException {
        try (InputStream in = GasesGameTests.class.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static byte[] readResourceBytes(String path) throws IOException {
        try (InputStream in = GasesGameTests.class.getResourceAsStream(path)) {
            return in == null ? null : in.readAllBytes();
        }
    }

    private static boolean close(float actual, float expected) {
        return Math.abs(actual - expected) <= EPS;
    }

    private static int findSeed(RandomCheck check) {
        for (int seed = 0; seed < 200000; seed++) {
            if (check.test(RandomSource.create(seed))) return seed;
        }
        throw new IllegalStateException("no seed found");
    }

    private static ItemStack masked(String maskName, String filterName) {
        ItemStack stack = new ItemStack(item(maskName));
        if (filterName != null && stack.getItem() instanceof GasMask mask) {
            mask.installFilter(stack, new ItemStack(item(filterName)));
        }
        return stack;
    }

    private static int filterDamage(LivingEntity entity) {
        ItemStack filter = GasMaskFilters.get(entity.getItemBySlot(EquipmentSlot.HEAD));
        return filter == null ? -1 : filter.getDamageValue();
    }

    private static boolean hasEffect(LivingEntity entity, MobEffect effect, int duration, int amplifier) {
        MobEffectInstance instance = entity.getEffect(effect);
        return instance != null && instance.getDuration() == duration && instance.getAmplifier() == amplifier;
    }

    private static Cow bigCow(ServerLevel level, float health) {
        Cow cow = new Cow(EntityType.COW, level);
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        cow.setHealth(health);
        return cow;
    }

    private static Direction expectedFirst(GasBlock gas, RandomSource random) {
        if (gas instanceof ChlorineGasBlock) return random.nextInt(5) == 0 ? Direction.UP : Direction.DOWN;
        if (gas instanceof GasAsbestosBlock || gas instanceof GasCoalBlock) {
            return random.nextInt(5) == 0 ? Direction.DOWN : Direction.from3DDataValue(random.nextInt(6));
        }
        if (gas instanceof GasRadonBlock || gas instanceof GasRadonDenseBlock) {
            return random.nextInt(5) == 0 ? Direction.UP : Direction.DOWN;
        }
        if (gas instanceof GasRadonTombBlock) return random.nextInt(3) == 0 ? Direction.UP : Direction.DOWN;
        if (gas instanceof GasMeltdownBlock) return random.nextInt(2) == 0 ? Direction.UP : Direction.DOWN;
        if (gas instanceof GasMonoxideBlock) return Direction.DOWN;
        if (gas instanceof GasFlammableBlock) {
            return random.nextInt(3) == 0 ? Direction.from3DDataValue(random.nextInt(2))
                    : Direction.from3DDataValue(random.nextInt(4) + 2);
        }
        throw new IllegalArgumentException(gas.getClass().getName());
    }

    @GameTest(template = TEMPLATE)
    public static void registrationPropertiesShapesAndDrops(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = base(helper);
        Block[] all = blocks();
        for (int i = 0; i < IDS.length; i++) {
            String name = IDS[i];
            Block block = all[i];
            if (BuiltInRegistries.BLOCK.get(id(name)) != block) { helper.fail(name + " block registry"); return; }
            if (!(BuiltInRegistries.ITEM.get(id(name)) instanceof BlockItem item) || item.getBlock() != block) {
                helper.fail(name + " block item"); return;
            }
            if (!block.getDescriptionId().equals("block.hbm." + name)) {
                helper.fail(name + " description id " + block.getDescriptionId()); return;
            }
            BlockState state = block.defaultBlockState();
            if (state.getValue(GasBlock.DORMANT)) { helper.fail(name + " must start active"); return; }
            if (state.getDestroySpeed(level, pos) != 0F || block.getExplosionResistance() != 0F) {
                helper.fail(name + " hardness/resistance"); return;
            }
            if (state.getSoundType() != SoundType.STONE || state.getLightEmission() != 0
                    || state.isRandomlyTicking() || state.requiresCorrectToolForDrops()
                    || state.getMapColor(level, pos) != MapColor.NONE) {
                helper.fail(name + " property mismatch"); return;
            }
            if (state.canOcclude() || state.getPistonPushReaction() != PushReaction.DESTROY
                    || !state.getCollisionShape(level, pos).isEmpty() || !state.getShape(level, pos).isEmpty()
                    || !state.canBeReplaced()) {
                helper.fail(name + " shape/replace/piston mismatch"); return;
            }
            if (state.is(BlockTags.MINEABLE_WITH_PICKAXE)) { helper.fail(name + " must not be pickaxe-mined"); return; }
            if (!block.getLootTable().equals(BuiltInLootTables.EMPTY)) {
                helper.fail(name + " loot table " + block.getLootTable()); return;
            }
            if (!Block.getDrops(state, level, pos, null, null, new ItemStack(Items.DIAMOND_PICKAXE)).isEmpty()
                    || !Block.getDrops(state, level, pos, null).isEmpty()) {
                helper.fail(name + " must drop nothing"); return;
            }
            if (!(block instanceof GasBlock gas) || gas.red() != COLORS[i][0] || gas.green() != COLORS[i][1]
                    || gas.blue() != COLORS[i][2]) {
                helper.fail(name + " gas colour mismatch"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void assetsTexturesAndLangFragments(GameTestHelper helper) throws IOException {
        Path root = Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");
        Path merge = root.resolve("merge/gases1");
        for (String name : IDS) {
            String states = readResource("/assets/hbm/blockstates/" + name + ".json");
            if (states == null) { helper.fail("missing blockstate " + name); return; }
            JsonObject variants = JsonParser.parseString(states).getAsJsonObject().getAsJsonObject("variants");
            for (String key : new String[]{"dormant=false", "dormant=true"}) {
                if (!variants.has(key) || !variants.getAsJsonObject(key).get("model").getAsString()
                        .equals("hbm:block/" + name)) {
                    helper.fail(name + " blockstate variant " + key); return;
                }
            }
            if (variants.size() != 2) { helper.fail(name + " blockstate variant count"); return; }
            String modelJson = readResource("/assets/hbm/models/block/" + name + ".json");
            if (modelJson == null) { helper.fail("missing block model " + name); return; }
            JsonObject model = JsonParser.parseString(modelJson).getAsJsonObject();
            if (name.equals("chlorine_gas")) {
                if (!model.get("parent").getAsString().equals("minecraft:block/cube_all")
                        || !model.get("render_type").getAsString().equals("minecraft:translucent")
                        || !model.getAsJsonObject("textures").get("all").getAsString()
                                .equals("hbm:block/chlorine_gas")) {
                    helper.fail("chlorine_gas model is not a translucent cube"); return;
                }
            } else if (!model.has("elements") || model.getAsJsonArray("elements").size() != 0
                    || !model.getAsJsonObject("textures").get("particle").getAsString().equals("hbm:block/" + name)) {
                helper.fail(name + " model must be the invisible particle model"); return;
            }
            String itemJson = readResource("/assets/hbm/models/item/" + name + ".json");
            if (itemJson == null) { helper.fail("missing item model " + name); return; }
            JsonObject itemModel = JsonParser.parseString(itemJson).getAsJsonObject();
            if (!itemModel.get("parent").getAsString().equals("minecraft:item/generated")
                    || !itemModel.getAsJsonObject("textures").get("layer0").getAsString()
                            .equals("hbm:block/" + name)) {
                helper.fail(name + " item model"); return;
            }
            byte[] ported = readResourceBytes("/assets/hbm/textures/block/" + name + ".png");
            Path original = root.resolve("../src/main/resources/assets/hbm/textures/blocks/" + name + ".png");
            if (ported == null || !Arrays.equals(ported, Files.readAllBytes(original))) {
                helper.fail(name + " texture is not byte-identical to the original"); return;
            }
        }
        for (String damage : new String[]{"monoxide", "asbestos", "blacklung"}) {
            String json = readResource("/data/hbm/damage_type/" + damage + ".json");
            if (json == null || !JsonParser.parseString(json).getAsJsonObject().get("message_id").getAsString()
                    .equals(damage)) {
                helper.fail("missing or wrong damage type " + damage); return;
            }
            String armor = readResource("/data/minecraft/tags/damage_type/bypasses_armor.json");
            String effects = readResource("/data/minecraft/tags/damage_type/bypasses_effects.json");
            if (!armor.contains("\"hbm:" + damage + "\"") || !effects.contains("\"hbm:" + damage + "\"")) {
                helper.fail(damage + " must bypass armor and effects"); return;
            }
        }
        for (String code : LOCALES) {
            Path file = merge.resolve("lang_" + code + ".json");
            if (!Files.isRegularFile(file)) { helper.fail("missing lang fragment " + file); return; }
            JsonObject lang = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            if (lang.size() != 15) { helper.fail(code + " lang key count " + lang.size()); return; }
            for (String name : IDS) {
                if (!lang.has("block.hbm." + name) || lang.get("block.hbm." + name).getAsString().isBlank()) {
                    helper.fail(code + " missing block.hbm." + name); return;
                }
            }
            for (String key : EXTRA_LANG) {
                if (!lang.has(key) || lang.get(key).getAsString().isBlank()) {
                    helper.fail(code + " missing " + key); return;
                }
            }
        }
        JsonObject en = JsonParser.parseString(Files.readString(merge.resolve("lang_en_us.json"))).getAsJsonObject();
        for (int i = 0; i < IDS.length; i++) {
            if (!en.get("block.hbm." + IDS[i]).getAsString().equals(EN_NAMES[i])) {
                helper.fail("English name changed for " + IDS[i]); return;
            }
        }
        JsonObject fr = JsonParser.parseString(Files.readString(merge.resolve("lang_fr_fr.json"))).getAsJsonObject();
        if (!fr.get("block.hbm.chlorine_gas").getAsString().equals("Chlorine Gas")
                || !fr.get("death.attack.monoxide").getAsString()
                        .equals("%1$s forgot to change the batteries in their carbon monoxide detector.")) {
            helper.fail("French fallback changed"); return;
        }
        JsonObject ja = JsonParser.parseString(Files.readString(merge.resolve("lang_ja_jp.json"))).getAsJsonObject();
        if (!ja.get("block.hbm.chlorine_gas").getAsString().equals("\u5869\u7d20\u30ac\u30b9")
                || !ja.get("block.hbm.gas_radon_tomb").getAsString().equals("\u5893\u306e\u30ac\u30b9")) {
            helper.fail("Japanese names changed"); return;
        }
        JsonObject ru = JsonParser.parseString(Files.readString(merge.resolve("lang_ru_ru.json"))).getAsJsonObject();
        if (!ru.get("block.hbm.chlorine_gas").getAsString().equals("\u0425\u043b\u043e\u0440")
                || !ru.get("block.hbm.gas_coal").getAsString().equals("\u0412\u043e\u0437\u0434\u0443\u0448\u043d\u0430\u044f \u0443\u0433\u043e\u043b\u044c\u043d\u0430\u044f \u043f\u044b\u043b\u044c")) {
            helper.fail("Russian names changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void dormantLifecycleAndScheduling(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = base(helper);
        Block radon = GasesRegistration.GAS_RADON.get();
        BlockPos p1 = origin;
        level.setBlockAndUpdate(p1, radon.defaultBlockState());
        if (level.getBlockState(p1).getValue(GasBlock.DORMANT)
                || !level.getBlockTicks().hasScheduledTick(p1, radon)) {
            helper.fail("an active gas placed in the world must schedule its first tick"); return;
        }
        BlockPos p2 = origin.offset(3, 0, 0);
        level.setBlockAndUpdate(p2, radon.defaultBlockState().setValue(GasBlock.DORMANT, true));
        if (level.getBlockTicks().hasScheduledTick(p2, radon)) {
            helper.fail("a dormant gas must not schedule a tick on placement"); return;
        }
        radon.neighborChanged(level.getBlockState(p2), level, p2, Blocks.STONE, p2.below(), false);
        if (level.getBlockState(p2).getValue(GasBlock.DORMANT)
                || !level.getBlockTicks().hasScheduledTick(p2, radon)) {
            helper.fail("a neighbour change must clear dormant and schedule a 10-tick update"); return;
        }
        Block flam = GasesRegistration.GAS_FLAMMABLE.get();
        BlockPos p3 = origin.offset(6, 0, 0);
        level.setBlockAndUpdate(p3, flam.defaultBlockState().setValue(GasBlock.DORMANT, true));
        flam.neighborChanged(level.getBlockState(p3), level, p3, Blocks.STONE, p3.above(), false);
        if (!level.getBlockState(p3).getValue(GasBlock.DORMANT)
                || level.getBlockTicks().hasScheduledTick(p3, flam)) {
            helper.fail("flammable gas must not wake on a non-fire neighbour"); return;
        }
        BlockPos p4 = origin.offset(9, 0, 0);
        level.setBlockAndUpdate(p4, flam.defaultBlockState().setValue(GasBlock.DORMANT, true));
        level.setBlockAndUpdate(p4.below(), Blocks.JACK_O_LANTERN.defaultBlockState());
        if (!level.getBlockState(p4).getValue(GasBlock.DORMANT)
                || !level.getBlockTicks().hasScheduledTick(p4, flam)) {
            helper.fail("a fire source neighbour must schedule flammable gas without clearing dormant"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void directionAndDelayRules(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = base(helper);
        Block[] all = blocks();
        for (int i = 0; i < IDS.length; i++) {
            GasBlock gas = (GasBlock) all[i];
            for (int seed = 0; seed < 40; seed++) {
                RandomSource actual = RandomSource.create(seed);
                RandomSource reference = RandomSource.create(seed);
                Direction expectedFirst = expectedFirst(gas, reference);
                Direction first = gas.getFirstDirection(level, pos, actual);
                if (first != expectedFirst || actual.nextLong() != reference.nextLong()) {
                    helper.fail(IDS[i] + " first direction/consumption mismatch at seed " + seed); return;
                }
                RandomSource actual2 = RandomSource.create(seed + 1000);
                RandomSource reference2 = RandomSource.create(seed + 1000);
                Direction expectedSecond = Direction.from3DDataValue(reference2.nextInt(4) + 2);
                Direction second = gas.getSecondDirection(level, pos, actual2);
                if (second != expectedSecond || actual2.nextLong() != reference2.nextLong()) {
                    helper.fail(IDS[i] + " second direction/consumption mismatch at seed " + seed); return;
                }
                RandomSource actual3 = RandomSource.create(seed + 2000);
                RandomSource reference3 = RandomSource.create(seed + 2000);
                int expectedDelay = gas instanceof GasFlammableBlock ? reference3.nextInt(5) + 16 : 2;
                int delay = gas.getDelay(level, actual3);
                if (delay != expectedDelay || actual3.nextLong() != reference3.nextLong()) {
                    helper.fail(IDS[i] + " delay/consumption mismatch at seed " + seed); return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void baseMotionStrictAirAndScheduling(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = base(helper);
        Block mono = GasesRegistration.GAS_MONOXIDE.get();
        BlockPos p1 = origin;
        level.setBlockAndUpdate(p1.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(p1, mono.defaultBlockState());
        int seed = findSeed(r -> {
            if (r.nextInt(100) == 0) return false;
            Direction.from3DDataValue(r.nextInt(4) + 2);
            return true;
        });
        RandomSource actual = RandomSource.create(seed);
        RandomSource reference = RandomSource.create(seed);
        reference.nextInt(100);
        Direction horizontal = Direction.from3DDataValue(reference.nextInt(4) + 2);
        mono.tick(level.getBlockState(p1), level, p1, actual);
        BlockPos target = p1.relative(horizontal);
        if (!level.getBlockState(p1).isAir() || !level.getBlockState(target).is(mono)
                || level.getBlockState(target).getValue(GasBlock.DORMANT)
                || !level.getBlockTicks().hasScheduledTick(target, mono)
                || actual.nextLong() != reference.nextLong()) {
            helper.fail("gas_monoxide must fall through to the horizontal direction and schedule 2 ticks"); return;
        }
        Block radon = GasesRegistration.GAS_RADON.get();
        BlockPos p2 = origin.offset(3, 0, 0);
        level.setBlockAndUpdate(p2.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(p2, radon.defaultBlockState());
        int seedUp = findSeed(r -> r.nextInt(50) != 0 && r.nextInt(5) == 0);
        RandomSource actualUp = RandomSource.create(seedUp);
        RandomSource referenceUp = RandomSource.create(seedUp);
        referenceUp.nextInt(50);
        referenceUp.nextInt(5);
        radon.tick(level.getBlockState(p2), level, p2, actualUp);
        if (!level.getBlockState(p2).isAir() || !level.getBlockState(p2.above()).is(radon)
                || !level.getBlockTicks().hasScheduledTick(p2.above(), radon)
                || actualUp.nextLong() != referenceUp.nextLong()) {
            helper.fail("gas_radon did not move up on the 1/5 branch"); return;
        }
        BlockPos p3 = origin.offset(6, 0, 0);
        level.setBlockAndUpdate(p3.below(), Blocks.CAVE_AIR.defaultBlockState());
        for (Direction dir : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            level.setBlockAndUpdate(p3.relative(dir), Blocks.STONE.defaultBlockState());
        }
        level.setBlockAndUpdate(p3, mono.defaultBlockState());
        int seedCave = findSeed(r -> r.nextInt(100) != 0);
        RandomSource actualCave = RandomSource.create(seedCave);
        RandomSource referenceCave = RandomSource.create(seedCave);
        referenceCave.nextInt(100);
        referenceCave.nextInt(4);
        mono.tick(level.getBlockState(p3), level, p3, actualCave);
        if (!level.getBlockState(p3).is(mono) || !level.getBlockTicks().hasScheduledTick(p3, mono)
                || actualCave.nextLong() != referenceCave.nextLong()) {
            helper.fail("gas must only move into plain air, not cave_air"); return;
        }
        Block flam = GasesRegistration.GAS_FLAMMABLE.get();
        BlockPos p4 = origin.offset(9, 0, 0);
        level.setBlockAndUpdate(p4.above(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(p4.below(), Blocks.STONE.defaultBlockState());
        for (Direction dir : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            level.setBlockAndUpdate(p4.relative(dir), Blocks.STONE.defaultBlockState());
        }
        level.setBlockAndUpdate(p4, flam.defaultBlockState());
        RandomSource actualFlam = RandomSource.create(7);
        RandomSource referenceFlam = RandomSource.create(7);
        referenceFlam.nextInt(20);
        if (referenceFlam.nextInt(3) == 0) referenceFlam.nextInt(2);
        else referenceFlam.nextInt(4);
        referenceFlam.nextInt(4);
        referenceFlam.nextInt(5);
        flam.tick(level.getBlockState(p4), level, p4, actualFlam);
        if (!level.getBlockState(p4).is(flam) || !level.getBlockTicks().hasScheduledTick(p4, flam)
                || actualFlam.nextLong() != referenceFlam.nextLong()) {
            helper.fail("blocked flammable gas must reschedule with its 16..20 tick delay"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void chlorineEffectsAndDissipation(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = base(helper);
        Block chlorine = GasesRegistration.CHLORINE_GAS.get();
        BlockState state = chlorine.defaultBlockState();
        Cow bare = new Cow(EntityType.COW, level);
        ((ChlorineGasBlock) chlorine).entityInside(state, level, pos, bare);
        if (!hasEffect(bare, MobEffects.BLINDNESS, 5 * 20, 0)
                || !hasEffect(bare, MobEffects.POISON, 20 * 20, 2)
                || !hasEffect(bare, MobEffects.WITHER, 1 * 20, 1)
                || !hasEffect(bare, MobEffects.MOVEMENT_SLOWDOWN, 30 * 20, 1)
                || !hasEffect(bare, MobEffects.DIG_SLOWDOWN, 30 * 20, 2) || bare.getActiveEffects().size() != 5) {
            helper.fail("chlorine potion effects mismatch"); return;
        }
        Cow masked = new Cow(EntityType.COW, level);
        masked.setItemSlot(EquipmentSlot.HEAD, masked("gas_mask", "gas_mask_filter"));
        ((ChlorineGasBlock) chlorine).entityInside(state, level, pos, masked);
        if (!masked.getActiveEffects().isEmpty() || filterDamage(masked) != 1) {
            helper.fail("gas_mask with filter must block chlorine and wear the filter by 1"); return;
        }
        Cow halfMask = new Cow(EntityType.COW, level);
        halfMask.setItemSlot(EquipmentSlot.HEAD, masked("gas_mask_mono", "gas_mask_filter_combo"));
        ((ChlorineGasBlock) chlorine).entityInside(state, level, pos, halfMask);
        if (!hasEffect(halfMask, MobEffects.BLINDNESS, 5 * 20, 0) || filterDamage(halfMask) != 0) {
            helper.fail("the half mask blacklist must not protect against GAS_LUNG"); return;
        }
        BlockPos p1 = pos.offset(3, 0, 0);
        level.setBlockAndUpdate(p1, state);
        int seed = findSeed(r -> r.nextInt(10) == 0);
        RandomSource actual = RandomSource.create(seed);
        RandomSource reference = RandomSource.create(seed);
        reference.nextInt(10);
        chlorine.tick(level.getBlockState(p1), level, p1, actual);
        if (!level.getBlockState(p1).isAir() || actual.nextLong() != reference.nextLong()) {
            helper.fail("chlorine 1/10 dissipation mismatch"); return;
        }
        BlockPos p2 = pos.offset(6, 0, 0);
        level.setBlockAndUpdate(p2, state);
        int moveSeed = findSeed(r -> r.nextInt(10) != 0 && r.nextInt(5) != 0);
        RandomSource actualMove = RandomSource.create(moveSeed);
        RandomSource referenceMove = RandomSource.create(moveSeed);
        referenceMove.nextInt(10);
        referenceMove.nextInt(5);
        chlorine.tick(level.getBlockState(p2), level, p2, actualMove);
        if (!level.getBlockState(p2).isAir() || !level.getBlockState(p2.below()).is(chlorine)
                || actualMove.nextLong() != referenceMove.nextLong()) {
            helper.fail("chlorine must fall down on the 4/5 branch"); return;
        }
        bare.discard();
        masked.discard();
        halfMask.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void asbestosCoalAndLungDiseaseCapability(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = base(helper);
        Block asbestos = GasesRegistration.GAS_ASBESTOS.get();
        Block coal = GasesRegistration.GAS_COAL.get();
        BlockState asbestosState = asbestos.defaultBlockState();
        BlockState coalState = coal.defaultBlockState();
        if (GasExposure.MAX_ASBESTOS != 72000 || GasExposure.MAX_BLACKLUNG != 144000
                || GasExposure.DISABLE_ASBESTOS || GasExposure.DISABLE_COAL) {
            helper.fail("lung disease constants mismatch"); return;
        }
        Cow asb = new Cow(EntityType.COW, level);
        ((GasAsbestosBlock) asbestos).entityInside(asbestosState, level, pos, asb);
        ((GasAsbestosBlock) asbestos).entityInside(asbestosState, level, pos, asb);
        if (GasExposure.getAsbestos(asb) != 2) { helper.fail("asbestos +1 per tick"); return; }
        Cow rag = new Cow(EntityType.COW, level);
        rag.setItemSlot(EquipmentSlot.HEAD, masked("mask_rag", null));
        ((GasAsbestosBlock) asbestos).entityInside(asbestosState, level, pos, rag);
        if (GasExposure.getAsbestos(rag) != 1) { helper.fail("mask_rag must not block fine particles"); return; }
        rag.setItemSlot(EquipmentSlot.HEAD, masked("gas_mask", "gas_mask_filter"));
        GasExposure.setAsbestos(rag, 0);
        ((GasAsbestosBlock) asbestos).entityInside(asbestosState, level, pos, rag);
        if (GasExposure.getAsbestos(rag) != 0 || filterDamage(rag) != 0) {
            helper.fail("masked asbestos exposure mismatch (asbestos gas does not wear the filter)"); return;
        }
        Cow coalCow = new Cow(EntityType.COW, level);
        ((GasCoalBlock) coal).entityInside(coalState, level, pos, coalCow);
        if (GasExposure.getBlackLung(coalCow) != 10) { helper.fail("coal dust +10 per tick"); return; }
        Cow coalRag = new Cow(EntityType.COW, level);
        coalRag.setItemSlot(EquipmentSlot.HEAD, masked("mask_rag", null));
        ((GasCoalBlock) coal).entityInside(coalState, level, pos, coalRag);
        if (GasExposure.getBlackLung(coalRag) != 0) { helper.fail("mask_rag must block coarse particles"); return; }
        coalRag.setItemSlot(EquipmentSlot.HEAD, masked("gas_mask", "gas_mask_filter"));
        ((GasCoalBlock) coal).entityInside(coalState, level, pos, coalRag);
        if (GasExposure.getBlackLung(coalRag) != 0 || filterDamage(coalRag) != 0) {
            helper.fail("masked coal exposure mismatch (coal dust does not wear the filter)"); return;
        }
        Cow dyingAsb = bigCow(level, 1024F);
        GasExposure.setAsbestos(dyingAsb, 71999);
        GasExposure.incrementAsbestos(dyingAsb, 1);
        if (GasExposure.getAsbestos(dyingAsb) != 0 || !close(dyingAsb.getHealth(), 24F)) {
            helper.fail("72000 asbestos must reset and deal 1000 damage, health " + dyingAsb.getHealth()); return;
        }
        Cow dyingCoal = bigCow(level, 1024F);
        GasExposure.setBlackLung(dyingCoal, 143990);
        GasExposure.incrementBlackLung(dyingCoal, 10);
        if (GasExposure.getBlackLung(dyingCoal) != 0 || !close(dyingCoal.getHealth(), 24F)) {
            helper.fail("144000 black lung must reset and deal 1000 damage, health " + dyingCoal.getHealth()); return;
        }
        DamageSource mono = GasDamage.monoxide(level);
        DamageSource asbSource = GasDamage.asbestos(level);
        DamageSource blSource = GasDamage.blacklung(level);
        if (!mono.getMsgId().equals("monoxide") || !asbSource.getMsgId().equals("asbestos")
                || !blSource.getMsgId().equals("blacklung") || !mono.is(DamageTypeTags.BYPASSES_ARMOR)
                || !mono.is(DamageTypeTags.BYPASSES_EFFECTS) || !asbSource.is(DamageTypeTags.BYPASSES_ARMOR)
                || !asbSource.is(DamageTypeTags.BYPASSES_EFFECTS) || !blSource.is(DamageTypeTags.BYPASSES_ARMOR)
                || !blSource.is(DamageTypeTags.BYPASSES_EFFECTS)) {
            helper.fail("damage source ids/tags mismatch"); return;
        }
        GasExposure data = GasExposure.get(asb);
        data.deserializeNBT(new CompoundTag());
        GasExposure.setAsbestos(asb, 123);
        GasExposure.setBlackLung(asb, 456);
        CompoundTag tag = data.serializeNBT();
        if (tag.getInt("hfr_asbestos") != 123 || tag.getInt("hfr_blacklung") != 456) {
            helper.fail("NBT keys hfr_asbestos/hfr_blacklung mismatch"); return;
        }
        GasExposure loaded = new GasExposure();
        loaded.deserializeNBT(tag);
        if (loaded.asbestos() != 123 || loaded.blacklung() != 456) {
            helper.fail("GasExposure NBT round trip failed"); return;
        }
        asb.discard();
        rag.discard();
        coalCow.discard();
        coalRag.discard();
        dyingAsb.discard();
        dyingCoal.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void monoxideAndHelmetProtection(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = base(helper);
        Block mono = GasesRegistration.GAS_MONOXIDE.get();
        BlockState state = mono.defaultBlockState();
        Cow bare = new Cow(EntityType.COW, level);
        ((GasMonoxideBlock) mono).entityInside(state, level, pos, bare);
        if (!close(bare.getHealth(), 9F)) { helper.fail("carbon monoxide must deal 1 damage, health " + bare.getHealth()); return; }
        Cow halfMono = new Cow(EntityType.COW, level);
        halfMono.setItemSlot(EquipmentSlot.HEAD, masked("gas_mask_mono", "gas_mask_filter_mono"));
        ((GasMonoxideBlock) mono).entityInside(state, level, pos, halfMono);
        if (!close(halfMono.getHealth(), 10F) || filterDamage(halfMono) != 1) {
            helper.fail("half mask with mono filter must protect from monoxide"); return;
        }
        Cow fullStandard = new Cow(EntityType.COW, level);
        fullStandard.setItemSlot(EquipmentSlot.HEAD, masked("gas_mask", "gas_mask_filter"));
        ((GasMonoxideBlock) mono).entityInside(state, level, pos, fullStandard);
        if (!close(fullStandard.getHealth(), 9F) || filterDamage(fullStandard) != 0) {
            helper.fail("standard particle filter must not protect from monoxide"); return;
        }
        Cow halfCombo = new Cow(EntityType.COW, level);
        halfCombo.setItemSlot(EquipmentSlot.HEAD, masked("gas_mask_mono", "gas_mask_filter_combo"));
        ((GasMonoxideBlock) mono).entityInside(state, level, pos, halfCombo);
        if (!close(halfCombo.getHealth(), 10F) || filterDamage(halfCombo) != 1) {
            helper.fail("half mask with combo filter must protect from monoxide"); return;
        }
        Cow powered = new Cow(EntityType.COW, level);
        powered.setItemSlot(EquipmentSlot.HEAD, new ItemStack(item("t51_helmet")));
        ((GasMonoxideBlock) mono).entityInside(state, level, pos, powered);
        Block chlorine = GasesRegistration.CHLORINE_GAS.get();
        ((ChlorineGasBlock) chlorine).entityInside(chlorine.defaultBlockState(), level, pos, powered);
        if (!close(powered.getHealth(), 10F) || !powered.getActiveEffects().isEmpty()) {
            helper.fail("powered helmet hazard classes must protect from monoxide and chlorine"); return;
        }
        if (GasProtection.hasAllProtection(powered, HazardClass.GAS_LUNG, HazardClass.PARTICLE_FINE,
                HazardClass.GAS_MONOXIDE) != true) {
            helper.fail("powered helmet hazard list mismatch"); return;
        }
        bare.discard();
        halfMono.discard();
        fullStandard.discard();
        halfCombo.discard();
        powered.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void radonFamilyContamination(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = base(helper);
        Block radon = GasesRegistration.GAS_RADON.get();
        Cow r = new Cow(EntityType.COW, level);
        ((GasRadonBlock) radon).entityInside(radon.defaultBlockState(), level, pos, r);
        if (!close(EntityRadiation.getRadiation(r), 0.05F) || !close(EntityRadiation.getRadEnv(r), 0.05F)
                || GasExposure.getAsbestos(r) != 1 || r.getEffect(RadiationRegistration.RADIATION_EFFECT.get()) != null) {
            helper.fail("radon contamination mismatch"); return;
        }
        Cow rm = new Cow(EntityType.COW, level);
        rm.setItemSlot(EquipmentSlot.HEAD, masked("gas_mask", "gas_mask_filter"));
        ((GasRadonBlock) radon).entityInside(radon.defaultBlockState(), level, pos, rm);
        if (EntityRadiation.getRadiation(rm) != 0F || EntityRadiation.getRadEnv(rm) != 0F
                || GasExposure.getAsbestos(rm) != 0 || filterDamage(rm) != 1) {
            helper.fail("masked radon mismatch"); return;
        }
        Block dense = GasesRegistration.GAS_RADON_DENSE.get();
        Cow d = new Cow(EntityType.COW, level);
        ((GasRadonDenseBlock) dense).entityInside(dense.defaultBlockState(), level, pos, d);
        if (!close(EntityRadiation.getRadiation(d), 0.5F) || !close(EntityRadiation.getRadEnv(d), 0.5F)
                || GasExposure.getAsbestos(d) != 5 || !hasEffect(d, RadiationRegistration.RADIATION_EFFECT.get(), 15 * 20, 0)) {
            helper.fail("dense radon contamination mismatch"); return;
        }
        Cow dm = new Cow(EntityType.COW, level);
        dm.setItemSlot(EquipmentSlot.HEAD, masked("gas_mask", "gas_mask_filter"));
        ((GasRadonDenseBlock) dense).entityInside(dense.defaultBlockState(), level, pos, dm);
        if (EntityRadiation.getRadiation(dm) != 0F || GasExposure.getAsbestos(dm) != 0
                || dm.getEffect(RadiationRegistration.RADIATION_EFFECT.get()) != null || filterDamage(dm) != 1) {
            helper.fail("masked dense radon mismatch"); return;
        }
        Block meltdown = GasesRegistration.GAS_MELTDOWN.get();
        Cow m = new Cow(EntityType.COW, level);
        ((GasMeltdownBlock) meltdown).entityInside(meltdown.defaultBlockState(), level, pos, m);
        if (!close(EntityRadiation.getRadiation(m), 0.5F) || !close(EntityRadiation.getRadEnv(m), 0.5F)
                || GasExposure.getAsbestos(m) != 5 || !hasEffect(m, RadiationRegistration.RADIATION_EFFECT.get(), 60 * 20, 2)) {
            helper.fail("meltdown contamination mismatch"); return;
        }
        Cow mm = new Cow(EntityType.COW, level);
        mm.setItemSlot(EquipmentSlot.HEAD, masked("gas_mask", "gas_mask_filter"));
        ((GasMeltdownBlock) meltdown).entityInside(meltdown.defaultBlockState(), level, pos, mm);
        if (!close(EntityRadiation.getRadiation(mm), 0.5F) || !close(EntityRadiation.getRadEnv(mm), 0.5F)
                || GasExposure.getAsbestos(mm) != 0
                || !hasEffect(mm, RadiationRegistration.RADIATION_EFFECT.get(), 60 * 20, 2) || filterDamage(mm) != 1) {
            helper.fail("masked meltdown must still contaminate but protect from asbestos and wear the filter"); return;
        }
        Block tomb = GasesRegistration.GAS_RADON_TOMB.get();
        Cow t = new Cow(EntityType.COW, level);
        t.addEffect(new MobEffectInstance(MedicalRegistration.RADAWAY_EFFECT.get(), 100, 0));
        t.addEffect(new MobEffectInstance(MedicalRegistration.RADX_EFFECT.get(), 100, 0));
        t.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 100, 0));
        t.setItemSlot(EquipmentSlot.HEAD, masked("gas_mask", "gas_mask_filter"));
        ((GasRadonTombBlock) tomb).entityInside(tomb.defaultBlockState(), level, pos, t);
        if (!close(EntityRadiation.getRadiation(t), 0.5F) || !close(EntityRadiation.getRadEnv(t), 0.5F)
                || GasExposure.getAsbestos(t) != 10 || t.getEffect(MedicalRegistration.RADAWAY_EFFECT.get()) != null
                || t.getEffect(MedicalRegistration.RADX_EFFECT.get()) != null
                || t.getEffect(MobEffects.NIGHT_VISION) == null || filterDamage(t) != 0) {
            helper.fail("tomb gas contamination/effect removal mismatch"); return;
        }
        r.discard();
        rm.discard();
        d.discard();
        dm.discard();
        m.discard();
        mm.discard();
        t.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void radonDenseAndTombWorldInteractions(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = base(helper);
        Block dense = GasesRegistration.GAS_RADON_DENSE.get();
        BlockPos p1 = origin;
        level.setBlockAndUpdate(p1.above(), Blocks.STONE.defaultBlockState());
        for (Direction dir : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            level.setBlockAndUpdate(p1.relative(dir), Blocks.STONE.defaultBlockState());
        }
        level.setBlockAndUpdate(p1.below(), Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(p1, dense.defaultBlockState());
        int seed1 = findSeed(r -> r.nextInt(20) == 0 && r.nextInt(30) != 0);
        RandomSource actual1 = RandomSource.create(seed1);
        RandomSource reference1 = RandomSource.create(seed1);
        reference1.nextInt(20);
        reference1.nextInt(30);
        reference1.nextInt(5);
        reference1.nextInt(4);
        dense.tick(level.getBlockState(p1), level, p1, actual1);
        if (!level.getBlockState(p1.below()).is(DecoRegistration.WASTE_EARTH.get())
                || !level.getBlockState(p1).is(dense) || actual1.nextLong() != reference1.nextLong()) {
            helper.fail("dense radon must turn grass below into waste_earth on 1/20"); return;
        }
        BlockPos p2 = origin.offset(3, 0, 0);
        level.setBlockAndUpdate(p2.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(p2, dense.defaultBlockState());
        int seed2 = findSeed(r -> r.nextInt(20) != 0 && r.nextInt(30) == 0);
        RandomSource actual2 = RandomSource.create(seed2);
        RandomSource reference2 = RandomSource.create(seed2);
        reference2.nextInt(20);
        reference2.nextInt(30);
        dense.tick(level.getBlockState(p2), level, p2, actual2);
        if (!level.getBlockState(p2).is(NukeRegistration.FALLOUT.get()) || actual2.nextLong() != reference2.nextLong()) {
            helper.fail("dense radon dissipation must place fallout on a solid floor"); return;
        }
        BlockPos p3 = origin.offset(6, 0, 0);
        level.setBlockAndUpdate(p3, dense.defaultBlockState());
        dense.tick(level.getBlockState(p3), level, p3, RandomSource.create(seed2));
        if (!level.getBlockState(p3).isAir()) {
            helper.fail("dense radon dissipation over air must leave air"); return;
        }
        Block tomb = GasesRegistration.GAS_RADON_TOMB.get();
        BlockPos p4 = origin.offset(9, 0, 0);
        level.setBlockAndUpdate(p4.above(), Blocks.STONE.defaultBlockState());
        for (Direction dir : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            level.setBlockAndUpdate(p4.relative(dir), Blocks.STONE.defaultBlockState());
        }
        level.setBlockAndUpdate(p4.below(), Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(p4, tomb.defaultBlockState());
        int seedCoarse = findSeed(r -> r.nextInt(10) == 0 && r.nextInt(5) == 0 && r.nextInt(600) != 0);
        RandomSource actualCoarse = RandomSource.create(seedCoarse);
        RandomSource referenceCoarse = RandomSource.create(seedCoarse);
        referenceCoarse.nextInt(10);
        referenceCoarse.nextInt(5);
        referenceCoarse.nextInt(600);
        referenceCoarse.nextInt(3);
        referenceCoarse.nextInt(4);
        tomb.tick(level.getBlockState(p4), level, p4, actualCoarse);
        if (!level.getBlockState(p4.below()).is(Blocks.COARSE_DIRT) || !level.getBlockState(p4).is(tomb)
                || actualCoarse.nextLong() != referenceCoarse.nextLong()) {
            helper.fail("tomb gas must turn grass below into coarse dirt on 1/5 of 1/10"); return;
        }
        level.setBlockAndUpdate(p4.below(), Blocks.GRASS_BLOCK.defaultBlockState());
        int seedWaste = findSeed(r -> r.nextInt(10) == 0 && r.nextInt(5) != 0 && r.nextInt(600) != 0);
        tomb.tick(level.getBlockState(p4), level, p4, RandomSource.create(seedWaste));
        if (!level.getBlockState(p4.below()).is(DecoRegistration.WASTE_EARTH.get())) {
            helper.fail("tomb gas must turn grass below into waste_earth on 4/5 of 1/10"); return;
        }
        BlockPos p5 = origin.offset(12, 0, 0);
        level.setBlockAndUpdate(p5.above(), Blocks.STONE.defaultBlockState());
        for (Direction dir : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            level.setBlockAndUpdate(p5.relative(dir), Blocks.STONE.defaultBlockState());
        }
        level.setBlockAndUpdate(p5.below(), Blocks.OAK_LEAVES.defaultBlockState());
        level.setBlockAndUpdate(p5, tomb.defaultBlockState());
        int seedFlora = findSeed(r -> r.nextInt(10) == 0 && r.nextInt(600) != 0);
        RandomSource actualFlora = RandomSource.create(seedFlora);
        RandomSource referenceFlora = RandomSource.create(seedFlora);
        referenceFlora.nextInt(10);
        referenceFlora.nextInt(600);
        if (referenceFlora.nextInt(3) == 0) referenceFlora.nextInt(4);
        tomb.tick(level.getBlockState(p5), level, p5, actualFlora);
        if (level.getBlockState(p5.below()).is(Blocks.OAK_LEAVES) || actualFlora.nextLong() != referenceFlora.nextLong()) {
            helper.fail("tomb gas must clear leaves below, below=" + level.getBlockState(p5.below())
                    + " tombFlora=" + GasRadonTombBlock.isTombFlora(Blocks.OAK_LEAVES.defaultBlockState())
                    + " solidRender=" + Blocks.OAK_LEAVES.defaultBlockState().isSolidRender(level, p5.below())); return;
        }
        level.setBlockAndUpdate(p5.below(), Blocks.TALL_GRASS.defaultBlockState());
        level.setBlockAndUpdate(p5, tomb.defaultBlockState());
        tomb.tick(level.getBlockState(p5), level, p5, RandomSource.create(seedFlora));
        if (level.getBlockState(p5.below()).is(Blocks.TALL_GRASS)) {
            helper.fail("tomb gas must clear tall grass below"); return;
        }
        BlockPos p6 = origin.offset(15, 0, 0);
        level.setBlockAndUpdate(p6.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(p6, tomb.defaultBlockState());
        int seedDissipate = findSeed(r -> r.nextInt(10) != 0 && r.nextInt(600) == 0);
        RandomSource actualDissipate = RandomSource.create(seedDissipate);
        RandomSource referenceDissipate = RandomSource.create(seedDissipate);
        referenceDissipate.nextInt(10);
        referenceDissipate.nextInt(600);
        tomb.tick(level.getBlockState(p6), level, p6, actualDissipate);
        if (!level.getBlockState(p6).isAir() || actualDissipate.nextLong() != referenceDissipate.nextLong()) {
            helper.fail("tomb gas 1/600 dissipation mismatch"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void meltdownSkyRadiationSpreadAndDissipation(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = base(helper);
        Block meltdown = GasesRegistration.GAS_MELTDOWN.get();
        Block dense = GasesRegistration.GAS_RADON_DENSE.get();
        BlockPos sky = skyPos(helper);
        if (!level.canSeeSky(sky)) { helper.fail("sky test position has no sky access"); return; }
        RadiationData.set(level, sky.getX(), sky.getY(), sky.getZ(), 0F);
        level.setBlockAndUpdate(sky, meltdown.defaultBlockState());
        int skySeed = findSeed(r -> {
            r.nextInt(6);
            if (r.nextInt(7) == 0) return false;
            return r.nextInt(350) != 0;
        });
        meltdown.tick(level.getBlockState(sky), level, sky, RandomSource.create(skySeed));
        if (!close(RadiationData.get(level, sky.getX(), sky.getY(), sky.getZ()), 5F)) {
            helper.fail("meltdown gas under the sky must add 5 chunk RAD"); return;
        }
        BlockPos box = origin.offset(5, 0, 0);
        level.setBlockAndUpdate(box.above(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(box.below(), Blocks.STONE.defaultBlockState());
        for (Direction dir : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            level.setBlockAndUpdate(box.relative(dir), Blocks.STONE.defaultBlockState());
        }
        RadiationData.set(level, box.getX(), box.getY(), box.getZ(), 0F);
        if (level.canSeeSky(box)) { helper.fail("covered box still sees the sky"); return; }
        level.setBlockAndUpdate(box, meltdown.defaultBlockState());
        RandomSource actualBox = RandomSource.create(11);
        RandomSource referenceBox = RandomSource.create(11);
        referenceBox.nextInt(6);
        referenceBox.nextInt(7);
        referenceBox.nextInt(350);
        referenceBox.nextInt(2);
        referenceBox.nextInt(4);
        meltdown.tick(level.getBlockState(box), level, box, actualBox);
        if (RadiationData.get(level, box.getX(), box.getY(), box.getZ()) != 0F
                || !level.getBlockState(box).is(meltdown) || actualBox.nextLong() != referenceBox.nextLong()) {
            helper.fail("covered meltdown gas must not add chunk RAD and must consume the original rolls"); return;
        }
        BlockPos open = origin.offset(10, 0, 0);
        int spreadSeed = findSeed(r -> {
            r.nextInt(6);
            if (r.nextInt(7) != 0) return false;
            return r.nextInt(350) != 0;
        });
        RandomSource spreadRef = RandomSource.create(spreadSeed);
        Direction spreadDir = Direction.from3DDataValue(spreadRef.nextInt(6));
        spreadRef.nextInt(7);
        spreadRef.nextInt(350);
        level.setBlockAndUpdate(open, meltdown.defaultBlockState());
        meltdown.tick(level.getBlockState(open), level, open, RandomSource.create(spreadSeed));
        BlockPos spreadPos = open.relative(spreadDir);
        if (!level.getBlockState(spreadPos).is(dense) || level.getBlockState(spreadPos).getValue(GasBlock.DORMANT)
                || !level.getBlockTicks().hasScheduledTick(spreadPos, dense)) {
            helper.fail("meltdown must place dense radon into an air neighbour on 1/7"); return;
        }
        BlockPos box2 = origin.offset(15, 0, 0);
        level.setBlockAndUpdate(box2.above(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(box2.below(), Blocks.STONE.defaultBlockState());
        for (Direction dir : new Direction[]{Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
            level.setBlockAndUpdate(box2.relative(dir), Blocks.STONE.defaultBlockState());
        }
        level.setBlockAndUpdate(box2, meltdown.defaultBlockState());
        int dissipateSeed = findSeed(r -> {
            r.nextInt(6);
            r.nextInt(7);
            return r.nextInt(350) == 0;
        });
        RandomSource actualDissipate = RandomSource.create(dissipateSeed);
        RandomSource referenceDissipate = RandomSource.create(dissipateSeed);
        referenceDissipate.nextInt(6);
        referenceDissipate.nextInt(7);
        referenceDissipate.nextInt(350);
        meltdown.tick(level.getBlockState(box2), level, box2, actualDissipate);
        if (!level.getBlockState(box2).isAir() || actualDissipate.nextLong() != referenceDissipate.nextLong()) {
            helper.fail("meltdown 1/350 dissipation mismatch"); return;
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    level.setBlockAndUpdate(sky.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
        RadiationData.set(level, sky.getX(), sky.getY(), sky.getZ(), 0F);
        RadiationData.set(level, open.getX(), open.getY(), open.getZ(), 0F);
        RadiationData.set(level, box.getX(), box.getY(), box.getZ(), 0F);
        RadiationData.set(level, box2.getX(), box2.getY(), box2.getZ(), 0F);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void flammableAndExplosiveBehaviour(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = base(helper);
        GasFlammableBlock flam = (GasFlammableBlock) GasesRegistration.GAS_FLAMMABLE.get();
        GasFlammableBlock explosive = (GasFlammableBlock) GasesRegistration.GAS_EXPLOSIVE.get();
        for (Block source : new Block[]{Blocks.FIRE, Blocks.LAVA, Blocks.TORCH, Blocks.JACK_O_LANTERN}) {
            if (!flam.isFireSource(source) || !explosive.isFireSource(source)) {
                helper.fail(source + " must be a fire source"); return;
            }
        }
        for (Block other : new Block[]{Blocks.STONE, Blocks.AIR, Blocks.WATER}) {
            if (flam.isFireSource(other) || explosive.isFireSource(other)) {
                helper.fail(other + " must not be a fire source"); return;
            }
        }
        for (Direction dir : Direction.values()) {
            if (!flam.isFlammable(flam.defaultBlockState(), level, origin, dir)
                    || !explosive.isFlammable(explosive.defaultBlockState(), level, origin, dir)) {
                helper.fail("both flammable gases must report isFlammable on every face"); return;
            }
        }
        BlockPos p1 = origin;
        level.setBlockAndUpdate(p1.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(p1, flam.defaultBlockState());
        level.setBlockAndUpdate(p1.north(), Blocks.JACK_O_LANTERN.defaultBlockState());
        RandomSource actual1 = RandomSource.create(5);
        RandomSource reference1 = RandomSource.create(5);
        flam.tick(level.getBlockState(p1), level, p1, actual1);
        if (!level.getBlockState(p1).is(Blocks.FIRE) || actual1.nextLong() != reference1.nextLong()) {
            helper.fail("flammable gas next to a fire source must combust into fire without using random"); return;
        }
        BlockPos p2 = origin.offset(3, 0, 0);
        level.setBlockAndUpdate(p2.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(p2, flam.defaultBlockState());
        Cow burning = new Cow(EntityType.COW, level);
        burning.setSecondsOnFire(5);
        flam.entityInside(level.getBlockState(p2), level, p2, burning);
        if (!level.getBlockState(p2).is(Blocks.FIRE)) {
            helper.fail("a burning entity must ignite flammable gas"); return;
        }
        BlockPos p3 = origin.offset(6, 0, 0);
        level.setBlockAndUpdate(p3.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(p3, flam.defaultBlockState());
        Cow calm = new Cow(EntityType.COW, level);
        flam.entityInside(level.getBlockState(p3), level, p3, calm);
        if (!level.getBlockState(p3).is(flam)) { helper.fail("a non-burning entity must not ignite gas"); return; }
        BlockPos p4 = origin.offset(9, 0, 0);
        level.setBlockAndUpdate(p4, flam.defaultBlockState());
        int dissipateSeed = findSeed(r -> r.nextInt(20) == 0);
        RandomSource actualDissipate = RandomSource.create(dissipateSeed);
        RandomSource referenceDissipate = RandomSource.create(dissipateSeed);
        referenceDissipate.nextInt(20);
        flam.tick(level.getBlockState(p4), level, p4, actualDissipate);
        if (!level.getBlockState(p4).isAir() || actualDissipate.nextLong() != referenceDissipate.nextLong()) {
            helper.fail("flammable gas 1/20 dissipation over air mismatch"); return;
        }
        BlockPos p5 = origin.offset(0, 0, 6);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.setBlockAndUpdate(p5.offset(dx, -1, dz), Blocks.STONE.defaultBlockState());
            }
        }
        level.setBlockAndUpdate(p5, explosive.defaultBlockState());
        level.setBlockAndUpdate(p5.west(), Blocks.JACK_O_LANTERN.defaultBlockState());
        Cow victim = helper.spawn(EntityType.COW, new BlockPos(8, 4, 14));
        explosive.tick(level.getBlockState(p5), level, p5, RandomSource.create(3));
        if (!level.getBlockState(p5).is(Blocks.FIRE)) {
            helper.fail("explosive gas did not combust into fire"); return;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!level.getBlockState(p5.offset(dx, -1, dz)).is(Blocks.STONE)) {
                    helper.fail("explosive gas explosion must not destroy blocks (isSmoking=false)"); return;
                }
            }
        }
        if (victim.isAlive() && close(victim.getHealth(), victim.getMaxHealth())) {
            helper.fail("explosive gas explosion must damage entities"); return;
        }
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    level.setBlockAndUpdate(p5.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
        level.setBlockAndUpdate(p1.north(), Blocks.AIR.defaultBlockState());
        level.removeBlock(p1, false);
        burning.discard();
        calm.discard();
        if (victim.isAlive()) victim.discard();
        helper.succeed();
    }
}
