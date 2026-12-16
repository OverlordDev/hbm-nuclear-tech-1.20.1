package com.hbm.port.block.legacy3;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.cm.CmPortEntity;
import com.hbm.port.block.legacy3.Legacy3CustomMachineRecipes.CMRecipe;
import com.hbm.port.block.legacy3.Legacy3CustomMachines.ComponentDefinition;
import com.hbm.port.block.legacy3.Legacy3CustomMachines.MachineConfiguration;
import com.hbm.port.machine.battery.BatteryEntity;
import com.hbm.port.machine.rbmk.RbmkRtty;
import com.hbm.port.machine.satellite.SatChip;
import com.hbm.port.machine.satellite.SatelliteBase;
import com.hbm.port.machine.satellite.SatelliteDetector;
import com.hbm.port.machine.satellite.SatelliteRegistry;
import com.hbm.port.machine.satellite.SatelliteRegistration;
import com.hbm.port.machine.satellite.SatelliteSavedData;
import com.hbm.port.machine.sawmill.SawmillRegistration;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.pollution.PollutionHandler;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraftforge.common.util.MutableHashedLinkedMap;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Legacy3GameTests {
    private static final int BASE_Y = 280;
    private static final Object SATELLITE_LOCK = new Object();
    private static final Object CUSTOM_LOCK = new Object();
    private static final String[] IDS = {"machine_lpw2", "machine_chungus", "machine_satlink", "machine_tracking_radar",
            "custom_machine", "custom_machine_anchor", "structure_anchor", "geysir_chlorine", "geysir_nether"};

    private static BlockPos abs(GameTestHelper h, BlockPos rel) {
        BlockPos origin = h.absolutePos(BlockPos.ZERO);
        return new BlockPos(origin.getX() + rel.getX(), BASE_Y + rel.getY(), origin.getZ() + rel.getZ());
    }

    private static BlockPos abs(GameTestHelper h, int x, int y, int z) {
        return abs(h, new BlockPos(x, y, z));
    }

    private static void loadChunks(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO);
        for (int dx = -16; dx <= 48; dx += 16) {
            for (int dz = -16; dz <= 48; dz += 16) {
                level.getChunk((o.getX() + dx) >> 4, (o.getZ() + dz) >> 4);
            }
        }
    }

    private static BlockPos placeMultiblock(GameTestHelper h, Block block, Legacy3Layout.Kind kind, BlockPos coreRel,
            Direction facing) {
        loadChunks(h);
        BlockPos core = abs(h, coreRel);
        BlockPos anchor = Legacy3Layout.anchor(kind, core, facing);
        ServerLevel level = h.getLevel();
        BlockState state = block.defaultBlockState().setValue(Legacy3MultiblockBlock.FACING, facing);
        level.setBlockAndUpdate(anchor, state);
        BlockState placed = level.getBlockState(anchor);
        ((Legacy3MultiblockBlock) placed.getBlock()).setPlacedBy(level, anchor, placed, h.makeMockPlayer(), ItemStack.EMPTY);
        return core;
    }

    private static BlockPos placeCustomMachine(GameTestHelper h, BlockPos coreRel, Direction facing, String machineType) {
        loadChunks(h);
        BlockPos core = abs(h, coreRel);
        ServerLevel level = h.getLevel();
        BlockState state = Legacy3Registration.CUSTOM_MACHINE.get().defaultBlockState().setValue(CustomMachineBlock.FACING, facing);
        level.setBlockAndUpdate(core, state);
        ItemStack stack = new ItemStack(Legacy3Registration.CUSTOM_MACHINE_ITEM.get());
        stack.getOrCreateTag().putString("machineType", machineType);
        ((CustomMachineBlock) state.getBlock()).setPlacedBy(level, core, state, h.makeMockPlayer(), stack);
        return core;
    }

    private static String assetText(String path) throws IOException {
        try (InputStream stream = Legacy3GameTests.class.getResourceAsStream(path)) {
            if (stream == null) throw new IOException("Missing " + path);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static JsonObject assetJson(String path) throws IOException {
        return JsonParser.parseString(assetText(path)).getAsJsonObject();
    }

    private static String resourceHash(String path) throws Exception {
        try (InputStream stream = Legacy3GameTests.class.getResourceAsStream(path)) {
            if (stream == null) throw new IOException("Missing " + path);
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(stream.readAllBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) sb.append(String.format("%02X", b));
            return sb.toString();
        }
    }

    private static void clearSatellites(GameTestHelper h) {
        SatelliteSavedData data = SatelliteSavedData.get(h.getLevel());
        data.sats.clear();
        data.setDirty();
        SatelliteDetector.bursts.clear();
    }

    private static List<ItemStack> nearbyItems(GameTestHelper h, BlockPos absCenter, double radius) {
        List<ItemStack> stacks = new ArrayList<>();
        AABB box = new AABB(absCenter).inflate(radius);
        for (ItemEntity entity : h.getLevel().getEntitiesOfClass(ItemEntity.class, box)) stacks.add(entity.getItem());
        return stacks;
    }

    @GameTest(template = "legacy3_layout", batch = "legacy3")
    public static void legacy3RegistrationValuesAndAssets(GameTestHelper h) throws Exception {
        synchronized (CUSTOM_LOCK) {
        Legacy3CustomMachines.loadDefaults();
        TagKey<Block> mineable = TagKey.create(Registries.BLOCK, Legacy3Registration.id("legacy3_mineable"));
        String[][] values = {
                {"machine_lpw2", "5.0", "100.0", "0"}, {"machine_chungus", "5.0", "10.0", "0"},
                {"machine_satlink", "5.0", "10.0", "0"}, {"machine_tracking_radar", "5.0", "10.0", "0"},
                {"custom_machine", "5.0", "10.0", "15"}, {"custom_machine_anchor", "5.0", "10.0", "0"},
                {"structure_anchor", "2.5", "10.0", "0"}, {"geysir_chlorine", "5.0", "0.0", "0"},
                {"geysir_nether", "2.0", "0.0", "15"}
        };
        BlockPos pos = abs(h, 4, 1, 4);
        for (String[] row : values) {
            String id = row[0];
            Block block = ForgeRegistries.BLOCKS.getValue(Legacy3Registration.id(id));
            h.assertTrue(block != null && block != Blocks.AIR, id + " registered");
            Item item = ForgeRegistries.ITEMS.getValue(Legacy3Registration.id(id));
            h.assertTrue(item instanceof BlockItem bi && bi.getBlock() == block, id + " block item");
            BlockState state = block.defaultBlockState();
            h.assertTrue(block.defaultDestroyTime() == Float.parseFloat(row[1]), id + " hardness");
            h.assertTrue(block.getExplosionResistance() == Float.parseFloat(row[2]), id + " resistance");
            h.assertTrue(block.getLightEmission(state, h.getLevel(), pos) == Integer.parseInt(row[3]), id + " light");
            h.assertTrue(state.getSoundType() == SoundType.STONE, id + " sound");
            h.assertTrue(state.requiresCorrectToolForDrops(), id + " tool");
            h.assertTrue(state.is(mineable), id + " slice tag");
            h.assertTrue(block.getDescriptionId().equals("block.hbm." + id), id + " desc id " + block.getDescriptionId());
            h.assertTrue(block.getLootTable().equals(Legacy3Registration.id("blocks/" + id)), id + " loot id");
            h.assertTrue(state.getShape(h.getLevel(), pos).equals(Shapes.block())
                    && state.getCollisionShape(h.getLevel(), pos).equals(Shapes.block()), id + " cube shape");
            // Multiblock cores are drawn by a block entity renderer and would be lit with 0 if they occluded.
            boolean rendered = block instanceof Legacy3MultiblockBlock;
            h.assertTrue(state.canOcclude() && state.isSolidRender(h.getLevel(), pos) != rendered,
                    id + (rendered ? " must not occlude" : " opaque"));
        }
        Block part = Legacy3Registration.LEGACY3_PART.get();
        h.assertTrue(!ForgeRegistries.ITEMS.containsKey(Legacy3Registration.id("legacy3_part")), "part has no item");
        h.assertTrue(part.getLootTable().equals(net.minecraft.world.level.storage.loot.BuiltInLootTables.EMPTY), "part empty loot");

        boolean pickaxeReference = false;
        JsonArray pickaxe = assetJson("/data/minecraft/tags/blocks/mineable/pickaxe.json").getAsJsonArray("values");
        for (var e : pickaxe) if (e.getAsString().equals("#hbm:legacy3_mineable")) pickaxeReference = true;
        h.assertTrue(pickaxeReference, "pickaxe tag reference");
        Set<String> tagValues = new HashSet<>();
        for (var e : assetJson("/data/hbm/tags/blocks/legacy3_mineable.json").getAsJsonArray("values")) tagValues.add(e.getAsString());
        h.assertTrue(tagValues.size() == 9, "slice tag size " + tagValues.size());
        for (String id : IDS) h.assertTrue(tagValues.contains("hbm:" + id), "slice tag " + id);

        for (String id : IDS) {
            JsonObject state = assetJson("/assets/hbm/blockstates/" + id + ".json");
            h.assertTrue(state.has("variants"), id + " blockstate variants");
            JsonObject model = assetJson("/assets/hbm/models/block/" + id + ".json");
            h.assertTrue(model.has("parent"), id + " block model parent");
            JsonObject itemModel = assetJson("/assets/hbm/models/item/" + id + ".json");
            // clienttesr1: the four machine blocks are drawn by block entity renderers over an
            // empty block model. Render2 gave chungus/satlink/tracking-radar their original
            // BEWLR item forms (builtin/entity); machine_lpw2 had no original item renderer
            // and keeps the shared steel cube fallback.
            String expectedItemParent = switch (id) {
                case "machine_lpw2" -> "hbm:block/tesr1_steel_cube";
                case "machine_chungus", "machine_satlink", "machine_tracking_radar" -> "minecraft:builtin/entity";
                default -> "hbm:block/" + id;
            };
            h.assertTrue(itemModel.get("parent").getAsString().equals(expectedItemParent), id + " item model");
            JsonObject loot = assetJson("/data/hbm/loot_tables/blocks/" + id + ".json");
            h.assertTrue(loot.get("type").getAsString().equals("minecraft:block"), id + " loot type");
            if (id.startsWith("geysir_")) h.assertTrue(loot.getAsJsonArray("pools").size() == 0, id + " empty loot");
            else h.assertTrue(loot.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries")
                    .get(0).getAsJsonObject().get("name").getAsString().equals("hbm:" + id), id + " self loot");
        }
        JsonObject lpw2State = assetJson("/assets/hbm/blockstates/machine_lpw2.json");
        h.assertTrue(lpw2State.getAsJsonObject("variants").has("facing=north"), "lpw2 facing state");
        JsonObject customState = assetJson("/assets/hbm/blockstates/custom_machine.json");
        h.assertTrue(customState.getAsJsonObject("variants").getAsJsonObject("facing=east").get("y").getAsInt() == 90, "custom facing east");
        JsonObject geysirState = assetJson("/assets/hbm/blockstates/geysir_chlorine.json");
        h.assertTrue(geysirState.getAsJsonObject("variants").has("active=true")
                && geysirState.getAsJsonObject("variants").has("active=false"), "geyser active states");
        JsonObject geysirModel = assetJson("/assets/hbm/models/block/geysir_nether.json");
        h.assertTrue(geysirModel.getAsJsonObject("textures").get("side").getAsString().equals("minecraft:block/netherrack")
                && geysirModel.getAsJsonObject("textures").get("top").getAsString().equals("hbm:block/geysir_nether"), "geyser textures");
        JsonObject terminal = assetJson("/assets/hbm/models/block/custom_machine.json");
        h.assertTrue(terminal.getAsJsonObject("textures").get("north").getAsString().equals("hbm:block/cm_terminal_front")
                && terminal.getAsJsonObject("textures").get("down").getAsString().equals("hbm:block/cm_terminal_side"), "terminal textures");
        JsonObject anchorTerminal = assetJson("/assets/hbm/models/block/custom_machine_anchor.json");
        h.assertTrue(anchorTerminal.getAsJsonObject("textures").get("north").getAsString().equals("hbm:block/cmt_terminal_front"), "anchor front texture");

        Map<String, String> hashes = new HashMap<>();
        hashes.put("cm_terminal_front", "BD5EDC95A2012A947959921049ACDD3DC5247C346720061A8F809AB268D9A635");
        hashes.put("cm_terminal_side", "5E5C300EB0280CC340C723DF6B5D808E9D2094F0474FE4F22B6E006670026EB7");
        hashes.put("cmt_terminal_front", "C5379B097A6B235AFCB356B4BA11221FD882DB93CF5220D22427E749576E6D79");
        hashes.put("cmt_terminal_side", "27063B7DC298E3AFD1399EDA8D7BEEA34C0B48204DCDCE2D4B01C1171FB7727A");
        hashes.put("structure_anchor", "3B73B0C5589556044F062E674D045ADEB53ED4DB80A7052EDCA50D687FD56630");
        hashes.put("geysir_nether", "1E4DD170F81538203CFBD2507E6D9936BAF6B57BE7392F8C0243DBA8A8DD1139");
        hashes.put("geysir_stone", "06484336D0420625A2D3C334AE1FAF986F4ADF397E63526397D391E0277C67C4");
        hashes.put("machine_chungus", "8C2BF32CE8C16C265537E778B01EF5D3B116375EA5CE7311F1986DDC96BC1BE2");
        for (Map.Entry<String, String> e : hashes.entrySet()) {
            h.assertTrue(resourceHash("/assets/hbm/textures/block/" + e.getKey() + ".png").equals(e.getValue()), "texture bytes " + e.getKey());
        }
        h.assertTrue(Legacy3GameTests.class.getResource("/assets/hbm/textures/gui/machine/gui_tracking_radar.png") != null
                && Legacy3GameTests.class.getResource("/assets/hbm/textures/gui/processing/gui_custom.png") != null, "gui textures");

        // creative tab entries
        CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.get(CreativeModeTabs.FUNCTIONAL_BLOCKS);
        MutableHashedLinkedMap<ItemStack, CreativeModeTab.TabVisibility> entries = new MutableHashedLinkedMap<>();
        BuildCreativeModeTabContentsEvent event = new BuildCreativeModeTabContentsEvent(tab, CreativeModeTabs.FUNCTIONAL_BLOCKS,
                new CreativeModeTab.ItemDisplayParameters(FeatureFlags.DEFAULT_FLAGS, false, h.getLevel().registryAccess()), entries);
        Legacy3Registration.addCreativeItems(event);
        Set<Item> accepted = new HashSet<>();
        boolean taggedCustom = false;
        for (var entry : event.getEntries()) {
            ItemStack stack = entry.getKey();
            accepted.add(stack.getItem());
            if (stack.is(Legacy3Registration.CUSTOM_MACHINE_ITEM.get())
                    && stack.hasTag() && "paperPress".equals(stack.getTag().getString("machineType"))) taggedCustom = true;
        }
        h.assertTrue(accepted.contains(Legacy3Registration.MACHINE_LPW2_ITEM.get()) && accepted.contains(Legacy3Registration.MACHINE_CHUNGUS_ITEM.get())
                && accepted.contains(Legacy3Registration.MACHINE_SATLINK_ITEM.get()) && accepted.contains(Legacy3Registration.MACHINE_TRACKING_RADAR_ITEM.get())
                && accepted.contains(Legacy3Registration.CUSTOM_MACHINE_ANCHOR_ITEM.get()) && taggedCustom, "creative entries " + accepted);
        h.assertTrue(!accepted.contains(Legacy3Registration.STRUCTURE_ANCHOR_ITEM.get())
                && !accepted.contains(Legacy3Registration.GEYSIR_CHLORINE_ITEM.get())
                && !accepted.contains(Legacy3Registration.GEYSIR_NETHER_ITEM.get()), "uncreatived items");
        h.assertTrue(BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(Legacy3Registration.LPW2_ENTITY.get()).equals(Legacy3Registration.id("machine_lpw2"))
                && BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(Legacy3Registration.CHUNGUS_ENTITY.get()).equals(Legacy3Registration.id("machine_chungus"))
                && BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(Legacy3Registration.SATLINK_ENTITY.get()).equals(Legacy3Registration.id("machine_satlink"))
                && BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(Legacy3Registration.RADAR_ENTITY.get()).equals(Legacy3Registration.id("machine_tracking_radar"))
                && BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(Legacy3Registration.CUSTOM_MACHINE_ENTITY.get()).equals(Legacy3Registration.id("custom_machine"))
                && BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(Legacy3Registration.GEYSIR_ENTITY.get()).equals(Legacy3Registration.id("geysir")), "block entity ids");
        h.assertTrue(BuiltInRegistries.MENU.getKey(Legacy3Registration.RADAR_MENU.get()).equals(Legacy3Registration.id("machine_tracking_radar"))
                && BuiltInRegistries.MENU.getKey(Legacy3Registration.CUSTOM_MACHINE_MENU.get()).equals(Legacy3Registration.id("custom_machine")), "menu ids");
        h.succeed();
        }
    }

    @GameTest(template = "legacy3_layout", batch = "legacy3")
    public static void legacy3Lpw2PlacementAndDismantle(GameTestHelper h) {
        Direction facing = Direction.NORTH;
        BlockPos coreRel = new BlockPos(12, 2, 16);
        BlockPos core = placeMultiblock(h, Legacy3Registration.MACHINE_LPW2.get(), Legacy3Layout.Kind.LPW2, coreRel, facing);
        ServerLevel level = h.getLevel();
        h.assertTrue(level.getBlockEntity(core) instanceof Lpw2Entity, "lpw2 core entity");
        h.assertTrue(level.getBlockState(core).getValue(Legacy3MultiblockBlock.FACING) == facing, "lpw2 facing");
        List<BlockPos> cells = Legacy3Layout.positions(Legacy3Layout.Kind.LPW2, core, facing);
        h.assertTrue(cells.size() == 980, "lpw2 cells " + cells.size());
        h.assertTrue(cells.contains(core.offset(-10, 0, -3)) && cells.contains(core.offset(9, 6, 3)), "lpw2 extents");
        int parts = 0;
        for (BlockPos pos : cells) {
            if (pos.equals(core)) continue;
            BlockState s = level.getBlockState(pos);
            h.assertTrue(s.is(Legacy3Registration.LEGACY3_PART.get()), "lpw2 part at " + pos);
            h.assertTrue(level.getBlockEntity(pos) instanceof Legacy3PartEntity pe && core.equals(pe.corePos()) && !pe.isPort(),
                    "lpw2 part link at " + pos);
            parts++;
        }
        h.assertTrue(parts == 979, "lpw2 part count " + parts);
        h.assertTrue(Legacy3Layout.portOffsets(Legacy3Layout.Kind.LPW2, facing).isEmpty(), "lpw2 has no ports");
        List<ItemStack> drops = Block.getDrops(level.getBlockState(core), level, core, level.getBlockEntity(core), null,
                new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(drops.size() == 1 && drops.get(0).is(Legacy3Registration.MACHINE_LPW2_ITEM.get()), "lpw2 drops " + drops);

        BlockPos broken = core.offset(1, 1, 0);
        level.destroyBlock(broken, true);
        for (BlockPos pos : cells) {
            BlockState s = level.getBlockState(pos);
            h.assertTrue(!s.is(Legacy3Registration.MACHINE_LPW2.get()) && !s.is(Legacy3Registration.LEGACY3_PART.get()),
                    "lpw2 dismantled at " + pos);
        }
        boolean droppedCore = false;
        for (ItemStack stack : nearbyItems(h, core, 4D)) {
            if (stack.is(Legacy3Registration.MACHINE_LPW2_ITEM.get())) droppedCore = true;
        }
        h.assertTrue(droppedCore, "lpw2 core dropped on part break");
        h.succeed();
    }

    @GameTest(template = "legacy3_layout", batch = "legacy3")
    public static void legacy3ChungusMultiblockAndLever(GameTestHelper h) {
        Direction facing = Direction.NORTH;
        BlockPos coreRel = new BlockPos(16, 2, 8);
        BlockPos core = placeMultiblock(h, Legacy3Registration.MACHINE_CHUNGUS.get(), Legacy3Layout.Kind.CHUNGUS, coreRel, facing);
        ServerLevel level = h.getLevel();
        h.assertTrue(level.getBlockEntity(core) instanceof ChungusEntity, "chungus entity");
        ChungusEntity chungus = (ChungusEntity) level.getBlockEntity(core);
        List<BlockPos> cells = Legacy3Layout.positions(Legacy3Layout.Kind.CHUNGUS, core, facing);
        h.assertTrue(cells.size() == 201, "chungus cells " + cells.size());
        h.assertTrue(cells.contains(core.offset(-2, 0, -3)) && cells.contains(core.offset(2, 3, 0))
                && cells.contains(core.offset(1, 4, -3)) && cells.contains(core.offset(0, 0, 10))
                && cells.contains(core.offset(0, 2, -4)), "chungus extents");
        Set<BlockPos> ports = new HashSet<>();
        for (BlockPos off : Legacy3Layout.portOffsets(Legacy3Layout.Kind.CHUNGUS, facing)) ports.add(core.offset(off));
        h.assertTrue(ports.size() == 4, "chungus port count " + ports.size());
        h.assertTrue(ports.contains(core.offset(0, 2, -4)) && ports.contains(core.offset(0, 0, 10))
                && ports.contains(core.offset(2, 0, 0)) && ports.contains(core.offset(-2, 0, 0)), "chungus port cells");
        for (BlockPos pos : cells) {
            if (pos.equals(core)) continue;
            BlockState s = level.getBlockState(pos);
            h.assertTrue(s.is(Legacy3Registration.LEGACY3_PART.get()), "chungus part " + pos);
            Legacy3PartEntity part = (Legacy3PartEntity) level.getBlockEntity(pos);
            h.assertTrue(part != null && core.equals(part.corePos()), "chungus part core " + pos);
            h.assertTrue(part.isPort() == ports.contains(pos), "chungus port flag " + pos);
            if (part.isPort()) {
                h.assertTrue(part.getFluidCore() == chungus && part.getEnergyHandler() == chungus, "chungus proxy " + pos);
            }
        }

        // lever region: core + dir*1/2 + turn*2 with turn = counter-clockwise of NORTH = WEST
        BlockPos leverCell = core.offset(-2, 0, -1);
        Player player = h.makeMockPlayer();
        BlockState leverState = level.getBlockState(leverCell);
        h.assertTrue(leverState.is(Legacy3Registration.LEGACY3_PART.get()), "lever cell is part");
        chungus.tanks[0].setTankType(HbmFluids.STEAM);
        chungus.tanks[1].setTankType(HbmFluids.SPENTSTEAM);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(leverCell), Direction.UP, leverCell, false);
        h.assertTrue(leverState.getBlock().use(leverState, level, leverCell, player, InteractionHand.MAIN_HAND, hit) == net.minecraft.world.InteractionResult.SUCCESS, "lever click result");
        h.assertTrue(chungus.tanks[0].getTankType() == HbmFluids.HOTSTEAM && chungus.tanks[1].getTankType() == HbmFluids.STEAM,
                "lever steam->hotsteam " + chungus.tanks[0].getTankType());
        leverState.getBlock().use(leverState, level, leverCell, player, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(chungus.tanks[0].getTankType() == HbmFluids.SUPERHOTSTEAM && chungus.tanks[1].getTankType() == HbmFluids.HOTSTEAM, "lever hot->superhot");
        leverState.getBlock().use(leverState, level, leverCell, player, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(chungus.tanks[0].getTankType() == HbmFluids.ULTRAHOTSTEAM && chungus.tanks[1].getTankType() == HbmFluids.SUPERHOTSTEAM, "lever super->ultra");
        leverState.getBlock().use(leverState, level, leverCell, player, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(chungus.tanks[0].getTankType() == HbmFluids.STEAM && chungus.tanks[1].getTankType() == HbmFluids.SPENTSTEAM, "lever ultra->steam");

        // clicking core is not the lever region
        BlockState coreState = level.getBlockState(core);
        h.assertTrue(coreState.getBlock().use(coreState, level, core, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(core), Direction.UP, core, false)) == net.minecraft.world.InteractionResult.PASS, "core click not lever");
        h.assertTrue(chungus.tanks[0].getTankType() == HbmFluids.STEAM, "core click no cycle");

        // operational blocks the lever
        chungus.operational = true;
        chungus.tanks[0].setTankType(HbmFluids.STEAM);
        leverState.getBlock().use(leverState, level, leverCell, player, InteractionHand.MAIN_HAND, hit);
        h.assertTrue(chungus.tanks[0].getTankType() == HbmFluids.STEAM, "operational blocks lever");
        chungus.operational = false;
        h.succeed();
    }

    @GameTest(template = "legacy3_layout", batch = "legacy3")
    public static void legacy3ChungusSteamValues(GameTestHelper h) {
        Direction facing = Direction.NORTH;
        BlockPos core = placeMultiblock(h, Legacy3Registration.MACHINE_CHUNGUS.get(), Legacy3Layout.Kind.CHUNGUS,
                new BlockPos(16, 2, 8), facing);
        ServerLevel level = h.getLevel();
        ChungusEntity chungus = (ChungusEntity) level.getBlockEntity(core);
        h.assertTrue(ChungusEntity.INPUT_TANK_SIZE == 1_000_000_000 && ChungusEntity.OUTPUT_TANK_SIZE == 1_000_000_000
                && ChungusEntity.EFFICIENCY == 0.85D && ChungusEntity.CONSUMPTION_PERCENT == 1.0D, "chungus constants");
        h.assertTrue(chungus.tanks[0].getMaxFill() == 1_000_000_000 && chungus.tanks[1].getMaxFill() == 1_000_000_000, "chungus tank caps");
        h.assertTrue(chungus.getEfficiency() == 0.85D && chungus.consumptionPercent() == 1.0D, "chungus getters");
        h.assertTrue(chungus.canConnect(Direction.NORTH) && chungus.canConnect(Direction.EAST)
                && !chungus.canConnect(Direction.UP) && !chungus.canConnect(Direction.DOWN), "chungus canConnect horizontal");

        chungus.tanks[0].setTankType(HbmFluids.STEAM);
        chungus.tanks[0].setFill(1000);
        chungus.tanks[1].setTankType(HbmFluids.SPENTSTEAM);
        chungus.tanks[1].setFill(0);
        chungus.tick();
        h.assertTrue(chungus.tanks[0].getFill() == 0 && chungus.tanks[1].getFill() == 10, "steam 1000 -> 10 spent: "
                + chungus.tanks[0].getFill() + "/" + chungus.tanks[1].getFill());
        h.assertTrue(chungus.powerBuffer == 1700L && chungus.info[0] == 1000D && chungus.info[1] == 10D && chungus.info[2] == 1700D,
                "steam power/info " + chungus.powerBuffer);
        h.assertTrue(chungus.operational && chungus.getPower() == 1700L && chungus.getMaxPower() == 1700L, "operational/power buffer");

        // full output blocks processing
        chungus.tanks[0].setTankType(HbmFluids.STEAM);
        chungus.tanks[0].setFill(1000);
        chungus.tanks[1].setTankType(HbmFluids.SPENTSTEAM);
        chungus.tanks[1].setFill(1_000_000_000);
        chungus.tick();
        h.assertTrue(chungus.tanks[0].getFill() == 1000 && chungus.powerBuffer == 0L && !chungus.operational, "full output blocks");

        // non-coolable input clears the output type
        chungus.tanks[0].setTankType(HbmFluids.OIL);
        chungus.tanks[0].setFill(100);
        chungus.tanks[1].setTankType(HbmFluids.SPENTSTEAM);
        chungus.tick();
        h.assertTrue(chungus.powerBuffer == 0L && !chungus.operational && chungus.tanks[1].getTankType() == HbmFluids.NONE, "oil invalid");

        // hot steam stages
        chungus.tanks[0].setTankType(HbmFluids.HOTSTEAM);
        chungus.tanks[0].setFill(100);
        chungus.tanks[1].setTankType(HbmFluids.STEAM);
        chungus.tick();
        h.assertTrue(chungus.tanks[0].getFill() == 0 && chungus.tanks[1].getTankType() == HbmFluids.STEAM
                && chungus.tanks[1].getFill() == 1000 && chungus.powerBuffer == 170L, "hotsteam conversion " + chungus.powerBuffer);
        chungus.tanks[0].setTankType(HbmFluids.SUPERHOTSTEAM);
        chungus.tanks[0].setFill(10);
        chungus.tanks[1].setTankType(HbmFluids.HOTSTEAM);
        chungus.tick();
        h.assertTrue(chungus.tanks[1].getFill() == 100 && chungus.powerBuffer == 153L, "superhotsteam conversion " + chungus.powerBuffer);
        chungus.tanks[0].setTankType(HbmFluids.ULTRAHOTSTEAM);
        chungus.tanks[0].setFill(10);
        chungus.tanks[1].setTankType(HbmFluids.SUPERHOTSTEAM);
        chungus.tick();
        h.assertTrue(chungus.tanks[1].getFill() == 100 && chungus.powerBuffer == 1020L, "ultrahotsteam conversion " + chungus.powerBuffer);

        // NBT keys water / steam / power
        chungus.tanks[0].setTankType(HbmFluids.STEAM);
        chungus.tanks[0].setFill(123_456);
        chungus.tanks[1].setTankType(HbmFluids.SPENTSTEAM);
        chungus.tanks[1].setFill(654_321);
        chungus.powerBuffer = 777L;
        CompoundTag saved = chungus.saveWithFullMetadata();
        h.assertTrue(saved.getInt("water") == 123_456 && saved.getInt("water_max") == 1_000_000_000
                && saved.getInt("steam") == 654_321 && saved.getInt("steam_max") == 1_000_000_000
                && saved.getLong("power") == 777L, "chungus NBT keys");
        ChungusEntity loaded = new ChungusEntity(core, level.getBlockState(core));
        loaded.load(saved);
        h.assertTrue(loaded.tanks[0].getTankType() == HbmFluids.STEAM && loaded.tanks[0].getFill() == 123_456
                && loaded.tanks[1].getTankType() == HbmFluids.SPENTSTEAM && loaded.tanks[1].getFill() == 654_321
                && loaded.powerBuffer == 777L, "chungus NBT reload");
        h.succeed();
    }

    @GameTest(template = "legacy3_layout", batch = "legacy3")
    public static void legacy3SatLinkOrbitAndRor(GameTestHelper h) {
        synchronized (SATELLITE_LOCK) {
        clearSatellites(h);
        ServerLevel level = h.getLevel();
        Direction facing = Direction.NORTH;
        BlockPos coreRel = new BlockPos(16, 3, 16);
        BlockPos core = placeMultiblock(h, Legacy3Registration.MACHINE_SATLINK.get(), Legacy3Layout.Kind.SATLINK, coreRel, facing);
        h.assertTrue(level.getBlockEntity(core) instanceof SatLinkEntity, "satlink entity");
        SatLinkEntity link = (SatLinkEntity) level.getBlockEntity(core);
        List<BlockPos> cells = Legacy3Layout.positions(Legacy3Layout.Kind.SATLINK, core, facing);
        h.assertTrue(cells.size() == 28, "satlink cells " + cells.size());
        Set<BlockPos> ports = new HashSet<>();
        for (BlockPos off : Legacy3Layout.portOffsets(Legacy3Layout.Kind.SATLINK, facing)) ports.add(core.offset(off));
        h.assertTrue(ports.size() == 4, "satlink port cells " + ports.size());
        for (BlockPos pos : cells) {
            if (pos.equals(core)) continue;
            Legacy3PartEntity part = (Legacy3PartEntity) level.getBlockEntity(pos);
            h.assertTrue(part != null && core.equals(part.corePos()), "satlink part core " + pos);
            h.assertTrue(part.isPort() == ports.contains(pos), "satlink port flag " + pos);
        }

        SatelliteBase sat = SatelliteRegistry.createFromId(3);
        sat.posX = 11;
        sat.posY = 22;
        sat.posZ = 33;
        sat.tx = "hello";
        SatelliteSavedData.get(level).put(4242, sat);

        ItemStack chip = new ItemStack(SatelliteRegistration.SAT_CHIP.get());
        SatChip.setFrequency(chip, 4242);
        Player player = h.makeMockPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, chip);
        BlockPos clicked = core.above(2);
        BlockState partState = level.getBlockState(clicked);
        h.assertTrue(partState.is(Legacy3Registration.LEGACY3_PART.get()), "satlink click cell");
        h.assertTrue(partState.getBlock().use(partState, level, clicked, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(clicked), Direction.UP, clicked, false)) == net.minecraft.world.InteractionResult.SUCCESS, "satlink chip click");
        h.assertTrue(link.freq == 4242, "satlink freq set " + link.freq);

        link.tick();
        h.assertTrue(link.connected, "satlink connected");
        h.assertTrue(link.info.size() == sat.getInfo(level).size(), "satlink info size " + link.info.size());
        h.assertTrue(link.provideRORValue("VAL:connected").equals("TRUE"), "ror connected");
        h.assertTrue(link.provideRORValue("VAL:freq").equals("4242"), "ror freq");
        h.assertTrue(link.provideRORValue("VAL:type").equals(sat.getType()), "ror type");
        h.assertTrue(link.provideRORValue("VAL:rx").equals("hello"), "ror rx");
        h.assertTrue(link.provideRORValue("VAL:nope") == null, "ror unknown");

        link.runRORFunction("FUN:setfreq", new String[]{"100000"});
        h.assertTrue(link.freq == 100000, "ror setfreq max");
        boolean threw = false;
        try {
            link.runRORFunction("FUN:setfreq", new String[]{"100001"});
        } catch (IllegalArgumentException ex) {
            threw = true;
        }
        h.assertTrue(threw && link.freq == 100000, "ror setfreq out of range");
        link.runRORFunction("FUN:setfreq", new String[]{"4242"});
        h.assertTrue(link.freq == 4242, "ror setfreq back");

        link.runRORFunction("FUN:tx", new String[]{"settarget 10 20"});
        h.assertTrue(sat.targetX == 10 && sat.targetZ == 20, "ror tx settarget " + sat.targetX + "/" + sat.targetZ);
        link.runRORFunction("FUN:txrx", new String[]{"CHAN", "gettarget"});
        h.assertTrue(sat.tx.equals("10;20"), "ror txrx reply " + sat.tx);
        RbmkRtty.publish(level);
        RbmkRtty.Channel channel = RbmkRtty.listen(level, "CHAN");
        h.assertTrue(channel != null && "10;20".equals(String.valueOf(channel.signal)), "ror txrx broadcast");

        // height gate
        level.setBlockAndUpdate(core.above(1), Blocks.STONE.defaultBlockState());
        link.tick();
        h.assertTrue(!link.connected && link.info.isEmpty(), "satlink height gate");
        level.removeBlock(core.above(1), false);
        link.tick();
        h.assertTrue(link.connected, "satlink reconnects");
        link.runRORFunction("FUN:setfreq", new String[]{"999"});
        link.tick();
        h.assertTrue(!link.connected && link.info.isEmpty(), "satlink missing freq");

        link.freq = 4242;
        CompoundTag saved = link.saveWithFullMetadata();
        h.assertTrue(saved.getInt("freq") == 4242 && saved.getAllKeys().size() == 5, "satlink NBT freq " + saved.getAllKeys());
        SatLinkEntity loaded = new SatLinkEntity(core, level.getBlockState(core));
        loaded.load(saved);
        h.assertTrue(loaded.freq == 4242, "satlink NBT reload");
        clearSatellites(h);
        h.succeed();
        }
    }

    @GameTest(template = "legacy3_layout", batch = "legacy3")
    public static void legacy3TrackingRadarModesAndDiscovery(GameTestHelper h) {
        synchronized (SATELLITE_LOCK) {
        clearSatellites(h);
        ServerLevel level = h.getLevel();
        Direction facing = Direction.NORTH;
        BlockPos coreRel = new BlockPos(16, 2, 16);
        BlockPos core = placeMultiblock(h, Legacy3Registration.MACHINE_TRACKING_RADAR.get(), Legacy3Layout.Kind.RADAR, coreRel, facing);
        h.assertTrue(level.getBlockEntity(core) instanceof TrackingRadarEntity, "radar entity");
        TrackingRadarEntity radar = (TrackingRadarEntity) level.getBlockEntity(core);
        h.assertTrue(TrackingRadarEntity.MAX_POWER == 100_000_000L && TrackingRadarEntity.CONSUMPTION == 1_000_000L
                && TrackingRadarEntity.SPEED == 0.25F && TrackingRadarEntity.ACTIVE_ROT == -15F && TrackingRadarEntity.ACTIVE_LIFT == -45F
                && TrackingRadarEntity.INACTIVE_ROT == 0F && TrackingRadarEntity.INACTIVE_LIFT == -85F, "radar constants");
        List<BlockPos> cells = Legacy3Layout.positions(Legacy3Layout.Kind.RADAR, core, facing);
        h.assertTrue(cells.size() == 90, "radar cells " + cells.size());
        Set<BlockPos> ports = new HashSet<>();
        for (BlockPos off : Legacy3Layout.portOffsets(Legacy3Layout.Kind.RADAR, facing)) ports.add(core.offset(off));
        h.assertTrue(ports.size() == 4, "radar port cells " + ports.size());
        int portCount = 0;
        for (BlockPos pos : cells) {
            if (pos.equals(core)) continue;
            Legacy3PartEntity part = (Legacy3PartEntity) level.getBlockEntity(pos);
            h.assertTrue(part != null && core.equals(part.corePos()), "radar part core " + pos);
            h.assertTrue(part.isPort() == ports.contains(pos), "radar port flag " + pos);
            if (part.isPort()) {
                portCount++;
                h.assertTrue(part.getEnergyHandler() == radar, "radar energy proxy " + pos);
            }
        }
        h.assertTrue(portCount == 4, "radar port count " + portCount);
        h.assertTrue(radar.canConnect(Direction.NORTH) && radar.canConnect(Direction.WEST) && !radar.canConnect(Direction.UP), "radar canConnect");

        // menu layout
        Player player = h.makeMockPlayer();
        TrackingRadarMenu menu = new TrackingRadarMenu(0, player.getInventory(), radar);
        h.assertTrue(menu.slots.size() == 37, "radar menu slots " + menu.slots.size());
        h.assertTrue(menu.getSlot(0).x == 232 && menu.getSlot(0).y == 108, "battery slot pos");
        h.assertTrue(menu.getSlot(1).x == 48 && menu.getSlot(1).y == 158, "inv slot pos");
        h.assertTrue(menu.getSlot(36).x == 192 && menu.getSlot(36).y == 216, "hotbar slot pos");
        h.assertTrue(!menu.getSlot(0).mayPlace(new ItemStack(Items.DIAMOND)), "battery slot rejects diamond");
        Item battery = ForgeRegistries.ITEMS.getValue(Legacy3Registration.id("battery_potato"));
        h.assertTrue(battery != null && menu.getSlot(0).mayPlace(new ItemStack(battery)), "battery slot accepts battery");
        h.assertTrue(radar.canPlaceItem(0, new ItemStack(battery)) && !radar.canPlaceItem(0, new ItemStack(Items.STONE)), "radar slot validation");
        h.assertTrue(radar.getSlotsForFace(Direction.UP).length == 0, "radar no hopper access");

        // mode -1 inactive; mode 0 consumption and discovery
        radar.mode = -1;
        radar.power = 5_000_000L;
        radar.tick();
        h.assertTrue(!radar.wasActive && radar.power == 5_000_000L, "mode -1 inactive");

        SatelliteBase sat = SatelliteRegistry.createFromId(0);
        sat.posX = 11;
        sat.posY = 22;
        sat.posZ = 33;
        SatelliteSavedData.get(level).put(777, sat);
        radar.mode = 0;
        radar.power = 2_000_000L;
        radar.lastSecondary = core.offset(1000, 0, 0);
        radar.lastTertiary = core.offset(-1000, 0, 0);
        radar.lastSecondaryTimer = 5;
        radar.lastTertiaryTimer = 5;
        radar.progress = 0.999D;
        radar.progress = 0.999D;
        radar.tick();
        h.assertTrue(radar.wasActive && radar.power == 1_000_000L, "radar active and consumed 1M: " + radar.power
                + " active=" + radar.wasActive + " mode=" + radar.mode + " h=" + Legacy3Height.terrainHeight(level, core.getX(), core.getZ())
                + " y=" + core.getY() + " block=" + level.getBlockState(core) + " above=" + level.getBlockState(core.above()));
        h.assertTrue(radar.knownSats.size() == 1 && radar.knownSats.get(0)[0] == 777 && radar.knownSats.get(0)[1] == 11
                && radar.knownSats.get(0)[2] == 22 && radar.knownSats.get(0)[3] == 33, "discovered satellite");
        h.assertTrue(radar.progress < 0.01D && radar.progress > 0D, "progress wrapped " + radar.progress);

        // processing speed formula
        radar.lastSecondary = core.offset(300, 0, 0);
        radar.lastTertiary = core.offset(-300, 0, 0);
        radar.lastSecondaryTimer = 5;
        radar.lastTertiaryTimer = 5;
        radar.wasActive = true;
        double expected = 300D * (1D / 300D) / 1000D;
        h.assertTrue(Math.abs(radar.getProcessingSpeed() - expected) < 1e-12D, "processing speed " + radar.getProcessingSpeed());
        radar.lastSecondary = core.offset(1000, 0, 0);
        radar.lastTertiary = core.offset(-1000, 0, 0);
        h.assertTrue(Math.abs(radar.getProcessingSpeed() - (1D / 300D)) < 1e-12D, "max processing speed");
        radar.lastSecondaryTimer = 0;
        h.assertTrue(radar.getProcessingSpeed() == 0D, "speed requires timers");
        radar.wasActive = false;
        h.assertTrue(radar.getProcessingSpeed() == 0D, "speed requires active");

        // no power
        radar.mode = 0;
        radar.wasActive = false;
        radar.power = TrackingRadarEntity.CONSUMPTION - 1;
        radar.tick();
        h.assertTrue(!radar.wasActive && radar.power == TrackingRadarEntity.CONSUMPTION - 1, "underpowered inactive");

        // untrackable and duplicate skips
        radar.knownSats.clear();
        clearSatellites(h);
        SatelliteBase untrackable = SatelliteRegistry.createFromId(8);
        h.assertTrue(!untrackable.isTrackable(), "horizons untrackable");
        SatelliteSavedData.get(level).put(1, untrackable);
        radar.discoverNewSat();
        h.assertTrue(radar.knownSats.isEmpty(), "untrackable skipped");
        SatelliteSavedData.get(level).sats.remove(1);
        SatelliteBase second = SatelliteRegistry.createFromId(1);
        second.posX = 5;
        second.posY = 6;
        second.posZ = 7;
        SatelliteSavedData.get(level).put(2, second);
        radar.discoverNewSat();
        h.assertTrue(radar.knownSats.size() == 1 && radar.knownSats.get(0)[0] == 2, "trackable added");
        radar.discoverNewSat();
        h.assertTrue(radar.knownSats.size() == 1, "duplicate skipped");

        // NBT round trip
        radar.knownSats.clear();
        radar.knownSats.add(new int[]{1, 2, 3, 4});
        radar.knownSats.add(new int[]{5, 6, 7, 8});
        radar.mode = 2;
        radar.dataStream = 12345;
        radar.power = 555L;
        radar.progress = 0.5D;
        radar.lastSecondaryTimer = 7;
        radar.lastTertiaryTimer = 9;
        radar.lastSecondary = new BlockPos(100, 101, 102);
        radar.lastTertiary = new BlockPos(200, 201, 202);
        radar.setItem(0, new ItemStack(battery));
        CompoundTag saved = radar.saveWithFullMetadata();
        h.assertTrue(saved.getLong("power") == 555L && saved.getDouble("progress") == 0.5D && saved.getInt("mode") == 2
                && saved.getInt("dataStream") == 12345 && saved.getInt("lastSecondaryTimer") == 7 && saved.getInt("lastTertiaryTimer") == 9
                && saved.getIntArray("lastSecondary").length == 3 && saved.getIntArray("lastTertiary").length == 3
                && saved.getInt("satCount") == 2 && saved.getIntArray("s0").length == 4 && saved.getIntArray("s1").length == 4,
                "radar NBT keys " + saved.getAllKeys());
        TrackingRadarEntity loaded = new TrackingRadarEntity(core, level.getBlockState(core));
        loaded.load(saved);
        h.assertTrue(loaded.power == 555L && loaded.progress == 0.5D && loaded.mode == 2 && loaded.dataStream == 12345
                && loaded.lastSecondaryTimer == 7 && loaded.lastTertiaryTimer == 9
                && new BlockPos(100, 101, 102).equals(loaded.lastSecondary) && new BlockPos(200, 201, 202).equals(loaded.lastTertiary)
                && loaded.knownSats.size() == 2 && loaded.getItem(0).is(battery), "radar NBT reload");
        clearSatellites(h);
        h.succeed();
        }
    }

    @GameTest(template = "legacy3_layout", batch = "legacy3")
    public static void legacy3TrackingRadarTriangulationAndControl(GameTestHelper h) {
        synchronized (SATELLITE_LOCK) {
        clearSatellites(h);
        ServerLevel level = h.getLevel();
        Direction facing = Direction.NORTH;
        BlockPos coreA = placeMultiblock(h, Legacy3Registration.MACHINE_TRACKING_RADAR.get(), Legacy3Layout.Kind.RADAR,
                new BlockPos(8, 2, 16), facing);
        BlockPos coreB = placeMultiblock(h, Legacy3Registration.MACHINE_TRACKING_RADAR.get(), Legacy3Layout.Kind.RADAR,
                new BlockPos(20, 2, 16), facing);
        TrackingRadarEntity a = (TrackingRadarEntity) level.getBlockEntity(coreA);
        TrackingRadarEntity b = (TrackingRadarEntity) level.getBlockEntity(coreB);

        // mode control toggle and clamping
        h.assertTrue(b.mode == -1, "initial mode -1");
        b.control(0);
        h.assertTrue(b.mode == 0, "control 0");
        b.control(0);
        h.assertTrue(b.mode == -1, "control same toggles off");
        b.control(5);
        h.assertTrue(b.mode == 2, "control clamps to 2");
        b.control(2);
        h.assertTrue(b.mode == -1, "control 2 off");
        CompoundTag packet = new CompoundTag();
        packet.putByte("b", (byte) 1);
        b.receiveControl(h.makeMockPlayer(), packet);
        h.assertTrue(b.mode == 1, "receiveControl byte 1");

        // make both radars active with distinct streams
        a.mode = 1;
        a.dataStream = 111;
        a.power = 5_000_000L;
        a.tick();
        b.mode = 2;
        b.dataStream = 222;
        b.power = 5_000_000L;
        b.tick();
        h.assertTrue(a.wasActive && b.wasActive, "radars active a=" + a.wasActive + " p=" + a.power + " b=" + b.wasActive
                + " p=" + b.power + " mode=" + a.mode + "/" + b.mode + " h=" + Legacy3Height.terrainHeight(level, coreA.getX(), coreA.getZ())
                + "/" + Legacy3Height.terrainHeight(level, coreB.getX(), coreB.getZ()) + " y=" + coreA.getY() + "/" + coreB.getY()
                + " coreA=" + level.getBlockState(coreA) + " coreB=" + level.getBlockState(coreB));
        h.assertTrue(a.power == 4_000_000L && b.power == 4_000_000L, "radars consumed power " + a.power + "/" + b.power);
        a.dataStream = 111;
        b.dataStream = 222;
        h.assertTrue(a.provideRORValue("VAL:datastream").equals("sec!" + coreA.getX() + ":" + coreA.getY() + ":" + coreA.getZ() + ":111"),
                "a datastream ror " + a.provideRORValue("VAL:datastream"));
        h.assertTrue(b.provideRORValue("VAL:datastream").equals("tert!" + coreB.getX() + ":" + coreB.getY() + ":" + coreB.getZ() + ":222"),
                "b datastream ror " + b.provideRORValue("VAL:datastream"));
        h.assertTrue(a.provideRORValue("VAL:detectioncount") == null, "datastream mode hides count");

        // secondary/tertiary validation
        String[] aSec = {"" + coreA.getX(), "" + coreA.getY(), "" + coreA.getZ(), "111"};
        String[] bTert = {"" + coreB.getX(), "" + coreB.getY(), "" + coreB.getZ(), "222"};
        b.runRORFunction("FUN:sec", aSec);
        h.assertTrue(coreA.equals(b.lastSecondary) && b.lastSecondaryTimer == 20, "secondary accepted");
        b.runRORFunction("FUN:tert", bTert);
        h.assertTrue(coreB.equals(b.lastTertiary) && b.lastTertiaryTimer == 20, "tertiary accepted");
        h.assertTrue(b.getProcessingSpeed() == 0D, "speed zero when a reference is on the radar itself");
        String[] bad = {"" + coreA.getX(), "" + coreA.getY(), "" + coreA.getZ(), "999"};
        b.runRORFunction("FUN:sec", bad);
        h.assertTrue(coreA.equals(b.lastSecondary), "secondary wrong stream ignored");
        b.runRORFunction("FUN:sec", new String[]{"0", "0", "0", "111"});
        h.assertTrue(coreA.equals(b.lastSecondary), "secondary missing radar ignored");
        b.lastSecondary = coreA;
        b.lastTertiary = coreB.offset(0, 0, 300);
        b.lastSecondaryTimer = 20;
        b.lastTertiaryTimer = 20;
        int dist = Math.abs(coreA.getX() - coreB.getX());
        double expected = Math.min(dist * (1D / 300D) / 1000D, 1D / 300D);
        h.assertTrue(Math.abs(b.getProcessingSpeed() - expected) < 1e-12D, "triangulated speed " + b.getProcessingSpeed() + " expected " + expected);

        // getdata broadcast and clear
        b.knownSats.clear();
        b.knownSats.add(new int[]{5, 10, 20, 30});
        b.runRORFunction("FUN:getdata", new String[]{"1", "OUT"});
        RbmkRtty.publish(level);
        RbmkRtty.Channel out = RbmkRtty.listen(level, "OUT");
        h.assertTrue(out != null && "10-20-30".equals(String.valueOf(out.signal)), "getdata broadcast");
        b.mode = 0;
        h.assertTrue(b.provideRORValue("VAL:detectioncount").equals("1"), "detectioncount " + b.provideRORValue("VAL:detectioncount"));
        b.runRORFunction("FUN:clear", new String[0]);
        h.assertTrue(b.knownSats.isEmpty(), "clear known sats");
        clearSatellites(h);
        h.succeed();
        }
    }

    @GameTest(template = "legacy3_layout", batch = "legacy3")
    public static void legacy3CustomMachineStructureAndAnchor(GameTestHelper h) {
        synchronized (CUSTOM_LOCK) {
        Legacy3CustomMachines.loadDefaults();
        MachineConfiguration config = Legacy3CustomMachines.get("paperPress");
        h.assertTrue(config != null, "paperPress config");
        h.assertTrue(config.recipeKey.equals("paperPress") && config.unlocalizedName.equals("paperPress")
                && config.localizedName.equals("Paper Press") && "Papierpresse".equals(config.localization.get("de_DE")), "paperPress names");
        h.assertTrue(config.fluidInCount == 1 && config.fluidInCap == 1000 && config.itemInCount == 1
                && config.fluidOutCount == 0 && config.fluidOutCap == 0 && config.itemOutCount == 1
                && !config.generatorMode && config.maxPollutionCap == 100 && !config.fluxMode
                && config.recipeSpeedMult == 1D && config.recipeConsumptionMult == 1D
                && config.maxPower == 10_000L && config.maxHeat == 0, "paperPress values");
        h.assertTrue(config.components.size() == 25, "paperPress components " + config.components.size());
        int sheets = 0, blocks = 0, ports = 0;
        for (ComponentDefinition comp : config.components) {
            if (comp.block == CustomMachineRegistrationBlockLookup.block("cm_sheet")) sheets++;
            else if (comp.block == CustomMachineRegistrationBlockLookup.block("cm_block")) blocks++;
            else if (comp.block == CustomMachineRegistrationBlockLookup.block("cm_port")) ports++;
        }
        h.assertTrue(sheets == 7 && blocks == 16 && ports == 2, "component counts " + sheets + "/" + blocks + "/" + ports);

        // Black-box custom machine placement for both N/S and E/W component transforms
        for (Direction facing : new Direction[]{Direction.NORTH, Direction.EAST}) {
            BlockPos coreRel = new BlockPos(facing == Direction.NORTH ? 16 : 22, 7, 16);
            BlockPos core = placeCustomMachine(h, coreRel, facing, "paperPress");
            ServerLevel level = h.getLevel();
            h.assertTrue(level.getBlockEntity(core) instanceof CustomMachineEntity, "custom entity");
            CustomMachineEntity tile = (CustomMachineEntity) level.getBlockEntity(core);
            h.assertTrue(tile.config == config, "custom config loaded from item tag");
            h.assertTrue(level.getBlockState(core).getValue(CustomMachineBlock.FACING) == facing, "custom facing");
            tile.buildStructure();
            int placed = 0;
            for (ComponentDefinition comp : config.components) {
                BlockPos pos = CustomMachineEntity.componentPos(core, facing, comp.x, comp.y, comp.z);
                BlockState state = level.getBlockState(pos);
                h.assertTrue(comp.allowedBlocks.contains(state.getBlock()), "component placed " + pos + " " + state);
                placed++;
            }
            h.assertTrue(placed == 25, "placed components " + placed);
            h.assertTrue(tile.checkStructure(), "structure check " + facing);
            h.assertTrue(tile.structureOK && tile.structureCheckDelay == 300, "structure flags");
            int linkedPorts = 0;
            for (ComponentDefinition comp : config.components) {
                BlockPos pos = CustomMachineEntity.componentPos(core, facing, comp.x, comp.y, comp.z);
                if (level.getBlockEntity(pos) instanceof CmPortEntity port) {
                    h.assertTrue(core.equals(port.cachedPosition), "port cached core " + pos);
                    linkedPorts++;
                }
            }
            h.assertTrue(linkedPorts == 2, "port links " + linkedPorts);
            // breaking a component invalidates the structure
            BlockPos sheetPos = CustomMachineEntity.componentPos(core, facing, -1, 0, 0);
            level.removeBlock(sheetPos, false);
            h.assertTrue(!tile.checkStructure() && !tile.structureOK, "broken structure invalid " + facing);
            level.destroyBlock(core, false);
        }

        // anchors
        Block anchorBlock = Legacy3Registration.CUSTOM_MACHINE_ANCHOR.get();
        h.assertTrue(anchorBlock instanceof CustomMachineAnchorBlock && anchorBlock.defaultBlockState().hasProperty(CustomMachineAnchorBlock.FACING), "anchor facing property");
        BlockPos anchorPos = abs(h, 4, 2, 4);
        BlockState anchorState = anchorBlock.defaultBlockState().setValue(CustomMachineAnchorBlock.FACING, Direction.WEST);
        h.getLevel().setBlockAndUpdate(anchorPos, anchorState);
        h.assertTrue(h.getLevel().getBlockState(anchorPos).getValue(CustomMachineAnchorBlock.FACING) == Direction.WEST, "anchor state");
        h.assertTrue(Legacy3Registration.STRUCTURE_ANCHOR.get().getClass() == Block.class, "structure anchor plain block");
        BlockPos structPos = abs(h, 6, 2, 4);
        h.getLevel().setBlockAndUpdate(structPos, Legacy3Registration.STRUCTURE_ANCHOR.get().defaultBlockState());
        List<ItemStack> structDrops = Block.getDrops(h.getLevel().getBlockState(structPos), h.getLevel(), structPos, null, null,
                new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(structDrops.size() == 1 && structDrops.get(0).is(Legacy3Registration.STRUCTURE_ANCHOR_ITEM.get()), "structure anchor drops itself");
        h.succeed();
        }
    }

    /** Small lookup through the registry without depending on the cm1 class members directly. */
    private static final class CustomMachineRegistrationBlockLookup {
        static Block block(String id) {
            return ForgeRegistries.BLOCKS.getValue(Legacy3Registration.id(id));
        }
    }

    @GameTest(template = "legacy3_layout", batch = "legacy3")
    public static void legacy3CustomMachineProcessingAndNbt(GameTestHelper h) {
        synchronized (CUSTOM_LOCK) {
        Legacy3CustomMachines.loadDefaults();
        ServerLevel level = h.getLevel();
        BlockPos core = placeCustomMachine(h, new BlockPos(16, 7, 16), Direction.NORTH, "paperPress");
        CustomMachineEntity tile = (CustomMachineEntity) level.getBlockEntity(core);
        tile.buildStructure();
        h.assertTrue(tile.checkStructure(), "paper structure");
        h.assertTrue(tile.inputTanks.length == 1 && tile.inputTanks[0].getMaxFill() == 1000
                && tile.outputTanks.length == 0 && tile.maxHeat == 0 && tile.config.maxPower == 10_000L, "tank setup");
        h.assertTrue(tile.smoke.getMaxFill() == 100 && tile.smoke_leaded.getMaxFill() == 100 && tile.smoke_poison.getMaxFill() == 100, "smoke caps");
        CMRecipe recipe = Legacy3CustomMachineRecipes.forKey("paperPress").get(0);
        h.assertTrue(recipe.duration == 60 && recipe.consumptionPerTick == 10 && recipe.pollutionAmount == 0.03F
                && "SOOT".equals(recipe.pollutionType) && recipe.radiationAmount == 0F && recipe.flux == 0 && recipe.heat == 0
                && recipe.inputFluids.length == 1 && recipe.inputFluids[0].type == HbmFluids.WATER && recipe.inputFluids[0].fill == 250
                && recipe.inputItems.length == 1 && recipe.inputItems[0].count == 1
                && recipe.outputFluids.length == 0 && recipe.outputItems.length == 1
                && recipe.outputItems[0].key.is(Items.PAPER) && recipe.outputItems[0].key.getCount() == 3
                && recipe.outputItems[0].value == 1F, "paperPress recipe values");

        tile.setItem(1, ItemFluidIdentifier.create(HbmFluids.WATER, HbmFluids.NONE));
        tile.setItem(4, new ItemStack(SawmillRegistration.POWDER_SAWDUST.get()));
        tile.power = 1000L;
        tile.tick();
        h.assertTrue(tile.inputTanks[0].getTankType() == HbmFluids.WATER, "fluid identifier sets water");
        tile.inputTanks[0].setFill(1000);
        h.assertTrue(tile.getMatchingRecipe() == recipe, "recipe matches");
        tile.inputTanks[0].setFill(249);
        h.assertTrue(tile.getMatchingRecipe() == recipe && !tile.hasRequiredQuantities(recipe), "fluid quantity gate");
        tile.inputTanks[0].setFill(1000);
        for (int i = 0; i < 60; i++) tile.tick();
        h.assertTrue(tile.progress == 0 && tile.power == 400L, "processed power/progress " + tile.power + "/" + tile.progress);
        h.assertTrue(tile.inputTanks[0].getFill() == 750, "water consumed " + tile.inputTanks[0].getFill());
        h.assertTrue(tile.getItem(4).isEmpty(), "sawdust consumed");
        h.assertTrue(tile.getItem(16).is(Items.PAPER) && tile.getItem(16).getCount() == 3, "paper output " + tile.getItem(16));

        // space and quantity checks
        ItemStack full = new ItemStack(Items.PAPER, 63);
        tile.setItem(16, full);
        tile.setItem(4, new ItemStack(SawmillRegistration.POWDER_SAWDUST.get()));
        tile.inputTanks[0].setFill(1000);
        h.assertTrue(!tile.hasSpace(recipe), "output space gate");
        tile.setItem(16, ItemStack.EMPTY);
        h.assertTrue(tile.hasSpace(recipe), "empty output space");
        tile.setItem(16, new ItemStack(Items.STONE));
        h.assertTrue(!tile.hasSpace(recipe), "different output item blocks");
        tile.setItem(16, ItemStack.EMPTY);

        // pollution conversion and overflow. The direct tick loop above does not advance
        // level time, so when it happens to sit on a 20-tick boundary every call emitted
        // smoke; reset the tank so this assertion starts from a known empty state.
        tile.smoke.setFill(0);
        int sootBefore = tile.smoke.getFill();
        tile.pollution(recipe);
        h.assertTrue(tile.smoke.getFill() == sootBefore + 3, "pollution 3 mB per call " + tile.smoke.getFill());
        tile.smoke.setFill(99);
        float worldBefore = PollutionHandler.getPollution(level, core.getX(), core.getY(), core.getZ(), PollutionType.SOOT);
        tile.pollution(recipe);
        h.assertTrue(tile.smoke.getFill() == 100, "smoke cap");
        float worldAfter = PollutionHandler.getPollution(level, core.getX(), core.getY(), core.getZ(), PollutionType.SOOT);
        h.assertTrue(worldAfter > worldBefore, "overflow to world grid");
        PollutionHandler.setPollution(level, core.getX(), core.getY(), core.getZ(), PollutionType.SOOT, worldBefore);

        // generator mode uses inputs at start and fills power buffer up to maxPower
        MachineConfiguration gen = new MachineConfiguration();
        gen.recipeKey = "paperPress";
        gen.unlocalizedName = "testGen";
        gen.localizedName = "Test Gen";
        gen.fluidInCount = 1;
        gen.fluidInCap = 1000;
        gen.itemInCount = 1;
        gen.itemOutCount = 1;
        gen.maxPower = 500L;
        gen.maxPollutionCap = 100;
        gen.recipeSpeedMult = 1D;
        gen.recipeConsumptionMult = 1D;
        gen.generatorMode = true;
        gen.components = new ArrayList<>();
        Legacy3CustomMachines.customMachines.put("testGen", gen);
        Legacy3CustomMachines.niceList.add(gen);
        tile.machineType = "testGen";
        tile.init();
        tile.structureOK = true;
        tile.structureCheckDelay = 1000;
        tile.power = 0L;
        tile.progress = 0;
        tile.cachedRecipe = null;
        tile.smoke.setFill(0);
        tile.inputTanks[0].setTankType(HbmFluids.WATER);
        tile.inputTanks[0].setFill(1000);
        tile.setItem(4, new ItemStack(SawmillRegistration.POWDER_SAWDUST.get()));
        tile.setItem(16, ItemStack.EMPTY);
        tile.tick();
        h.assertTrue(tile.cachedRecipe == recipe && tile.inputTanks[0].getFill() == 750 && tile.getItem(4).isEmpty(),
                "generator consumes at start");
        h.assertTrue(tile.power == 10L && tile.progress == 1, "generator first tick " + tile.power + "/" + tile.progress);
        for (int i = 0; i < 59; i++) tile.tick();
        h.assertTrue(tile.power == 500L && tile.progress == 0 && tile.cachedRecipe == null, "generator completes and clamps power");
        h.assertTrue(tile.getItem(16).is(Items.PAPER) && tile.getItem(16).getCount() == 3, "generator output");
        Legacy3CustomMachines.customMachines.remove("testGen");
        Legacy3CustomMachines.niceList.remove(gen);
        Legacy3CustomMachines.loadDefaults();

        // reload back to paperPress for NBT check
        tile.machineType = "paperPress";
        tile.init();
        tile.cachedRecipe = recipe;
        tile.inputTanks[0].setTankType(HbmFluids.WATER);
        tile.inputTanks[0].setFill(321);
        tile.setItem(16, new ItemStack(Items.PAPER, 2));
        tile.matcher.modes[0] = "exact";
        CompoundTag saved = tile.saveWithFullMetadata();
        h.assertTrue(saved.getString("machineType").equals("paperPress") && saved.getInt("i0") == 321
                && saved.getInt("i0_max") == 1000 && saved.getInt("i0_type") == HbmFluids.WATER.getId()
                && saved.getString("mode0").equals("exact") && saved.getInt("cachedIndex") == 0 && saved.contains("items"),
                "custom NBT keys " + saved.getAllKeys());
        h.assertTrue(!saved.contains("power") && !saved.contains("heat") && !saved.contains("progress") && !saved.contains("flux"),
                "original custom machine does not save power/heat/progress/flux");
        CustomMachineEntity loaded = new CustomMachineEntity(core, level.getBlockState(core));
        loaded.load(saved);
        h.assertTrue("paperPress".equals(loaded.machineType) && loaded.config != null
                && loaded.inputTanks[0].getTankType() == HbmFluids.WATER && loaded.inputTanks[0].getFill() == 321
                && loaded.getItem(16).is(Items.PAPER) && loaded.getItem(16).getCount() == 2
                && "exact".equals(loaded.matcher.modes[0]) && loaded.cachedRecipe == recipe
                && loaded.power == 0L && !loaded.structureOK, "custom NBT reload");
        h.succeed();
        }
    }

    @GameTest(template = "legacy3_layout", batch = "legacy3")
    public static void legacy3CustomMachineMenuAndDrops(GameTestHelper h) {
        synchronized (CUSTOM_LOCK) {
        Legacy3CustomMachines.loadDefaults();
        ServerLevel level = h.getLevel();
        BlockPos core = placeCustomMachine(h, new BlockPos(16, 7, 16), Direction.NORTH, "paperPress");
        CustomMachineEntity tile = (CustomMachineEntity) level.getBlockEntity(core);
        tile.buildStructure();
        h.assertTrue(tile.checkStructure(), "menu structure");
        tile.setItem(0, new ItemStack(Items.DIAMOND));
        tile.setItem(4, new ItemStack(Items.DIRT));
        tile.setItem(10, new ItemStack(Items.EMERALD));
        tile.setItem(16, new ItemStack(Items.PAPER, 2));
        tile.power = 12345L;
        tile.progress = 30;
        tile.heat = 7;
        tile.flux = 9;
        tile.inputTanks[0].setTankType(HbmFluids.WATER);
        tile.inputTanks[0].setFill(500);

        Player player = h.makeMockPlayer();
        CustomMachineMenu menu = new CustomMachineMenu(0, player.getInventory(), tile);
        h.assertTrue(menu.slots.size() == 41, "custom menu slots " + menu.slots.size());
        int[][] expected = {{0, 150, 72}, {1, 8, 54}, {2, 8, 72}, {3, 8, 108}, {4, 78, 72}, {5, 8, 174}, {6, 26, 174}, {32, 8, 232}, {40, 152, 232}};
        for (int[] row : expected) {
            h.assertTrue(menu.getSlot(row[0]).x == row[1] && menu.getSlot(row[0]).y == row[2],
                    "slot " + row[0] + " at " + menu.getSlot(row[0]).x + "," + menu.getSlot(row[0]).y);
        }
        h.assertTrue(menu.getSlot(4).mayPlace(new ItemStack(Items.PAPER)) == false, "output slot take-only");
        h.assertTrue(!menu.getSlot(3).mayPlace(new ItemStack(Items.PAPER)) && !menu.getSlot(3).mayPickup(player), "template ghost slot");
        h.assertTrue(menu.power() == 12345L && menu.progress() == 30 && menu.heat() == 7 && menu.flux() == 9
                && menu.structureOK() && menu.tankType(true, 0) == HbmFluids.WATER.getId() && menu.tankFill(true, 0) == 500, "menu data");

        menu.setCarried(new ItemStack(SawmillRegistration.POWDER_SAWDUST.get()));
        menu.clicked(3, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        h.assertTrue(tile.getItem(10).is(SawmillRegistration.POWDER_SAWDUST.get()) && tile.getItem(10).getCount() == 1, "ghost place");
        h.assertTrue(menu.getCarried().getCount() == 1, "ghost place keeps carried");
        String modeBefore = tile.matcher.modes[0];
        menu.clicked(3, 1, net.minecraft.world.inventory.ClickType.PICKUP, player);
        h.assertTrue(!Objects.equals(modeBefore, tile.matcher.modes[0]), "ghost cycle mode " + modeBefore + "->" + tile.matcher.modes[0]);
        h.assertTrue(menu.quickMoveStack(player, 0).isEmpty(), "quick move disabled");

        ItemStack tagged = new ItemStack(Legacy3Registration.CUSTOM_MACHINE_ITEM.get());
        tagged.getOrCreateTag().putString("machineType", "paperPress");
        h.assertTrue(tagged.getHoverName().getString().equals("Paper Press"), "item display name " + tagged.getHoverName().getString());
        h.assertTrue(new ItemStack(Legacy3Registration.CUSTOM_MACHINE_ITEM.get()).getHoverName().getString().equals("INVALID MACHINE CONTROLLER"), "invalid item name");

        // paper press core recipe and satlink assembly recipe
        var recipeOpt = level.getRecipeManager().byKey(Legacy3Registration.id("legacy3/custom_machine_paper_press"));
        h.assertTrue(recipeOpt.isPresent() && recipeOpt.get() instanceof CraftingRecipe, "paper press recipe registered");
        CraftingRecipe crafting = (CraftingRecipe) recipeOpt.get();
        AbstractContainerMenu dummy = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player p) { return true; }
            @Override public ItemStack quickMoveStack(Player p, int index) { return ItemStack.EMPTY; }
        };
        TransientCraftingContainer grid = new TransientCraftingContainer(dummy, 3, 3);
        Map<Character, Item> keys = new HashMap<>();
        keys.put('I', ForgeRegistries.ITEMS.getValue(Legacy3Registration.id("ingot_steel")));
        keys.put('P', ForgeRegistries.ITEMS.getValue(Legacy3Registration.id("plate_steel")));
        keys.put('C', ForgeRegistries.ITEMS.getValue(Legacy3Registration.id("circuit_basic")));
        String[] pattern = {"IPI", "PCP", "IPI"};
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                Item item = keys.get(pattern[row].charAt(col));
                h.assertTrue(item != null, "recipe ingredient " + pattern[row].charAt(col));
                grid.setItem(row * 3 + col, new ItemStack(item));
            }
        }
        ItemStack crafted = crafting.assemble(grid, level.registryAccess());
        h.assertTrue(crafted.is(Legacy3Registration.CUSTOM_MACHINE_ITEM.get()) && crafted.getCount() == 1
                && crafted.hasTag() && "paperPress".equals(crafted.getTag().getString("machineType")),
                "paper press craft result " + crafted + " " + crafted.getTag());

        // block drop carries machineType; inventory drops skip template slots 10..15
        List<ItemStack> blockDrops = Block.getDrops(level.getBlockState(core), level, core, tile, null, new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(blockDrops.size() == 1 && blockDrops.get(0).is(Legacy3Registration.CUSTOM_MACHINE_ITEM.get())
                && "paperPress".equals(blockDrops.get(0).getOrCreateTag().getString("machineType")), "custom block drop tag " + blockDrops);
        level.destroyBlock(core, false);
        List<ItemStack> items = nearbyItems(h, core, 4D);
        boolean hasDiamond = false, hasDirt = false, hasPaper = false, hasEmerald = false;
        for (ItemStack stack : items) {
            if (stack.is(Items.DIAMOND)) hasDiamond = true;
            if (stack.is(Items.DIRT)) hasDirt = true;
            if (stack.is(Items.PAPER)) hasPaper = true;
            if (stack.is(Items.EMERALD)) hasEmerald = true;
        }
        h.assertTrue(hasDiamond && hasDirt && hasPaper, "inventory drops " + items);
        h.assertTrue(!hasEmerald, "template slot not dropped");
        h.succeed();
        }
    }

    @GameTest(template = "legacy3_layout", batch = "legacy3")
    public static void legacy3Geysers(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos chlorinePos = abs(h, 8, 2, 8);
        level.setBlockAndUpdate(chlorinePos, Legacy3Registration.GEYSIR_CHLORINE.get().defaultBlockState());
        GeysirEntity chlorine = (GeysirEntity) level.getBlockEntity(chlorinePos);
        h.assertTrue(chlorine != null && !level.getBlockState(chlorinePos).getValue(GeysirBlock.ACTIVE), "chlorine initial");
        chlorine.tick();
        h.assertTrue(level.getBlockState(chlorinePos).getValue(GeysirBlock.ACTIVE) && chlorine.getTimer() == 20,
                "chlorine activates for 20 ticks: " + chlorine.getTimer() + " active=" + level.getBlockState(chlorinePos).getValue(GeysirBlock.ACTIVE)
                        + " above=" + level.getBlockState(chlorinePos.above()) + " pos=" + chlorinePos + " block=" + level.getBlockState(chlorinePos));
        for (int i = 0; i < 20; i++) chlorine.tick();
        h.assertTrue(!level.getBlockState(chlorinePos).getValue(GeysirBlock.ACTIVE), "chlorine deactivates");
        h.assertTrue(chlorine.getTimer() >= 400 && chlorine.getTimer() <= 499, "chlorine inactive delay " + chlorine.getTimer());
        level.setBlockAndUpdate(chlorinePos.above(), Blocks.STONE.defaultBlockState());
        int frozenTimer = chlorine.getTimer();
        boolean frozenActive = level.getBlockState(chlorinePos).getValue(GeysirBlock.ACTIVE);
        chlorine.tick();
        h.assertTrue(chlorine.getTimer() == frozenTimer && level.getBlockState(chlorinePos).getValue(GeysirBlock.ACTIVE) == frozenActive, "blocked above freezes timer");
        level.removeBlock(chlorinePos.above(), false);

        List<ItemStack> drops = Block.getDrops(level.getBlockState(chlorinePos), level, chlorinePos, chlorine, null, new ItemStack(Items.IRON_PICKAXE));
        h.assertTrue(drops.isEmpty(), "geyser drops nothing " + drops);

        BlockPos netherPos = abs(h, 22, 2, 8);
        level.setBlockAndUpdate(netherPos, Legacy3Registration.GEYSIR_NETHER.get().defaultBlockState());
        GeysirEntity nether = (GeysirEntity) level.getBlockEntity(netherPos);
        nether.tick();
        int firstDelay = nether.getTimer();
        h.assertTrue(level.getBlockState(netherPos).getValue(GeysirBlock.ACTIVE) && (firstDelay == 300 || firstDelay == 450), "nether activation delay " + firstDelay);
        // deactivation delay 80..139
        level.setBlock(netherPos, level.getBlockState(netherPos).setValue(GeysirBlock.ACTIVE, true), 3);
        nether.setTimerForTest(0);
        nether.tick();
        h.assertTrue(!level.getBlockState(netherPos).getValue(GeysirBlock.ACTIVE), "nether deactivates");
        h.assertTrue(nether.getTimer() >= 80 && nether.getTimer() <= 139, "nether inactive delay " + nether.getTimer());

        // active nether geyser without a player in range does not fire; fireEffects spawns shrapnel on the 1/3 roll
        level.setBlock(netherPos, level.getBlockState(netherPos).setValue(GeysirBlock.ACTIVE, true), 3);
        nether.setTimerForTest(100);
        for (int i = 0; i < 80; i++) nether.tick();
        h.assertTrue(level.getEntitiesOfClass(GeysirShrapnelEntity.class, new AABB(netherPos).inflate(8D)).isEmpty(),
                "no shrapnel without a player in range");
        boolean spawned = false;
        for (int i = 0; i < 60 && !spawned; i++) {
            nether.fireEffects();
            if (!level.getEntitiesOfClass(GeysirShrapnelEntity.class, new AABB(netherPos).inflate(8D)).isEmpty()) spawned = true;
        }
        h.assertTrue(spawned, "nether geyser fire effects spawned shrapnel");
        GeysirShrapnelEntity shrapnel = level.getEntitiesOfClass(GeysirShrapnelEntity.class, new AABB(netherPos).inflate(8D)).get(0);
        h.assertTrue(shrapnel.getType() == Legacy3Registration.SHRAPNEL_ENTITY.get(), "shrapnel entity type");
        h.succeed();
    }
}
