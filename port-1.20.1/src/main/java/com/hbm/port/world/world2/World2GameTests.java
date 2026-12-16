package com.hbm.port.world.world2;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.tile.IOverpressurable;
import com.hbm.port.block.crate.CrateRegistration;
import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.block.jungle.JungleRegistration;
import com.hbm.port.block.ladders.LaddersRegistration;
import com.hbm.port.block.ladders.LootPile;
import com.hbm.port.block.plants.PlantsRegistration;
import com.hbm.port.block.reactorleft.ReactorLeftRegistration;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.config.IConfigurableMachine;
import com.hbm.port.config.MachineDynConfig;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNet;
import com.hbm.port.fluid.FluidNode;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.FluidTestContent;
import com.hbm.port.item.bobmazon.BobmazonOffers;
import com.hbm.port.machine.icf.IcfControllerEntity;
import com.hbm.port.machine.icf.IcfRegistration;
import com.hbm.port.machine.industrial.HydrotreaterEntity;
import com.hbm.port.machine.oil.RefineryEntity;
import com.hbm.port.machine.oil.RefineryRegistration;
import com.hbm.port.machine.rbmk.RBMKDials;
import com.hbm.port.machine.rbmk.RbmkAuxRegistration;
import com.hbm.port.machine.rbmk.RbmkBoilerEntity;
import com.hbm.port.machine.rbmk.RbmkOverpressure;
import com.hbm.port.machine.rbmk.RbmkStage3Registration;
import com.hbm.port.machine.storage.MachineFluidTankEntity;
import com.hbm.port.machine.storage.TankRegistration;
import com.hbm.port.world.loot.LootPool;
import com.hbm.port.world.loot.LootPoolsPile;
import com.hbm.port.world.world2.dungeon.CellularDungeonFactory;
import com.hbm.port.world.world2.dungeon.DungeonDirection;
import com.hbm.port.world.world2.dungeon.JungleBlocks;
import com.hbm.port.world.world2.dungeon.JungleDungeon;
import com.hbm.port.world.world2.dungeon.JungleDungeonFeature;
import com.hbm.port.world.world2.dungeon.TimedGenerator;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoom;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomArrow;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomArrowFire;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomFire;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomMagic;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomMine;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomPillar;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomPoison;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomRad;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomRubble;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomSlowness;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomSpiders;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomSpikes;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomWeakness;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomWeb;
import com.hbm.port.world.world2.dungeon.room.JungleDungeonRoomZombie;
import com.hbm.port.world.world2.plants.LegacyFlowerConfiguration;
import com.hbm.port.world.world2.plants.LegacyFlowerFeature;
import com.hbm.port.world.world2.wiaj.CanneryBase;
import com.hbm.port.world.world2.wiaj.JarScene;
import com.hbm.port.world.world2.wiaj.JarScript;
import com.hbm.port.world.world2.wiaj.Jars;
import com.hbm.port.world.world2.wiaj.PanelActor;
import com.hbm.port.world.world2.wiaj.WorldInAJar;
import com.hbm.port.world.world2.wiaj.WiajActions;
import com.hbm.port.world.world2.wiaj.WiajRefs;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RandomOffsetPlacement;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class World2GameTests {
    private static final String[] LOCALES = {"de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"};
    private static final ResourceLocation[] PLANT_FEATURES = {
            id("legacy_foxglove"), id("legacy_nightshade"), id("legacy_tobacco"),
            id("legacy_weed"), id("legacy_reeds_river"), id("legacy_reeds_beach")
    };
    private static final String[] PLANT_IDS = {
            "plant_flower", "plant_flower_tobacco", "plant_flower_nightshade", "plant_flower_weed",
            "plant_flower_cd0", "plant_flower_cd1", "plant_tall", "plant_tall_cd2", "plant_tall_cd3",
            "plant_tall_cd4", "plant_dead", "plant_dead_grass", "plant_dead_flower",
            "plant_dead_bigflower", "plant_dead_fern", "plant_reeds", "vine_phosphor", "mush",
            "mush_block", "mush_block_stem"
    };
    private static final String[] PLANT_ITEMS = {"plant_item", "plant_item_rope", "plant_item_mustardwillow"};

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static Path worktreeRoot() {
        return Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");
    }

    /** The 1.7.10 tree root (one level above the port project root). */
    private static Path originalsRoot() {
        return Files.isDirectory(Path.of("merge")) ? Path.of("..") : Path.of("../..");
    }

    private static Path assetsRoot() {
        Path direct = Path.of("src/main/resources/assets/hbm");
        return Files.isDirectory(direct) ? direct : Path.of("../src/main/resources/assets/hbm");
    }

    private static JsonObject resourceJson(GameTestHelper h, String path) throws IOException {
        Path root = assetsRoot().resolve(path);
        if (!Files.isRegularFile(root)) root = Path.of("../src/main/resources/data/hbm").resolve(path);
        if (!Files.isRegularFile(root)) {
            h.fail("Missing resource " + path);
            return new JsonObject();
        }
        return JsonParser.parseString(Files.readString(root)).getAsJsonObject();
    }

    private static JsonObject jsonFile(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    private static final class FixedRandom implements RandomSource {
        private final int smallRoll;
        private final RandomSource delegate;

        FixedRandom(int smallRoll, long seed) {
            this.smallRoll = smallRoll;
            this.delegate = RandomSource.create(seed);
        }

        @Override public RandomSource fork() { return this; }
        @Override public PositionalRandomFactory forkPositional() { throw new UnsupportedOperationException(); }
        @Override public void setSeed(long seed) { }
        @Override public int nextInt() { return delegate.nextInt(); }
        @Override public long nextLong() { return delegate.nextLong(); }
        @Override public boolean nextBoolean() { return delegate.nextBoolean(); }
        @Override public float nextFloat() { return delegate.nextFloat(); }
        @Override public double nextDouble() { return delegate.nextDouble(); }
        @Override public double nextGaussian() { return delegate.nextGaussian(); }

        @Override
        public int nextInt(int bound) {
            if (bound == 3) return this.smallRoll;
            if (bound == 16) return 0;
            return this.delegate.nextInt(bound);
        }
    }

    private static int trapMeta(BlockState state) {
        Property<?> property = state.getBlock().getStateDefinition().getProperty("meta");
        if (property instanceof IntegerProperty integer && property.getPossibleValues().contains(0)) {
            return state.getValue(integer);
        }
        return -1;
    }

    private static boolean isOneOf(BlockState state, Block... blocks) {
        for (Block block : blocks) if (state.is(block)) return true;
        return false;
    }

    // ------------------------------------------------------------------ test 1

    @GameTest(template = "empty", batch = "world2")
    public static void registrationAssetsAndTenLocaleFragments(GameTestHelper h) throws IOException {
        Block leaves = World2Registration.LEAVES_LAYER.get();
        if (!BuiltInRegistries.BLOCK.getKey(leaves).equals(id("leaves_layer"))) {
            h.fail("leaves_layer block is not registered under hbm:leaves_layer"); return;
        }
        Item leavesItem = World2Registration.LEAVES_LAYER_ITEM.get();
        if (!BuiltInRegistries.ITEM.getKey(leavesItem).equals(id("leaves_layer"))) {
            h.fail("leaves_layer item is not registered under hbm:leaves_layer"); return;
        }
        if (BuiltInRegistries.FEATURE.get(World2Registration.JUNGLE_DUNGEON_FEATURE_ID) != World2Registration.JUNGLE_DUNGEON_FEATURE
                || BuiltInRegistries.FEATURE.get(World2Registration.LEGACY_FLOWERS_FEATURE_ID) != World2Registration.LEGACY_FLOWERS_FEATURE) {
            h.fail("world2 feature types are not registered"); return;
        }
        ServerLevel level = h.getLevel();
        ConfiguredFeature<?, ?> dungeon = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .get(id("jungle_dungeon"));
        if (dungeon == null || dungeon.feature() != World2Registration.JUNGLE_DUNGEON_FEATURE) {
            h.fail("jungle_dungeon configured feature missing or wrong type"); return;
        }
        PlacedFeature placedDungeon = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                .get(id("jungle_dungeon"));
        if (placedDungeon == null || placedDungeon.feature().value() != dungeon
                || placedDungeon.placement().size() != 2
                || !(placedDungeon.placement().get(0) instanceof InSquarePlacement)
                || !(placedDungeon.placement().get(1) instanceof BiomeFilter)) {
            h.fail("jungle_dungeon placed feature shape is not [in_square, biome]"); return;
        }

        JsonObject blockstate = resourceJson(h, "blockstates/leaves_layer.json");
        if (blockstate == null || blockstate.getAsJsonObject("variants").size() != 8) {
            h.fail("leaves_layer blockstate must have 8 layer variants"); return;
        }
        for (int i = 0; i < 8; i++) {
            String model = blockstate.getAsJsonObject("variants").getAsJsonObject("layers=" + (i + 1))
                    .get("model").getAsString();
            if (!model.startsWith("hbm:block/leaves_layer_height")) {
                h.fail("leaves_layer variant " + (i + 1) + " points to " + model); return;
            }
            String path = "models/" + model.substring("hbm:".length()) + ".json";
            if (!Files.isRegularFile(assetsRoot().resolve(path))) {
                h.fail("Missing leaves_layer model " + path); return;
            }
        }
        if (!Files.isRegularFile(assetsRoot().resolve("models/item/leaves_layer.json"))) {
            h.fail("Missing leaves_layer item model"); return;
        }
        Path portTex = assetsRoot().resolve("textures/block/waste_leaves.png");
        Path originalTex = originalsRoot().resolve("src/main/resources/assets/hbm/textures/blocks/waste_leaves.png");
        if (!Files.isRegularFile(originalTex) || !java.util.Arrays.equals(Files.readAllBytes(portTex), Files.readAllBytes(originalTex))) {
            h.fail("waste_leaves texture is not byte-identical to the original"); return;
        }
        if (!leaves.getLootTable().equals(net.minecraft.world.level.storage.loot.BuiltInLootTables.EMPTY)) {
            h.fail("leaves_layer should have no loot table (no drops)"); return;
        }
        if (leaves.defaultDestroyTime() != 0.1F) {
            h.fail("leaves_layer hardness is " + leaves.defaultDestroyTime() + " instead of 0.1"); return;
        }

        Set<String> originalCanneryKeys = new LinkedHashSet<>();
        Path originalLang = originalsRoot().resolve("src/main/resources/assets/hbm/lang/en_US.lang");
        for (String line : Files.readAllLines(originalLang, StandardCharsets.UTF_8)) {
            int eq = line.indexOf('=');
            if (eq > 0) {
                String key = line.substring(0, eq);
                if (key.startsWith("cannery.")) originalCanneryKeys.add(key);
            }
        }
        if (originalCanneryKeys.size() != 94) {
            h.fail("Expected 94 original cannery lang keys, found " + originalCanneryKeys.size()); return;
        }
        Map<String, String> leavesNames = Map.of(
                "de_de", "Totes Laub", "en_us", "Fallen Leaves", "fr_fr", "Fallen Leaves", "it_it", "Fallen Leaves",
                "ja_jp", "落ち葉", "pl_pl", "Fallen Leaves", "pt_br", "Folhas Caídas", "ru_ru", "Упавшие листья",
                "uk_ua", "Опале листя", "zh_cn", "落叶");
        for (String code : LOCALES) {
            Path file = worktreeRoot().resolve("merge/world2/lang_" + code + ".json");
            if (!Files.isRegularFile(file)) { h.fail("Missing lang fragment " + code); return; }
            JsonObject lang = jsonFile(file);
            Set<String> expected = new LinkedHashSet<>();
            expected.add("block.hbm.leaves_layer");
            expected.addAll(originalCanneryKeys);
            expected.add("config.hbm.jungle_dungeon_spawn");
            if (!lang.keySet().equals(expected)) {
                h.fail(code + " lang key set mismatch: " + lang.keySet().size() + " vs " + expected.size()); return;
            }
            if (!leavesNames.get(code).equals(lang.get("block.hbm.leaves_layer").getAsString())) {
                h.fail(code + " leaves_layer name is " + lang.get("block.hbm.leaves_layer")); return;
            }
            if (!"Spawn jungle dungeon on every nTH chunk".equals(lang.get("config.hbm.jungle_dungeon_spawn").getAsString())) {
                h.fail(code + " jungle dungeon config text wrong"); return;
            }
            for (String key : originalCanneryKeys) {
                if (lang.get(key).getAsString().isBlank()) { h.fail(code + " blank " + key); return; }
            }
        }
        JsonObject en = jsonFile(worktreeRoot().resolve("merge/world2/lang_en_us.json"));
        if (!"The mustard willow is a plant that allows cadmium metal to be harvested.".equals(en.get("cannery.willow.0").getAsString())
                || !"Harvesting willow leaves can be automated using the automatic buzzsaw, it will only break plants that are ready for harvest."
                        .equals(en.get("cannery.willow.9").getAsString())) {
            h.fail("en_us cannery.willow text does not match the original lang file"); return;
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ test 2

    @GameTest(template = "empty", batch = "world2")
    public static void junglePalettesRoomsAndDeterministicComposition(GameTestHelper h) {
        JungleDungeon palette = new JungleDungeon(5, 5, 25, 25, 700, 6);
        if (palette.width != 5 || palette.height != 5 || palette.dimX() != 25 || palette.dimZ() != 25
                || palette.tries() != 700 || palette.branches() != 6) {
            h.fail("JungleDungeon constructor values changed"); return;
        }
        if (palette.floor.size() != 2 || palette.ceiling.size() != 2 || palette.wall.size() != 116) {
            h.fail("Palette sizes are " + palette.floor.size() + "/" + palette.ceiling.size() + "/" + palette.wall.size());
            return;
        }
        if (!palette.floor.get(0).is(DecoRegistration.BRICK_JUNGLE.get())
                || !palette.floor.get(1).is(DecoRegistration.BRICK_JUNGLE_CRACKED.get())
                || !palette.ceiling.get(0).is(DecoRegistration.BRICK_JUNGLE.get())
                || !palette.ceiling.get(1).is(DecoRegistration.BRICK_JUNGLE_CRACKED.get())) {
            h.fail("Floor/ceiling palette is not brick_jungle + brick_jungle_cracked"); return;
        }
        for (int i = 0; i < 50; i++) {
            if (!palette.wall.get(i * 2).is(DecoRegistration.BRICK_JUNGLE.get())
                    || !palette.wall.get(i * 2 + 1).is(DecoRegistration.BRICK_JUNGLE_CRACKED.get())) {
                h.fail("Wall palette pair " + i + " is wrong"); return;
            }
        }
        for (int i = 0; i < 16; i++) {
            BlockState glyph = palette.wall.get(100 + i);
            if (!glyph.is(JungleRegistration.GLYPH.get()) || trapMeta(glyph) != i) {
                h.fail("Wall glyph entry " + i + " has meta " + trapMeta(glyph)); return;
            }
        }

        CellularDungeonFactory.init();
        JungleDungeon singleton = CellularDungeonFactory.jungle();
        if (singleton.rooms.size() != 25) {
            h.fail("Room list has " + singleton.rooms.size() + " rooms instead of 25"); return;
        }
        int plain = 0;
        int arrow = 0;
        int arrowFire = 0;
        int fire = 0;
        int magic = 0;
        int mine = 0;
        int pillar = 0;
        int poison = 0;
        int rad = 0;
        int rubble = 0;
        int slowness = 0;
        int spiders = 0;
        int spikes = 0;
        int weakness = 0;
        int web = 0;
        int zombie = 0;
        for (var room : singleton.rooms) {
            if (room.getClass() == JungleDungeonRoom.class) plain++;
            else if (room instanceof JungleDungeonRoomArrow) arrow++;
            else if (room instanceof JungleDungeonRoomArrowFire) arrowFire++;
            else if (room instanceof JungleDungeonRoomFire) fire++;
            else if (room instanceof JungleDungeonRoomMagic) magic++;
            else if (room instanceof JungleDungeonRoomMine) mine++;
            else if (room instanceof JungleDungeonRoomPillar) pillar++;
            else if (room instanceof JungleDungeonRoomPoison) poison++;
            else if (room instanceof JungleDungeonRoomRad) rad++;
            else if (room instanceof JungleDungeonRoomRubble) rubble++;
            else if (room instanceof JungleDungeonRoomSlowness) slowness++;
            else if (room instanceof JungleDungeonRoomSpiders) spiders++;
            else if (room instanceof JungleDungeonRoomSpikes) spikes++;
            else if (room instanceof JungleDungeonRoomWeakness) weakness++;
            else if (room instanceof JungleDungeonRoomWeb) web++;
            else if (room instanceof JungleDungeonRoomZombie) zombie++;
        }
        if (plain != 10 || arrow != 1 || arrowFire != 1 || fire != 1 || magic != 1 || mine != 1 || pillar != 1
                || poison != 1 || rad != 1 || rubble != 1 || slowness != 1 || spiders != 1 || spikes != 1
                || weakness != 1 || web != 1 || zombie != 1) {
            h.fail("Room class counts differ from the original 10 + 15 list"); return;
        }

        JungleDungeon a = new JungleDungeon(5, 5, 25, 25, 700, 6);
        JungleDungeon b = new JungleDungeon(5, 5, 25, 25, 700, 6);
        a.rooms.addAll(singleton.rooms);
        b.rooms.addAll(singleton.rooms);
        a.compose(RandomSource.create(42L));
        b.compose(RandomSource.create(42L));
        int occupied = 0;
        for (int x = 0; x < 25; x++) {
            for (int z = 0; z < 25; z++) {
                if (a.cell(x, z) != b.cell(x, z) || a.door(x, z) != b.door(x, z)) {
                    h.fail("Composition differs between equal seeds at " + x + "," + z); return;
                }
                if (a.cell(x, z) != null) occupied++;
            }
        }
        if (a.cell(12, 12) == null || a.door(12, 12) != DungeonDirection.UNKNOWN
                || a.order().size() != occupied || a.order().get(0)[0] != 12 || a.order().get(0)[1] != 12) {
            h.fail("Composed room order/count mismatch: occupied=" + occupied + " order=" + a.order().size()); return;
        }
        if (occupied < 20) {
            h.fail("Composition produced only " + occupied + " rooms"); return;
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ test 3

    @GameTest(template = "empty", batch = "world2")
    public static void timedGeneratorFifoNestedAndClear(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        TimedGenerator.clear(level);
        List<String> order = new ArrayList<>();
        TimedGenerator.addOp(level, () -> order.add("a"));
        TimedGenerator.addOp(level, () -> {
            order.add("b");
            TimedGenerator.addOp(level, () -> order.add("nested"));
        });
        TimedGenerator.addOp(level, () -> order.add("c"));
        if (TimedGenerator.pending(level) != 3) { h.fail("pending != 3"); return; }
        TimedGenerator.automaton(level, 0);
        if (!order.isEmpty() || TimedGenerator.pending(level) != 3) {
            h.fail("Zero-budget automaton consumed jobs"); return;
        }
        TimedGenerator.automaton(level, 1000);
        if (!order.equals(List.of("a", "b", "c", "nested")) || TimedGenerator.pending(level) != 0) {
            h.fail("Automaton order/count wrong: " + order + " pending=" + TimedGenerator.pending(level)); return;
        }
        TimedGenerator.addOp(level, () -> order.add("d"));
        TimedGenerator.addOp(level, () -> order.add("e"));
        TimedGenerator.drain(level);
        if (!order.equals(List.of("a", "b", "c", "nested", "d", "e")) || TimedGenerator.pending(level) != 0) {
            h.fail("drain did not run queued jobs FIFO"); return;
        }
        TimedGenerator.addOp(level, () -> order.add("stale"));
        TimedGenerator.clear(level);
        if (TimedGenerator.pending(level) != 0) { h.fail("clear left pending jobs"); return; }
        h.succeed();
    }

    // ------------------------------------------------------------------ test 4

    @GameTest(template = "empty", batch = "world2", timeoutTicks = 400)
    public static void jungleDungeonFeatureBuildsThreeFloorsCircleAndMarker(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        TimedGenerator.clear(level);
        int x = 20000;
        int z = 20000;
        BlockPos markerPos = new BlockPos(x, 250, z);
        int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        // Open sky at the marker column gives a predictable WORLD_SURFACE_WG height.
        for (int dy = 0; dy <= 4; dy++) level.setBlock(new BlockPos(x, surfaceY + dy, z), Blocks.AIR.defaultBlockState(), 3);
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
        JungleDungeonFeature.placeMarker(level, x, z);
        for (int f = 0; f < 3; f++) {
            if (!level.getBlockState(new BlockPos(x, y + f, z)).is(DecoRegistration.DECO_TITANIUM.get())) {
                h.fail("Marker deco_titanium missing at height +" + f); return;
            }
        }
        if (!level.getBlockState(new BlockPos(x, y + 3, z)).is(Blocks.REDSTONE_BLOCK)) {
            h.fail("Marker redstone_block missing at height +3"); return;
        }

        if (JungleDungeonFeature.shouldGenerate(RandomSource.create(1L)) && HbmConfig.jungleDungeonSpawn() != 1) {
            // only sanity: the gate still reads the config; exact rolls are checked below
        }
        int oldSpawn = HbmConfig.JUNGLE_DUNGEON_SPAWN.get();
        try {
            HbmConfig.JUNGLE_DUNGEON_SPAWN.set(1);
            if (!JungleDungeonFeature.shouldGenerate(RandomSource.create(7L))) {
                h.fail("jungle dungeon gate did not fire at chance 1"); return;
            }
            HbmConfig.JUNGLE_DUNGEON_SPAWN.set(0);
            if (JungleDungeonFeature.shouldGenerate(RandomSource.create(7L))) {
                h.fail("jungle dungeon gate fired when disabled"); return;
            }
            HbmConfig.JUNGLE_DUNGEON_SPAWN.set(-5);
            if (HbmConfig.jungleDungeonSpawn() != 1000) {
                h.fail("negative jungle spawn should fall back to 1000, got " + HbmConfig.jungleDungeonSpawn()); return;
            }
        } finally {
            HbmConfig.JUNGLE_DUNGEON_SPAWN.set(oldSpawn);
        }
        if (HbmConfig.jungleDungeonSpawn() != 2000) {
            h.fail("default jungle dungeon spawn is " + HbmConfig.jungleDungeonSpawn() + " instead of 2000"); return;
        }

        // generateDungeon must queue the three floors as timed jobs; then rebuild with per-floor
        // snapshots so every floor is verified against its own composition.
        JungleDungeonFeature.generateDungeon(level, x, z, RandomSource.create(1234L));
        if (TimedGenerator.pending(level) == 0) { h.fail("generateDungeon queued no timed jobs"); return; }
        TimedGenerator.clear(level);

        JungleDungeon dungeon = CellularDungeonFactory.jungle();
        int[] floorY = {20, 24, 28};
        boolean[][][] occupied = new boolean[3][25][25];
        for (int f = 0; f < 3; f++) {
            dungeon.generate(level, x, floorY[f], z, level.getRandom());
            for (int dx = 0; dx < 25; dx++) for (int dz = 0; dz < 25; dz++) {
                occupied[f][dx][dz] = dungeon.cell(dx, dz) != null;
            }
        }
        if (TimedGenerator.pending(level) == 0) { h.fail("three dungeon floors queued no timed jobs"); return; }
        TimedGenerator.drain(level);
        if (TimedGenerator.pending(level) != 0) { h.fail("timed generator still has pending jobs"); return; }

        int shiftX = x - dungeon.dimX() * dungeon.width / 2;
        int shiftZ = z - dungeon.dimZ() * dungeon.width / 2;
        Block circle = JungleRegistration.CIRCLE.get();

        for (int f = 0; f < 3; f++) {
            int fy = floorY[f];
            for (int dx = 0; dx < 25; dx++) {
                for (int dz = 0; dz < 25; dz++) {
                    if (!occupied[f][dx][dz]) continue;
                    int ox = shiftX + dx * 4;
                    int oz = shiftZ + dz * 4;
                    for (int ax = 0; ax < 5; ax++) {
                        for (int az = 0; az < 5; az++) {
                            BlockState floor = level.getBlockState(new BlockPos(ox + ax, fy, oz + az));
                            if (!isOneOf(floor, DecoRegistration.BRICK_JUNGLE.get(),
                                    DecoRegistration.BRICK_JUNGLE_CRACKED.get(), DecoRegistration.BRICK_JUNGLE_LAVA.get(),
                                    JungleRegistration.TRAP.get(), JungleRegistration.FRAGILE.get(),
                                    JungleRegistration.CIRCLE.get())) {
                                h.fail("Floor block at " + (ox + ax) + "," + fy + "," + (oz + az) + " is " + floor); return;
                            }
                            // Circle blocks are counted by the bounding-box scan below: the timed
                            // circle jobs read the last composed cell map, so a circle can land in
                            // a cell that this floor's own layout does not occupy.
                        }
                    }
                }
            }
        }
        // All circle jobs read the last composed cell map (the original shared-state quirk).
        int circlesAt20LastLayout = 0;
        for (int dx = 0; dx < 25; dx++) for (int dz = 0; dz < 25; dz++) {
            if (!occupied[2][dx][dz]) continue;
            int ox = shiftX + dx * 4;
            int oz = shiftZ + dz * 4;
            for (int ax = 0; ax < 5; ax++) for (int az = 0; az < 5; az++) {
                if (level.getBlockState(new BlockPos(ox + ax, 20, oz + az)).is(circle)) circlesAt20LastLayout++;
            }
        }
        int circlesAll = 0;
        int span = 25 * 4 + 1;
        for (int fy : floorY) {
            for (int ax = 0; ax < span; ax++) for (int az = 0; az < span; az++) {
                if (level.getBlockState(new BlockPos(shiftX + ax, fy, shiftZ + az)).is(circle)) circlesAll++;
            }
        }
        if (circlesAt20LastLayout != 1 || circlesAll < 1 || circlesAll > 3) {
            h.fail("Circle count wrong: floor20LastLayout=" + circlesAt20LastLayout + " all=" + circlesAll); return;
        }

        // The centre room of the last composed floor (floor 28) is fully deterministic in shape.
        int cx = x - dungeon.dimX() * dungeon.width / 2 + 12 * 4;
        int cz = z - dungeon.dimZ() * dungeon.width / 2 + 12 * 4;
        int cy = 28;
        for (int ax = 0; ax < 5; ax++) {
            for (int az = 0; az < 5; az++) {
                BlockState ceiling = level.getBlockState(new BlockPos(cx + ax, cy + 4, cz + az));
                if (!isOneOf(ceiling, DecoRegistration.BRICK_JUNGLE.get(),
                        DecoRegistration.BRICK_JUNGLE_CRACKED.get(), JungleRegistration.TRAP.get())) {
                    h.fail("Centre room ceiling block " + ceiling + " at " + ax + "," + az); return;
                }
                boolean border = ax == 0 || ax == 4 || az == 0 || az == 4;
                for (int ay = 1; ay <= 3 && border; ay++) {
                    BlockState wall = level.getBlockState(new BlockPos(cx + ax, cy + ay, cz + az));
                    if (!isOneOf(wall, DecoRegistration.BRICK_JUNGLE.get(),
                            DecoRegistration.BRICK_JUNGLE_CRACKED.get(), JungleRegistration.GLYPH.get(),
                            JungleRegistration.TRAP.get(), Blocks.AIR)) {
                        h.fail("Centre room wall block " + wall + " at " + ax + "," + ay + "," + az); return;
                    }
                }
            }
        }
        for (int ax = 1; ax <= 3; ax++) {
            for (int az = 1; az <= 3; az++) {
                for (int ay = 1; ay <= 3; ay++) {
                    BlockState inner = level.getBlockState(new BlockPos(cx + ax, cy + ay, cz + az));
                    if (!(inner.isAir() || inner.is(CrateRegistration.JUNGLE.get()))) {
                        h.fail("Centre room interior block " + inner + " at " + ax + "," + ay + "," + az); return;
                    }
                }
            }
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ test 5

    @GameTest(template = "empty", batch = "world2", timeoutTicks = 200)
    public static void jungleDungeonRoomsPlaceExactTrapPatterns(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        TimedGenerator.clear(level);
        JungleDungeon palette = new JungleDungeon(5, 5, 25, 25, 700, 6);
        palette.floor.clear();
        palette.ceiling.clear();
        palette.wall.clear();
        palette.floor.add(JungleBlocks.brick());
        palette.ceiling.add(JungleBlocks.brick());
        palette.wall.add(JungleBlocks.brick());

        int baseX = 2;
        int baseZ = 2;
        int baseY = 200;
        int index = 0;

        // 0 Arrow (wall, 12 traps, double-delayed)
        assertTrapRoom(h, level, palette, new JungleDungeonRoomArrow(palette), baseX, baseY + index++ * 6, baseZ,
                true, 2, 12, new int[][]{{2, 1, 0}, {2, 3, 0}, {2, 1, 4}, {2, 3, 4}, {0, 1, 2}, {4, 3, 2}});
        // 1 ArrowFire (wall, 4 traps at y+2)
        assertTrapRoom(h, level, palette, new JungleDungeonRoomArrowFire(palette), baseX, baseY + index++ * 6, baseZ,
                true, 6, 4, new int[][]{{2, 2, 0}, {2, 2, 4}, {0, 2, 2}, {4, 2, 2}});
        // 2 Fire (floor, 8 traps around centre)
        assertTrapRoom(h, level, palette, new JungleDungeonRoomFire(palette), baseX, baseY + index++ * 6, baseZ,
                false, 1, 8, null);
        // 3 Magic (one random floor trap)
        assertTrapRoom(h, level, palette, new JungleDungeonRoomMagic(palette), baseX, baseY + index++ * 6, baseZ,
                false, 9, 1, null);
        // 4 Mine (random attempts on 9 inner floor cells)
        assertTrapRoomRandom(h, level, palette, new JungleDungeonRoomMine(palette), baseX, baseY + index++ * 6, baseZ,
                4, 3, 9, true);
        // 5 Pillar (ceiling ring, 8 traps)
        assertTrapRoom(h, level, palette, new JungleDungeonRoomPillar(palette), baseX, baseY + index++ * 6, baseZ,
                false, 7, 8, null);
        // 6 Poison (wall, 12 traps at y+2, double-delayed)
        assertTrapRoom(h, level, palette, new JungleDungeonRoomPoison(palette), baseX, baseY + index++ * 6, baseZ,
                true, 12, 12, new int[][]{{0, 2, 1}, {4, 2, 3}, {1, 2, 0}, {3, 2, 4}});
        // 7 Rad (one random floor trap)
        assertTrapRoom(h, level, palette, new JungleDungeonRoomRad(palette), baseX, baseY + index++ * 6, baseZ,
                false, 8, 1, null);
        // 8 Rubble (ceiling centre, 1 trap)
        assertTrapRoom(h, level, palette, new JungleDungeonRoomRubble(palette), baseX, baseY + index++ * 6, baseZ,
                false, 0, 1, new int[][]{{2, 4, 2}});
        // 9 Slowness (random 1/2 on 9 inner floor cells)
        assertTrapRoomRandom(h, level, palette, new JungleDungeonRoomSlowness(palette), baseX, baseY + index++ * 6, baseZ,
                10, 4, 9, true);
        // 10 Spiders (ceiling centre, 1 trap)
        assertTrapRoom(h, level, palette, new JungleDungeonRoomSpiders(palette), baseX, baseY + index++ * 6, baseZ,
                false, 14, 1, new int[][]{{2, 4, 2}});
        // 11 Spikes (floor centre, 1 trap)
        assertTrapRoom(h, level, palette, new JungleDungeonRoomSpikes(palette), baseX, baseY + index++ * 6, baseZ,
                false, 3, 1, new int[][]{{2, 0, 2}});
        // 12 Weakness (random 1/2 on 9 inner floor cells)
        assertTrapRoomRandom(h, level, palette, new JungleDungeonRoomWeakness(palette), baseX, baseY + index++ * 6, baseZ,
                11, 4, 9, true);
        // 13 Web (random 1/3 on 9 inner floor cells)
        assertTrapRoomRandom(h, level, palette, new JungleDungeonRoomWeb(palette), baseX, baseY + index++ * 6, baseZ,
                5, 3, 9, true);
        // 14 Zombie (floor centre, 1 trap)
        assertTrapRoom(h, level, palette, new JungleDungeonRoomZombie(palette), baseX, baseY + index++ * 6, baseZ,
                false, 13, 1, new int[][]{{2, 0, 2}});
        h.succeed();
    }

    private static void assertTrapRoom(GameTestHelper h, ServerLevel level, JungleDungeon palette,
                                       JungleDungeonRoom room, int x, int y, int z, boolean walls,
                                       int expectedTrapMeta, int expectedCount, int[][] mustContain) {
        TimedGenerator.clear(level);
        if (walls) room.generate(level, x, y, z, DungeonDirection.UNKNOWN);
        else room.generateMain(level, x, y, z);
        TimedGenerator.drain(level);
        int count = 0;
        List<BlockPos> traps = new ArrayList<>();
        for (int dx = 0; dx < 5; dx++) {
            for (int dy = 0; dy < 5; dy++) {
                for (int dz = 0; dz < 5; dz++) {
                    BlockPos pos = new BlockPos(x + dx, y + dy, z + dz);
                    BlockState state = level.getBlockState(pos);
                    if (state.is(JungleRegistration.TRAP.get())) {
                        int meta = trapMeta(state);
                        if (meta != expectedTrapMeta) {
                            h.fail("Room " + room.getClass().getSimpleName() + " placed trap meta " + meta
                                    + " expected " + expectedTrapMeta); return;
                        }
                        count++;
                        traps.add(pos);
                    }
                }
            }
        }
        if (count != expectedCount) {
            h.fail("Room " + room.getClass().getSimpleName() + " placed " + count + " traps expected " + expectedCount);
            return;
        }
        if (mustContain != null) {
            for (int[] offset : mustContain) {
                if (!traps.contains(new BlockPos(x + offset[0], y + offset[1], z + offset[2]))) {
                    h.fail("Room " + room.getClass().getSimpleName() + " missed trap at " + offset[0] + "," + offset[1] + "," + offset[2]);
                    return;
                }
            }
        }
        if (room instanceof JungleDungeonRoomFire || room instanceof JungleDungeonRoomPillar) {
            for (int dx = 1; dx <= 3; dx++) {
                for (int dz = 1; dz <= 3; dz++) {
                    if (dx == 2 && dz == 2) continue;
                    int dy = room instanceof JungleDungeonRoomFire ? 0 : 4;
                    if (!traps.contains(new BlockPos(x + dx, y + dy, z + dz))) {
                        h.fail("Room ring trap missing at " + dx + "," + dy + "," + dz); return;
                    }
                }
            }
        }
        if (room instanceof JungleDungeonRoomMagic || room instanceof JungleDungeonRoomRad) {
            BlockPos pos = traps.get(0);
            int dx = pos.getX() - x;
            int dz = pos.getZ() - z;
            if (pos.getY() != y || dx < 1 || dx > 3 || dz < 1 || dz > 3) {
                h.fail("Random trap placed outside the original 3x3 floor"); return;
            }
        }
    }

    private static void assertTrapRoomRandom(GameTestHelper h, ServerLevel level, JungleDungeon palette,
                                             JungleDungeonRoom room, int x, int y, int z, int expectedMeta,
                                             int allowedPerCell, int cells, boolean innerFloor) {
        TimedGenerator.clear(level);
        room.generateMain(level, x, y, z);
        TimedGenerator.drain(level);
        int count = 0;
        for (int dx = 0; dx < 5; dx++) {
            for (int dy = 0; dy < 5; dy++) {
                for (int dz = 0; dz < 5; dz++) {
                    BlockState state = level.getBlockState(new BlockPos(x + dx, y + dy, z + dz));
                    if (!state.is(JungleRegistration.TRAP.get())) continue;
                    int meta = trapMeta(state);
                    if (meta != expectedMeta) {
                        h.fail("Random room " + room.getClass().getSimpleName() + " trap meta " + meta); return;
                    }
                    if (dy != 0 || dx < 1 || dx > 3 || dz < 1 || dz > 3) {
                        h.fail("Random room " + room.getClass().getSimpleName() + " trap outside inner floor"); return;
                    }
                    count++;
                }
            }
        }
        if (count > cells) {
            h.fail("Random room " + room.getClass().getSimpleName() + " placed " + count + " traps > " + cells); return;
        }
    }

    // ------------------------------------------------------------------ test 6

    @GameTest(template = "empty", batch = "world2")
    public static void hiveNestPoolAndDeterministicLootBranches(GameTestHelper h) {
        List<LootPool.Entry> pool = LootPool.definition(LootPoolsPile.POOL_PILE_HIVE);
        if (pool.size() != 23) { h.fail("Hive pool has " + pool.size() + " entries instead of 23"); return; }
        int total = 0;
        for (LootPool.Entry e : pool) total += e.weight();
        if (total != 197) { h.fail("Hive pool total weight is " + total + " instead of 197"); return; }
        LootPool.Entry first = pool.get(0);
        LootPool.Entry last = pool.get(22);
        if (!"minecraft:iron_ingot".equals(first.itemId()) || first.min() != 1 || first.max() != 3 || first.weight() != 10
                || !"minecraft:experience_bottle".equals(last.itemId()) || last.min() != 1 || last.max() != 3
                || last.weight() != 5) {
            h.fail("Hive pool endpoints do not match the original"); return;
        }
        if (!"hbm:ammo_g40_he".equals(pool.get(15).itemId()) || pool.get(15).weight() != 2
                || !"hbm:bottle_nuka".equals(pool.get(16).itemId()) || pool.get(16).min() != 1 || pool.get(16).max() != 2
                || !"hbm:bottle_quantum".equals(pool.get(17).itemId()) || pool.get(17).weight() != 1) {
            h.fail("Hive pool unresolved/consumable rows do not match the original"); return;
        }
        Set<String> resolvable = new LinkedHashSet<>();
        for (LootPool.Entry e : pool) {
            ItemStack template = e.custom() != null ? e.custom().get() : null;
            if (template != null && !template.isEmpty()) {
                resolvable.add(BuiltInRegistries.ITEM.getKey(template.getItem()).toString());
                continue;
            }
            if (e.itemId() != null) {
                Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(e.itemId()));
                if (item != null && item != Items.AIR) resolvable.add(e.itemId());
            }
        }
        if (resolvable.size() < 20) { h.fail("Hive pool resolved only " + resolvable.size() + " entries"); return; }

        ServerLevel level = h.getLevel();
        Block base = com.hbm.port.entity.glyphid.Glyphid2Registration.GLYPHID_BASE.get();
        Block spawner = com.hbm.port.entity.glyphid.Glyphid2Registration.GLYPHID_SPAWNER.get();
        Block lootBlock = LaddersRegistration.LOOT.get();

        // Loot branch: roll 1 = bones, roll 2 = hive loot; both use deco_loot piles (roll 2 needs loot=true).
        for (int roll : new int[]{1, 2}) {
            BlockPos center = new BlockPos(24, 250, 24);
            clearHiveVolume(level, center);
            com.hbm.port.block.glyphid.GlyphidHive.generateSmall(level, center.getX(), center.getY(), center.getZ(),
                    new FixedRandom(roll, 11L + roll), false, true);
            int baseCount = 0, spawnerCount = 0, skullCount = 0, pileCount = 0, airCount = 0;
            for (int i = 0; i < 11; i++) {
                for (int j = 0; j < 5; j++) {
                    for (int k = 0; k < 11; k++) {
                        BlockPos pos = center.offset(i - 5, j - 2, k - 5);
                        BlockState state = level.getBlockState(pos);
                        if (state.is(base)) baseCount++;
                        else if (state.is(spawner)) spawnerCount++;
                        else if (state.is(Blocks.SKELETON_SKULL)) skullCount++;
                        else if (state.is(lootBlock)) {
                            pileCount++;
                            if (!(level.getBlockEntity(pos) instanceof LootPile pile)) {
                                h.fail("deco_loot has no LootPile at " + pos); return;
                            }
                            if (pile.items().size() < 3 || pile.items().size() > 5) {
                                h.fail("Nest pile has " + pile.items().size() + " stacks, expected 3-5"); return;
                            }
                            for (LootPile.Entry entry : pile.items()) {
                                String itemId = BuiltInRegistries.ITEM.getKey(entry.stack().getItem()).toString();
                                if (roll == 1 && !Set.of("minecraft:bone", "minecraft:rotten_flesh", "hbm:biomass").contains(itemId)) {
                                    h.fail("Bones pile contains " + itemId); return;
                                }
                                if (roll == 2 && !resolvable.contains(itemId)) {
                                    h.fail("Hive pile contains " + itemId + " outside POOL_PILE_HIVE"); return;
                                }
                            }
                        } else if (state.isAir()) airCount++;
                        else { h.fail("Unexpected hive block " + state + " at " + pos); return; }
                    }
                }
            }
            if (baseCount != 220 || spawnerCount != 0 || skullCount != 0 || pileCount != 9 || airCount != 376) {
                h.fail("Roll " + roll + " hive counts " + baseCount + "/" + spawnerCount + "/" + skullCount + "/"
                        + pileCount + "/" + airCount); return;
            }
        }
        // Skull branch: roll 0 turns every case-3 nest cell into a skeleton skull.
        BlockPos skullCenter = new BlockPos(24, 240, 24);
        clearHiveVolume(level, skullCenter);
        com.hbm.port.block.glyphid.GlyphidHive.generateSmall(level, skullCenter.getX(), skullCenter.getY(), skullCenter.getZ(),
                new FixedRandom(0, 21L), false, true);
        int skulls = 0, spawners = 0, bases = 0;
        for (int i = 0; i < 11; i++) for (int j = 0; j < 5; j++) for (int k = 0; k < 11; k++) {
            BlockState state = level.getBlockState(skullCenter.offset(i - 5, j - 2, k - 5));
            if (state.is(Blocks.SKELETON_SKULL)) skulls++;
            else if (state.is(spawner)) spawners++;
            else if (state.is(base)) bases++;
        }
        if (bases != 199 || spawners != 21 || skulls != 9) {
            h.fail("Roll 0 hive counts " + bases + "/" + spawners + "/" + skulls); return;
        }
        // loot=false: roll 2 falls back to the hive wall, exactly like the original.
        BlockPos noLootCenter = new BlockPos(24, 230, 24);
        clearHiveVolume(level, noLootCenter);
        com.hbm.port.block.glyphid.GlyphidHive.generateSmall(level, noLootCenter.getX(), noLootCenter.getY(), noLootCenter.getZ(),
                new FixedRandom(2, 31L), false, false);
        int wall = 0, piles = 0;
        for (int i = 0; i < 11; i++) for (int j = 0; j < 5; j++) for (int k = 0; k < 11; k++) {
            BlockState state = level.getBlockState(noLootCenter.offset(i - 5, j - 2, k - 5));
            if (state.is(base)) wall++;
            else if (state.is(lootBlock)) piles++;
        }
        if (wall != 229 || piles != 0) {
            h.fail("loot=false hive wall count " + wall + " piles " + piles); return;
        }
        h.succeed();
    }

    private static void clearHiveVolume(ServerLevel level, BlockPos center) {
        for (int dx = -6; dx <= 6; dx++) for (int dy = -3; dy <= 3; dy++) for (int dz = -6; dz <= 6; dz++) {
            level.setBlock(new BlockPos(center.getX() + dx, center.getY() + dy, center.getZ() + dz),
                    Blocks.AIR.defaultBlockState(), 2);
        }
    }

    // ------------------------------------------------------------------ test 7

    @GameTest(template = "empty", batch = "world2", timeoutTicks = 200)
    public static void plantWorldgenBiomesAndLegacyFlowerPlacement(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        var configuredRegistry = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var placedRegistry = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        int[] chances = {16, 8, 8, 64, 4, 8};
        Block[] expectedBlocks = {
                PlantsRegistration.block("plant_flower"), PlantsRegistration.block("plant_flower_nightshade"),
                PlantsRegistration.block("plant_flower_tobacco"), PlantsRegistration.block("plant_flower_weed"),
                PlantsRegistration.block("plant_reeds"), PlantsRegistration.block("plant_reeds")
        };
        ResourceLocation[] configuredFor = {
                id("legacy_foxglove"), id("legacy_nightshade"), id("legacy_tobacco"),
                id("legacy_weed"), id("legacy_reeds"), id("legacy_reeds")
        };
        for (int i = 0; i < PLANT_FEATURES.length; i++) {
            ConfiguredFeature<?, ?> configured = configuredRegistry.get(configuredFor[i]);
            PlacedFeature placed = placedRegistry.get(PLANT_FEATURES[i]);
            if (configured == null || placed == null || placed.feature().value() != configured) {
                h.fail("Plant feature " + PLANT_FEATURES[i] + " is not registered/paired"); return;
            }
            if (configured.feature() != World2Registration.LEGACY_FLOWERS_FEATURE
                    || !(configured.config() instanceof LegacyFlowerConfiguration cfg)
                    || cfg.state() != expectedBlocks[i]) {
                h.fail("Plant feature " + PLANT_FEATURES[i] + " has the wrong type/config block"); return;
            }
            List<PlacementModifier> mods = placed.placement();
            if (mods.size() != 5 || !(mods.get(0) instanceof RarityFilter rarity)
                    || !(mods.get(1) instanceof InSquarePlacement)
                    || !(mods.get(2) instanceof RandomOffsetPlacement)
                    || !(mods.get(3) instanceof HeightmapPlacement)
                    || !(mods.get(4) instanceof BiomeFilter)) {
                h.fail("Plant feature " + PLANT_FEATURES[i] + " placement list differs"); return;
            }
            JsonElement rarityJson = RarityFilter.CODEC.encodeStart(JsonOps.INSTANCE, rarity).result().orElseThrow();
            if (!rarityJson.toString().contains("\"chance\":" + chances[i])) {
                h.fail("Plant feature " + PLANT_FEATURES[i] + " chance JSON is " + rarityJson + " expected " + chances[i]);
                return;
            }
        }
        // Weed is the 1/64 any-overworld feature; foxglove 1/16, nightshade/tobacco 1/8, reeds 1/4 and 1/8.
        checkBiomeFeature(h, level, "forest", "legacy_foxglove", GenerationStep.Decoration.VEGETAL_DECORATION);
        checkBiomeFeature(h, level, "birch_forest", "legacy_foxglove", GenerationStep.Decoration.VEGETAL_DECORATION);
        checkBiomeFeature(h, level, "dark_forest", "legacy_foxglove", GenerationStep.Decoration.VEGETAL_DECORATION);
        checkBiomeFeature(h, level, "dark_forest", "legacy_nightshade", GenerationStep.Decoration.VEGETAL_DECORATION);
        checkBiomeFeature(h, level, "jungle", "legacy_tobacco", GenerationStep.Decoration.VEGETAL_DECORATION);
        checkBiomeFeature(h, level, "sparse_jungle", "legacy_tobacco", GenerationStep.Decoration.VEGETAL_DECORATION);
        checkBiomeFeature(h, level, "plains", "legacy_weed", GenerationStep.Decoration.VEGETAL_DECORATION);
        checkBiomeFeature(h, level, "river", "legacy_reeds_river", GenerationStep.Decoration.VEGETAL_DECORATION);
        checkBiomeFeature(h, level, "beach", "legacy_reeds_beach", GenerationStep.Decoration.VEGETAL_DECORATION);
        checkBiomeFeature(h, level, "snowy_beach", "legacy_reeds_beach", GenerationStep.Decoration.VEGETAL_DECORATION);
        checkBiomeFeature(h, level, "jungle", "jungle_dungeon", GenerationStep.Decoration.SURFACE_STRUCTURES);
        checkBiomeFeature(h, level, "sparse_jungle", "jungle_dungeon", GenerationStep.Decoration.SURFACE_STRUCTURES);
        if (hasBiomeFeature(level, "plains", "jungle_dungeon", GenerationStep.Decoration.SURFACE_STRUCTURES)) {
            h.fail("jungle_dungeon was added to plains"); return;
        }
        if (hasBiomeFeature(level, "plains", "legacy_foxglove", GenerationStep.Decoration.VEGETAL_DECORATION)) {
            h.fail("foxglove leaked into plains"); return;
        }

        // Place a 16x16 grass platform at y=200 in chunk (1,0); all 64 flower attempts stay inside it.
        int bx = 16;
        int bz = 0;
        int py = 200;
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) {
            level.setBlock(new BlockPos(x, py - 1, z), Blocks.STONE.defaultBlockState(), 2);
            level.setBlock(new BlockPos(x, py, z), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            for (int dy = 1; dy <= 4; dy++) level.setBlock(new BlockPos(x, py + dy, z), Blocks.AIR.defaultBlockState(), 2);
        }
        BlockState weed = PlantsRegistration.block("plant_flower_weed").defaultBlockState();
        LegacyFlowerFeature.placePlant(level, bx + 8, py + 1, bz + 8, weed, RandomSource.create(42L));
        int placed = 0;
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) for (int dy = 1; dy <= 4; dy++) {
            BlockPos pos = new BlockPos(x, py + dy, z);
            BlockState state = level.getBlockState(pos);
            if (!state.isAir()) {
                if (state.getBlock() != weed.getBlock()) { h.fail("Legacy flower placed non-weed block " + state + " at " + pos); return; }
                if (!level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)) {
                    h.fail("Legacy flower placed without grass below at " + pos); return;
                }
                placed++;
            }
        }
        if (placed == 0) { h.fail("Legacy flower feature placed nothing on a 16x16 grass platform"); return; }

        // The 1.7.10 random-reeds quirk: grass is required by the generator, water by BlockReeds, so nothing places.
        BlockState reeds = PlantsRegistration.block("plant_reeds").defaultBlockState();
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) for (int dy = 1; dy <= 4; dy++) {
            level.setBlock(new BlockPos(x, py + dy, z), Blocks.AIR.defaultBlockState(), 2);
        }
        LegacyFlowerFeature.placePlant(level, bx + 8, py + 1, bz + 8, reeds, RandomSource.create(42L));
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) for (int dy = 1; dy <= 4; dy++) {
            if (!level.getBlockState(new BlockPos(x, py + dy, z)).isAir()) {
                h.fail("Legacy reeds feature placed a block on grass, unlike the original"); return;
            }
        }
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) {
            level.setBlock(new BlockPos(x, py, z), Blocks.WATER.defaultBlockState(), 2);
        }
        LegacyFlowerFeature.placePlant(level, bx + 8, py + 1, bz + 8, reeds, RandomSource.create(42L));
        for (int x = bx; x < bx + 16; x++) for (int z = bz; z < bz + 16; z++) for (int dy = 1; dy <= 4; dy++) {
            if (!level.getBlockState(new BlockPos(x, py + dy, z)).isAir()) {
                h.fail("Legacy reeds feature placed a block over water, unlike the original grass-only check"); return;
            }
        }
        h.succeed();
    }

    private static boolean hasBiomeFeature(ServerLevel level, String biome, String feature, GenerationStep.Decoration step) {
        Biome b = level.registryAccess().registryOrThrow(Registries.BIOME).get(new ResourceLocation("minecraft", biome));
        if (b == null) return false;
        ResourceLocation featureId = id(feature);
        var all = b.getGenerationSettings().features();
        if (step.ordinal() >= all.size()) return false;
        HolderSet<PlacedFeature> set = all.get(step.ordinal());
        for (Holder<PlacedFeature> holder : set) {
            Optional<ResourceKey<PlacedFeature>> key = holder.unwrapKey();
            if (key.isPresent() && key.get().location().equals(featureId)) return true;
        }
        return false;
    }

    private static void checkBiomeFeature(GameTestHelper h, ServerLevel level, String biome, String feature,
                                          GenerationStep.Decoration step) {
        if (!hasBiomeFeature(level, biome, feature, step)) {
            h.fail("Biome " + biome + " is missing feature " + feature + " at " + step);
        }
    }

    // ------------------------------------------------------------------ test 8

    @GameTest(template = "empty", batch = "world2", timeoutTicks = 200)
    public static void plantsRecipesBobmazonOffersAndWiajScenes(GameTestHelper h) {
        for (String id : PLANT_IDS) {
            Block block = BuiltInRegistries.BLOCK.get(id(id));
            if (block == Blocks.AIR) { h.fail("Missing plant block " + id); return; }
        }
        for (String id : PLANT_ITEMS) {
            if (BuiltInRegistries.ITEM.get(id(id)) == Items.AIR) { h.fail("Missing plant item " + id); return; }
        }
        String[] recipes = {
                "plants2_string", "plants2_biomass", "plants2_powder_poison", "plants2_syringe_metal_stimpak",
                "plants2_pill_herbal", "plants2_plant_item_rope", "plants2_hemp_rope", "plants2_glowing_stew",
                "plants2_lead", "plants2_saddle", "plants2_tobacco", "cigarette", "rail_wood",
                "liquefactor/plant_flower_weed", "liquefactor/plant_flower_cd0", "crystallizer/mustardwillow_to_cadmium"
        };
        for (String name : recipes) {
            if (h.getLevel().getRecipeManager().byKey(id(name)).isEmpty()) {
                h.fail("Missing plant recipe " + name); return;
            }
        }
        var cigarette = h.getLevel().getRecipeManager().byKey(id("cigarette")).orElseThrow();
        var rail = h.getLevel().getRecipeManager().byKey(id("rail_wood")).orElseThrow();
        ItemStack cigOut = cigarette.getResultItem(h.getLevel().registryAccess());
        ItemStack railOut = rail.getResultItem(h.getLevel().registryAccess());
        if (!cigOut.is(BuiltInRegistries.ITEM.get(id("cigarette"))) || cigOut.getCount() != 16
                || !railOut.is(BuiltInRegistries.ITEM.get(id("rail_wood"))) || railOut.getCount() != 16) {
            h.fail("cigarette/rail_wood recipe outputs are not 16x"); return;
        }

        // Bobmazon: all 34 standard and 55 special offers are present, none skipped, plants at 10..15.
        if (BobmazonOffers.STANDARD.size() != 34 || BobmazonOffers.SPECIAL.size() != 55
                || !BobmazonOffers.STANDARD_SKIPPED.isEmpty() || !BobmazonOffers.SPECIAL_SKIPPED.isEmpty()
                || BobmazonOffers.pageCount(BobmazonOffers.CatalogKind.STANDARD) != 11
                || BobmazonOffers.pageCount(BobmazonOffers.CatalogKind.SPECIAL) != 18) {
            h.fail("Bobmazon catalog counts changed"); return;
        }
        Object[][] plantOffers = {
                {"minecraft:jungle_sapling", 1, BobmazonOffers.Requirement.STEEL, 12, 9, 10},
                {"hbm:plant_flower", 1, BobmazonOffers.Requirement.STEEL, 16, 5, 11},
                {"hbm:plant_flower_tobacco", 1, BobmazonOffers.Requirement.STEEL, 16, 9, 12},
                {"hbm:plant_flower_nightshade", 1, BobmazonOffers.Requirement.STEEL, 16, 3, 13},
                {"hbm:plant_flower_weed", 1, BobmazonOffers.Requirement.STEEL, 4, 10, 14},
                {"hbm:plant_flower_cd0", 1, BobmazonOffers.Requirement.NUCLEAR, 64, 8, 15}
        };
        for (Object[] expected : plantOffers) {
            int idx = (Integer) expected[5];
            BobmazonOffers.Offer offer = BobmazonOffers.STANDARD.get(idx);
            if (!offer.itemId().equals(expected[0]) || offer.count() != (Integer) expected[1]
                    || offer.requirement() != expected[2] || offer.cost() != (Integer) expected[3]
                    || offer.rating() != (Integer) expected[4] || offer.sourceIndex() != idx
                    || offer.item() == Items.AIR) {
                h.fail("Bobmazon plant offer at source " + idx + " differs from the original: " + offer); return;
            }
            ItemStack stack = offer.stack();
            Item expectedItem = BuiltInRegistries.ITEM.get(new ResourceLocation(offer.itemId()));
            if (!stack.is(expectedItem) || stack.getCount() != offer.count()) {
                h.fail("Bobmazon offer stack at " + idx + " is wrong"); return;
            }
        }

        // WIAJ canning scenes: all ten Jars entries in original order, willow script exact.
        Jars.initJars();
        List<String> expectedJarKeys = List.of(
                "hbm:heater_firebox", "hbm:machine_stirling", "hbm:machine_stirling_steel",
                "hbm:machine_gascent", "hbm:machine_fel", "hbm:machine_silex", "hbm:foundry_channel",
                "hbm:machine_crucible", "hbm:plant_item_mustardwillow", "hbm:plant_flower_cd0");
        List<String> actualJarKeys = new ArrayList<>();
        for (ResourceLocation key : Jars.canneries().keySet()) actualJarKeys.add(key.toString());
        if (!actualJarKeys.equals(expectedJarKeys)) {
            h.fail("Jars key order/content is " + actualJarKeys); return;
        }
        for (ResourceLocation key : Jars.canneries().keySet()) {
            if (!ForgeRegistries.ITEMS.containsKey(key)) {
                h.fail("Jars key is not a registered port item: " + key); return;
            }
        }
        CanneryBase willow = Jars.getCannery(new ItemStack(BuiltInRegistries.ITEM.get(id("plant_item_mustardwillow"))));
        if (willow == null || !"cannery.willow".equals(willow.getName())
                || !willow.getIcon().is(BuiltInRegistries.ITEM.get(id("plant_item_mustardwillow")))) {
            h.fail("Jars did not map plant_item_mustardwillow to CanneryWillow"); return;
        }
        if (Jars.getCannery(new ItemStack(PlantsRegistration.block("plant_flower_cd0").asItem()))
                != Jars.getCannery(id("plant_flower_cd0"))) {
            h.fail("plant_flower_cd0 stack lookup failed"); return;
        }

        JarScript script = willow.createScript();
        WorldInAJar world = script.world;
        if (world.sizeX != 5 || world.sizeY != 5 || world.sizeZ != 5
                || script.scenes.size() != 2 || script.scenes.get(0).actions.size() != 100
                || script.scenes.get(1).actions.size() != 15) {
            h.fail("Willow script world/scene/action counts differ: " + script.scenes.size() + "/"
                    + script.scenes.get(0).actions.size() + "/" + script.scenes.get(1).actions.size()); return;
        }
        List<String> panelKeys = new ArrayList<>();
        List<PanelActor> panels = new ArrayList<>();
        for (JarScene scene : script.scenes) {
            for (WiajActions.IJarAction action : scene.actions) {
                if (action instanceof WiajActions.CreateActor create && create.actor() instanceof PanelActor panel) {
                    panels.add(panel);
                    panelKeys.addAll(panel.textKeys());
                }
            }
        }
        List<String> willowKeys = new ArrayList<>();
        for (String key : panelKeys) if (key.startsWith("cannery.willow.")) willowKeys.add(key);
        List<String> expectedWillowKeys = new ArrayList<>();
        for (int i = 0; i <= 9; i++) expectedWillowKeys.add("cannery.willow." + i);
        if (!willowKeys.equals(expectedWillowKeys)) {
            h.fail("Willow panel key order is " + willowKeys); return;
        }
        if (panels.size() != 11) { h.fail("Willow has " + panels.size() + " panels instead of 11"); return; }
        PanelActor first = panels.get(0);
        PanelActor last = panels.get(10);
        if (first.x() != 0 || first.y() != -15 || first.autowrap() != 150
                || first.orientation() != PanelActor.Orientation.BOTTOM
                || first.colorBrighter() != CanneryBase.colorCopper[0]
                || first.colorFrame() != CanneryBase.colorCopper[1]
                || first.colorDarker() != CanneryBase.colorCopper[2]
                || first.colorBg() != CanneryBase.colorCopper[3]) {
            h.fail("Willow first panel geometry/colors differ"); return;
        }
        if (last.x() != 0 || last.y() != -15 || last.autowrap() != 150
                || last.orientation() != PanelActor.Orientation.BOTTOM) {
            h.fail("Willow last panel geometry differs"); return;
        }
        PanelActor formula = panels.get(8);
        if (formula.x() != 10 || formula.y() != -25 || formula.autowrap() != 0
                || formula.orientation() != PanelActor.Orientation.LEFT) {
            h.fail("Willow formula panel geometry differs"); return;
        }
        Object[] formulaLine = formula.lines().get(0);
        if (!"=".equals(formulaLine[0]) || !"x1 + ".equals(formulaLine[2]) || !"x3-6".equals(formulaLine[4])
                || !(formulaLine[1] instanceof ItemStack s1) || !s1.is(PlantsRegistration.block("plant_flower_cd0").asItem())
                || !(formulaLine[3] instanceof ItemStack s3) || !s3.is(BuiltInRegistries.ITEM.get(id("plant_item_mustardwillow")))) {
            h.fail("Willow formula panel line differs from the original"); return;
        }

        // The exact willow block-state progression in scene0: CD0 -> CD1 -> tall CD2 -> CD3 -> CD4.
        List<BlockState> scene0States = new ArrayList<>();
        for (WiajActions.IJarAction action : script.scenes.get(0).actions) {
            if (action instanceof WiajActions.SetBlock set) scene0States.add(set.state());
        }
        BlockState cd0 = PlantsRegistration.block("plant_flower_cd0").defaultBlockState();
        BlockState cd1 = PlantsRegistration.block("plant_flower_cd1").defaultBlockState();
        BlockState cd2Lower = WiajRefs.block("hbm:plant_tall_cd2", 0);
        BlockState cd2Upper = WiajRefs.block("hbm:plant_tall_cd2", 1);
        BlockState cd3Lower = WiajRefs.block("hbm:plant_tall_cd3", 0);
        BlockState cd3Upper = WiajRefs.block("hbm:plant_tall_cd3", 1);
        BlockState cd4Lower = WiajRefs.block("hbm:plant_tall_cd4", 0);
        BlockState cd4Upper = WiajRefs.block("hbm:plant_tall_cd4", 1);
        if (!scene0States.contains(cd0) || !scene0States.contains(cd1)
                || !scene0States.contains(cd2Lower) || !scene0States.contains(cd2Upper)
                || !scene0States.contains(cd3Lower) || !scene0States.contains(cd3Upper)
                || !scene0States.contains(cd4Lower) || !scene0States.contains(cd4Upper)
                || !scene0States.contains(DecoRegistration.DIRT_OILY.get().defaultBlockState())
                || !scene0States.contains(Blocks.GRASS_BLOCK.defaultBlockState())
                || !scene0States.contains(Blocks.DIRT.defaultBlockState())
                || !scene0States.contains(Blocks.WATER.defaultBlockState())
                || !scene0States.contains(Blocks.AIR.defaultBlockState())) {
            h.fail("Willow scene0 is missing one of the original block states"); return;
        }
        if (cd2Lower.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF)
                != net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER
                || cd2Upper.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF)
                != net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER) {
            h.fail("Willow tall plant halves are not lower/upper"); return;
        }

        // Drive every canning scene through the headless tick loop to completion.
        boolean oldFreeRun = JarScript.freeRun;
        try {
            JarScript.freeRun = true;
            for (Map.Entry<ResourceLocation, CanneryBase> entry : Jars.canneries().entrySet()) {
                JarScript s = entry.getValue().createScript();
                if (s.scenes.isEmpty()) { h.fail("Empty script for " + entry.getKey()); return; }
                s.reset();
                int guard = 0;
                while (s.currentScene != null && guard++ < 100_000) s.run();
                if (s.currentScene != null || s.sceneNumber != s.scenes.size()) {
                    h.fail("Scene script did not finish for " + entry.getKey()); return;
                }
            }
            script.reset();
            int guard = 0;
            while (script.currentScene != null && guard++ < 100_000) script.run();
            if (script.currentScene != null || script.sceneNumber != 2 || !script.actors.isEmpty()) {
                h.fail("Willow script did not finish cleanly"); return;
            }
            if (!world.getBlock(2, 2, 2).equals(cd0)
                    || !world.getBlock(2, 3, 2).isAir()
                    || !world.getBlock(2, 1, 2).is(Blocks.DIRT)
                    || !world.getBlock(2, 1, 1).is(Blocks.WATER)) {
                h.fail("Willow final world state differs: " + world.getBlock(2, 2, 2) + " / "
                        + world.getBlock(2, 3, 2) + " / " + world.getBlock(2, 1, 2)); return;
            }
        } finally {
            JarScript.freeRun = oldFreeRun;
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ test 9

    @GameTest(template = "empty", batch = "world2")
    public static void leavesLayerShapesSupportDropsAndWasteLeavesFall(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Block block = World2Registration.LEAVES_LAYER.get();
        BlockState def = block.defaultBlockState();
        if (def.getValue(LeavesLayerBlock.LAYERS) != 1) {
            h.fail("leaves_layer default layers is not 1"); return;
        }
        if (!def.hasProperty(LeavesLayerBlock.LAYERS) || LeavesLayerBlock.LAYERS.getPossibleValues().size() != 8) {
            h.fail("leaves_layer layers property is not 1..8"); return;
        }
        for (int layers = 1; layers <= 8; layers++) {
            BlockState state = def.setValue(LeavesLayerBlock.LAYERS, layers);
            double shapeTop = state.getShape(level, BlockPos.ZERO).bounds().maxY;
            var collisionShape = state.getCollisionShape(level, BlockPos.ZERO);
            double collisionTop = collisionShape.isEmpty() ? 0D : collisionShape.bounds().maxY;
            if (Math.abs(shapeTop - layers / 8.0D) > 1e-6) {
                h.fail("layers=" + layers + " shape top " + shapeTop + " expected " + (layers / 8.0D)); return;
            }
            double expectedCollision = layers == 1 ? 0D : (layers - 1) / 8.0D;
            if (Math.abs(collisionTop - expectedCollision) > 1e-6
                    || (layers == 1 && !state.getCollisionShape(level, BlockPos.ZERO).isEmpty())) {
                h.fail("layers=" + layers + " collision top " + collisionTop + " expected " + expectedCollision); return;
            }
        }

        // Support rules at a quiet column inside chunk (2,2).
        BlockPos support = new BlockPos(35, 120, 35);
        BlockPos pos = support.above();
        BlockState layers3 = def.setValue(LeavesLayerBlock.LAYERS, 3);
        BlockState layers8 = def.setValue(LeavesLayerBlock.LAYERS, 8);
        Object[][] rules = {
                {Blocks.STONE.defaultBlockState(), true, "stone"},
                {Blocks.AIR.defaultBlockState(), false, "air"},
                {Blocks.ICE.defaultBlockState(), false, "ice"},
                {Blocks.PACKED_ICE.defaultBlockState(), false, "packed ice"},
                {Blocks.OAK_LEAVES.defaultBlockState(), true, "leaves"},
                {layers8, true, "full leaves layer"},
                {layers3, false, "partial leaves layer"},
                {RbmkStage3Registration.PRIBRIS.get().defaultBlockState(), true, "pribris debris"},
                {ReactorLeftRegistration.WRECK.get().defaultBlockState(), true, "destroyed zirnox"},
                {Blocks.WATER.defaultBlockState(), false, "water"}
        };
        for (Object[] rule : rules) {
            level.setBlock(support, (BlockState) rule[0], 2);
            if (layers3.canSurvive(level, pos) != (Boolean) rule[1]) {
                h.fail("leaves_layer support rule failed for " + rule[2]); return;
            }
        }
        level.setBlock(support, Blocks.STONE.defaultBlockState(), 2);
        level.setBlock(pos, layers3, 3);
        if (!level.getBlockState(pos).is(block)) { h.fail("leaves_layer was not placed on stone"); return; }
        level.setBlock(support, Blocks.AIR.defaultBlockState(), 3);
        if (!level.getBlockState(pos).isAir()) {
            h.fail("leaves_layer was not removed when its support disappeared"); return;
        }
        level.setBlock(support, Blocks.STONE.defaultBlockState(), 2);
        level.setBlock(pos, layers3, 3);
        if (!net.minecraft.world.level.block.Block.getDrops(layers3, level, pos, null).isEmpty()) {
            h.fail("leaves_layer should drop nothing (original getItemDropped null)"); return;
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);

        // WasteLeaves random tick: 1/30 removes itself and drops a falling leaves_layer (time 2, no item).
        Block waste = BuiltInRegistries.BLOCK.get(id("waste_leaves"));
        if (waste == Blocks.AIR) { h.fail("waste_leaves block missing"); return; }
        BlockPos leafPos = new BlockPos(35, 122, 35);
        level.setBlock(leafPos.below(), Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(leafPos, waste.defaultBlockState(), 3);
        long seed = -1;
        for (long s = 0; s < 1000; s++) {
            if (RandomSource.create(s).nextInt(30) == 0) { seed = s; break; }
        }
        if (seed < 0) { h.fail("no RandomSource seed with nextInt(30)==0"); return; }
        waste.randomTick(waste.defaultBlockState(), level, leafPos, RandomSource.create(seed));
        if (!level.getBlockState(leafPos).isAir()) {
            h.fail("waste_leaves did not remove itself on a 1/30 roll"); return;
        }
        FallingBlockEntity falling = null;
        for (FallingBlockEntity entity : level.getEntitiesOfClass(FallingBlockEntity.class,
                new AABB(leafPos).inflate(2D))) {
            if (entity.getBlockState().is(block)) { falling = entity; break; }
        }
        if (falling == null) { h.fail("waste_leaves did not spawn a falling leaves_layer entity"); return; }
        if (falling.time != 2 || falling.dropItem) {
            h.fail("Falling leaves_layer time/dropItem is " + falling.time + "/" + falling.dropItem); return;
        }
        if (!falling.getBlockState().equals(def)) {
            h.fail("Falling leaves_layer state is " + falling.getBlockState() + " not layers=1"); return;
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ test 10

    @GameTest(template = "empty", batch = "world2")
    public static void icfConfigDefaultsRoundTripReloadAndHydrotreaterAbsence(GameTestHelper h) throws Exception {
        int savedCap = IcfControllerEntity.capacitorPower;
        int savedTurbo = IcfControllerEntity.turboPower;
        Path tempDir = Files.createTempDirectory("hbm-world2-config");
        Path tempFile = tempDir.resolve("hbmMachines.json");
        Path defaultFile = net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get()
                .resolve("hbmConfig").resolve("hbmMachines.json");
        String savedDefault = Files.exists(defaultFile) ? Files.readString(defaultFile) : null;
        try {
            if (IcfControllerEntity.CAPACITOR_POWER != 2_500_000L || IcfControllerEntity.TURBO_POWER != 5_000_000L) {
                h.fail("ICF original constant defaults changed"); return;
            }
            if (IcfControllerEntity.capacitorPower != 2_500_000 || IcfControllerEntity.turboPower != 5_000_000) {
                h.fail("ICF configurable defaults are not 2,500,000 / 5,000,000"); return;
            }
            List<String> names = new ArrayList<>();
            for (MachineDynConfig.Entry entry : MachineDynConfig.entries()) names.add(entry.name());
            if (!names.contains("crucible") || !names.contains("icfLaser") || names.contains("hydrotreater")) {
                h.fail("MachineDynConfig entries are " + names); return;
            }
            if (IConfigurableMachine.class.isAssignableFrom(HydrotreaterEntity.class)) {
                h.fail("HydrotreaterEntity should not implement IConfigurableMachine (the original does not)"); return;
            }
            IcfControllerEntity controller = new IcfControllerEntity(BlockPos.ZERO,
                    IcfRegistration.ICF_CONTROLLER.get().defaultBlockState());
            if (!"icfLaser".equals(controller.getConfigName())) {
                h.fail("ICF controller config name is " + controller.getConfigName()); return;
            }
            controller.capacitorCount = 4;
            controller.turbochargerCount = 4;
            if (controller.getMaxPower() != 15_000_000L) {
                h.fail("ICF default capacity is " + controller.getMaxPower()); return;
            }

            Files.writeString(tempFile, "{\"icfLaser\":{\"I:capacitorPower\":3000000,\"I:turboPower\":7000000}}");
            MachineDynConfig.initialize(tempFile);
            if (IcfControllerEntity.capacitorPower != 3_000_000 || IcfControllerEntity.turboPower != 7_000_000) {
                h.fail("hbmMachines.json overrides did not reach the ICF statics"); return;
            }
            if (controller.getMaxPower() != 20_000_000L) {
                h.fail("ICF capacity after config override is " + controller.getMaxPower() + " expected 20,000,000");
                return;
            }
            JsonObject written = JsonParser.parseString(Files.readString(tempFile)).getAsJsonObject();
            JsonObject icf = written.getAsJsonObject("icfLaser");
            if (!written.has("info") || icf == null
                    || icf.get("I:capacitorPower").getAsInt() != 3_000_000
                    || icf.get("I:turboPower").getAsInt() != 7_000_000
                    || !written.has("crucible")) {
                h.fail("Rewritten hbmMachines.json lost info/icfLaser/crucible"); return;
            }
            // Missing key keeps the current value, exactly like the original readIfPresent.
            Files.writeString(tempFile, "{\"icfLaser\":{\"I:turboPower\":8000000}}");
            MachineDynConfig.initialize(tempFile);
            if (IcfControllerEntity.capacitorPower != 3_000_000 || IcfControllerEntity.turboPower != 8_000_000) {
                h.fail("Missing ICF key did not retain its value"); return;
            }
            JsonObject written2 = JsonParser.parseString(Files.readString(tempFile)).getAsJsonObject()
                    .getAsJsonObject("icfLaser");
            if (written2.get("I:capacitorPower").getAsInt() != 3_000_000
                    || written2.get("I:turboPower").getAsInt() != 8_000_000) {
                h.fail("Rewritten config did not include both ICF keys"); return;
            }

            // /hbmreload machines re-reads the default config/hbmConfig/hbmMachines.json.
            if (h.getLevel().getServer().getCommands().getDispatcher().getRoot().getChild("hbmreload") == null) {
                h.fail("hbmreload command is not registered"); return;
            }
            Files.createDirectories(defaultFile.getParent());
            Files.writeString(defaultFile, "{\"icfLaser\":{\"I:capacitorPower\":1234567,\"I:turboPower\":2345678}}");
            int result = h.getLevel().getServer().getCommands().performPrefixedCommand(
                    h.getLevel().getServer().createCommandSourceStack(), "hbmreload machines");
            if (result != 1 || IcfControllerEntity.capacitorPower != 1_234_567
                    || IcfControllerEntity.turboPower != 2_345_678) {
                h.fail("hbmreload machines did not reload the ICF entry (result " + result + ")"); return;
            }
            JsonObject reloaded = JsonParser.parseString(Files.readString(defaultFile)).getAsJsonObject();
            if (!reloaded.has("info") || !reloaded.getAsJsonObject("icfLaser").has("I:capacitorPower")
                    || reloaded.getAsJsonObject("icfLaser").get("I:turboPower").getAsInt() != 2_345_678) {
                h.fail("hbmreload did not rewrite hbmMachines.json"); return;
            }
        } finally {
            IcfControllerEntity.capacitorPower = savedCap;
            IcfControllerEntity.turboPower = savedTurbo;
            if (savedDefault != null) {
                Files.createDirectories(defaultFile.getParent());
                Files.writeString(defaultFile, savedDefault);
            } else {
                Files.deleteIfExists(defaultFile);
            }
            Files.deleteIfExists(tempFile);
            Files.deleteIfExists(tempDir);
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ test 11

    @GameTest(template = "empty", batch = "world2", timeoutTicks = 200)
    public static void rbmkMeltdownOverpressureExplodesRefineryAndRemovesPipes(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        FluidNodespace.clearAll();
        RbmkOverpressure.clear();
        boolean oldDial = RBMKDials.getOverpressure(level);
        int y = 250;
        int z = 18;
        try {
            RBMKDials.setEnableMeltdownOverpressure(false);
            BlockPos boilerPos = new BlockPos(2, y, z);
            level.setBlockAndUpdate(boilerPos, RbmkAuxRegistration.RBMK_BOILER.get().defaultBlockState());
            RbmkBoilerEntity boiler = (RbmkBoilerEntity) level.getBlockEntity(boilerPos);
            if (boiler == null) { h.fail("No RBMK boiler entity"); return; }
            List<BlockPos> ductPositions = new ArrayList<>();
            for (int x = 3; x <= 7; x++) {
                BlockPos ductPos = new BlockPos(x, y, z);
                ductPositions.add(ductPos);
                level.setBlockAndUpdate(ductPos, FluidRegistration.FLUID_DUCT.get().defaultBlockState());
                FluidDuctEntity duct = (FluidDuctEntity) level.getBlockEntity(ductPos);
                if (duct == null) { h.fail("No duct entity at " + ductPos); return; }
                duct.setFluidType(HbmFluids.STEAM);
                duct.tick(level);
            }
            // The subscribed receiver is a fluid tank: the refinery is TilePort-managed and joins
            // nets through its own port nodes, not the neighbour scan, so the scan-subscribed
            // tank carries the integration check; the refinery is checked through the interface.
            BlockPos tankPos = new BlockPos(8, y, z);
            level.setBlockAndUpdate(tankPos, TankRegistration.MACHINE_FLUIDTANK.get().defaultBlockState());
            MachineFluidTankEntity tank = (MachineFluidTankEntity) level.getBlockEntity(tankPos);
            if (tank == null) { h.fail("No fluid tank entity"); return; }
            tank.tank().setTankType(HbmFluids.OIL);
            if (!IOverpressurable.class.isAssignableFrom(MachineFluidTankEntity.class)
                    || !IOverpressurable.class.isAssignableFrom(RefineryEntity.class)) {
                h.fail("Refinery/tank do not implement IOverpressurable"); return;
            }
            BlockPos refineryPos = new BlockPos(12, y, z);
            level.setBlockAndUpdate(refineryPos, RefineryRegistration.MACHINE_REFINERY.get().defaultBlockState());
            RefineryEntity refinery = (RefineryEntity) level.getBlockEntity(refineryPos);
            if (refinery == null) { h.fail("No refinery entity"); return; }
            for (int i = 0; i < 21; i++) FluidNodespace.tick(level);
            FluidNode firstNode = ((FluidDuctEntity) level.getBlockEntity(ductPositions.get(0))).getNode();
            if (firstNode == null || !firstNode.hasValidNet()) { h.fail("Duct chain has no valid net"); return; }
            FluidNet net = firstNode.net;
            if (!FluidNodespace.providerNets(level, boiler, HbmFluids.STEAM).contains(net)) {
                h.fail("Boiler is not a subscribed provider of the STEAM net"); return;
            }
            if (!FluidNodespace.netReceivers(net).contains(tank)) {
                h.fail("Fluid tank is not a subscribed receiver of the STEAM net"); return;
            }

            // Dial off: meltdown must not explode the tank or collect pipes.
            boiler.meltdown();
            if (tank.hasExploded() || tank.onFire() || RbmkOverpressure.pipeCount() != 0) {
                h.fail("Overpressure event fired with the dial disabled"); return;
            }

            // Reset the boiler for the dial-on case and run the full original meltdown sequence.
            FluidNodespace.clearAll();
            RbmkOverpressure.clear();
            level.setBlockAndUpdate(boilerPos, RbmkAuxRegistration.RBMK_BOILER.get().defaultBlockState());
            boiler = (RbmkBoilerEntity) level.getBlockEntity(boilerPos);
            for (int x = 3; x <= 7; x++) {
                BlockPos ductPos = new BlockPos(x, y, z);
                level.setBlockAndUpdate(ductPos, FluidRegistration.FLUID_DUCT.get().defaultBlockState());
                FluidDuctEntity duct = (FluidDuctEntity) level.getBlockEntity(ductPos);
                duct.setFluidType(HbmFluids.STEAM);
                duct.tick(level);
            }
            // The tank was untouched by the dial-off meltdown (no overpressure); ensure it is intact.
            if (tank.hasExploded()) { h.fail("Fluid tank exploded unexpectedly"); return; }
            level.setBlockAndUpdate(tankPos, TankRegistration.MACHINE_FLUIDTANK.get().defaultBlockState());
            tank = (MachineFluidTankEntity) level.getBlockEntity(tankPos);
            tank.tank().setTankType(HbmFluids.OIL);
            for (int i = 0; i < 21; i++) FluidNodespace.tick(level);
            FluidNode node = ((FluidDuctEntity) level.getBlockEntity(ductPositions.get(0))).getNode();
            if (node == null || !node.hasValidNet()
                    || !FluidNodespace.providerNets(level, boiler, HbmFluids.STEAM).contains(node.net)
                    || !FluidNodespace.netReceivers(node.net).contains(tank)) {
                h.fail("Fluid net was not rebuilt for the dial-on meltdown"); return;
            }
            RBMKDials.setEnableMeltdownOverpressure(true);
            boiler.meltdown();
            if (!tank.hasExploded() || !tank.onFire()) {
                h.fail("RBMK meltdown overpressure did not set tank exploded/onFire"); return;
            }
            // The refinery callback itself: exploded + on fire, and fluid speeds drop to zero.
            ((IOverpressurable) refinery).explode(level, refineryPos);
            if (!refinery.hasExploded || !refinery.onFire || !refinery.isDamaged()
                    || refinery.getProviderSpeed(HbmFluids.HOTOIL, 0) != 0L
                    || refinery.getReceiverSpeed(HbmFluids.HOTOIL, 0) != 0L) {
                h.fail("Refinery IOverpressurable callback did not set the original state"); return;
            }
            int remaining = 0;
            for (BlockPos ductPos : ductPositions) {
                if (level.getBlockState(ductPos).is(FluidRegistration.FLUID_DUCT.get())) remaining++;
            }
            // 5 nodes -> min(5/5, 100) = 1 node removed, exactly like the original.
            if (remaining != 4) {
                h.fail("Pipe removal removed " + (5 - remaining) + " of 5 ducts instead of 1"); return;
            }
            if (RbmkOverpressure.pipeCount() != 0) {
                h.fail("Meltdown did not clear the collected pipes"); return;
            }

            // A non-overpressurable receiver is deleted and gets the original radius-5 generic explosion.
            RbmkOverpressure.clear();
            FluidNodespace.clearAll();
            int gz = 22;
            BlockPos gDuctPos = new BlockPos(4, y, gz);
            BlockPos gReceiverPos = new BlockPos(5, y, gz);
            level.setBlockAndUpdate(gDuctPos, FluidRegistration.FLUID_DUCT.get().defaultBlockState());
            FluidDuctEntity gDuct = (FluidDuctEntity) level.getBlockEntity(gDuctPos);
            gDuct.setFluidType(HbmFluids.FLUE);
            gDuct.tick(level);
            level.setBlockAndUpdate(gReceiverPos, FluidRegistration.FLUID_TEST_RECEIVER.get().defaultBlockState());
            FluidTestContent.ReceiverEntity receiver = (FluidTestContent.ReceiverEntity) level.getBlockEntity(gReceiverPos);
            for (int i = 0; i < 5; i++) FluidNodespace.tick(level);
            FluidNode gNode = gDuct.getNode();
            if (gNode == null || !gNode.hasValidNet()
                    || !FluidNodespace.netReceivers(gNode.net).contains(receiver)) {
                h.fail("Generic test receiver was not subscribed"); return;
            }
            RbmkOverpressure.addPipes(Set.of(gNode.net));
            RbmkOverpressure.apply(level);
            if (!level.getBlockState(gReceiverPos).isAir()) {
                h.fail("Non-overpressurable receiver was not removed by overpressure"); return;
            }
        } finally {
            RBMKDials.setEnableMeltdownOverpressure(oldDial);
            RbmkOverpressure.clear();
            FluidNodespace.clearAll();
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ test 12

    @GameTest(template = "empty", batch = "world2")
    public static void world2CountsAndTagsStayAtTheOriginalValues(GameTestHelper h) {
        // No recipe-count assertion elsewhere changes because this slice adds no recipe or catalog row.
        if (BobmazonOffers.STANDARD.size() != 34 || BobmazonOffers.SPECIAL.size() != 55
                || BobmazonOffers.originalCount(BobmazonOffers.CatalogKind.STANDARD) != 34
                || BobmazonOffers.originalCount(BobmazonOffers.CatalogKind.SPECIAL) != 55
                || !BobmazonOffers.STANDARD_SKIPPED.isEmpty() || !BobmazonOffers.SPECIAL_SKIPPED.isEmpty()) {
            h.fail("Bobmazon standard/special counts or skipped lists changed"); return;
        }
        // Plant block/item registration counts (20 blocks + 3 items) and Jars (10) remain exact.
        int plantBlocks = 0;
        for (String id : PLANT_IDS) if (BuiltInRegistries.BLOCK.containsKey(id(id))) plantBlocks++;
        int plantItems = 0;
        for (String id : PLANT_ITEMS) if (BuiltInRegistries.ITEM.containsKey(id(id))) plantItems++;
        if (plantBlocks != 20 || plantItems != 3) {
            h.fail("Plant registrations are " + plantBlocks + "/" + plantItems + " instead of 20/3"); return;
        }
        if (Jars.canneries().size() != 10) {
            h.fail("Jars has " + Jars.canneries().size() + " entries instead of 10"); return;
        }
        if (LootPool.definition(LootPoolsPile.POOL_PILE_HIVE).size() != 23) {
            h.fail("Hive pool entry count changed"); return;
        }
        // The ten locale fragments exist with identical key sets and no blank values.
        Set<String> reference = null;
        for (String code : LOCALES) {
            Path file = worktreeRoot().resolve("merge/world2/lang_" + code + ".json");
            if (!Files.isRegularFile(file)) { h.fail("Missing lang fragment " + code); return; }
            try {
                JsonObject lang = jsonFile(file);
                if (reference == null) reference = lang.keySet();
                else if (!reference.equals(lang.keySet())) { h.fail("Locale key mismatch for " + code); return; }
                for (String key : lang.keySet()) {
                    if (lang.get(key).getAsString().isBlank()) { h.fail("Blank locale value " + code + ":" + key); return; }
                }
            } catch (IOException e) {
                h.fail("Could not read lang fragment " + code + ": " + e); return;
            }
        }
        // leaves_layer is the only new block and item of this slice.
        if (World2Registration.LEAVES_LAYER.get().getLootTable() != net.minecraft.world.level.storage.loot.BuiltInLootTables.EMPTY) {
            h.fail("leaves_layer loot table is not empty"); return;
        }
        if (HbmConfig.jungleDungeonSpawn() != 2000) {
            h.fail("4.23_jungleDungeonSpawn default is not 2000"); return;
        }
        h.succeed();
    }
}
